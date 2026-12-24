package com.lumora.player

/** A fresh viewer request owns a finite budget across all its provider copies. */
internal class PlaybackRecoveryBudget(private val maxRecoveries: Int = 4) {
    private var remaining = maxRecoveries
    fun reset() { remaining = maxRecoveries }
    fun take(): Boolean {
        if (remaining <= 0) return false
        remaining--
        return true
    }
}
