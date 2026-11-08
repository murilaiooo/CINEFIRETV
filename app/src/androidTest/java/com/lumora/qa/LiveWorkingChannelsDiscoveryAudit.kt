package com.lumora.qa

import android.app.Instrumentation
import android.graphics.Color
import android.os.SystemClock
import android.util.Log
import android.view.View
import androidx.media3.common.Player
import androidx.recyclerview.widget.LinearLayoutManager
import com.lumora.MainActivity
import com.lumora.adapter.ShelfAdapter
import com.lumora.hidePlayer
import com.lumora.leaveNativeDiscovery
import com.lumora.selectHome
import com.lumora.selectTab
import com.lumora.model.Channel
import java.io.File
import java.io.FileOutputStream

/**
 * Emulator only. Finds distinct playable channels using real Live shelf tile clicks.
 * Never marks/hides streams, modifies providers or exports URLs.
 * 'Working' means video was rendered (not just HTTP 200 or READY).
 */
internal object LiveWorkingChannelsDiscoveryAudit {
    private const val TAG = "LiveWorkingChannelsQA"
    private data class Candidate(
        val shelfIndex: Int, val cardIndex: Int, val channelId: String,
        val title: String, val category: String,
    )
    private data class FrameSample(
        val ready: Boolean, val playing: Boolean, val frames: Int,
        val videoWidth: Int, val videoHeight: Int, val channelId: String?,
    )

    fun run(ins: Instrumentation, activity: MainActivity): String {
        fun <T> main(block: () -> T): T = ins.onMainThread(block)
        fun await(label: String, timeout: Long, predicate: () -> Boolean) {
            val end = SystemClock.elapsedRealtime() + timeout
            while (SystemClock.elapsedRealtime() < end) {
                if (main(predicate)) return
                SystemClock.sleep(160)
            }
            error("Timed out: $label")
        }
        main { activity.selectHome() }
        await("initial catalog load", 30_000) {
            activity.liveChannels.isNotEmpty() && activity.providerLoadJob?.isActive != true
        }
        main { activity.leaveNativeDiscovery(); activity.selectTab(0) }
        val outer = activity.binding.liveShelves
        await("Live grid with loaded shelves", 25_000) {
            outer.isShown && (outer.adapter as? ShelfAdapter)?.currentList?.isNotEmpty() == true
        }
        val sourceRows = main { (outer.adapter as ShelfAdapter).currentList }
        // First five categories contain a broad set of user-visible channels. Never
        // demand offscreen shelves be rendered all at once; RecyclerView recycles them.
        val seen = mutableSetOf<String>()
        val candidates = sourceRows.withIndex()
            .filter { it.value.items.any { ch -> ch.url.isNotBlank() } }
            .take(5)
            .flatMap { (shelfIndex, shelf) ->
                shelf.items.withIndex().filter { (_, ch) ->
                    ch.url.isNotBlank() && ch.mediaType == com.lumora.model.MediaType.LIVE
                }.take(9).map { (cardIndex, ch) ->
                    Candidate(shelfIndex, cardIndex, ch.id, ch.name, shelf.title)
                }
            }.filter { seen.add(it.channelId) }.take(35)
        check(candidates.size >= 10) { "Only ${candidates.size} candidate cards" }
        val dir = File(activity.getExternalFilesDir(null), "qa-live-working-channels").apply { mkdirs() }
        val results = mutableListOf<String>()
        var rendered = 0
        var clicked = 0
        var screenshots = 0
        var skippedByUi = 0
        val start = SystemClock.elapsedRealtime()

        for ((index, candidate) in candidates.withIndex()) {
            var framesDelta = 0
            var visuallyLit = false
            var failure = ""
            try {
                main {
                    if (activity.isPlayerVisible) activity.hidePlayer()
                    activity.leaveNativeDiscovery()
                    activity.selectTab(0)
                }
                await("Live shelves visible", 10_000) {
                    outer.isShown && activity.activeTab == 0 && !activity.showingHome
                }
                main {
                    (outer.layoutManager as? LinearLayoutManager)
                        ?.scrollToPositionWithOffset(candidate.shelfIndex, 0)
                }
                await("shelf ${candidate.shelfIndex}", 12_000) {
                    val holder = outer.findViewHolderForAdapterPosition(candidate.shelfIndex)
                    holder is ShelfAdapter.ShelfViewHolder &&
                        holder.itemView.isShown &&
                        holder.itemView.isAttachedToWindow
                }
                val inner = main {
                    (outer.findViewHolderForAdapterPosition(candidate.shelfIndex)
                        as ShelfAdapter.ShelfViewHolder).itemsList
                }
                main {
                    (inner.layoutManager as? LinearLayoutManager)
                        ?.scrollToPositionWithOffset(candidate.cardIndex, 0)
                }
                await("card ${candidate.cardIndex}", 8_000) {
                    val view = inner.findViewHolderForAdapterPosition(candidate.cardIndex)?.itemView
                    view != null && view.isShown && view.isAttachedToWindow
                }
                main {
                    val tile = inner.findViewHolderForAdapterPosition(candidate.cardIndex)!!.itemView
                    check(tile.performClick()) { "Tile click not accepted" }
                }
                clicked++
                await("correct player identity", 12_000) {
                    activity.isPlayerVisible && activity.nowPlayingChannel?.id == candidate.channelId
                }
                var lastFrames: Int? = null
                var consecutiveRenderSamples = 0
                val deadline = SystemClock.elapsedRealtime() + 14_000
                while (SystemClock.elapsedRealtime() < deadline) {
                    val sample = main {
                        val p = activity.playerManager.getExoPlayer()
                        FrameSample(
                            p.playbackState == Player.STATE_READY, p.isPlaying,
                            p.videoDecoderCounters?.renderedOutputBufferCount ?: 0,
                            p.videoSize.width, p.videoSize.height,
                            activity.nowPlayingChannel?.id,
                        )
                    }
                    if (sample.ready && sample.playing &&
                        sample.videoWidth > 0 && sample.videoHeight > 0 &&
                        sample.channelId == candidate.channelId
                    ) {
                        val delta = sample.frames - (lastFrames ?: sample.frames)
                        if (delta >= 2) {
                            framesDelta += delta
                            consecutiveRenderSamples++
                        }
                        if (consecutiveRenderSamples >= 3 && framesDelta >= 8) break
                    } else {
                        consecutiveRenderSamples = 0
                    }
                    lastFrames = sample.frames
                    SystemClock.sleep(400)
                }
                check(consecutiveRenderSamples >= 3 && framesDelta >= 8) {
                    "No continuous decoded video, frameDelta=$framesDelta"
                }
                // Check the actual emulator screen. A stream with only black video
                // will be reported as Media3-rendered but visually inconclusive.
                ins.uiAutomation.takeScreenshot()?.let { bitmap ->
                    var bright = 0
                    for (y in bitmap.height / 5 until bitmap.height * 4 / 5 step 20) {
                        for (x in bitmap.width / 4 until bitmap.width * 3 / 4 step 20) {
                            val pixel = bitmap.getPixel(x, y)
                            if (maxOf(Color.red(pixel), Color.green(pixel), Color.blue(pixel)) > 35) bright++
                        }
                    }
                    visuallyLit = bright > 30
                    if (rendered < 12) {
                        FileOutputStream(File(dir, "working-${index+1}.png")).use { out ->
                            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, out)
                        }
                        screenshots++
                    }
                    bitmap.recycle()
                }
                // Do not make screenshottability mandatory: protected video outputs can
                // render black in screencap while being visible on the emulator display.
                rendered++
                Log.i(TAG, "sample=${index+1} PASS title=${candidate.title} " +
                    "category=${candidate.category} decodedDelta=$framesDelta lit=$visuallyLit")
                results += "PASS ${candidate.title} (${candidate.category}) frames=$framesDelta lit=$visuallyLit"
            } catch (error: Throwable) {
                failure = error.message.orEmpty().take(110)
                if (failure.startsWith("Timed out: shelf") ||
                    failure.startsWith("Timed out: card")) skippedByUi++
                Log.w(TAG, "sample=${index+1} FAIL category=${candidate.category} " +
                    "title=${candidate.title} reason=$failure")
                results += "FAIL ${candidate.title} (${candidate.category}) reason=$failure"
            } finally {
                main { if (activity.isPlayerVisible) activity.hidePlayer() }
                SystemClock.sleep(220)
            }
        }
        val durationSec = (SystemClock.elapsedRealtime() - start) / 1000
        val summary = "samples=${candidates.size} realClicks=$clicked " +
            "verifiedRendered=$rendered uiTimeouts=$skippedByUi " +
            "screenshots=$screenshots durationSeconds=$durationSec"
        File(dir, "results-private.txt").writeText(summary + "\n" + results.joinToString("\n"))
        Log.i(TAG, summary)
        check(rendered >= 5) { "Found fewer than 5 rendered Live channels: $summary" }
        return "PASS $summary"
    }
}
