package com.lumora.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveWindowRecoveryPolicyTest {
    @Test
    fun limitsRecoveryForUnstableSameSource() {
        val policy = LiveWindowRecoveryPolicy()
        assertTrue(policy.allow("live-a", 10_000))
        assertTrue(policy.allow("live-a", 10_500))
        assertFalse(policy.allow("live-a", 11_000))
        assertFalse(policy.allow("live-a", 129_999))
        assertTrue(policy.allow("live-a", 130_000))
    }

    @Test
    fun newSourceGetsItsOwnRecoveryAllowance() {
        val policy = LiveWindowRecoveryPolicy()
        assertTrue(policy.allow("live-a", 1_000))
        assertTrue(policy.allow("live-a", 1_100))
        assertFalse(policy.allow("live-a", 1_200))
        assertTrue(policy.allow("live-b", 1_300))
    }

    @Test
    fun monotonicClockResetDoesNotPermanentlyBlockRecovery() {
        val policy = LiveWindowRecoveryPolicy()
        assertTrue(policy.allow("live", 500))
        assertTrue(policy.allow("live", 600))
        assertFalse(policy.allow("live", 700))
        assertTrue(policy.allow("live", 100))
    }
}
