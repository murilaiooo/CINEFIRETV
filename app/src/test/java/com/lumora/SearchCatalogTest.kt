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

    @Test fun `TMDB films and series appear when provider catalog is empty`() {
        val movie = Channel(id = "tmdb:movie:680", name = "Pulp Fiction", url = "",
            mediaType = MediaType.MOVIE, tmdbId = "680", year = "1994")
        val series = Channel(id = "tmdb:tv:1396", name = "Breaking Bad", url = "",
            mediaType = MediaType.SERIES, tmdbId = "1396", year = "2008")
        assertEquals(listOf(movie, series), com.lumora.util.mergeTmdbSearchTitles(
            emptyList(), listOf(movie, series), null))
        assertEquals(listOf(series), com.lumora.util.mergeTmdbSearchTitles(
            emptyList(), listOf(movie, series), MediaType.SERIES))
        assertEquals(emptyList<Channel>(), com.lumora.util.mergeTmdbSearchTitles(
            emptyList(), listOf(movie, series), MediaType.LIVE))
    }

    @Test fun `TMDB duplicate preserves provider-owned playable copy`() {
        val owned = Channel(id = "iptv:42", name = "Pulp Fiction", url = "https://own.example/42",
            mediaType = MediaType.MOVIE, tmdbId = "680", year = "1994", sourceProviderId = "my-iptv")
        val remote = Channel(id = "tmdb:movie:680", name = "Pulp Fiction", url = "",
            mediaType = MediaType.MOVIE, tmdbId = "680", year = "1994")
        assertEquals(listOf(owned), com.lumora.util.mergeTmdbSearchTitles(
            listOf(owned), listOf(remote), MediaType.MOVIE))
    }

    @Test fun `same title with different release year stays a separate movie`() {
        val original = Channel(id = "tmdb:movie:1", name = "Dune", url = "",
            mediaType = MediaType.MOVIE, tmdbId = "1", year = "1984")
        val remake = Channel(id = "tmdb:movie:2", name = "Dune", url = "",
            mediaType = MediaType.MOVIE, tmdbId = "2", year = "2021")
        assertEquals(listOf(original, remake), com.lumora.util.mergeTmdbSearchTitles(
            listOf(original), listOf(remake), MediaType.MOVIE))
    }

    @Test fun `TMDB result is deduplicated by title and year when provider has no TMDB ID`() {
        val fromIptv = Channel(id = "iptv:72", name = "Parasite", url = "https://own.example/72",
            mediaType = MediaType.MOVIE, year = "2019")
        val metadata = Channel(id = "tmdb:movie:496243", name = "Parasite", url = "",
            mediaType = MediaType.MOVIE, year = "2019", tmdbId = "496243")
        assertEquals(listOf(fromIptv), com.lumora.util.mergeTmdbSearchTitles(
            listOf(fromIptv), listOf(metadata), MediaType.MOVIE))
    }

    @Test fun `same numeric id in different providers keeps both distinct`() {
        val left=item("42", "First Movie", MediaType.MOVIE, "one")
        val right=item("42", "Second Movie", MediaType.MOVIE, "two")
        val distinct=listOf(left,right).distinctBy { it.catalogIdentityKey() ?: it }
        assertEquals(2, distinct.size)
    }
}
