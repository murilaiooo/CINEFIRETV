package com.lumora.util

import com.lumora.adapter.*
import com.lumora.model.Channel
import com.lumora.model.MediaType
import org.junit.Assert.*
import org.junit.Test

class SearchReturnStateTest {
    private fun media(id: String, provider: String = "p") = SearchResultItem.Media(
        Channel(id = id, name = "Paramount $id", url = "", mediaType = MediaType.LIVE, sourceProviderId = provider))
    @Test fun programmeIdentityIncludesProviderAndAirtime() {
        val a = media("1")
        val b = media("1", "b")
        val epg = SearchResultItem.Epg(SearchEpgResult("Game", "now", a.channel, 100))
        assertNotEquals(a.searchResultKey(), epg.searchResultKey())
        assertNotEquals(epg.searchResultKey(), epg.copy(program = epg.program.copy(startTimestamp = 200)).searchResultKey())
        assertNotEquals(epg.searchResultKey(), epg.copy(program = epg.program.copy(channel = b.channel)).searchResultKey())
    }
    @Test fun lateResultsCannotMovePreviouslyPublishedCards() {
        val a = media("a")
        val b = media("b")
        val c = media("c")
        assertEquals(listOf(a,b,c), stableSearchOrder(listOf(a,b), listOf(c,b,a), true))
        assertEquals(listOf(a,b,c), stableSearchOrder(listOf(a,b), listOf(c,a), false))
        assertEquals(listOf(a,c), stableSearchOrder(listOf(a,b), listOf(c,a), true))
    }
    @Test fun tenThousandResultsAndDeepReturnWindow() {
        val rows = List(10000) { media(it.toString()) }
        val state = SearchReturnState("Paramount","LIVE",9,rows,9950,rows[9980].searchResultKey(),
            rows[9970].searchResultKey(), -22, true)
        assertEquals(9981, state.visibleCount())
        assertEquals(rows, stableSearchOrder(rows,rows.reversed(),true))
        val hits = searchCatalog(rows.map { it.channel },emptyList(),emptyList(),emptyList(),emptyList(),
            MediaType.LIVE,"paramount",SearchKeyCache())
        assertEquals(10000,hits.size)
    }
}
