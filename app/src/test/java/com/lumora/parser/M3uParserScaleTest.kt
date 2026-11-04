// Copyright (c) 2026 Lumora (LumoraPlayer) - original work, noncommercial licence.
package com.lumora.parser

import com.lumora.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Synthetic local data only: verifies ingestion bounds, not UI/paging reachability. */
class M3uParserScaleTest {
    @Test
    fun `movie input remains complete across boundary sizes`() {
        for (count in listOf(0, 1, 19, 20, 21, 30, 31, 100, 1000, 10000)) {
            val playlist = buildString {
                append("#EXTM3U\n")
                repeat(count) { index ->
                    append("#EXTINF:-1 tvg-type=\"movie\" group-title=\"Action\",Film $index (2024)\n")
                    append("https://example.invalid/movie/$index.mp4\n")
                }
            }
            val movies = M3uParser.parse(playlist).channels
            assertEquals("movie input $count", count, movies.size)
            assertTrue(movies.all { it.mediaType == MediaType.MOVIE })
            assertEquals(count, movies.map { it.id }.distinct().size)
            if (count > 0) assertEquals("Film ${count - 1} (2024)", movies.last().name)
        }
    }

    @Test
    fun `mixed live movie and series entries remain distinct at scale`() {
        val playlist = buildString {
            append("#EXTM3U\n")
            repeat(1600) { index ->
                val group = if (index % 2 == 0) "Movies" else "Series"
                append("#EXTINF:-1 tvg-id=\"live$index\" group-title=\"$group\",Linear $index\n")
                append("https://example.invalid/live/$index/index.m3u8\n")
            }
            repeat(100) { index ->
                append("#EXTINF:-1 tvg-type=\"movie\" group-title=\"Drama\",Movie $index\n")
                append("https://example.invalid/vod/$index.mp4\n")
            }
            repeat(20) { index ->
                append("#EXTINF:-1 tvg-type=\"series\" group-title=\"Shows\",Show S01E${(index + 1).toString().padStart(2, '0')}\n")
                append("https://example.invalid/episode/$index.mkv\n")
            }
        }
        val items = M3uParser.parse(playlist).channels
        assertEquals(1720, items.size)
        assertEquals(1600, items.count { it.mediaType == MediaType.LIVE })
        assertEquals(100, items.count { it.mediaType == MediaType.MOVIE })
        assertEquals(20, items.count { it.mediaType == MediaType.SERIES })
        assertEquals(items.size, items.map { it.id }.distinct().size)
    }
}
