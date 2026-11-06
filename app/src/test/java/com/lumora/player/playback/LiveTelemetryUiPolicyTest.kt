package com.lumora.player.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveTelemetryUiPolicyTest {
    @Test
    fun liveTelemetryAppearsWhilePlayerControlsAreOpen() {
        assertTrue(LiveTelemetryUiPolicy.shouldShow(playerVisible = true, isLive = true, controlsVisible = true))
    }

    @Test
    fun liveTelemetryDisappearsWithPlayerControls() {
        assertFalse(LiveTelemetryUiPolicy.shouldShow(playerVisible = true, isLive = true, controlsVisible = false))
    }

    @Test
    fun nonLivePlaybackNeverShowsLiveTelemetry() {
        assertFalse(LiveTelemetryUiPolicy.shouldShow(playerVisible = true, isLive = false, controlsVisible = true))
    }

    @Test
    fun hiddenPlayerNeverShowsTelemetry() {
        assertFalse(LiveTelemetryUiPolicy.shouldShow(playerVisible = false, isLive = true, controlsVisible = true))
    }
}
