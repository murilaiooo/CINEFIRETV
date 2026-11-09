package com.lumora.catalog

import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class CatalogHeroDailyPolicyTest {
    private val phoenix = TimeZone.getTimeZone("America/Phoenix")

    private fun at(day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(phoenix).apply {
            clear()
            set(2026, Calendar.NOVEMBER, day, hour, minute)
        }.timeInMillis

    @Test fun dailyRefreshUsesLocalCalendarDateNotFixedTwentyFourHourWait() {
        val monday = at(9, 23, 59)
        val tuesday = at(10, 0, 1)
        val dayOne = CatalogHeroDailyPolicy.localDay(monday, phoenix)
        val dayTwo = CatalogHeroDailyPolicy.localDay(tuesday, phoenix)
        assertNotEquals(dayOne, dayTwo)
        assertTrue(CatalogHeroDailyPolicy.needsRefresh(dayOne, null, 0, monday, phoenix))
        assertFalse(CatalogHeroDailyPolicy.needsRefresh(dayOne, dayOne, 0, monday, phoenix))
        // The first attempt after midnight must run, even two minutes after
        // yesterday's successful request.
        assertTrue(CatalogHeroDailyPolicy.needsRefresh(dayTwo, dayOne, monday, tuesday, phoenix))
    }

    @Test fun failedFetchIsRateLimitedButNeverMarkedAsSuccessful() {
        val now = at(10, 10, 0)
        val today = CatalogHeroDailyPolicy.localDay(now, phoenix)
        val yesterday = CatalogHeroDailyPolicy.localDay(at(9, 10, 0), phoenix)
        assertFalse(CatalogHeroDailyPolicy.needsRefresh(today, yesterday, now - 59 * 60_000L, now, phoenix))
        assertTrue(CatalogHeroDailyPolicy.needsRefresh(today, yesterday, now - 60 * 60_000L, now, phoenix))
        assertFalse(CatalogHeroDailyPolicy.needsRefresh(today, today, now - 90 * 60_000L, now, phoenix))
        assertTrue(CatalogHeroDailyPolicy.needsRefresh(today, yesterday, now + 1000L, now, phoenix))
    }

    @Test fun selectedFilmStaysSelectedWhenDailyTopSevenIsReordered() {
        assertEquals(1, CatalogHeroDailyPolicy.preservedIndex("tmdb:movie:3", listOf(
            "tmdb:movie:1", "tmdb:movie:3", "tmdb:movie:7"), 2))
        assertEquals(2, CatalogHeroDailyPolicy.preservedIndex("removed", listOf(
            "first", "second", "third"), 5))
        assertEquals(0, CatalogHeroDailyPolicy.preservedIndex(null, emptyList(), 5))
    }
}
