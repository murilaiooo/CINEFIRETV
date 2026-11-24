package com.lumora.player

/** Session-scoped explicit Off, not a global setting or a provider-specific track ID. */
internal class SubtitleSessionPreference {
    var isExplicitlyOff: Boolean = false
        private set

    fun chooseOff() { isExplicitlyOff = true }
    fun chooseTrack() { isExplicitlyOff = false }

    /** Retain Off for a confirmed alternate copy of the same movie/episode only. */
    fun startContent(sameContent: Boolean) {
        if (!sameContent) isExplicitlyOff = false
    }

    fun captionsEnabled(defaultEnabled: Boolean): Boolean = defaultEnabled && !isExplicitlyOff
}
