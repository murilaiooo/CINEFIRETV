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
    @Test fun manualLanguageRemapsAcrossProviderTagsAndResetsForNewContent() {
        val policy = SubtitleSessionPreference()
        policy.chooseTrack("eng", "English")
        policy.startContent(true)
        org.junit.Assert.assertEquals(0, policy.matchScore("en", null))
        org.junit.Assert.assertEquals(Int.MAX_VALUE, policy.matchScore("es", null))
        policy.chooseTrack("pob", null)
        org.junit.Assert.assertEquals(0, policy.matchScore("pt-BR", null))
        org.junit.Assert.assertEquals(1, policy.matchScore("por", null))
        policy.startContent(false)
        org.junit.Assert.assertNull(policy.manualLanguage)
    }

    @Test fun explicitLabelIsRetainedAndUnknownTrackDoesNotRemapToUnrelatedLanguage() {
        val policy = SubtitleSessionPreference()
        policy.chooseTrack("eng", "External VTT")
        org.junit.Assert.assertTrue(policy.labelMatches("external vtt"))
        org.junit.Assert.assertFalse(policy.labelMatches("Embedded"))
        policy.chooseTrack(null, "Commentary")
        org.junit.Assert.assertEquals(0, policy.matchScore(null, "Commentary"))
        org.junit.Assert.assertEquals(Int.MAX_VALUE, policy.matchScore("en", "English"))
        policy.startContent(false)
        org.junit.Assert.assertFalse(policy.hasManualTrack)
    }

}
