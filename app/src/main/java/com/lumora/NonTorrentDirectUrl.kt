package com.lumora

import java.net.URLDecoder
import java.util.Locale

/**
 * A dynamic web source must resolve to ordinary HTTP(S) media, never to a
 * magnet, .torrent payload or encoded torrent hand-off URL. The built-in
 * IPTV/local-file/SMB/WebDAV paths are separate and are not governed here.
 */
internal fun isAllowedNonTorrentDirectUrl(value: String): Boolean {
    val url = value.trim()
    if (!url.startsWith("https://", ignoreCase = true) &&
        !url.startsWith("http://", ignoreCase = true)) return false

    val decoded = runCatching { URLDecoder.decode(url, "UTF-8") }.getOrDefault(url)
        .lowercase(Locale.ROOT)
    if ("magnet:" in decoded || "urn:btih:" in decoded) return false

    val path = decoded.substringBefore('?').substringBefore('#')
    return !path.endsWith(".torrent") && !path.endsWith(".magnet")
}
