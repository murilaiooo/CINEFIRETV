package com.lumora.player

import android.app.ActivityManager
import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.upstream.DefaultAllocator
import kotlin.math.roundToLong

/** One allocator, one decoder. The actual timeline determines Live/VOD when known. */
internal class ProfileLoadControl(
    private val context: Context,
    private val small: Boolean,
    private val memoryClassMb: Int = (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).memoryClass,
    private val lowRam: Boolean = (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).isLowRamDevice
) : DefaultLoadControl(DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE),
    20_000, 300_000, 2_500, 8_000, 160 * 1024 * 1024, false, 0, false) {
    @Volatile private var profile = PlayerManager.bufferProfile(context)
    @Volatile private var liveHint = false
    private var loading = false
    private var lastAllocatorTarget = 0
    private val period = Timeline.Period()
    private val window = Timeline.Window()

    fun nextItem(live: Boolean) {
        liveHint = live
        profile = PlayerManager.bufferProfile(context)
    }

    private fun budget(p: LoadControl.Parameters): BufferBudget {
        val index = p.timeline.getIndexOfPeriod(p.mediaPeriodId.periodUid)
        val isLive = if (index >= 0)
            p.timeline.getWindow(p.timeline.getPeriod(index, period).windowIndex, window).isLive || liveHint
        else liveHint
        return PlaybackBufferPolicy.budget(profile, isLive, memoryClassMb, lowRam, small)
    }

    override fun shouldContinueLoading(parameters: LoadControl.Parameters): Boolean {
        val b = budget(parameters)
        if (lastAllocatorTarget != b.bytes) {
            (allocator as DefaultAllocator).setTargetBufferSize(b.bytes)
            lastAllocatorTarget = b.bytes
        }
        val bufferedMs = parameters.bufferedDurationUs / 1000
        val minimum = (b.minMs * parameters.playbackSpeed.coerceAtLeast(1f)).roundToLong().coerceAtMost(b.maxMs)
        loading = when {
            allocator.totalBytesAllocated >= b.bytes || bufferedMs >= b.maxMs -> false
            bufferedMs < minimum -> true
            else -> loading
        }
        return loading
    }

    override fun shouldStartPlayback(parameters: LoadControl.Parameters): Boolean {
        val b = budget(parameters)
        val realTimeMs = (parameters.bufferedDurationUs / 1000.0 /
            parameters.playbackSpeed.coerceAtLeast(0.1f)).toLong()
        val offset = parameters.targetLiveOffsetUs.takeIf { it != C.TIME_UNSET }?.div(1000)
        return realTimeMs >= b.startupMs(parameters.rebuffering, offset) ||
            (allocator.totalBytesAllocated >= b.bytes && realTimeMs >= 250)
    }

    override fun onPrepared(playerId: androidx.media3.exoplayer.analytics.PlayerId) {
        loading = false
        lastAllocatorTarget = 0
        super.onPrepared(playerId)
    }

    override fun onStopped(playerId: androidx.media3.exoplayer.analytics.PlayerId) {
        loading = false
        super.onStopped(playerId)
    }
}
