package com.lumora.sports

import com.lumora.model.Channel
import org.junit.Assert.*
import org.junit.Test
import java.util.TimeZone

class SportsSafetyTest {
    private val now = SportsTime.parseIso("2026-11-23T22:00:00Z")!!
    private val fixture = SportsFixture("espn:synthetic", Sport.FOOTBALL, "QA League", null,
        "Fixture North", "Fixture South", null, null, now - 30 * 60_000L,
        SportsStatus.LIVE, "30", 1, 0)
    private val channel = Channel(id = "fixture-1", name = "QA ESPN", url = "https://example.invalid/a",
        sourceProviderId = "qa-a")

    @Test fun staleLiveBoardCannotAuthorizePlayback() {
        val item = SportsMatchItem(fixture, listOf(channel), mapOf(channel.id to "QA game"))
        assertTrue(SportsSafety.currentMatch(item, now, now, true).playable)
        val stale = SportsSafety.currentMatch(item, now - 6 * 60_000, now, true)
        assertEquals(SportsStatus.UNCONFIRMED, stale.fixture.status)
        assertFalse(stale.playable)
        assertTrue(stale.guideTitles.isEmpty())
        assertFalse(SportsSafety.currentMatch(item, now, now, false).playable)
        assertFalse(SportsSafety.currentMatch(item, now + 1, now, true).playable)
    }

    @Test fun staleScheduleAndImpossibleLiveTimesAreNotConfirmed() {
        assertEquals(SportsStatus.UNCONFIRMED, SportsSafety.currentFixture(
            fixture.copy(status = SportsStatus.SCHEDULED), now, now, true).status)
        assertEquals(SportsStatus.UNCONFIRMED, SportsSafety.currentFixture(
            fixture.copy(kickoff = now + 60_000), now, now, true).status)
        assertEquals(SportsStatus.UNCONFIRMED, SportsSafety.currentFixture(
            fixture.copy(kickoff = now - 9 * 3600_000L), now, now, true).status)
        assertFalse(SportsMatchItem(fixture.copy(status = SportsStatus.FINISHED), listOf(channel)).playable)
    }

    @Test fun ambiguousRawGuideIdsAreNeverAssignedToAnArbitraryProvider() {
        val collision = channel.copy(sourceProviderId = "qa-b", url = "https://example.invalid/b")
        val unique = channel.copy(id = "fixture-2")
        assertEquals(mapOf(unique.id to unique), SportsSafety.unambiguousChannels(listOf(channel, collision, unique)))
        assertEquals(mapOf(channel.id to channel), SportsSafety.unambiguousChannels(listOf(channel, channel)))
    }

    @Test fun daylightSavingsCalendarAndOvernightCarryover() {
        val old = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
            val spring = SportsTime.parseIso("2026-03-08T06:00:00Z")!!
            val fall = SportsTime.parseIso("2026-11-01T06:00:00Z")!!
            assertEquals(23 * 3600_000L, SportsTime.plusDays(SportsTime.localDayStart(spring), 1) - SportsTime.localDayStart(spring))
            assertEquals(25 * 3600_000L, SportsTime.plusDays(SportsTime.localDayStart(fall), 1) - SportsTime.localDayStart(fall))
            assertEquals(listOf("2026-03-07", "2026-03-08"), SportsTime.boardFeedDates(spring, spring, SportsTime.ESPN))
            val yesterday = SportsTime.plusDays(spring, -1)
            assertEquals(listOf("2026-03-07"), SportsTime.boardFeedDates(yesterday, spring, SportsTime.ESPN))
            val overnight = fixture.copy(kickoff = SportsTime.localDayStart(spring) - 3600_000)
            val expired = overnight.copy(id = "espn:expired", kickoff = spring - 9 * 3600_000L)
            assertEquals(listOf(overnight), SportsRepository.mergeAndPrune(listOf(overnight, expired), spring))
            assertTrue(SportsRepository.mergeAndPrune(listOf(overnight), SportsTime.plusDays(spring, 1), spring).isEmpty())
        } finally { TimeZone.setDefault(old) }
    }
}
