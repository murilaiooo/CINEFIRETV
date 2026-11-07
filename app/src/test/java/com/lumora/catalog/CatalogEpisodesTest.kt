package com.lumora.catalog

import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.episodeChain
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

}
