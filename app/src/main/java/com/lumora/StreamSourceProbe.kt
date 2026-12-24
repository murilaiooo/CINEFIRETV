package com.lumora

import com.lumora.scraper.bridge.ScraperCatalog
import com.lumora.model.Channel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * Lightweight availability evidence before opening the player. No decoders or playback.
 *
 * HLS: master -> lowest variant -> initialization fragment (when present) -> first segment.
 * Direct video: 1 KiB range request requiring real nonempty response bytes.
 * Embed/plugin tokens: unsupported unless the site resolver yields a direct media URL.
 *
 * A successful check proves that the CDN is delivering media bytes NOW, not that the
 * entire movie, soundtracks, subtitles or device-specific codecs will work.
 */
internal object StreamSourceProbe {
    internal enum class Result { AVAILABLE, UNAVAILABLE, UNKNOWN }

    suspend fun check(source: FoundSource): Result =
        withTimeoutOrNull(5_000L) {
            when (source) {
                is FoundSource.FromImported -> probeUrl(source.channel.url, source.channel.streamHeaders.orEmpty())
                is FoundSource.FromStremio ->
                    source.stream.url?.let { probeUrl(it, source.stream.headers) } ?: Result.UNKNOWN
                is FoundSource.FromSite -> {
                    val media = withTimeoutOrNull(2_500L) { ScraperCatalog.resolve(source.source) }
                        ?: return@withTimeoutOrNull Result.UNKNOWN
                    probeUrl(media.source, media.headers.orEmpty())
                }
                is FoundSource.FromPlugin -> Result.UNKNOWN
            }
        } ?: Result.UNKNOWN

    /** What an address really serves, for a source the player could not recognise. */
    internal enum class Kind(val plays: Boolean = false, val dead: Boolean = false) {
        MEDIA(plays = true), HLS(plays = true), DASH(plays = true),
        WEB_PAGE(dead = true), MISSING(dead = true), OTHER
    }

    suspend fun kindOf(url: String, headers: Map<String, String>): Kind = withTimeoutOrNull(4_000L) {
        withContext(Dispatchers.IO) {
            val head = try {
                if (safeHttpUrl(url)) fetch(url, headers, maxBytes = 512) else Response.Unknown
            } catch (_: Exception) { Response.Unknown }
            when {
                head is Response.NotFound -> Kind.MISSING
                head !is Response.Success -> Kind.OTHER
                looksLikeMediaBytes(head.data) -> Kind.MEDIA
                else -> kindOf(head.contentType, head.data.toString(Charsets.UTF_8))
            }
        }
    } ?: Kind.OTHER

    internal fun kindOf(contentType: String, head: String): Kind {
        val text = head.trimStart('\uFEFF', ' ', '\r', '\n', '\t')
        return when {
            text.startsWith("#EXTM3U") -> Kind.HLS
            text.contains("<MPD") -> Kind.DASH
            text.startsWith("<") || text.startsWith("{") || contentType.contains("text/html", true) -> Kind.WEB_PAGE
            else -> Kind.OTHER
        }
    }

    /** Probe a provider/library version without playing it. */
    suspend fun checkChannel(channel: Channel): Result = withTimeoutOrNull(5_000L) {
        probeUrl(channel.url, channel.streamHeaders.orEmpty())
    } ?: Result.UNKNOWN

    private suspend fun probeUrl(url: String, headers: Map<String, String>): Result =
        withContext(Dispatchers.IO) {
            try {
                if (!safeHttpUrl(url)) return@withContext Result.UNKNOWN
                if (url.substringBefore('?').endsWith(".m3u8", ignoreCase = true)) {
                    checkHls(url, headers)
                } else {
                    // Do not trust URL extensions or HTTP 200. Signed video endpoints
                    // often have no extension; HTML embeds must remain yellow.
                    when (val head = fetch(url, headers, maxBytes = 64)) {
                        is Response.Success -> {
                            val type = head.contentType.lowercase()
                            when {
                                type.contains("text/html") || type.contains("application/json") -> Result.UNKNOWN
                                head.data.toString(Charsets.UTF_8).startsWith("#EXTM3U") ->
                                    checkHls(url, headers)
                                looksLikeMediaBytes(head.data) -> Result.AVAILABLE
                                else -> Result.UNKNOWN
                            }
                        }
                        Response.NotFound -> Result.UNAVAILABLE
                        Response.Unknown, is Response.Moved -> Result.UNKNOWN
                    }
                }
            } catch (_: Exception) {
                Result.UNKNOWN
            }
        }

    private fun checkHls(url: String, headers: Map<String, String>): Result {
        val master = fetch(url, headers, maxBytes = 16_384)
        if (master is Response.NotFound) return Result.UNAVAILABLE
        if (master !is Response.Success) return Result.UNKNOWN
        var currentUrl = url
        var current = master.data.toString(Charsets.UTF_8)
        if (!current.startsWith("#EXTM3U")) return Result.UNKNOWN
        val masterText = current

        // For a master playlist choose the first variant (typically the lightest).
        // Its media segments are far more useful than a master-only 200.
        repeat(2) {
            if (!current.contains("#EXT-X-STREAM-INF")) return@repeat
            val variant = firstVariant(current) ?: return Result.UNKNOWN
            currentUrl = resolveUrl(currentUrl, variant) ?: return Result.UNKNOWN
            when (val response = fetch(currentUrl, probeHeaders(url,currentUrl,headers), maxBytes = 16_384)) {
                Response.NotFound -> return Result.UNAVAILABLE
                Response.Unknown, is Response.Moved -> return Result.UNKNOWN
                is Response.Success -> current = response.data.toString(Charsets.UTF_8)
            }
            if (!current.startsWith("#EXTM3U")) return Result.UNKNOWN
        }
        if (current.contains("#EXT-X-STREAM-INF")) return Result.UNKNOWN

        // fMP4 streams like Cinejoy store init and segments with .png extensions:
        // trust the HLS playlist, not the deceptive file extension or MIME.
        val init = Regex("""#EXT-X-MAP:.*?URI="([^"]+)"""").find(current)?.groupValues?.get(1)
        if (init != null) {
            val initUrl = resolveUrl(currentUrl, init) ?: return Result.UNKNOWN
            when (val result = fetch(initUrl, probeHeaders(url,initUrl,headers), maxBytes = 64)) {
                Response.NotFound -> return Result.UNAVAILABLE
                Response.Unknown, is Response.Moved -> return Result.UNKNOWN
                is Response.Success -> if (!looksLikeMediaBytes(result.data)) return Result.UNKNOWN
            }
        }
        val segment = firstMediaSegment(current) ?: return Result.UNKNOWN
        val segmentUrl = resolveUrl(currentUrl, segment) ?: return Result.UNKNOWN
        val videoEvidence = when (val result = fetch(segmentUrl, probeHeaders(url,segmentUrl,headers), maxBytes = 64)) {
            Response.NotFound -> Result.UNAVAILABLE
            Response.Unknown, is Response.Moved -> Result.UNKNOWN
            is Response.Success -> if (looksLikeMediaBytes(result.data)) Result.AVAILABLE else Result.UNKNOWN
        }
        if (videoEvidence != Result.AVAILABLE) return videoEvidence

        // Verify audio too when the master specifies a separate audio rendition.
        val audioPath = Regex("""#EXT-X-MEDIA:TYPE=AUDIO,[^\r\n]*URI="([^"]+)"""")
            .find(masterText)?.groupValues?.get(1) ?: return Result.AVAILABLE
        val audioUrl = resolveUrl(url, audioPath) ?: return Result.UNKNOWN
        val audioPlaylist = fetch(audioUrl, probeHeaders(url,audioUrl,headers), maxBytes = 8_192)
        if (audioPlaylist is Response.NotFound) return Result.UNAVAILABLE
        if (audioPlaylist !is Response.Success) return Result.UNKNOWN
        val audioText = audioPlaylist.data.toString(Charsets.UTF_8)
        if (!audioText.startsWith("#EXTM3U")) return Result.UNKNOWN
        val audioInit = Regex("""#EXT-X-MAP:.*?URI="([^"]+)"""").find(audioText)?.groupValues?.get(1)
        if (audioInit != null) {
            val audioInitUrl = resolveUrl(audioUrl, audioInit) ?: return Result.UNKNOWN
            when (val result = fetch(audioInitUrl, probeHeaders(url,audioInitUrl,headers), maxBytes = 64)) {
                Response.NotFound -> return Result.UNAVAILABLE
                Response.Unknown, is Response.Moved -> return Result.UNKNOWN
                is Response.Success -> if (!looksLikeMediaBytes(result.data)) return Result.UNKNOWN
            }
        }
        val firstAudio = firstMediaSegment(audioText) ?: return Result.UNKNOWN
        val audioSegmentUrl = resolveUrl(audioUrl, firstAudio) ?: return Result.UNKNOWN
        return when (val result = fetch(audioSegmentUrl, probeHeaders(url,audioSegmentUrl,headers), maxBytes = 64)) {
            Response.NotFound -> Result.UNAVAILABLE
            Response.Unknown, is Response.Moved -> Result.UNKNOWN
            is Response.Success -> if (looksLikeMediaBytes(result.data)) Result.AVAILABLE else Result.UNKNOWN
        }
    }

    internal fun firstVariant(playlist: String): String? {
        var expectVariant = false
        for (line in playlist.lineSequence()) {
            val trimmed = line.trim()
            if (expectVariant && trimmed.isNotEmpty() && !trimmed.startsWith("#")) return trimmed
            if (trimmed.startsWith("#EXT-X-STREAM-INF:")) expectVariant = true
        }
        return null
    }

    internal fun firstMediaSegment(playlist: String): String? {
        var expectSegment = false
        for (line in playlist.lineSequence()) {
            val trimmed = line.trim()
            if (expectSegment && trimmed.isNotEmpty() && !trimmed.startsWith("#")) return trimmed
            if (trimmed.startsWith("#EXTINF:")) expectSegment = true
        }
        return null
    }

    private fun resolveUrl(base: String, relative: String): String? = try {
        URI(base).resolve(relative).toString().takeIf(::safeHttpUrl)
    } catch (_: Exception) { null }

    internal fun probeHeaders(origin: String, target: String, headers: Map<String,String>): Map<String,String> {
        fun authority(url: String): Triple<String?,String?,Int>? = runCatching {
            val u = URI(url)
            val scheme = u.scheme?.lowercase()
            Triple(scheme,u.host?.lowercase(),if (u.port != -1) u.port else if (scheme == "https") 443 else 80)
        }.getOrNull()
        val a = authority(origin)
        return if (a != null && a == authority(target)) headers else emptyMap()
    }

    private fun safeHttpUrl(url: String): Boolean = try {
        val uri = URI(url)
        (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) &&
            !uri.host.isNullOrBlank() && uri.userInfo == null
    } catch (_: Exception) { false }

    internal fun looksLikeMediaBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 16) return false
        val marker = String(bytes, 4, 4, Charsets.US_ASCII)
        if (marker in setOf("ftyp", "styp", "moof", "moov", "mdat", "sidx")) return true
        if (bytes[0] == 0x47.toByte()) return true // MPEG-TS sync byte.
        if (bytes.copyOfRange(0, 4).contentEquals(
                byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte()))) return true // Matroska/WebM
        if (String(bytes, 0, 3, Charsets.US_ASCII) == "ID3") return true
        if (bytes[0] == 0xFF.toByte() && (bytes[1].toInt() and 0xF0) == 0xF0) return true // AAC
        return false
    }

    private fun isDirectMediaUrl(url: String): Boolean {
        val path = url.substringBefore('?').lowercase()
        return listOf(".mp4", ".m4v", ".mkv", ".webm", ".ts", ".m4s", ".mov").any(path::endsWith)
    }

    private sealed class Response {
        data class Success(val data: ByteArray, val contentType: String) : Response()
        data class Moved(val to: String) : Response()
        data object NotFound : Response()
        data object Unknown : Response()
    }

    /** Add-ons usually answer with a redirect to the real file, so a few hops are followed. The
     *  source's own headers stay with the host they were given for. */
    private fun fetch(url: String, headers: Map<String, String>, maxBytes: Int): Response {
        var current = url
        repeat(MAX_REDIRECTS) {
            when (val answer = fetchOnce(current, probeHeaders(url, current, headers), maxBytes)) {
                is Response.Moved -> current = resolveUrl(current, answer.to) ?: return Response.Unknown
                else -> return answer
            }
        }
        return Response.Unknown
    }

    private const val MAX_REDIRECTS = 5

    private fun fetchOnce(url: String, headers: Map<String, String>, maxBytes: Int): Response {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 1_700
                readTimeout = 1_700
                instanceFollowRedirects = false
                setRequestProperty("Range", "bytes=0-${maxBytes - 1}")
                setRequestProperty("Accept-Encoding", "identity")
                headers.forEach { (key, value) -> setRequestProperty(key, value) }
            }
            when (conn.responseCode) {
                200, 206 -> {
                    val data = conn.inputStream.use { input ->
                        val output = java.io.ByteArrayOutputStream(maxBytes)
                        val chunk = ByteArray(2_048)
                        while (output.size() < maxBytes) {
                            val count = input.read(chunk, 0, minOf(chunk.size, maxBytes - output.size()))
                            if (count <= 0) break
                            output.write(chunk, 0, count)
                        }
                        output.toByteArray()
                    }
                    if (data.isNotEmpty()) Response.Success(data, conn.contentType.orEmpty())
                    else Response.Unknown
                }
                301, 302, 303, 307, 308 ->
                    conn.getHeaderField("Location")?.let { Response.Moved(it) } ?: Response.Unknown
                404, 410 -> Response.NotFound
                // 403 may be an auth or probe-specific restriction even while the player
                // succeeds. Do not show a misleading OFFLINE status.
                403 -> Response.Unknown
                else -> Response.Unknown
            }
        } catch (_: IOException) {
            Response.Unknown // timeouts, transient Wi-Fi failures: never label OFFLINE
        } finally {
            conn?.disconnect()
        }
    }
}
