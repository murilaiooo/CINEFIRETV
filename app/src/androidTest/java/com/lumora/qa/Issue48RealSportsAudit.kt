package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.widget.TextView
import androidx.media3.common.Player
import com.lumora.MainActivity
import com.lumora.hidePlayer
import com.lumora.refreshSportsBoard
import com.lumora.selectSports
import com.lumora.sports.*
import com.lumora.model.playbackSourceIdentity
import java.io.File

/** Configured lineup and real network board; no injected fixtures, credentials or stream URLs. */
internal object Issue48RealSportsAudit {
    fun run(ins: Instrumentation, activity: MainActivity): String {
        fun <T> main(action: () -> T): T = ins.onMainThread(action)
        val lines = mutableListOf<String>()
        fun record(s: String) { lines += s; Log.i("Issue48Real", s) }
        fun await(ms: Long, check: () -> Boolean): Boolean {
            val end = SystemClock.elapsedRealtime() + ms
            while (SystemClock.elapsedRealtime() < end) {
                if (main(check)) return true
                SystemClock.sleep(150)
            }
            return false
        }
        fun key(code: Int) = ins.sendKeyDownUpSync(code)
        fun snapshot(): SportsScreenData = main { checkNotNull(activity.sportsData) }
        fun boardSummary(label: String, data: SportsScreenData) {
            record(label + " fixtures=" + data.matches.size + " ESPN=" + data.matches.count { it.fixture.id.startsWith("espn:") } +
                " SportAPI=" + data.matches.count { it.fixture.id.startsWith("sportapi:") } +
                " live=" + data.matches.count { it.fixture.status.isLive } + " playable=" + data.matches.count { it.playable } +
                " guide=" + data.guide.size + " stale=" + data.stale +
                " issues=" + data.issues.map { it.name }.distinct().joinToString(","))
            data.matches.filter { it.fixture.status.isLive }.take(30).forEach {
                record("LIVE " + it.fixture.home + " vs " + it.fixture.away + " | " + it.fixture.league +
                    " | candidates=" + it.channels.size + " | guide=" + it.guideTitles.size + " | listing=" + it.broadcastNames.size +
                    " | networks=" + it.fixture.broadcasts.joinToString(";") { b -> b.name + "/" + b.region + "/linear=" + b.linearTv })
            }
        }
        val health = com.lumora.StreamSourceHealth(activity)
        val tested = mutableSetOf<String>()
        fun shouldTest(channel: com.lumora.model.Channel): Boolean {
            // This audit samples distinct streams; it never retries a failed source.
            // Red health from recent actual playback is respected, not erased.
            val id = health.channelKey(channel)
            if (!tested.add(id)) return false
            return health.channelStatus(channel) != "\uD83D\uDD34"
        }
        var attempted = 0
        var decoded = 0
        var returned = 0
        var detailPass = false
        var datePass = false
        var competitionPass = false
        var guideDecoded = 0
        try {
            check(await(60_000) { activity.liveChannels.isNotEmpty() && activity.providerLoadJob?.isActive != true }) {
                "Configured lineup did not finish loading"
            }
            val epg = kotlinx.coroutines.runBlocking { activity.database.epgSourceDao().getEnabled() }
            record("EPG configured=" + epg.size + " lastSuccessKnown=" + epg.count { it.lastSuccessAt != null })
            com.lumora.data.sync.EpgSyncWorker.enqueue(activity)
            record("CATALOG channels=" + main { activity.liveChannels.size } + " providers=" +
                main { activity.liveChannels.mapNotNull { it.sourceProviderId }.distinct().size } +
                " configuredSportApi=" + SportsConfig.sportApiKeys().isNotEmpty())
            // Enter the existing screen using the actual shared navigation control.
            main { activity.selectSports(); activity.refreshSportsBoard(forceRefresh = true) }
            check(await(90_000) { activity.showingSports && activity.sportsData != null && activity.sportsLoadJob?.isActive != true }) {
                "Real sports board timed out"
            }
            val initial = snapshot()
            boardSummary("TODAY", initial)
            val screen = main { checkNotNull(activity.sportsScreen) }
            check(await(10_000) { screen.rowCount > 2 }) { "No rendered Sports rows" }
            // Try real matches from the actual board, preserving event-to-source evidence.
            val candidates = initial.matches.filter { it.playable }.take(5).flatMap { item ->
                item.channels.take(4).mapIndexed { index, channel -> Triple(item, index, channel) }
            }
            for ((item, sourceIndex, expectedChannel) in candidates) {
                if (!shouldTest(expectedChannel)) {
                    record("SKIP already tested or recent failure " + expectedChannel.name)
                    continue
                }
                attempted++
                val label = item.fixture.home + " vs " + item.fixture.away
                main { screen.restoreFocus(item.key) }
                if (!await(8_000) { screen.focusedKey == item.key && screen.list.hasFocus() }) {
                    record("FAIL focus " + label); continue
                }
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                if (await(3_000) { activity.sportsChannelDialog?.isShowing == true }) {
                    repeat(sourceIndex) { key(KeyEvent.KEYCODE_DPAD_DOWN) }
                    key(KeyEvent.KEYCODE_DPAD_CENTER)
                }
                val identity = await(10_000) {
                    activity.isPlayerVisible && activity.nowPlayingChannel?.playbackSourceIdentity() == expectedChannel.playbackSourceIdentity()
                }
                var first: Long? = null
                var frames = 0
                val played = identity && await(35_000) {
                    val p = activity.playerManager.getExoPlayer()
                    if (p.playbackState != Player.STATE_READY || !p.isPlaying) { first = null; false }
                    else {
                        if (first == null) first = p.currentPosition
                        frames = p.videoDecoderCounters?.renderedOutputBufferCount ?: 0
                        p.currentPosition - (first ?: p.currentPosition) >= 1500 && frames > 0 &&
                            activity.binding.playerShutter.visibility == View.GONE
                    }
                }
                if (played) decoded++
                record((if (played) "PASS" else "FAIL") + " MATCH " + label + " selectedAllowed=" + identity +
                    " frames=" + frames + " expected=" + expectedChannel.name + " channel=" + main { activity.nowPlayingChannel?.name.orEmpty() } +
                    " errorCode=" + main { activity.playerManager.getExoPlayer().playerError?.errorCodeName ?: "none" })
                if (main { activity.isPlayerVisible }) {
                    key(KeyEvent.KEYCODE_BACK)
                    if (main { activity.isPlayerVisible }) key(KeyEvent.KEYCODE_BACK)
                    if (await(8_000) { !activity.isPlayerVisible && screen.focusedKey == item.key && screen.list.hasFocus() }) {
                        returned++; record("PASS exact Back " + label)
                    } else {
                        record("FAIL exact Back " + label)
                        main { if (activity.isPlayerVisible) activity.hidePlayer() }
                    }
                } else main { activity.sportsChannelDialog?.dismiss() }
            }
            val unavailable = snapshot().matches.firstOrNull { !it.playable && it.fixture.status.isLive }
                ?: snapshot().matches.firstOrNull { !it.playable }
            if (unavailable != null) {
                main { screen.restoreFocus(unavailable.key) }
                if (await(8_000) { screen.focusedKey == unavailable.key && screen.list.hasFocus() }) {
                    key(KeyEvent.KEYCODE_DPAD_CENTER)
                    detailPass = await(5_000) { activity.sportsChannelDialog?.isShowing == true && !activity.isPlayerVisible }
                    if (detailPass) {
                        key(KeyEvent.KEYCODE_BACK)
                        detailPass = await(5_000) { activity.sportsChannelDialog == null && screen.focusedKey == unavailable.key }
                    }
                }
            }
            record("UNAVAILABLE detailsAndBack=" + detailPass)
            // If the feed cannot match a game, still verify actual guide-backed sports channels.
            for (item in snapshot().guide.take(3)) {
                if (!shouldTest(item.channel)) {
                    record("SKIP already tested or recent failure " + item.channel.name)
                    continue
                }
                main { screen.restoreFocus(item.key) }
                if (!await(8_000) { screen.focusedKey == item.key && screen.list.hasFocus() }) continue
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                var first: Long? = null
                val ok = await(35_000) {
                    val p = activity.playerManager.getExoPlayer()
                    if (!activity.isPlayerVisible || activity.nowPlayingChannel?.playbackSourceIdentity() != item.channel.playbackSourceIdentity() ||
                        p.playbackState != Player.STATE_READY || !p.isPlaying) { first = null; false }
                    else {
                        if (first == null) first = p.currentPosition
                        p.currentPosition - (first ?: p.currentPosition) >= 1500 && (p.videoDecoderCounters?.renderedOutputBufferCount ?: 0) > 0 &&
                            activity.binding.playerShutter.visibility == View.GONE
                    }
                }
                if (ok) guideDecoded++
                record((if (ok) "PASS" else "FAIL") + " GUIDE " + item.channel.name + " | " + item.title)
                if (main { activity.isPlayerVisible }) {
                    key(KeyEvent.KEYCODE_BACK)
                    if (main { activity.isPlayerVisible }) key(KeyEvent.KEYCODE_BACK)
                    record("GUIDE Back exact=" + await(8_000) { !activity.isPlayerVisible && screen.focusedKey == item.key && screen.list.hasFocus() })
                    main { if (activity.isPlayerVisible) activity.hidePlayer() }
                }
            }
            // Real competition choice: select the first non-All row through the dialog's list.
            main { screen.restoreFilterFocus(true) }
            if (await(8_000) { (activity.currentFocus as? TextView)?.text == activity.getString(com.lumora.R.string.sx_all_competitions) }) {
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                SystemClock.sleep(450)
                key(KeyEvent.KEYCODE_DPAD_DOWN)
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                competitionPass = await(5_000) { activity.sportsCompetition != null && activity.hasWindowFocus() }
                record("COMPETITION selected=" + competitionPass)
            }
            // Actual alternate-day network fetch via date selector, no synthetic data.
            main { screen.restoreFilterFocus(false) }
            if (await(8_000) { (activity.currentFocus as? TextView)?.text?.contains(":") == true }) {
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                SystemClock.sleep(450)
                key(KeyEvent.KEYCODE_DPAD_DOWN)
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                datePass = await(90_000) { activity.sportsDayOffset != 0 && activity.sportsData != null &&
                    activity.sportsLoadJob?.isActive != true && activity.hasWindowFocus() }
                if (datePass) {
                    val other = snapshot()
                    boardSummary("OTHER_DATE offset=" + main { activity.sportsDayOffset }, other)
                    check(other.matches.none { it.playable } && other.guide.isEmpty()) { "Non-today board exposed playback" }
                }
            }
            record("DATE selectedAndLoaded=" + datePass)
            return "REAL_SPORTS matchesAttempted=" + attempted + " decoded=" + decoded + " exactBack=" + returned +
                " guideDecoded=" + guideDecoded + " details=" + detailPass + " competition=" + competitionPass + " date=" + datePass
        } finally {
            main {
                if (activity.isPlayerVisible) activity.hidePlayer()
                activity.sportsChannelDialog?.dismiss()
                activity.sportsRefreshJob?.cancel()
                activity.sportsLoadJob?.cancel()
            }
            File(activity.getExternalFilesDir(null), "issue48/real-audit.txt").apply { parentFile?.mkdirs(); writeText(lines.joinToString("\n")) }
        }
    }
}
