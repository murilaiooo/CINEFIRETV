package com.lumora.qa

import android.app.Instrumentation
import android.os.Bundle
import android.os.Debug
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import androidx.media3.common.Player
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.adapter.SearchResultItem
import com.lumora.adapter.SearchResultsAdapter
import com.lumora.catalog.ui.CatalogTopBar
import com.lumora.model.MediaType
import org.json.JSONArray
import java.io.File

/**
 * One uninterrupted viewer session with real content only: search, play, Back to the same result,
 * and browsing between plays, in one process and one Activity.
 *
 * The titles come from `imports/reference.json` in the app's private external folder, a list that
 * never enters the repository: [{"query": "...", "type": "live|movie|series"}].
 */
internal object RealSessionAudit {
    private const val TAG = "RealSession"

    private class Tally { var tried = 0; var played = 0; var refused = 0; var silent = 0; val firstFrameMs = ArrayList<Long>() }

    fun run(ins: Instrumentation, activity: MainActivity, options: Bundle): String {
        fun <T> main(block: () -> T): T = ins.onMainThread(block)
        fun press(code: Int, pause: Long = 260) { ins.sendKeyDownUpSync(code); SystemClock.sleep(pause) }
        fun until(timeout: Long, test: () -> Boolean): Boolean {
            val end = SystemClock.elapsedRealtime() + timeout
            while (SystemClock.elapsedRealtime() < end) { if (main(test)) return true; SystemClock.sleep(120) }
            return false
        }
        val minutes = options.getString("minutes", "45").toInt()
        val source = File(activity.getExternalFilesDir(null), "imports/reference.json")
        val items = JSONArray(source.readText()).let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
        check(items.isNotEmpty()) { "Empty reference list" }
        val pid = Process.myPid()
        val started = SystemClock.elapsedRealtime()
        val end = started + minutes * 60_000L
        val tallies = MediaType.values().associateWith { Tally() }
        val problems = ArrayList<String>()
        val memory = ArrayList<Int>()
        var cycles = 0
        var exactReturns = 0
        var returns = 0
        var browseKeys = 0
        var focusLost = 0

        fun overlay() = activity.activeSearchOverlay?.view
        fun results() = overlay()?.findViewById<RecyclerView>(R.id.searchResults)
        fun focusOk(): Boolean = main { activity.window.decorView.findFocus()?.isShown == true }
        fun header(): CatalogTopBar? {
            activity.liveCatalogTopBar?.takeIf { it.isShown }?.let { return it }
            val browser = activity.catalogBrowser ?: return null
            return (0 until browser.childCount).map { browser.getChildAt(it) }.filterIsInstance<CatalogTopBar>().firstOrNull { it.isShown }
        }
        fun leaveEverything() {
            repeat(8) {
                val open = main { activity.isPlayerVisible || activity.isContentDetailVisible || overlay()?.isShown == true ||
                    activity.playbackFailureDialog?.isShowing == true }
                if (!open) return
                press(KeyEvent.KEYCODE_BACK, 450)
            }
        }
        fun go(tab: Int): Boolean {
            if (!until(8_000) { header() != null }) return false
            main { header()!!.navButtons[tab].requestFocus() }
            press(KeyEvent.KEYCODE_DPAD_CENTER, 700)
            return true
        }
        fun browse(tab: Int, random: java.util.Random) {
            if (!go(tab)) { problems += "nav:$tab unreachable"; return }
            SystemClock.sleep(1_200)
            val keys = intArrayOf(KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_UP)
            repeat(24) {
                press(keys[random.nextInt(keys.size)], 140)
                browseKeys++
                if (!focusOk() && !until(700) { activity.window.decorView.findFocus()?.isShown == true }) {
                    focusLost++; problems += "focus lost in tab $tab"
                    return
                }
            }
        }

        val random = java.util.Random(20261224)
        while (SystemClock.elapsedRealtime() < end) {
            check(Process.myPid() == pid && !activity.isDestroyed) { "The app restarted" }
            val item = items[cycles % items.size]
            cycles++
            val query = item.getString("query")
            val type = when (item.getString("type")) { "live" -> MediaType.LIVE; "series" -> MediaType.SERIES; else -> MediaType.MOVIE }
            val tally = tallies.getValue(type)
            val step = "$cycles $type"
            leaveEverything()
            if (!go(CatalogTopBar.SEARCH) || !until(6_000) { overlay()?.isShown == true }) { problems += "$step search did not open"; continue }
            main {
                overlay()!!.findViewById<View>(when (type) { MediaType.LIVE -> R.id.searchFilterLive; MediaType.SERIES -> R.id.searchFilterSeries; else -> R.id.searchFilterFilms }).performClick()
                overlay()!!.findViewById<EditText>(R.id.searchInput).setText(query)
            }
            fun position() = (results()?.adapter as? SearchResultsAdapter)?.currentList?.indexOfFirst {
                it is SearchResultItem.Media && it.channel.mediaType == type && it.channel.name.trim().equals(query, true)
            } ?: -1
            if (!until(15_000) { position() >= 0 }) { problems += "$step no result"; continue }
            SystemClock.sleep(900)
            val at = main { position().also { results()!!.scrollToPosition(it) } }
            if (!until(3_000) { results()?.findViewHolderForAdapterPosition(at)?.itemView?.requestFocus() == true }) { problems += "$step result not focusable"; continue }
            val pressed = SystemClock.elapsedRealtime()
            press(KeyEvent.KEYCODE_DPAD_CENTER, 200)
            tally.tried++
            if (type != MediaType.LIVE) {
                if (!until(10_000) { activity.isContentDetailVisible }) problems += "$step page did not open"
                if (type == MediaType.SERIES) until(12_000) { (activity.binding.detailItemsList.adapter?.itemCount ?: 0) > 0 }
                until(6_000) { activity.binding.detailPlayButton.isShown && activity.binding.detailPlayButton.requestFocus() }
                press(KeyEvent.KEYCODE_DPAD_CENTER, 200)
            }
            val watch = SystemClock.elapsedRealtime()
            var frames = -1
            var played = false
            var failed = false
            val limit = if (type == MediaType.LIVE) 15_000 else 45_000
            while (SystemClock.elapsedRealtime() - watch < limit && !played && !failed) {
                main {
                    activity.resumePromptDialog?.takeIf { it.isShowing }?.getButton(android.app.AlertDialog.BUTTON_POSITIVE)?.performClick()
                    failed = activity.playbackFailureDialog?.isShowing == true
                    val player = activity.playerManager.getExoPlayer()
                    val now = player.videoDecoderCounters?.renderedOutputBufferCount ?: 0
                    if (activity.isPlayerVisible && player.playbackState == Player.STATE_READY && player.isPlaying && frames in 1 until now) played = true
                    frames = now
                }
                if (!played) SystemClock.sleep(200)
            }
            when {
                played -> { tally.played++; tally.firstFrameMs.add(SystemClock.elapsedRealtime() - (if (type == MediaType.LIVE) pressed else watch)) }
                failed -> tally.refused++
                else -> tally.silent++
            }
            if (played && cycles % 4 == 0) { // the remote inside the player
                press(KeyEvent.KEYCODE_DPAD_CENTER); repeat(3) { press(KeyEvent.KEYCODE_DPAD_RIGHT) }; SystemClock.sleep(4_000)
            } else if (played) SystemClock.sleep(2_500)
            // Back, as a viewer does, until the search is there again.
            var backs = 0
            while (backs++ < 6 && !main { overlay()?.isShown == true && !activity.isPlayerVisible }) press(KeyEvent.KEYCODE_BACK, 500)
            returns++
            if (until(3_000) {
                    val focus = activity.window.decorView.findFocus()
                    overlay()?.findViewById<EditText>(R.id.searchInput)?.text?.toString() == query && focus != null &&
                        results()?.findContainingViewHolder(focus)?.bindingAdapterPosition == position()
                }) exactReturns++ else problems += "$step Back did not return to the result"
            if (cycles % 3 == 0) { leaveEverything(); browse(cycles / 3 % 5, random) }
            if (cycles % 10 == 0) {
                leaveEverything(); go(CatalogTopBar.SETTINGS); repeat(5) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
                if (!focusOk()) { focusLost++; problems += "focus lost in settings" }
                go(CatalogTopBar.HOME)
                memory += Debug.MemoryInfo().also { Debug.getMemoryInfo(it) }.totalPss / 1024
            }
            Log.i(TAG, "$step played=$played failed=$failed exact=$exactReturns/$returns lost=$focusLost min=${(SystemClock.elapsedRealtime() - started) / 60_000}")
        }
        leaveEverything()
        val content = tallies.filterValues { it.tried > 0 }.entries.joinToString(" ") { (type, t) ->
            val times = t.firstFrameMs.sorted()
            "$type=${t.played}/${t.tried}(refused=${t.refused},silent=${t.silent},p50=${times.getOrNull(times.size / 2)}ms,p95=${times.getOrNull(times.size * 95 / 100)}ms)"
        }
        val summary = "minutes=$minutes cycles=$cycles $content exactReturns=$exactReturns/$returns browseKeys=$browseKeys " +
            "focusLost=$focusLost memoryMb=$memory problems=${problems.size} ${problems.take(12)}"
        Log.i(TAG, summary)
        check(focusLost == 0 && exactReturns == returns) { summary }
        return "PASS $summary"
    }
}
