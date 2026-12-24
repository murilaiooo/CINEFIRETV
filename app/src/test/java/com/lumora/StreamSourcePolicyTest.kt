package com.lumora

import com.lumora.catalog.ImportedMovieSources
import com.lumora.model.Channel
import com.lumora.model.MediaType
import java.io.File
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

    @Test fun manualChoicesKeepAllExactDirectVersionsAndExcludeTorrents() {
        val torrent = FoundSource.FromStremio(addon("torrent"), StremioStream(
            url = null, infoHash = "0123456789abcdef0123456789abcdef01234567",
            name = "torrent", title = "2160p"
        ))
        val choices = directSourceChoices(
            listOf(direct("one", "720p"), torrent, direct("two", "1080p"), direct("one", "2160p")),
            lastGood = null, preferDub = false
        )
        assertEquals(listOf("one", "two", "one"), choices.map { (it as FoundSource.FromStremio).addon.id })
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

    @Test fun importedRealMovieIsListedWithExistingSourcesAndCanBeSelected() {
        // Uses the 814-link file supplied by the user, never a fabricated stream.
        val movie = Channel(
            id = "tmdb:movie:155", name = "The Dark Knight", url = "",
            mediaType = MediaType.MOVIE, tmdbId = "155", year = "2008",
        )
        val imported = com.lumora.catalog.personalListForTest("cinejoy_movie_sources.txt")
            .bufferedReader(Charsets.UTF_8).use(ImportedMovieSources::parse)
            .sourceFor(movie) ?: error("Actual Cinejoy source for TMDB 155 missing")
        val source = FoundSource.FromImported(imported)
        val choices = directSourceChoices(
            listOf(direct("my-stremio", "1080p"), source), lastGood = null, preferDub = false,
        )
        assertEquals(2, choices.size)
        assertTrue(choices.any { it is FoundSource.FromImported && it.title == "Cinejoy" })
        assertTrue(choices.any { it is FoundSource.FromStremio })
        assertTrue(source.webStart)
        assertFalse(source.isTorrent)
        assertEquals("imported:cinejoy", source.familyKey())
        assertTrue(source.key().startsWith("candidate:v3:"))
        assertEquals("https://cinejoy.pk", source.channel.streamHeaders?.get("Origin"))
    }

    @Test fun cinejoyIsFirstUnlessTheMovieHasRecentlyFailed() {
        val actual = com.lumora.catalog.personalListForTest("cinejoy_movie_sources.txt")
            .bufferedReader(Charsets.UTF_8).use(ImportedMovieSources::parse)
            .sourceFor(Channel(
                id = "tmdb:movie:155", name = "The Dark Knight", url = "",
                mediaType = MediaType.MOVIE, tmdbId = "155", year = "2008",
            )) ?: error("Missing user-supplied movie URL")
        val cinejoy = FoundSource.FromImported(actual)
        val other = direct("my-stremio", "2160p")
        val sources = listOf(other, cinejoy)
        val healthyOrder = directSourceChoices(sources, lastGood = other.key(), preferDub = false) {
            if (it is FoundSource.FromImported) 300 else 0
        }
        assertEquals(cinejoy.key(), healthyOrder.first().key())
        val failedOrder = directSourceChoices(sources, lastGood = cinejoy.key(), preferDub = false) {
            if (it is FoundSource.FromImported) -100 else 0
        }
        assertEquals(other.key(), failedOrder.first().key())
    }

    @Test fun emptyProviderListRemainsEmpty() {
        assertEquals(emptyList<FoundSource>(), directSourceChoices(emptyList(), lastGood = null, preferDub = false))
    }
}
