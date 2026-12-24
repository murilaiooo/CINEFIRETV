package com.lumora.catalog

import com.lumora.data.remote.tmdb.TmdbClient
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogDiskCacheTest {
    @Test fun rewritingAnEntryDoesNotCountItTwiceAndTheDirectoryStaysBounded() {
        val dir = Files.createTempDirectory("disk-cache").toFile()
        var time = 1_000L
        val cache = CatalogDiskCache(dir, maxBytes = 10_000, maxEntries = 10, now = { time })
        repeat(50) { time += 1_000; cache.put("same", "body $it") }
        repeat(9) { time += 1_000; cache.put("title $it", "body") }
        assertEquals("body 49", cache.get("same", 60_000)!!.body)
        repeat(30) { time += 1_000; cache.put("later $it", "body"); assertTrue(dir.listFiles()!!.size <= 10) }
        assertNull(cache.get("same", 60_000, allowStale = true))
        assertNotNull(cache.get("later 29", 60_000))
    }

    @Test fun runningSeriesAreCheckedSoonerThanFinishedFilms() {
        assertTrue(TmdbClient.maxAgeFor("/tv/1396/season/1") < TmdbClient.maxAgeFor("/movie/155"))
        assertTrue(TmdbClient.maxAgeFor("/trending/all/day") < TmdbClient.maxAgeFor("/search/multi"))
    }
}
