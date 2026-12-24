package com.lumora.catalog

import com.lumora.model.Channel
import com.lumora.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

/** Exercises the user's actual 1,000-title manifest, not generated or synthetic streams. */
class ImportedMovieSourcesTest {
    private fun realIndex() = com.lumora.catalog.personalListForTest("cinejoy_movie_sources.txt")
        .bufferedReader(Charsets.UTF_8).use(ImportedMovieSources::parse)

    @Test fun realManifestHas814DistinctMovieLinks() {
        assertEquals(814, realIndex().size)
    }

    @Test fun sourceForRealTmdbTitlePreservesMetadataAndOrigin() {
        val movie = Channel(
            id = "tmdb:movie:155",
            name = "The Dark Knight",
            url = "",
            mediaType = MediaType.MOVIE,
            tmdbId = "155",
            year = "2008",
        )
        val source = realIndex().sourceFor(movie)
        assertNotNull(source)
        assertEquals("importedvod:movie:155", source?.id)
        assertEquals("The Dark Knight", source?.name)
        assertEquals("2008", source?.year)
        assertEquals(
            "https://lightspeed.st/hls/1c4bdf1f-3066-4bbb-aadc-5a42ea596304/1/master.m3u8",
            source?.url,
        )
        assertEquals("https://cinejoy.pk/", source?.streamHeaders?.get("Referer"))
        assertEquals("https://cinejoy.pk", source?.streamHeaders?.get("Origin"))
    }

    @Test fun titlesWithoutConfirmedLinkOrDifferentMediaTypeNeverGetAssignedASource() {
        val withoutLink = Channel(
            id = "tmdb:movie:930094",
            name = "Red, White & Royal Blue",
            url = "",
            mediaType = MediaType.MOVIE,
            tmdbId = "930094",
        )
        assertNull(realIndex().sourceFor(withoutLink))
        assertNull(realIndex().sourceFor(withoutLink.copy(mediaType = MediaType.SERIES, tmdbId = "155")))
    }

    @Test fun providerMovieWithoutTmdbIdMatchesOnlyExactTitleAndYear() {
        val providerCopy = Channel(
            id = "iracemaflix:matrix-resurrections",
            name = "Matrix Resurrections - 2021",
            url = "",
            mediaType = MediaType.MOVIE,
            tmdbId = null,
        )
        val result = realIndex().sourceFor(providerCopy)
        assertNotNull(result)
        assertEquals("importedvod:movie:624860", result?.id)
        assertEquals("624860", result?.tmdbId)
        assertEquals(
            "https://lightspeed.st/hls/4bd78fbf-18f7-4436-8069-aa457de54ad7/1/master.m3u8",
            result?.url,
        )
    }

    @Test fun yearAndAuthoritativeIdProtectAgainstWrongFilm() {
        val actualMovie = Channel(
            id = "provider:matrix",
            name = "Matrix Resurrections - 2021",
            url = "",
            mediaType = MediaType.MOVIE,
            tmdbId = null,
        )
        val index = realIndex()
        assertNull(index.sourceFor(actualMovie.copy(name = "Matrix Resurrections")))
        assertNull(index.sourceFor(actualMovie.copy(name = "Matrix Resurrections - 1999")))
        assertNull(index.sourceFor(actualMovie.copy(tmdbId = "11111111")))
        assertNull(index.sourceFor(actualMovie.copy(mediaType = MediaType.SERIES)))
    }

    @Test fun finalRecordedMovieIsNotDropped() {
        val last = Channel(
            id = "tmdb:movie:614479",
            name = "Insidious: The Red Door",
            url = "",
            mediaType = MediaType.MOVIE,
            tmdbId = "614479",
        )
        assertNotNull(realIndex().sourceFor(last))
    }
}
