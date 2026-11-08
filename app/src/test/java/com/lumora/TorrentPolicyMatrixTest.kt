// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora

import com.lumora.plugin.TorrentResult
import com.lumora.plugin.js.PluginScript
import com.lumora.plugin.stremio.StremioAddon
import com.lumora.plugin.stremio.StremioProtocol
import com.lumora.plugin.stremio.StremioStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Issue #13 acceptance matrix: every way a torrent can be handed to playback is refused,
 * while ordinary HTTP(S), IPTV and local/network-share URLs keep working.
 */
class TorrentPolicyMatrixTest {
    private val hash = "0123456789abcdef0123456789abcdef01234567"

    @Test fun everyEncodingOfAMagnetOrInfoHashIsRefused() {
        val refused = listOf(
            "magnet:?xt=urn:btih:$hash",
            "MAGNET:?xt=urn:btih:$hash",
            " magnet:?xt=urn:btih:$hash ",
            "magnet:?xt=urn:btmh:1220$hash",
            "https://cdn.example.org/play?src=magnet%3A%3Fxt%3Durn%3Abtih%3A$hash",
            // Double and triple percent-encoding used to pass a single decode.
            "https://cdn.example.org/play?src=magnet%253A%253Fxt%253Durn%253Abtih%253A$hash",
            "https://cdn.example.org/play?src=magnet%25253A%25253Fxt%25253Durn%25253Abtih%25253A$hash",
            "https://cdn.example.org/file?xt=urn:btih:$hash",
            "https://cdn.example.org/release.torrent",
            "https://cdn.example.org/release.TORRENT?key=abc",
            "https://cdn.example.org/release%2Etorrent",
            "https://cdn.example.org/get?file=release.torrent",
            "https://cdn.example.org/get?a=1&file=Release.Torrent#x",
            "http://127.0.0.1:8080/stream?link=magnet%3A%3Fxt%3Durn%3Abtih%3A$hash",
            "rtsp://example.org/live?xt=urn:btih:$hash",
        )
        for (url in refused) {
            assertTrue("hand-off not detected: $url", isTorrentHandOff(url))
            assertFalse("allowed as web source: $url", isAllowedNonTorrentDirectUrl(url))
        }
    }

    @Test fun ordinaryStreamingAndLocalUrlsAreNotTorrentHandOffs() {
        val allowed = listOf(
            "https://cdn.example.org/movie.m3u8?token=abc",
            "http://provider.example:8080/movie/user/pass/123.mkv",
            "https://cdn.example.org/movie.mkv?signature=a%2Fb%2Bc",
            "https://cdn.example.org/hls/master.m3u8?title=Torrential+Rain",
            "https://cdn.example.org/magnetic-fields/index.m3u8",
            "rtsp://camera.example/live",
            "rtmp://live.example/app/stream",
            "smb://nas/movies/film.mkv",
            "file:///storage/emulated/0/Movies/film.mp4",
            "content://com.lumora.downloads/1",
            "udp://@239.0.0.1:1234",
        )
        for (url in allowed) assertFalse("false positive: $url", isTorrentHandOff(url))
        // Web-source policy only admits HTTP(S) among them.
        assertTrue(isAllowedNonTorrentDirectUrl(allowed[0]))
        assertTrue(isAllowedNonTorrentDirectUrl(allowed[3]))
        assertFalse(isAllowedNonTorrentDirectUrl("smb://nas/movies/film.mkv"))
    }

    @Test fun everyTorrentSourceShapeIsClassifiedAsTorrentAndNeverListed() {
        val addon = StremioAddon(
            id = "a", name = "a", description = null, version = null,
            manifestUrl = "https://example.org/manifest.json", resources = setOf("stream"),
            types = setOf("movie"), idPrefixes = emptyList(), enabled = true
        )
        val hashOnly = FoundSource.FromStremio(addon, StremioStream(url = null, infoHash = hash, name = "h", title = "1080p"))
        val hybrid = FoundSource.FromStremio(addon, StremioStream(url = "https://example.org/a.m3u8", infoHash = hash, name = "y", title = "720p"))
        val urlLess = FoundSource.FromStremio(addon, StremioStream(url = null, infoHash = null, name = "n", title = "x"))
        val nativePlugin = FoundSource.FromPlugin(
            PluginScript("t.js", "t", "T", null, setOf("stream_search"), enabled = true, resolvesNatively = true),
            TorrentResult(title = "Release", token = "magnet:?xt=urn:btih:$hash", seeders = 9, size = null, quality = null, source = null)
        )
        val direct = FoundSource.FromStremio(addon, StremioStream(url = "https://example.org/ok.m3u8", infoHash = null, name = "d", title = "1080p"))
        for (source in listOf(hashOnly, hybrid, urlLess, nativePlugin)) assertTrue(source.isTorrent)
        assertFalse(direct.isTorrent)
        assertEquals(listOf(direct), directSourceChoices(
            listOf(hashOnly, hybrid, nativePlugin, direct), lastGood = null, preferDub = false
        ))
        // The magnet Stremio would build for a hash is itself refused by the shared detector.
        assertTrue(isTorrentHandOff(StremioProtocol.magnetFor(hashOnly.stream)!!))
    }

    /** Static guards on the source tree: the gates exist and nothing re-opens a torrent path. */
    @Test fun sourceTreeHasNoTorrentEngineAndEveryGateIsWired() {
        val main = File("src/main/java/com/lumora")
        val sources = main.walkTopDown().filter { it.isFile && it.extension in setOf("kt", "java") }
            .associateWith { it.readText() }
        fun text(name: String) = sources.entries.single { it.key.name == name }.value

        assertFalse("no torrent engine package", File(main, "torrent").exists())
        val gradle = File("build.gradle.kts").readText()
        assertFalse("no libtorrent dependency", Regex("""implementation\(".*torrent""", RegexOption.IGNORE_CASE).containsMatchIn(gradle))

        // The single torrent resolver refuses unconditionally.
        val plugins = text("MainActivityPlugins.kt")
        val resolver = plugins.substringAfter("internal suspend fun MainActivity.resolveTorrentStream(").substringBefore("\n}\n")
        assertTrue(resolver.contains("ResolveResult.Failed(") && !resolver.contains("Ready("))

        // Player gate precedes recording the stream (external player reads lastResolvedStream).
        val player = text("PlayerManager.kt").substringAfter("fun playUrl(")
        assertTrue(player.indexOf("isTorrentHandOff(url)") in 0 until player.indexOf("lastResolvedStream = ResolvedStream("))

        // Debrid (torrent caching services) has no call sites outside its own package.
        val debridCalls = sources.filterKeys { it.parentFile.name != "debrid" }
            .filterValues { Regex("""debridManager\s*\.""").containsMatchIn(it) }
        assertEquals(emptyMap<File, String>(), debridCalls)

        // Auto walk and manual pick both refuse torrent-derived sources.
        val stream = text("StreamResolver.kt")
        assertTrue(stream.contains("if (source.isTorrent) return"))
        assertTrue(stream.contains("if (source.isTorrent || !isAllowedNonTorrentDirectUrl(url))"))
        // JS plugin resolve() only returns plain HTTP(S).
        assertTrue(text("JsPluginEngine.kt").contains("isAllowedNonTorrentDirectUrl(url)"))
    }
}
