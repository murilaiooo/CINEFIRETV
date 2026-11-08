// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora

import com.lumora.model.CatalogIdentityIndex
import com.lumora.model.Channel
import com.lumora.model.ContentShelf
import com.lumora.model.MediaType
import com.lumora.model.catalogIdentityKey
import com.lumora.model.sameCatalogIdentity
import com.lumora.plugin.stremio.StremioCatalogClient
import com.lumora.plugin.stremio.StremioCatalogSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Issue #30: the allocation-free identity comparison, the identity index and the bounded
 * catalog snapshot must keep exactly the behaviour of the code they replaced.
 */
class CatalogIdentityChurnTest {
    private fun randomChannels(random: Random, count: Int): List<Channel> {
        val ids = listOf("", "1", "2", "tt1", " ")
        val urls = listOf("", "http://a/1", "http://a/2")
        val tokens = listOf(null, "", "tok-1", "tok-2")
        val names = listOf("A", "B", "")
        val providers = listOf(null, "p1", "p2")
        val plugins = listOf(null, "plug")
        val seasons = listOf(null, 1, 2)
        return List(count) {
            Channel(
                id = ids.random(random),
                name = names.random(random),
                url = urls.random(random),
                pluginToken = tokens.random(random),
                pluginId = plugins.random(random),
                sourceProviderId = providers.random(random),
                mediaType = MediaType.entries.random(random),
                season = seasons.random(random),
                episodeNum = seasons.random(random),
            )
        }
    }

    @Test fun allocationFreeComparisonMatchesIdentityKeyEquality() {
        val random = Random(30)
        val channels = randomChannels(random, 400)
        var equalPairs = 0
        for (a in channels) for (b in channels) {
            val expected = a.catalogIdentityKey()?.let { it == b.catalogIdentityKey() } == true
            assertEquals("$a vs $b", expected, a.sameCatalogIdentity(b))
            if (expected) equalPairs++
        }
        assertTrue("fixture must contain matching pairs", equalPairs > channels.size)
    }

    @Test fun identityIndexReturnsTheSameElementAsALinearScan() {
        val random = Random(31)
        val catalog = randomChannels(random, 2_000)
        val index = CatalogIdentityIndex(catalog)
        for (probe in randomChannels(random, 500) + catalog.take(200)) {
            val expected = catalog.firstOrNull { it.sameCatalogIdentity(probe) }
            val actual = index.find(probe)
            if (expected == null) assertEquals(null, actual) else assertSame(expected, actual)
        }
        assertTrue(index.isFor(catalog))
        assertTrue(!index.isFor(catalog.toList()))
    }

    @Test fun catalogSnapshotKeepsOnlyEachShelfsFirstTitles() {
        val catalog = StremioCatalogClient.Catalog(
            "tmdb-addon", "TMDB", "https://example.org/manifest.json",
            MediaType.MOVIE, "tmdb.top", "Popular"
        )
        val big = List(5_000) { i ->
            Channel(id = "stremio-catalog:tmdb-addon:MOVIE:tt$i", name = "Movie $i", url = "",
                mediaType = MediaType.MOVIE)
        }
        val small = big.take(10)
        val pages = listOf(
            StremioCatalogClient.Page(MediaType.MOVIE, ContentShelf("Big", big, categoryId = "big")),
            StremioCatalogClient.Page(MediaType.MOVIE, ContentShelf("Small", small, categoryId = "small")),
        )
        val bounded = StremioCatalogSnapshot.bounded(pages)
        assertEquals(StremioCatalogSnapshot.MAX_ITEMS_PER_SHELF, bounded[0].shelf.items.size)
        assertEquals(big.take(StremioCatalogSnapshot.MAX_ITEMS_PER_SHELF), bounded[0].shelf.items)
        assertSame(pages[1], bounded[1])

        val json = StremioCatalogSnapshot.encode("sig", bounded, nowMs = 1_000L)
        // A full 5,000-title page used to be serialized on every scroll page; the bounded one
        // stays small enough to write quickly and well inside the 8 MiB cache ceiling.
        assertTrue("snapshot is ${json.length} chars", json.length < 512 * 1024)
        val restored = StremioCatalogSnapshot.decode("sig", json, nowMs = 2_000L)!!
        assertEquals(listOf(300, 10), restored.map { it.shelf.items.size })
        assertEquals(catalog.type, restored.first().type)
    }
}
