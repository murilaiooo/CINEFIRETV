package com.lumora.qa

import android.app.Instrumentation
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.HttpDataSource
import com.lumora.MainActivity
import com.lumora.data.LiveChannelHideStore
import com.lumora.hidePlayer
import com.lumora.leaveNativeDiscovery
import com.lumora.model.Channel
import com.lumora.model.matchesPlaybackRequest
import com.lumora.playItem
import java.io.File

/**
 * Issues #27/#29: one-by-one LIVE stream health audit on the Android 9 emulator.
 *
 * Every visible LIVE stream (each provider-scoped version separately) is played through the
 * real player. PASS as soon as that exact stream is READY, playing and has rendered a video
 * frame; otherwise 10 s per attempt, one retry. Classification:
 *  - PASS: frame rendered for the requested stream.
 *  - DEAD: no frame and no error after two attempts, or HTTP 404/410 twice.
 *  - REVIEW: anything that may be account, geo, DRM, codec or emulator specific
 *    (401/403/451/429/5xx, decoder/DRM errors, unexpected source switch). Never hidden.
 *
 * Resumable: results are appended to files/live-audit/results.tsv (provider id, name,
 * status, short reason; never URLs or credentials) and finished channels are skipped.
 * Hiding is opt-in (`-e hide true`) and only for DEAD, through the existing reversible
 * provider-scoped LiveChannelHideStore. `-e batch N` bounds one invocation.
 */
internal object LiveStreamHealthAudit {
    private const val TAG = "LiveStreamHealth"
    private const val ATTEMPT_MS = 10_000L

    fun run(ins: Instrumentation, activity: MainActivity, args: Bundle): String {
        fun <T> main(block: () -> T): T = ins.onMainThread(block)
        val hide = args.getString("hide") == "true"
        val batch = args.getString("batch")?.toIntOrNull() ?: 200
        val end = SystemClock.elapsedRealtime() + 60_000
        while (SystemClock.elapsedRealtime() < end &&
            !main { activity.liveChannels.isNotEmpty() && activity.providerLoadJob?.isActive != true }
        ) SystemClock.sleep(250)
        val channels = main { activity.liveChannels.toList() }
        check(channels.isNotEmpty()) { "No LIVE channels loaded" }
        val dir = File(activity.getExternalFilesDir(null), "live-audit").apply { mkdirs() }
        val results = File(dir, "results.tsv")
        fun keyOf(c: Channel) = LiveChannelHideStore.key(c) ?: (c.sourceProviderId + "|" + c.id + "|" + c.name)
        val done = if (results.isFile) results.readLines().mapNotNull { it.split('\t').getOrNull(0) }.toSet() else emptySet()
        val pending = channels.filter { keyOf(it) !in done }
        var pass = 0; var dead = 0; var review = 0; var tested = 0
        val toHide = mutableListOf<Channel>()
        for (channel in pending.take(batch)) {
            var verdict: Pair<String, String> = "REVIEW" to "not run"
            for (attempt in 1..2) {
                verdict = attempt(ins, activity, channel)
                if (verdict.first == "PASS" || verdict.first == "REVIEW") break
            }
            main { if (activity.isPlayerVisible) activity.hidePlayer() }
            SystemClock.sleep(300)
            tested++
            when (verdict.first) {
                "PASS" -> pass++
                "DEAD" -> { dead++; toHide += channel }
                else -> review++
            }
            val safeName = channel.name.replace('\t', ' ').replace('\n', ' ')
            results.appendText("${keyOf(channel)}\t${channel.sourceProviderId.orEmpty()}\t$safeName\t${verdict.first}\t${verdict.second}\n")
            Log.i(TAG, "$tested/${pending.size.coerceAtMost(batch)} ${verdict.first} ${verdict.second} :: $safeName")
        }
        if (hide && toHide.isNotEmpty()) main { LiveChannelHideStore.hideMany(activity.prefs, toHide) }
        val remaining = pending.size - tested
        return "PASS liveAudit tested=$tested pass=$pass dead=$dead review=$review hidden=${if (hide) toHide.size else 0} " +
            "remaining=$remaining totalLive=${channels.size} alreadyDone=${done.size}"
    }

    private fun attempt(ins: Instrumentation, activity: MainActivity, channel: Channel): Pair<String, String> {
        fun <T> main(block: () -> T): T = ins.onMainThread(block)
        main {
            if (activity.isPlayerVisible) activity.hidePlayer()
            activity.leaveNativeDiscovery()
            activity.playItem(channel)
        }
        val started = SystemClock.elapsedRealtime()
        while (SystemClock.elapsedRealtime() - started < ATTEMPT_MS) {
            val state = main {
                val player = activity.playerManager.getExoPlayer()
                Triple(
                    activity.nowPlayingChannel,
                    player.playerError,
                    player.playbackState == Player.STATE_READY && player.isPlaying &&
                        (player.videoDecoderCounters?.renderedOutputBufferCount ?: 0) > 0
                )
            }
            val (now, error, rendered) = state
            if (now != null && !now.matchesPlaybackRequest(channel)) return "REVIEW" to "switched-source"
            if (rendered) return "PASS" to "${SystemClock.elapsedRealtime() - started}ms"
            if (error != null) return classify(error)
            SystemClock.sleep(200)
        }
        return "DEAD" to "timeout-no-frame"
    }

    private fun classify(error: PlaybackException): Pair<String, String> {
        val http = generateSequence(error.cause) { it.cause }
            .filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()?.responseCode
        return when {
            http == 404 || http == 410 -> "DEAD" to "http-$http"
            http != null -> "REVIEW" to "http-$http"
            else -> "REVIEW" to error.errorCodeName
        }
    }
}
