package com.lumora.adapter

import com.lumora.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SportsUntilLabelTest {
    @Test
    fun `compact sports cards use a short ending label`() {
        assertEquals(R.string.sports_until_compact, SportsAdapter.guideUntilLabelRes(isCard = true))
    }

    @Test
    fun `full width sports rows retain descriptive ending label`() {
        assertEquals(R.string.sports_until, SportsAdapter.guideUntilLabelRes(isCard = false))
    }

    @Test
    fun `next day card uses a compact day indicator`() {
        val start = 1_704_110_400_000L // 2024-01-01 12:00 UTC
        val nextDay = start + 86_400_000L
        assertTrue(SportsAdapter.shouldUseNextDayEndLabel(true, start, nextDay))
        assertFalse(SportsAdapter.shouldUseNextDayEndLabel(false, start, nextDay))
    }

    @Test
    fun `same day and multi day listings retain normal or explicit date labels`() {
        val start = 1_704_110_400_000L
        assertFalse(SportsAdapter.shouldUseNextDayEndLabel(true, start, start + 3_600_000L))
        assertFalse(SportsAdapter.shouldUseNextDayEndLabel(true, start, start + 172_800_000L))
    }
}
