// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora

import com.lumora.model.Channel
import com.lumora.model.ContentShelf
import com.lumora.model.MediaType
import com.lumora.model.catalogIdentityKey
import com.lumora.util.searchableCatalogEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchCatalogTest {
    private fun item(id: String, name: String, type: MediaType, provider: String) =
        Channel(id=id, name=name, url=if(type==MediaType.SERIES) "" else "https://example.test/$id",
            mediaType=type, sourceProviderId=provider)

    private val live = item("1", "News", MediaType.LIVE, "iptv")
    private val film = item("2", "Library Film", MediaType.MOVIE, "iptv")
    private val show = item("3", "Library Show", MediaType.SERIES, "iptv")
    private val pluginFilm = item("4", "The Tunnel to Summer", MediaType.MOVIE, "plugin")
    private val pluginShow = item("5", "Dragon Ball Super", MediaType.SERIES, "plugin")

    private fun results(filter: MediaType?): List<Channel> =
        searchableCatalogEntries(listOf(live), listOf(film), listOf(show),
            listOf(ContentShelf("Films", listOf(pluginFilm))),
            listOf(ContentShelf("Shows", listOf(pluginShow))), filter).toList()

    @Test fun `all search includes real plugin shelf films and series`() {
        assertEquals(5, results(null).size)
        assertTrue(results(null).any { it.name.contains("Tunnel") })
        assertTrue(results(null).any { it.name.contains("Dragon") })
    }

    @Test fun `movie-only search includes plugin movies but no series`() {
        val r=results(MediaType.MOVIE)
        assertEquals(listOf(film, pluginFilm), r)
        assertFalse(r.any { it.mediaType == MediaType.SERIES })
    }

    @Test fun `series-only search includes plugin series but no movies`() {
        assertEquals(listOf(show, pluginShow), results(MediaType.SERIES))
    }

    @Test fun `live-only search remains limited to channels`() {
        assertEquals(listOf(live), results(MediaType.LIVE))
    }

    @Test fun `same numeric id in different providers keeps both distinct`() {
        val left=item("42", "First Movie", MediaType.MOVIE, "one")
        val right=item("42", "Second Movie", MediaType.MOVIE, "two")
        val distinct=listOf(left,right).distinctBy { it.catalogIdentityKey() ?: it }
        assertEquals(2, distinct.size)
    }
}
