package com.lumora.catalog

import com.lumora.model.Channel
import com.lumora.model.MediaType
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Real supplied inventory: exact TMDB ID + season + episode; no guessed links. */
class ImportedSeriesSourcesTest {
    private val catalog by lazy {
        com.lumora.catalog.personalListForTest("cinejoy_series_sources.txt")
            .bufferedReader(Charsets.UTF_8).use(ImportedSeriesSources::parse)
    }

    private fun series(id: String, name: String, year: String) = Channel(
        id = "tmdb:tv:$id", name = name, year = year, url = "",
        mediaType = MediaType.SERIES, tmdbId = id,
    )

    @Test fun inventoryContainsOnlyRegularEpisodesWithRealLinks() {
        assertEquals(110, catalog.seriesCount)
        assertEquals(10_213, catalog.episodeCount)
        assertEquals(830, catalog.skippedMirroredSpecials)
        assertEquals(81, catalog.missingEpisodeLinks)
    }

    @Test fun mentalistKeepsTwoDifferentSeasonsAndExactEpisodeLinks() {
        val item = series("5920", "The Mentalist", "2008")
        assertEquals(
            "https://lightspeed.st/hls/af901430-00af-4a84-b9be-a70ac1c6037e/1/master.m3u8",
            catalog.sourceFor(item, 1, 1)?.url,
        )
        assertEquals(
            "https://lightspeed.st/hls/e85b308c-5787-4ab9-8572-b2e1994bd808/1/master.m3u8",
            catalog.sourceFor(item, 2, 1)?.url,
        )
        assertNotEquals(catalog.sourceFor(item, 1, 1)?.url, catalog.sourceFor(item, 2, 1)?.url)
        assertEquals("importedvod:series:5920:s2e1", catalog.sourceFor(item, 2, 1)?.id)
        assertNull(catalog.sourceFor(item, 3, 24)) // The file explicitly marks this episode missing.
    }

    @Test fun differentEpisodesNeverAccidentallyShareTheSameSource() {
        val item = series("48866", "The 100", "2014")
        val first = catalog.sourceFor(item, 1, 1)
        val second = catalog.sourceFor(item, 1, 2)
        val late = catalog.sourceFor(item, 7, 1)
        assertNotNull(first)
        assertNotNull(second)
        assertNotNull(late)
        assertNotEquals(first?.url, second?.url)
        assertNotEquals(first?.url, late?.url)
        assertEquals("https://lightspeed.st/hls/f8a830a0-40d7-4b06-8c87-c48888225d09/2/master.m3u8", late?.url)
        assertEquals(7, late?.season)
        assertEquals(1, late?.episodeNum)
    }

    @Test fun fileSpecialsAreNotMislabelledAsRealTMDBSpecials() {
        val mentalist = series("5920", "The Mentalist", "2008")
        val monk = series("1695", "Monk", "2002")
        assertNull(catalog.sourceFor(mentalist, 0, 1))
        assertNull(catalog.sourceFor(monk, 0, 3))
        assertNotNull(catalog.sourceFor(mentalist, 1, 1))
        assertNotNull(catalog.sourceFor(monk, 1, 3))
    }

    @Test fun absentLinksCannotBorrowAnotherEpisodesUrl() {
        val monk = series("1695", "Monk", "2002")
        assertNull(catalog.sourceFor(monk, 1, 2))
        assertNotNull(catalog.sourceFor(monk, 1, 1))
        assertNull(catalog.sourceFor(monk, 9, 1))
        assertNull(catalog.sourceFor(monk, 1, 999))
        assertNull(catalog.sourceFor(monk, null, 1))
        assertNull(catalog.sourceFor(monk, 1, null))
        assertNull(catalog.sourceFor(monk, -1, 1))
    }

    @Test fun showIdIsAuthoritativeAndWrongTitleOrMediaTypeCannotRedirectIt() {
        val flash = series("60735", "The Flash", "2014")
        val office = series("2316", "The Office", "2005")
        assertNotEquals(catalog.sourceFor(flash, 1, 1)?.url, catalog.sourceFor(office, 1, 1)?.url)
        assertNotEquals(catalog.sourceFor(flash, 1, 1)?.id, catalog.sourceFor(office, 1, 1)?.id)
        assertNull(catalog.sourceFor(flash.copy(tmdbId = "999999999"), 1, 1))
        assertNull(catalog.sourceFor(flash.copy(mediaType = MediaType.MOVIE), 1, 1))
        assertTrue(catalog.hasSeries(flash))
        assertFalse(catalog.hasSeries(flash.copy(mediaType = MediaType.MOVIE)))
    }

    @Test fun providerWithNoTmdbIdNeedsExactlyMatchingTitleAndYear() {
        val raw = Channel(id = "iptv:the-100", name = "The 100 (2014)", url = "",
            mediaType = MediaType.SERIES)
        assertEquals("importedvod:series:48866:s2e1", catalog.sourceFor(raw, 2, 1)?.id)
        assertNull(catalog.sourceFor(raw.copy(name = "The 100"), 2, 1))
        assertNull(catalog.sourceFor(raw.copy(name = "The 100 (2020)"), 2, 1))
        assertNull(catalog.sourceFor(raw.copy(tmdbId = "999999999"), 2, 1))
    }

    @Test fun playerReceivesCorrectEpisodeMetadataAndHeaders() {
        val item = series("19885", "Sherlock", "2010")
        val chosen = catalog.sourceFor(item, 4, 2)
        assertNotNull(chosen)
        assertEquals("https://lightspeed.st/hls/2024fab4-5112-4840-97a2-e7fe679679f9/1/master.m3u8", chosen?.url)
        assertEquals("19885", chosen?.tmdbId)
        assertEquals(4, chosen?.season)
        assertEquals(2, chosen?.episodeNum)
        assertEquals("https://cinejoy.pk/", chosen?.streamHeaders?.get("Referer"))
        assertEquals("https://cinejoy.pk", chosen?.streamHeaders?.get("Origin"))
    }
}
