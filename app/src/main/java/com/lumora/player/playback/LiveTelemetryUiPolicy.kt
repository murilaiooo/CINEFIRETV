package com.lumora.player.playback

internal object LiveTelemetryUiPolicy {
    fun shouldShow(playerVisible: Boolean, isLive: Boolean, controlsVisible: Boolean): Boolean =
        playerVisible && isLive && controlsVisible
}
