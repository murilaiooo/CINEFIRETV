package com.lumora.data

import android.content.SharedPreferences
import com.lumora.model.Channel
import com.lumora.model.MediaType
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

/**
 * Owner-controlled, reversible LIVE stream exclusions.
 *
 * Persist only SHA-256 digests of the provider scope and stream identity,
 * never credentials, source URLs, or plugin tokens.
 */
object LiveChannelHideStore {
    private const val PREF_HIDDEN_LIVE_STREAMS = "hidden_live_streams_v1"
    private const val HEX_DIGITS = "0123456789abcdef"
    private val VOLATILE_QUERY = setOf(
        "token", "auth", "auth_token", "access_token", "signature", "sig",
        "expires", "expiry", "exp", "session", "session_id"
    )

    /** Scope each version to its provider. Preserve non-auth selection parameters
     *  such as id=123, so different channels in one playlist remain separate. */
    fun key(channel: Channel): String? {
        if (channel.mediaType != MediaType.LIVE) return null
        val provider = channel.sourceProviderId?.takeIf { it.isNotBlank() }
            ?: channel.pluginId?.takeIf { it.isNotBlank() }?.let { "plugin:$it" }
            ?: return null
        val id = channel.id.trim()
        val raw = channel.url.trim()
        val identity = when {
            id.isNotBlank() && !id.contains("://") -> "id:$id"
            raw.isNotBlank() -> "url:${normalizeStreamUrl(raw)}"
            else -> return null
        }
        val bytes = MessageDigest.getInstance("SHA-256").digest(
            "$provider\u0000$identity".toByteArray(StandardCharsets.UTF_8)
        )
        return hex(bytes)
    }

    /** Same text as "%02x" per byte. String.format cost most of a cold start on a TV: 32 calls
     *  for every live channel, on every pass, as soon as one channel was hidden. */
    private fun hex(bytes: ByteArray): String {
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val value = bytes[i].toInt() and 0xff
            out[i * 2] = HEX_DIGITS[value ushr 4]
            out[i * 2 + 1] = HEX_DIGITS[value and 0x0f]
        }
        return String(out)
    }

    private fun normalizeStreamUrl(raw: String): String {
        val withoutHeaders = raw.substringBefore('|').substringBefore('#')
        val base = withoutHeaders.substringBefore('?')
        val query = withoutHeaders.substringAfter('?', "")
        if (query.isEmpty()) return base
        val retained = query.split('&').filter { pair ->
            pair.substringBefore('=').lowercase(Locale.ROOT) !in VOLATILE_QUERY
        }.sorted()
        return if (retained.isEmpty()) base else "$base?${retained.joinToString("&")}"
    }

    /**
     * Never auto-hide similarly named entries from different providers or versions.
     * Only a unique provider-scoped stream key is safe to import by display name.
     */
    fun uniqueMatchByName(channels: List<Channel>, name: String): Channel? {
        val matches = channels.asSequence()
            .filter { it.name.trim() == name.trim() }
            .mapNotNull { channel -> key(channel)?.let { it to channel } }
            .distinctBy { it.first }
            .take(2)
            .toList()
        return matches.singleOrNull()?.second
    }

    fun getHidden(prefs: SharedPreferences): Set<String> =
        prefs.getStringSet(PREF_HIDDEN_LIVE_STREAMS, emptySet())?.toSet().orEmpty()

    fun hide(prefs: SharedPreferences, channel: Channel) { hideMany(prefs, listOf(channel)) }

    fun hideMany(prefs: SharedPreferences, channels: Collection<Channel>): Int {
        val entries = channels.mapNotNull(::key).toSet()
        if (entries.isEmpty()) return 0
        prefs.edit().putStringSet(PREF_HIDDEN_LIVE_STREAMS, (getHidden(prefs) + entries).toMutableSet()).apply()
        return entries.size
    }

    fun restoreAll(prefs: SharedPreferences) {
        prefs.edit().remove(PREF_HIDDEN_LIVE_STREAMS).apply()
    }

    fun filterVisible(channels: List<Channel>, hidden: Set<String>): List<Channel> {
        if (hidden.isEmpty()) return channels
        return channels.filter { channel -> key(channel)?.let { it !in hidden } ?: true }
    }
}
