package com.lumora.qa

import android.app.Instrumentation
import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.widget.TextView
import androidx.media3.common.Player
import com.lumora.MainActivity
import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.renderSports
import com.lumora.selectSports
import com.lumora.sports.*
import java.io.File

/** Isolated synthetic fixture + actual D-pad and decoder; no provider import or live API access. */
internal object Issue48SportsAudit {
    fun run(ins: Instrumentation, activity: MainActivity): String {
        fun <T> main(action: () -> T): T = ins.onMainThread(action)
        fun waitFor(label: String, check: () -> Boolean) {
            val end = SystemClock.elapsedRealtime() + 18_000
            while (SystemClock.elapsedRealtime() < end) {
                if (main(check)) {
                    android.util.Log.i("Issue48Audit", "PASS " + label)
                    return
                }
                SystemClock.sleep(150)
            }
            val focus = main { activity.currentFocus }
            val details = main { "window=" + activity.hasWindowFocus() + " focusedKey=" + activity.sportsScreen?.focusedKey +
                " focus=" + focus?.javaClass?.simpleName + " text=" + (focus as? TextView)?.text +
                " sportsShown=" + activity.sportsScreen?.isShown + " showingSports=" + activity.showingSports }
            error("Timed out: " + label + " " + details)
        }
        val file = File(activity.getExternalFilesDir(null), "issue48/fixture.mp4")
        check(file.isFile) { "Missing synthetic media fixture" }
        val now = System.currentTimeMillis()
        val run = now.toString(36)
        val channel = Channel(id = "qa48-" + run, name = "US | QA Sports", url = Uri.fromFile(file).toString(),
            mediaType = MediaType.LIVE, sourceProviderId = "qa48")
        val fixture = SportsFixture("espn:qa48-" + run, Sport.FOOTBALL, "QA League", "US",
            "North Fixture", "South Fixture", null, null, now - 60_000, SportsStatus.LIVE, "1", 0, 0)
        val playable = SportsMatchItem(fixture, listOf(channel), mapOf(channel.id to "North Fixture vs South Fixture"))
        val noSource = SportsMatchItem(fixture.copy(id = "espn:qa48-no-source-" + run, home = "No Source North",
            away = "No Source South", league = "Other League"), emptyList())
        val future = SportsMatchItem(fixture.copy(id = "espn:qa48-future-" + run, status = SportsStatus.SCHEDULED,
            kickoff = now + 3600_000), emptyList())
        val board = SportsScreenData(listOf(playable, noSource, future), emptyList(), true, emptyList(), now)
        main {
            activity.sportsData = board
            activity.selectSports()
            activity.sportsLoadJob?.cancel()
            activity.sportsRefreshJob?.cancel()
        }
        // Let the real asynchronous startup catalog bind finish. It must not navigate away
        // from the selected Sports screen or consume the modal focus.
        SystemClock.sleep(3500)
        waitFor("Sports survives asynchronous startup") { activity.showingSports && activity.sportsScreen?.isShown == true }
        val original = main { activity.liveChannels }
        try {
            main {
                activity.sportsLoadJob?.cancel()
                activity.sportsRefreshJob?.cancel()
                activity.liveChannels = original + channel
                activity.sportsData = board
                activity.renderSports()
            }
            waitFor("Sports board rendered") { activity.sportsScreen?.rowCount ?: 0 >= 6 }
            val screen = main { checkNotNull(activity.sportsScreen) }
            main { screen.restoreFilterFocus(false) }
            waitFor("date control focused") { (activity.currentFocus as? TextView)?.text?.contains(":") == true }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
            SystemClock.sleep(350)
            check(!main { activity.hasWindowFocus() }) { "Date picker did not open" }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            waitFor("date picker Back") { activity.hasWindowFocus() &&
                (activity.currentFocus as? TextView)?.text?.contains(":") == true }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
            waitFor("competition control focused") {
                (activity.currentFocus as? TextView)?.text == activity.getString(com.lumora.R.string.sx_all_competitions)
            }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
            SystemClock.sleep(350)
            check(!main { activity.hasWindowFocus() }) { "Competition picker did not open" }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            waitFor("competition picker Back") { activity.hasWindowFocus() }
            main { screen.restoreFocus(playable.key) }
            waitFor("exact match focused") { screen.focusedKey == playable.key && screen.list.hasFocus() }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
            val player = main { activity.playerManager.getExoPlayer() }
            waitFor("decoded matching channel") {
                activity.isPlayerVisible && activity.nowPlayingChannel?.id == channel.id &&
                    player.playbackState == Player.STATE_READY && player.currentPosition > 500 &&
                    activity.binding.playerShutter.visibility == View.GONE
            }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            waitFor("Back restores exact match row") { !activity.isPlayerVisible &&
                screen.focusedKey == playable.key && screen.list.hasFocus() }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
            waitFor("remote reaches no-source event") { screen.focusedKey == noSource.key && screen.list.hasFocus() }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
            waitFor("unavailable match opens details, not player") {
                activity.sportsChannelDialog?.isShowing == true && !activity.isPlayerVisible
            }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            waitFor("Back restores unavailable match") { activity.sportsChannelDialog == null &&
                screen.focusedKey == noSource.key && screen.list.hasFocus() }
            // The very same row has aged out while on screen; activation must not play.
            main {
                activity.sportsData = board.copy(fetchedAt = now - 10 * 60_000)
                activity.renderSports()
            }
            main { screen.restoreFocus(playable.key) }
            waitFor("stale match focused") { screen.focusedKey == playable.key && screen.list.hasFocus() }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
            waitFor("stale match cannot launch playback") { activity.sportsChannelDialog?.isShowing == true && !activity.isPlayerVisible }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            waitFor("stale detail Back") { activity.sportsChannelDialog == null && !activity.isPlayerVisible }
            return "PASS sportsDatePicker=true competitionPicker=true decodedMatch=true exactBack=true unavailableDetails=true staleBlocked=true"
        } finally {
            main {
                activity.liveChannels = original
                activity.sportsLoadJob?.cancel()
                activity.sportsRefreshJob?.cancel()
            }
        }
    }
}
