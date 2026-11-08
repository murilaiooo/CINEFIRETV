package com.lumora

import java.net.URLDecoder
import java.util.Locale

/**
 * True when [value] hands playback to BitTorrent in any form: a magnet link, a BitTorrent
 * v1/v2 info-hash URN (`urn:btih:` / `urn:btmh:`), or a `.torrent`/`.magnet` payload in the
 * path or in a query parameter. Percent-encoding is undone repeatedly (bounded), so a
 * double- or triple-encoded `magnet%253A` cannot slip through as an ordinary URL (issue #13).
 * Applies to every scheme: IPTV, Stremio, plugin and player hand-offs all go through it.
 */
internal fun isTorrentHandOff(value: String): Boolean {
    var current = value.trim()
    repeat(MAX_DECODE_PASSES) {
        if (looksLikeTorrent(current.lowercase(Locale.ROOT))) return true
        val decoded = runCatching { URLDecoder.decode(current, "UTF-8") }.getOrNull() ?: return false
        if (decoded == current) return false
        current = decoded
    }
    // Still changing after the bounded passes: refuse rather than guess.
    return true
}

private const val MAX_DECODE_PASSES = 4

private fun looksLikeTorrent(lower: String): Boolean {
    if (lower.startsWith("magnet:") || "magnet:?" in lower || "magnet:%3f" in lower) return true
    if ("urn:btih:" in lower || "urn:btmh:" in lower) return true
    val path = lower.substringBefore('?').substringBefore('#')
    if (path.endsWith(".torrent") || path.endsWith(".magnet")) return true
    val query = lower.substringAfter('?', "").substringBefore('#')
    return query.split('&').any { part ->
        val v = part.substringAfter('=', "")
        v.endsWith(".torrent") || v.endsWith(".magnet")
    }
}

/**
 * A dynamic web source must resolve to ordinary HTTP(S) media, never to a
 * magnet, .torrent payload or encoded torrent hand-off URL.
 */
internal fun isAllowedNonTorrentDirectUrl(value: String): Boolean {
    val url = value.trim()
    if (!url.startsWith("https://", ignoreCase = true) &&
        !url.startsWith("http://", ignoreCase = true)) return false
    return !isTorrentHandOff(url)
}
