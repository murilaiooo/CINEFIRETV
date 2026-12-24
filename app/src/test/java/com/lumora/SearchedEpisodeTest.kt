package com.lumora

import com.lumora.model.Channel
import com.lumora.model.MediaType
import org.junit.Assert.*
import org.junit.Test

class SearchedEpisodeTest {
    private fun episode(id: String, provider: String? = null) = Channel(id = id, name = "Show S01E02",
        url = "https://example.invalid/signed", mediaType = MediaType.SERIES, episodeNum = 2, season = 1, sourceProviderId = provider)

    @Test fun savedEpisodeLeadsBackToItsSeries() {
        for (id in listOf("tmdb:tv:7:s1e2", "tmdb:tv:7 S01E02")) {
            val series = searchedSeriesOf(episode(id))!!
            assertEquals("tmdb:tv:7", series.id); assertEquals("Show", series.name)
            assertNull(series.episodeNum); assertEquals("", series.url)
        }
        assertEquals("tmdb:tv:7:s1e2", searchedEpisodeId("tmdb:tv:7", 1, 2))
    }
    @Test fun providerEpisodesKeepTheirOwnAddress() {
        assertNull(searchedSeriesOf(episode("tmdb:tv:7:s1e2", provider = "p1")))
        assertNull(searchedSeriesOf(episode("812:1:2")))
        assertFalse(episode("importedvod:series:7:s1e2").playsBySearch())
    }
}
