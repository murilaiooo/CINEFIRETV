package com.lumora.catalog

import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.episodeChain
import com.lumora.episodeReturnPosition
import org.junit.Assert.*
import org.junit.Test

class CatalogEpisodesTest {
    @Test fun episodeIndexUsesKnownCountsAndStableSeasonIdentityWithoutInventingStreams() {
        val show=Channel(id="tmdb:tv:1396",name="Breaking Bad",url="",mediaType=MediaType.SERIES,tmdbId="1396")
        val first=catalogEpisodeIndex(show,1,7)
        val second=catalogEpisodeIndex(show,2,13)
        assertEquals(7,first.size);assertEquals(13,second.size)
        assertTrue((first+second).all{it.url.isEmpty()&&it.mediaType==MediaType.SERIES&&it.categoryId==show.id&&it.tmdbId==show.tmdbId})
        assertEquals(20,(first+second).map{it.id}.toSet().size)
        assertEquals(2,second.first().season);assertEquals(13,second.last().episodeNum)
        assertTrue(first.all{it.releaseDate==null&&it.posterUrl==null})
    }
    @Test fun autoplayWaitsForAiredMetadataButPreservesRealSources() {
        val show = Channel(id = "tmdb:tv:1396", name = "Breaking Bad", url = "", mediaType = MediaType.SERIES)
        val indexed = catalogEpisodeIndex(show, 1, 4)
        val episodes = listOf(
            indexed[0],
            indexed[1].copy(releaseDate = "2008-02-01"),
            indexed[2].copy(releaseDate = "2099-02-01"),
            indexed[3].copy(url = "file:///qa-playback/sample.mp4"),
        )
        assertEquals(listOf(2, 4), episodeChain(listOf("Season 1" to episodes)).map { it.episodeNum })
    }

    @Test fun playerBackMatchesResolvedEpisodeToTheRightSeasonAndRow() {
        val show = Channel(id = "tmdb:tv:1396", name = "Breaking Bad", url = "", mediaType = MediaType.SERIES)
        val seasonOne = catalogEpisodeIndex(show, 1, 3)
        val seasonTwo = catalogEpisodeIndex(show, 2, 3)
        val seasons = listOf("Season 1" to seasonOne, "Season 2" to seasonTwo)
        val resolved = show.copy(id = show.id + " S02E02", name = show.name + " S02E02", episodeNum = 2)

        assertEquals(1 to 1, episodeReturnPosition(seasons, resolved))
        assertNull(episodeReturnPosition(seasons, resolved.copy(name = show.name)))
    }

    @Test fun playerBackUsesExactIdentityWhenEpisodeNumbersAreAmbiguous() {
        val show = Channel(id = "tmdb:tv:1396", name = "Breaking Bad", url = "", mediaType = MediaType.SERIES)
        val first = catalogEpisodeIndex(show, 1, 1).single()
        val second = first.copy(id = "library:episode", url = "file:///qa-playback/sample.mp4")
        val seasons = listOf("Season 1" to listOf(first, second))

        assertEquals(0 to 1, episodeReturnPosition(seasons, second))
        assertNull(episodeReturnPosition(seasons, first.copy(id = "other:episode")))
    }

}
