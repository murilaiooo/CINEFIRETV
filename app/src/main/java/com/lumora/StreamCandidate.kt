package com.lumora

import com.lumora.model.Channel
import com.lumora.model.catalogIdentityKey
import java.security.MessageDigest
import java.net.URI
import java.util.Locale

internal enum class StreamCandidateKind { IMPORTED, ADDON, PLUGIN, NATIVE_SITE, IPTV, PERSONAL_SERVER, LOCAL }
internal enum class SourceAvailability { UNKNOWN, PLAYABLE, FAILED }

internal fun sourceDigest(vararg fields: String?): String {
    val md = MessageDigest.getInstance("SHA-256")
    fields.forEach { field ->
        val bytes = field.orEmpty().toByteArray(Charsets.UTF_8)
        md.update(bytes.size.toString().toByteArray(Charsets.US_ASCII))
        md.update(0.toByte()); md.update(bytes)
    }
    val alphabet = "0123456789abcdef"
    return buildString(64) {
        for (b in md.digest()) {
            val n = b.toInt() and 255
            append(alphabet[n ushr 4]); append(alphabet[n and 15])
        }
    }
}

internal fun sourceHeaderIdentity(headers: Map<String,String>): String = sourceDigest(
    *headers.entries.sortedBy { it.key.lowercase(Locale.ROOT) }
        .flatMap { listOf(it.key.lowercase(Locale.ROOT),it.value) }.toTypedArray()
)

/** Private transport never appears in logging, labels, or persisted health keys. */
internal class CandidateTransport(val url: String?, val headers: Map<String,String>, val token: String? = null) {
    override fun toString() = "CandidateTransport(redacted)"
}

internal class StreamCandidate(
    val id: String,
    val providerKey: String,
    val kind: StreamCandidateKind,
    val quality: Int,
    val languageHint: String?,
    val codecHint: String?,
    val protocol: String?,
    val discoveredAtMs: Long,
    val transport: CandidateTransport,
    val resolutionHint: Int? = null,
) {
    override fun toString() = "StreamCandidate(id=$id, kind=$kind)"
}

internal fun candidateCodec(label: String): String? {
    val s = label.lowercase(Locale.ROOT)
    return when {
        Regex("\\bav1\\b").containsMatchIn(s) -> "av1"
        Regex("\\b(hevc|h265|x265)\\b").containsMatchIn(s) -> "hevc"
        Regex("\\b(h264|x264|avc)\\b").containsMatchIn(s) -> "avc"
        else -> null
    }
}
internal fun candidateResolution(label: String): Int? {
    val s = label.lowercase(Locale.ROOT)
    return when {
        Regex("\\b(2160p?|4k|uhd)\\b").containsMatchIn(s) -> 2160
        Regex("\\b(1080p?|fhd)\\b").containsMatchIn(s) -> 1080
        Regex("\\b720p?\\b").containsMatchIn(s) -> 720
        Regex("\\b(480p?|sd)\\b").containsMatchIn(s) -> 480
        else -> null
    }
}
internal fun candidateProtocol(url: String?): String? = runCatching { URI(url ?: "").scheme }.getOrNull()

internal fun Channel.streamCandidate(): StreamCandidate {
    val owner = sourceProviderId ?: pluginId ?: "local"
    val identity = "candidate:v3:" + sourceDigest(catalogIdentityKey()?.toString(), id, name.takeIf { id.isBlank() },
        url, stalkerCmd, pluginToken, streamUserAgent, sourceHeaderIdentity(streamHeaders.orEmpty()),
        sourceHeaderIdentity(manifestHeaders.orEmpty()), drmType, drmLicenseUrl,
        drmKeys?.toString(), drmSchemeData, drmPostData, sourceHeaderIdentity(drmLicenseHeaders.orEmpty()))
    return StreamCandidate(identity, sourceDigest(owner), when {
        isOwnLibrary -> StreamCandidateKind.PERSONAL_SERVER
        sourceProviderId != null -> StreamCandidateKind.IPTV
        pluginId != null -> StreamCandidateKind.PLUGIN
        else -> StreamCandidateKind.LOCAL
    }, StreamQuality.score(name), null, candidateCodec(name), candidateProtocol(url), 0,
        CandidateTransport(url, streamHeaders.orEmpty(), stalkerCmd ?: pluginToken), candidateResolution(name))
}

internal object SourceEvidencePolicy {
    const val PLAYABLE_TTL = 30L * 60 * 1000
    const val FAILURE_TTL = 20L * 60 * 1000
    const val PROBE_TTL = 10L * 60 * 1000
    fun recent(at: Long, now: Long, ttl: Long) = at > 0 && now - at in 0..ttl
    fun status(played: Long, failed: Long, checked: Long, probeFailed: Long, now: Long): SourceAvailability {
        if (failed > 0 && failed >= played) {
            return if (recent(failed,now,FAILURE_TTL)) SourceAvailability.FAILED else SourceAvailability.UNKNOWN
        }
        if (recent(played,now,PLAYABLE_TTL)) return SourceAvailability.PLAYABLE
        if (probeFailed > maxOf(played,checked) && recent(probeFailed,now,PROBE_TTL)) return SourceAvailability.FAILED
        return SourceAvailability.UNKNOWN
    }
    fun playbackVerified(frame: Boolean, audioOnly: Boolean, positionDelta: Long, playing: Boolean): Boolean =
        playing && (frame || audioOnly) && positionDelta >= 1500
}

internal class SourceAttemptBudget(private val maximum: Int = 8) {
    private val tried = HashSet<String>()
    private var forgiven = 0
    val exhausted get() = tried.size - forgiven >= maximum
    /** A web page or empty answer costs half a second, not an attempt; still bounded overall. */
    fun forgive() { if (forgiven < maximum) forgiven++ }
    fun hasTried(id: String) = id in tried
    fun take(id: String): Boolean = !exhausted && tried.add(id)
}

internal enum class CandidateFailure { TIMEOUT, HTTP_AUTH, HTTP_MISSING, HTTP_OTHER, NETWORK, CODEC, DRM, MEDIA, WRONG_TITLE, UNKNOWN }
internal fun candidateFailure(http: Int?, code: Int): CandidateFailure = when {
    http == 401 || http == 403 -> CandidateFailure.HTTP_AUTH
    http == 404 || http == 410 -> CandidateFailure.HTTP_MISSING
    http != null -> CandidateFailure.HTTP_OTHER
    code == 2002 -> CandidateFailure.TIMEOUT
    code in 2000..2999 -> CandidateFailure.NETWORK
    code in 3000..3999 -> CandidateFailure.MEDIA
    code in 4000..4999 -> CandidateFailure.CODEC
    code in 6000..6999 -> CandidateFailure.DRM
    else -> CandidateFailure.UNKNOWN
}
