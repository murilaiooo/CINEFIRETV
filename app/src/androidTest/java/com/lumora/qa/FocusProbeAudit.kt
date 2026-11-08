package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import com.lumora.MainActivity
import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.showPlayerFor
import com.lumora.showControls

/** Emulator-only, no user data or provider mutations. Diagnostic is intentionally read-only
 * except for a local QA fixture and simulated remote key presses. */
internal object FocusProbeAudit {
    fun run(ins: Instrumentation, activity: MainActivity): String {
        fun <T> main(block: () -> T): T = ins.onMainThread(block)
        fun name(v: View?): String = if (v == null) "none" else
            runCatching { v.resources.getResourceEntryName(v.id) }.getOrDefault(v.javaClass.simpleName)
        fun snap(stage: String): String = main {
            val focus = activity.window.decorView.findFocus()
            val b = activity.binding
            val target = b.btnPlayPause
            val bar = b.controlsOverlay
            val v = focus
            val summary = "$stage focus=${name(v)} shown=${v?.isShown} focusable=${v?.isFocusable} " +
                "hasFocus=${v?.hasFocus()} focusClass=${v?.javaClass?.simpleName} " +
                "windowFocus=${activity.hasWindowFocus()} " +
                "controls=${bar.visibility} shown=${bar.isShown} focused=${bar.hasFocus()} " +
                "playShown=${target.isShown} enabled=${target.isEnabled} focusable=${target.isFocusable} " +
                "playHasFocus=${target.hasFocus()} playerShown=${b.playerLayout.isShown} " +
                "subtitleShown=${b.btnSubtitleTrack.isShown} audioShown=${b.btnAudioTrack.isShown} " +
                "currentPos=${activity.playerManager.getExoPlayer().currentPosition}"
            Log.i("FocusProbeAudit", summary)
            summary
        }
        fun key(code: Int, stage: String) {
            ins.sendKeyDownUpSync(code)
            SystemClock.sleep(240)
            snap(stage)
        }
        val local = java.io.File(activity.filesDir, "qa-playback/qa_portuguese_audio.mp4")
        check(local.isFile) { "Missing local QA fixture" }
        main {
            activity.showPlayerFor(Channel(
                id="qa-probe-player-focus", name="QA Player Focus", mediaType=MediaType.MOVIE,
                url="file:///data/user/0/com.lumora.debug/files/qa-playback/qa_portuguese_audio.mp4",
            ))
        }
        val stop = SystemClock.elapsedRealtime() + 15000
        while (SystemClock.elapsedRealtime() < stop && !main { activity.playerManager.getExoPlayer().isPlaying }) {
            SystemClock.sleep(250)
        }
        check(main { activity.playerManager.getExoPlayer().isPlaying })
        snap("startup")
        key(KeyEvent.KEYCODE_MEDIA_PAUSE, "paused")
        SystemClock.sleep(5_500)
        snap("paused-after-5s")
        repeat(8) { key(KeyEvent.KEYCODE_DPAD_RIGHT, "right-${it+1}") }
        val explicit = main { activity.binding.btnPlayPause.requestFocus() }
        Log.i("FocusProbeAudit", "requestFocus=$explicit")
        snap("forced-focus")
        repeat(8) { key(KeyEvent.KEYCODE_DPAD_RIGHT, "manual-right-${it+1}") }
        val again = main { activity.showControls(); activity.binding.btnSubtitleTrack.requestFocus() }
        Log.i("FocusProbeAudit", "forced-subtitle-focus=$again")
        snap("forced-subtitle")
        return "PASS captured=20 focus events"
    }
}
