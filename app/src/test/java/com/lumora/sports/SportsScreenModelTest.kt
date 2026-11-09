package com.lumora.sports

import com.lumora.model.Channel
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SportsScreenModelTest {

    private val now = 1_800_000_000_000L
    private val channel = Channel(id = "c1", name = "Sports 1", url = "http://example.invalid/1")

    private fun fixture(id: String, sport: Sport, status: SportsStatus, kickoff: Long) = SportsFixture(
        id = id, sport = sport, league = "League", country = null, home = "Home $id", away = "Away $id",
        homeShort = null, awayShort = null, kickoff = kickoff, status = status, statusText = null,
        homeScore = if (status == SportsStatus.SCHEDULED) null else 1, awayScore = if (status == SportsStatus.SCHEDULED) null else 0
    )

    private fun data(vararg items: SportsMatchItem, guide: List<SportsGuideItem> = emptyList()) =
        SportsScreenData(items.toList(), guide, configured = true, issues = emptyList(), fetchedAt = now)

    @Test
    fun featuredPrefersLiveMatchWithVerifiedChannel() {
        val unplayable = SportsMatchItem(fixture("a", Sport.FOOTBALL, SportsStatus.LIVE, now - 60_000), emptyList())
        val playable = SportsMatchItem(fixture("b", Sport.FOOTBALL, SportsStatus.LIVE, now - 30_000), listOf(channel))
        val sections = SportsScreenModel.sections(data(unplayable, playable), null, now)
        assertEquals(playable.key, sections.featured?.key)
        assertEquals(listOf(playable, unplayable), sections.live)
    }

    @Test
    fun featuredFallsBackToNextKickoffThenGuide() {
        val later = SportsMatchItem(fixture("c", Sport.BASKETBALL, SportsStatus.SCHEDULED, now + 3_600_000), emptyList())
        assertEquals(later.key, SportsScreenModel.sections(data(later), null, now).featured?.key)
        val guide = SportsGuideItem(channel, "Grand Prix", null, now / 1000 - 60, now / 1000 + 3600, Sport.FORMULA_1)
        val onlyGuide = SportsScreenModel.sections(data(guide = listOf(guide)), null, now)
        assertEquals(guide.key, onlyGuide.featured?.key)
    }

    @Test
    fun categoryFilterCutsEverySection() {
        val football = SportsMatchItem(fixture("f", Sport.FOOTBALL, SportsStatus.LIVE, now), emptyList())
        val basketball = SportsMatchItem(fixture("b", Sport.BASKETBALL, SportsStatus.SCHEDULED, now + 600_000), emptyList())
        val finished = SportsMatchItem(fixture("x", Sport.FOOTBALL, SportsStatus.FINISHED, now - 7_200_000), emptyList())
        val d = data(football, basketball, finished)
        assertEquals(listOf(Sport.FOOTBALL, Sport.BASKETBALL), SportsScreenModel.categories(d))
        val onlyBasketball = SportsScreenModel.sections(d, Sport.BASKETBALL, now)
        assertTrue(onlyBasketball.live.isEmpty())
        assertEquals(listOf(basketball), onlyBasketball.upcoming)
        assertTrue(onlyBasketball.finished.isEmpty())
    }

    @Test
    fun postponedStaysInUpcomingButIsNeverFeaturedAsNext() {
        val postponed = SportsMatchItem(fixture("p", Sport.FOOTBALL, SportsStatus.POSTPONED, now + 600_000), listOf(channel))
        val sections = SportsScreenModel.sections(data(postponed), null, now)
        assertEquals(listOf(postponed), sections.upcoming)
        assertNull(sections.featured)
    }

    @Test
    fun refreshIsTighterWhileGamesAreLive() {
        val live = data(SportsMatchItem(fixture("l", Sport.FOOTBALL, SportsStatus.LIVE, now), emptyList()))
        val quiet = data(SportsMatchItem(fixture("q", Sport.FOOTBALL, SportsStatus.SCHEDULED, now + 6 * 3_600_000), emptyList()))
        assertTrue(SportsScreenModel.refreshIntervalMs(live, now) < SportsScreenModel.refreshIntervalMs(quiet, now))
    }

    @Test
    fun sportApiLogoNamesBecomeProviderUrlsAndRejectOddPaths() {
        val client = SportApiClient(OkHttpClient())
        assertEquals("https://sportapi.ai/logos/espn-9761.png", client.logoUrl("espn-9761.png"))
        assertNull(client.logoUrl(""))
        assertNull(client.logoUrl("../secret"))
        assertNull(client.logoUrl("null"))
    }
}
