package com.lumora.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LiveRetryPolicyTest {
    @Test
    fun definitiveRefusalsGetOneShortRetryThenGiveUp() {
        for (status in listOf(403, 404, 410)) {
            assertEquals(2_000L, LiveRetryPolicy.delayFor(0, status))
            assertNull(LiveRetryPolicy.delayFor(1, status))
        }
    }

    @Test
    fun transportFailuresKeepTheEscalatingSchedule() {
        for (status in listOf(null, 500, 509, 429, 408)) {
            assertEquals(5_000L, LiveRetryPolicy.delayFor(0, status))
            assertEquals(15_000L, LiveRetryPolicy.delayFor(1, status))
            assertEquals(30_000L, LiveRetryPolicy.delayFor(2, status))
            assertNull(LiveRetryPolicy.delayFor(3, status))
        }
    }
}
