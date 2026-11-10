package com.lumora.player

/**
 * Bound recovery from an expired live playlist window. The same source may fail repeatedly
 * when its server is broken; never allow an endless seek/prepare loop.
 *
 * The clock is monotonic (SystemClock.elapsedRealtime in production).
 */
internal class LiveWindowRecoveryPolicy(
    private val maxAttempts: Int = 2,
    private val windowMs: Long = 120_000L,
) {
    private var currentSource: String? = null
    private var windowStartedMs = -1L
    private var attempts = 0

    fun allow(source: String, nowMs: Long): Boolean {
        if (source != currentSource || windowStartedMs < 0L ||
            nowMs < windowStartedMs || nowMs - windowStartedMs >= windowMs
        ) {
            currentSource = source
            windowStartedMs = nowMs
            attempts = 0
        }
        if (attempts >= maxAttempts) return false
        attempts++
        return true
    }
}
