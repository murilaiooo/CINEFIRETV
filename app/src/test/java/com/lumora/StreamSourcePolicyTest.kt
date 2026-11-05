package com.lumora

import com.lumora.plugin.TorrentResult
import com.lumora.plugin.js.PluginScript
import com.lumora.plugin.stremio.StremioAddon
import com.lumora.plugin.stremio.StremioStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamSourcePolicyTest {
    private fun addon(id: String) = StremioAddon(
        id = id, name = id, description = null, version = null,
        manifestUrl = "https://example.org/manifest.json", resources = setOf("stream"),
        types = setOf("movie"), idPrefixes = emptyList(), enabled = true
    )

    private fun direct(id: String, title: String) =
        FoundSource.FromStremio(addon(id), StremioStream(
            url = "https://example.org/$id/$title.m3u8", infoHash = null,
            name = id, title = title
        ))

    @Test fun manualProviderChoicesNeverContainTorrentsAndPreferBestReleasePerProvider() {
        val torrent = FoundSource.FromStremio(addon("torrent"), StremioStream(
            url = null, infoHash = "0123456789abcdef0123456789abcdef01234567",
            name = "torrent", title = "2160p"
        ))
        val choices = directSourceChoices(
            listOf(direct("one", "720p"), torrent, direct("two", "1080p"), direct("one", "2160p")),
            lastGood = null, preferDub = false
        )
        assertEquals(listOf("one", "two"), choices.map { (it as FoundSource.FromStremio).addon.id })
        assertEquals("2160p", choices.first().title)
        assertFalse(choices.any { it.isTorrent })
    }

    @Test fun rejectsHashBackedStremioEvenWhenItAlsoOffersHttp() {
        val hybrid = FoundSource.FromStremio(addon("hybrid"), StremioStream(
            url = "https://example.org/direct.m3u8",
            infoHash = "0123456789abcdef0123456789abcdef01234567",
            name = "hybrid", title = "1080p"
        ))
        assertTrue(hybrid.isTorrent)
        assertEquals(emptyList<FoundSource>(), directSourceChoices(
            listOf(hybrid), lastGood = null, preferDub = false
        ))
    }

    @Test fun nativeResolvingPluginIsNotAnAvailableWebSource() {
        val plugin = PluginScript(
            fileName = "torrent.js", id = "torrent", label = "Torrent",
            description = null, capabilities = setOf("stream_search"),
            enabled = true, resolvesNatively = true
        )
        val source = FoundSource.FromPlugin(plugin, TorrentResult(
            title = "Release", token = "magnet:?xt=urn:btih:1234",
            seeders = null, size = null, quality = null, source = null
        ))
        assertTrue(source.isTorrent)
        assertEquals(emptyList<FoundSource>(), directSourceChoices(
            listOf(source), lastGood = null, preferDub = false
        ))
    }

    @Test fun emptyProviderListRemainsEmpty() {
        assertEquals(emptyList<FoundSource>(), directSourceChoices(emptyList(), lastGood = null, preferDub = false))
    }
}
