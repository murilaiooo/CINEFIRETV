package com.lumora.sports

import org.junit.Assert.assertEquals
import org.junit.Test

class SportsFeedIssueFilterTest {
    private val statuses = listOf(
        SportsProviderStatus("API-Sports", Sport.FOOTBALL, ok = false, detail = "quota"),
        SportsProviderStatus("API-Sports", Sport.AMERICAN_FOOTBALL, ok = false, detail = "quota"),
        SportsProviderStatus("API-Sports", Sport.AMERICAN_FOOTBALL, ok = false, detail = "repeated"),
        SportsProviderStatus("SportAPI", Sport.FOOTBALL, ok = true),
        SportsProviderStatus("Network", null, ok = false, detail = "offline")
    )

    @Test
    fun `selected sport only gets its own and global feed issues`() {
        val issues = SportsFeedIssueFilter.relevantIssues(statuses, Sport.AMERICAN_FOOTBALL)
        assertEquals(listOf(Sport.AMERICAN_FOOTBALL, null), issues.map { it.sport })
    }

    @Test
    fun `all sports includes distinct failures and excludes healthy feeds`() {
        val issues = SportsFeedIssueFilter.relevantIssues(statuses, null)
        assertEquals(3, issues.size)
        assertEquals(listOf(Sport.FOOTBALL, Sport.AMERICAN_FOOTBALL, null), issues.map { it.sport })
    }

    @Test
    fun `unrelated sport errors do not crowd another sport's board`() {
        val issues = SportsFeedIssueFilter.relevantIssues(statuses, Sport.TENNIS)
        assertEquals(listOf("Network"), issues.map { it.name })
    }

    @Test
    fun `partially successful feed stays visible when some dates hit daily budget`() {
        val partial = SportsProviderStatus("API-Sports", Sport.BASEBALL, ok = true, detail = "daily quota")
        val issues = SportsFeedIssueFilter.relevantIssues(listOf(partial), Sport.BASEBALL)
        assertEquals(listOf(partial), issues)
    }
}
