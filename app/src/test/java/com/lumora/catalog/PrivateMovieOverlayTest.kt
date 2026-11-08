package com.lumora.catalog

import com.lumora.model.Channel
import com.lumora.model.MediaType
import org.junit.Assert.*
import org.junit.Test
import java.io.StringReader

class PrivateMovieOverlayTest {
    private fun movie(id: String, title: String) = Channel(
        id = "tmdb:movie:$id", name = title, url = "", mediaType = MediaType.MOVIE,
        year = "2014", tmdbId = id,
    )

    @Test fun `private links add to existing index without overwriting sources`() {
        val existing = ImportedMovieSources.parse(StringReader(
            "1. A Movie (2014) — TMDB 10\n   https://lightspeed.st/hls/11111111-1111-1111-1111-111111111111/1/master.m3u8\n"
        ))
        val additional = ImportedMovieSources.parse(StringReader(
            "1. A Movie (2014) — TMDB 10\n   https://lightspeed.st/hls/22222222-2222-2222-2222-222222222222/1/master.m3u8\n" +
            "2. Another Movie (2014) — TMDB 20\n   https://lightspeed.st/hls/33333333-3333-3333-3333-333333333333/2/master.m3u8\n" +
            "3. Missing Movie (2014) — TMDB 30\n"
        ))
        val merged = existing.withAdditionalSources(additional)
        assertEquals(2, merged.size)
        assertTrue(merged.sourceFor(movie("10", "A Movie"))!!.url.contains("11111111-1111"))
        assertTrue(merged.sourceFor(movie("20", "Another Movie"))!!.url.contains("33333333-3333"))
        assertNull(merged.sourceFor(movie("30", "Missing Movie")))
    }

    @Test fun `same title year with conflicting TMDB ids is not fuzzy matched`() {
        val left = ImportedMovieSources.parse(StringReader(
            "1. Same (2014) — TMDB 10\nhttps://lightspeed.st/hls/11111111-1111-1111-1111-111111111111/1/master.m3u8\n"
        ))
        val right = ImportedMovieSources.parse(StringReader(
            "1. Same (2014) — TMDB 20\nhttps://lightspeed.st/hls/22222222-2222-2222-2222-222222222222/1/master.m3u8\n"
        ))
        val merged = left.withAdditionalSources(right)
        assertNull(merged.sourceFor(movie("", "Same").copy(tmdbId = null)))
        assertNotNull(merged.sourceFor(movie("20", "Same")))
    }
}
