package com.lumora.player.playback

/**
 * Per-attempt live playback evidence. Network speed is calculated only from a real
 * Media3 bandwidth sample; READY, a declared bitrate or an empty meter is not proof
 * that a video frame was shown. No stream URLs, cookies or provider details are stored.
 */
class LiveStreamTelemetry {
    enum class Phase { CONNECTING, BUFFERING, READY, ENDED, ERROR }

    data class Snapshot(
        val phase: Phase,
        val elapsedMs: Long,
        val bufferedMs: Long,
        val networkMbps: Double?,
        val firstFrameReceived: Boolean,
        val timedOutWithoutFrame: Boolean,
        val errorCode: String?
    )

    private var startedAtMs = 0L
    private var phase = Phase.CONNECTING
    private var lastSampleAtMs = Long.MIN_VALUE
    private var lastNetworkMbps: Double? = null
    private var firstFrameReceived = false
    private var errorCode: String? = null

    fun reset(nowMs: Long) {
        startedAtMs = nowMs
        phase = Phase.CONNECTING
        lastSampleAtMs = Long.MIN_VALUE
        lastNetworkMbps = null
        firstFrameReceived = false
        errorCode = null
    }

    fun setPhase(next: Phase) {
        phase = next
        if (next != Phase.ERROR) errorCode = null
    }

    fun networkSample(bytesLoaded: Long, loadTimeMs: Int, nowMs: Long) {
        if (bytesLoaded <= 0 || loadTimeMs <= 0) return
        lastNetworkMbps = bytesLoaded.toDouble() * 8.0 / (loadTimeMs * 1_000.0)
        lastSampleAtMs = nowMs
    }

    /** True only for the first frame of this attempt, including after a retune. */
    fun firstFrame(): Boolean {
        if (firstFrameReceived) return false
        firstFrameReceived = true
        return true
    }

    /**
     * Media3 can report the previous stream's first frame during a fast retune.
     * A matching current media period and a newly installed media item are both
     * required before that event is attributed to this attempt.
     */
    fun firstFrameForPeriod(
        eventSequence: Long?,
        currentSequence: Long?,
        mediaItemChanged: Boolean
    ): Boolean {
        if (!mediaItemChanged || eventSequence == null || currentSequence == null ||
            eventSequence != currentSequence) return false
        return firstFrame()
    }

    fun fail(code: String) {
        phase = Phase.ERROR
        // This is a Media3 code name, never a server error body or URL.
        errorCode = code.take(70)
    }

    fun snapshot(nowMs: Long, bufferedMs: Long): Snapshot {
        val elapsed = (nowMs - startedAtMs).coerceAtLeast(0L)
        val recentSample = lastSampleAtMs != Long.MIN_VALUE &&
            nowMs >= lastSampleAtMs && nowMs - lastSampleAtMs <= SAMPLE_TTL_MS
        return Snapshot(
            phase = phase,
            elapsedMs = elapsed,
            bufferedMs = bufferedMs.coerceAtLeast(0L),
            networkMbps = if (recentSample) lastNetworkMbps else null,
            firstFrameReceived = firstFrameReceived,
            timedOutWithoutFrame = !firstFrameReceived && elapsed >= FIRST_FRAME_TIMEOUT_MS,
            errorCode = errorCode
        )
    }

    companion object {
        private const val SAMPLE_TTL_MS = 7_500L
        private const val FIRST_FRAME_TIMEOUT_MS = 10_000L
    }
}
