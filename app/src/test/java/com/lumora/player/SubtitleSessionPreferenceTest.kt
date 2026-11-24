package com.lumora.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleSessionPreferenceTest {
    @Test fun explicitOffWinsOverAutomaticDefaultsAndSameContentRetry() {
        val policy = SubtitleSessionPreference()
        assertTrue(policy.captionsEnabled(true))
        policy.chooseOff()
        assertFalse(policy.captionsEnabled(true))
        policy.startContent(sameContent = true)
        assertTrue(policy.isExplicitlyOff)
        assertFalse(policy.captionsEnabled(true))
    }

    @Test fun choosingTrackAgainClearsOff() {
        val policy = SubtitleSessionPreference()
        policy.chooseOff()
        policy.chooseTrack()
        assertFalse(policy.isExplicitlyOff)
        assertTrue(policy.captionsEnabled(true))
    }

    @Test fun newEpisodeOrTitleStartsWithItsOwnDefaults() {
        val policy = SubtitleSessionPreference()
        policy.chooseOff()
        policy.startContent(sameContent = false)
        assertFalse(policy.isExplicitlyOff)
        assertTrue(policy.captionsEnabled(true))
        assertFalse(policy.captionsEnabled(false))
    }
}
