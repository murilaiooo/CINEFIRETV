package com.lumora.qa

import android.app.Instrumentation
import android.content.DialogInterface
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import androidx.media3.common.Player
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.catalog.ImportedMovieSources
import com.lumora.catalog.ImportedSeriesSources
import com.lumora.hidePlayer
import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.showContentDetail
import com.lumora.adapter.EpisodeAdapter
import java.io.File
import java.io.FileOutputStream

/**
 * Emulator-only, real catalog + UI + media stress.
 * Enters a real detail screen, activates its Play button or episode row,
 * verifies the chosen imported stream is the one actually playing, and checks
 * Media3 READY + playing + position advance + decoded output frames.
 * Keeps all evidence on-device under the debug app; never touches the TV.
 */
internal object RealEmulatorPlaybackStressAudit {
    private const val TAG = "RealPlaybackStress"
    private data class Pick(
        val id: String, val title: String, val year: String,
        val season: Int = 0, val episode: Int = 0,
    ) {
        val series: Boolean get() = season > 0
        val media: Channel get() = Channel(
            id = "tmdb:${if (series) "tv" else "movie"}:$id",
            name = title, year = year, url = "", tmdbId = id,
            mediaType = if (series) MediaType.SERIES else MediaType.MOVIE,
        )
        val label: String get() = if (series) "$title S${season}E${episode}" else title
    }
    private val movies = listOf(
        Pick("155", "The Dark Knight", "2008"),
        Pick("157336", "Interstellar", "2014"),
        Pick("278", "The Shawshank Redemption", "1994"),
        Pick("238", "The Godfather", "1972"),
        Pick("27205", "Inception", "2010"),
        Pick("680", "Pulp Fiction", "1994"),
        Pick("324857", "Spider-Man: Into the Spider-Verse", "2018"),
        Pick("244786", "Whiplash", "2014"),
        Pick("624860", "The Matrix Resurrections", "2021"),
        Pick("245891", "John Wick", "2014"),
    )
    private val shows = listOf(
        Triple("5920", "The Mentalist", "2008"),
        Triple("1695", "Monk", "2002"),
        Triple("63333", "The Last Kingdom", "2015"),
        Triple("48866", "The 100", "2014"),
        Triple("60735", "The Flash", "2014"),
        Triple("19885", "Sherlock", "2010"),
        Triple("2316", "The Office", "2005"),
        Triple("44217", "Vikings", "2013"),
        Triple("1408", "House", "2004"),
        Triple("78191", "You", "2018"),
        Triple("46648", "True Detective", "2014"),
        Triple("1411", "Person of Interest", "2011"),
        Triple("108978", "Reacher", "2022"),
        Triple("1399", "Game of Thrones", "2011"),
        Triple("1396", "Breaking Bad", "2008"),
        Triple("1405", "Dexter", "2006"),
        Triple("1402", "The Walking Dead", "2010"),
        Triple("60059", "Better Call Saul", "2015"),
        Triple("66732", "Stranger Things", "2016"),
        Triple("65494", "The Crown", "2016"),
        Triple("4607", "Lost", "2004"),
        Triple("1398", "The Sopranos", "1999"),
        Triple("37680", "Suits", "2011"),
        Triple("94997", "House of the Dragon", "2022"),
    )
    fun run(ins: Instrumentation, activity: MainActivity): String {
        fun <T> main(action: () -> T) = ins.onMainThread(action)
        fun await(label: String, duration: Long = 15_000L, test: () -> Boolean) {
            val end = SystemClock.elapsedRealtime() + duration
            while (SystemClock.elapsedRealtime() < end) {
                if (test()) return
                SystemClock.sleep(160)
            }
            val diagnosis = main {
                val player = activity.playerManager.getExoPlayer()
                "windowFocused=${activity.hasWindowFocus()} playerVisible=${activity.isPlayerVisible} " +
                    "overlayShown=${activity.binding.controlsOverlay.isShown} " +
                    "focusShown=${activity.window.decorView.findFocus()?.isShown} " +
                    "state=${player.playbackState} playWhenReady=${player.playWhenReady} " +
                    "isPlaying=${player.isPlaying} seekable=${player.isCurrentMediaItemSeekable} " +
                    "position=${player.currentPosition} duration=${player.duration} " +
                    "resumeDialog=${activity.resumePromptDialog?.isShowing} " +
                    "failureDialog=${activity.playbackFailureDialog?.isShowing}"
            }
            error("timeout: $label, $diagnosis")
        }
        val samples = movies +
            shows.map { (id, title, year) -> Pick(id, title, year, season = 1, episode = 1) } +
            shows.take(16).map { (id, title, year) -> Pick(id, title, year, season = 2, episode = 1) }
        check(samples.size == 50 && samples.distinctBy { it.label }.size == 50)
        val filmIndex = ImportedMovieSources.get(activity)
        val episodeIndex = ImportedSeriesSources.get(activity)
        val dir = File(activity.getExternalFilesDir(null), "real-playback-stress").apply { mkdirs() }
        var successful = 0
        var actualClicks = 0
        var screenshots = 0
        var samplesWithVisibleVideo = 0
        var remoteActions = 0
        val outcomes = mutableListOf<String>()
        val started = SystemClock.elapsedRealtime()

        for ((i, pick) in samples.withIndex()) {
            val desired = if (pick.series)
                episodeIndex.sourceFor(pick.media, pick.season, pick.episode)
            else filmIndex.sourceFor(pick.media)
            var advanced = 0L
            var decodedFrames = 0
            var verified = false
            var litSamples = -1
            var reason = ""
            try {
                check(desired != null) { "Missing imported source" }
                main {
                    activity.playbackFailureDialog?.dismiss()
                    activity.resumePromptDialog?.dismiss()
                    if (activity.isPlayerVisible) activity.hidePlayer()
                    activity.showContentDetail(pick.media)
                }
                await("detail ${pick.label}", 15_000) {
                    main {
                        activity.isContentDetailVisible &&
                            activity.binding.detailTitle.text.toString().contains(pick.title, true)
                    }
                }
                if (pick.series) {
                    await("season row ${pick.label}", 15_000) {
                        main { activity.binding.detailSeasonRow.childCount >= pick.season }
                    }
                    main {
                        val chip = activity.binding.detailSeasonRow.getChildAt(pick.season - 1)
                            .findViewById<View>(R.id.seasonChipLabel)
                        check(chip.performClick()) { "Season click rejected" }
                    }
                    await("episode list ${pick.label}", 15_000) {
                        main {
                            val eps = (activity.binding.detailItemsList.adapter as? EpisodeAdapter)
                                ?.currentList.orEmpty()
                            eps.any { it.tmdbId == pick.id && it.season == pick.season &&
                                it.episodeNum == pick.episode }
                        }
                    }
                    val index = main {
                        (activity.binding.detailItemsList.adapter as EpisodeAdapter)
                            .currentList.indexOfFirst { it.episodeNum == pick.episode }
                    }
                    main { activity.binding.detailItemsList.scrollToPosition(index) }
                    await("rendered episode ${pick.label}", 6_000) {
                        main { activity.binding.detailItemsList.findViewHolderForAdapterPosition(index)
                            ?.itemView?.isShown == true }
                    }
                    main {
                        val row = activity.binding.detailItemsList
                            .findViewHolderForAdapterPosition(index)!!.itemView
                        check(row.performClick()) { "Episode click rejected" }
                        actualClicks++
                    }
                } else {
                    await("movie play button", 12_000) {
                        main { activity.findViewById<View>(R.id.detailPlayButton)?.isShown == true }
                    }
                    main { check(activity.findViewById<View>(R.id.detailPlayButton).performClick()) }
                    actualClicks++
                }
                // Continue through the actual resume choice if present.
                val end = SystemClock.elapsedRealtime() + 23_000L
                var first: Long? = null
                while (SystemClock.elapsedRealtime() < end) {
                    val snapshot = main {
                        val prompt = activity.resumePromptDialog
                        if (prompt?.isShowing == true) {
                            (prompt.getButton(DialogInterface.BUTTON_NEGATIVE)
                                ?: prompt.getButton(DialogInterface.BUTTON_POSITIVE))?.performClick()
                        }
                        val player = activity.playerManager.getExoPlayer()
                        val now = activity.nowPlayingChannel
                        val same = now?.tmdbId == pick.id &&
                            now.url == desired.url &&
                            (!pick.series || (now.season == pick.season && now.episodeNum == pick.episode))
                        val frames = player.videoDecoderCounters?.renderedOutputBufferCount ?: 0
                        Triple(same && activity.isPlayerVisible &&
                            player.playbackState == Player.STATE_READY && player.isPlaying,
                            player.currentPosition, frames)
                    }
                    decodedFrames = snapshot.third
                    if (snapshot.first) {
                        if (first == null) first = snapshot.second
                        advanced = snapshot.second - (first ?: snapshot.second)
                        if (advanced >= 1_200L && decodedFrames > 0) {
                            verified = true
                            break
                        }
                    } else first = null
                    SystemClock.sleep(300)
                }
                check(verified) { "Video not verified: advanced=$advanced decodedFrames=$decodedFrames" }
                // Prove the real remote's pause/resume commands, not merely dispatch them.
                ins.sendKeyDownUpSync(KeyEvent.KEYCODE_MEDIA_PAUSE)
                remoteActions++
                await("real remote pause ${pick.label}", 3_000) {
                    main { !activity.playerManager.getExoPlayer().playWhenReady }
                }
                ins.sendKeyDownUpSync(KeyEvent.KEYCODE_MEDIA_PLAY)
                remoteActions++
                await("real remote resume ${pick.label}", 5_000) {
                    main { activity.playerManager.getExoPlayer().isPlaying }
                }
                if (i % 5 == 0 || i == samples.lastIndex) {
                    val from = main { activity.playerManager.getExoPlayer().currentPosition }
                    ins.sendKeyDownUpSync(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD)
                    remoteActions++
                    await("real remote seek forward ${pick.label}", 7_000) {
                        main { activity.playerManager.getExoPlayer().currentPosition >= from + 20_000 }
                    }
                    val rewindState = main {
                        val player = activity.playerManager.getExoPlayer()
                        Triple(player.currentPosition, player.duration, player.isCurrentMediaItemSeekable)
                    }
                    val advancedTo = rewindState.first
                    ins.sendKeyDownUpSync(KeyEvent.KEYCODE_MEDIA_REWIND)
                    remoteActions++
                    try {
                        await("real remote seek backwards ${pick.label}", 7_000) {
                            main { activity.playerManager.getExoPlayer().currentPosition <= advancedTo - 10_000 }
                        }
                    } catch (e: Throwable) {
                        val after = main {
                            val player = activity.playerManager.getExoPlayer()
                            Triple(player.currentPosition, player.duration, player.isCurrentMediaItemSeekable)
                        }
                        error("Rewind did not move 10s: before=$rewindState after=$after; ${e.message}")
                    }
                    await("video rendered after remote seeking ${pick.label}", 15_000) {
                        main {
                            val player = activity.playerManager.getExoPlayer()
                            player.playbackState == Player.STATE_READY &&
                                player.isPlaying && (player.videoDecoderCounters?.renderedOutputBufferCount ?: 0) > 0
                        }
                    }
                    SystemClock.sleep(1_200)
                    ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
                    remoteActions++
                    SystemClock.sleep(300)
                    ins.uiAutomation.takeScreenshot()?.let { bitmap ->
                        // Evaluate the displayed video area, not merely READY/progress.
                        // A protected or non-capturable surface can also read black.
                        litSamples = 0
                        for (y in bitmap.height / 6 until bitmap.height / 2 step 24) {
                            for (x in bitmap.width / 4 until bitmap.width * 3 / 4 step 24) {
                                val pixel = bitmap.getPixel(x, y)
                                if (maxOf(android.graphics.Color.red(pixel),
                                        android.graphics.Color.green(pixel),
                                        android.graphics.Color.blue(pixel)) > 40) litSamples++
                            }
                        }
                        if (litSamples > 20) samplesWithVisibleVideo++
                        FileOutputStream(File(dir, "session-%02d.png".format(i + 1))).use {
                            bitmap.compress(Bitmap.CompressFormat.PNG, 90, it)
                        }
                        bitmap.recycle()
                        screenshots++
                    }
                }
                successful++
            } catch (failure: Throwable) {
                verified = false
                reason = failure.message ?: failure.javaClass.simpleName
            } finally {
                main {
                    activity.playbackFailureDialog?.dismiss()
                    activity.resumePromptDialog?.dismiss()
                    if (activity.isPlayerVisible) activity.hidePlayer()
                }
                SystemClock.sleep(180)
            }
            val line = "${i + 1}/50 ${pick.label} ${if (verified) "PASS" else "FAIL"} " +
                "advanceMs=$advanced decodedFrames=$decodedFrames litVideoSamples=$litSamples ${if (reason.isEmpty()) "" else "reason=$reason"}"
            Log.i(TAG, line)
            outcomes += line
        }
        val elapsed = (SystemClock.elapsedRealtime() - started) / 1000L
        val report = "Real emulator UI+Media3: sessions=$successful/${samples.size} " +
            "actualClicks=$actualClicks remoteActions=$remoteActions screenshots=$screenshots visibleVideoSamples=$samplesWithVisibleVideo " +
            "elapsedSeconds=$elapsed; " + outcomes.joinToString(" | ")
        Log.i(TAG, report)
        check(successful == samples.size) { report }
        return "PASS " + report
    }
}
