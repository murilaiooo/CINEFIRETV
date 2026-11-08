package com.lumora.qa

import android.app.Instrumentation
import android.os.Process
import android.os.SystemClock
import android.util.Log
import com.lumora.MainActivity
import java.io.File
import java.io.FileOutputStream

/**
 * One Android 9 emulator process, one Activity, one uninterrupted instrumentation run.
 *
 * No forceStop, reinstall, Home launcher, data reset, app relaunch, testMode switching or
 * Activity recreation between phases. The remote-driven flows build on prior session
 * history/focus/scroll/playback rather than getting a fresh state for each test.
 *
 * Search is repeated after heavy Live/Movie/Series/Multiview traversal.
 */
internal object UninterruptedPublicQaAudit {
    private const val TAG = "UninterruptedTVQA"

    fun run(ins: Instrumentation, activity: MainActivity): String {
        val pid = Process.myPid()
        val started = SystemClock.elapsedRealtime()
        val original = activity
        val dir = File(activity.getExternalFilesDir(null), "qa-uninterrupted").apply { mkdirs() }
        val outcomes = mutableListOf<String>()
        var passed = 0
        var failed = 0

        fun assertSameProcessAndActivity(phase: String) {
            check(Process.myPid() == pid) {
                "App process changed between phases: expected=$pid actual=${Process.myPid()} at $phase"
            }
            val now = ins.onMainThread { activity }
            check(now === original && !activity.isFinishing && !activity.isDestroyed) {
                "Activity was recreated/finished during one uninterrupted session at $phase"
            }
        }
        fun capture(name: String) {
            ins.uiAutomation.takeScreenshot()?.let { bitmap ->
                FileOutputStream(File(dir, "$name.png")).use {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 92, it)
                }
                bitmap.recycle()
            }
        }
        fun samplePss(): Long = android.os.Debug.getPss()
        fun returnToBrowsingByRemote(name: String) {
            // Navigate as a viewer would. Never use am force-stop, reinstall, restart,
            // process termination, or Activity recreation between test phases.
            for (step in 0 until 8) {
                val needsBack = ins.onMainThread {
                    activity.activeSearchOverlay != null || activity.isPlayerVisible ||
                        activity.isContentDetailVisible || activity.isMultiviewVisible ||
                        activity.isMultiviewAddMode ||
                        activity.resumePromptDialog?.isShowing == true
                }
                if (!needsBack) break
                ins.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
                SystemClock.sleep(180)
            }
            assertSameProcessAndActivity("remote Back transition after $name")
        }
        fun phase(name: String, block: () -> String) {
            assertSameProcessAndActivity(name)
            val whenStarted = SystemClock.elapsedRealtime()
            val pssBefore = samplePss()
            Log.i(TAG, "BEGIN $name pid=$pid uptimeMs=${whenStarted-started} pssKB=$pssBefore")
            try {
                val detail = block()
                assertSameProcessAndActivity(name)
                val elapsed = (SystemClock.elapsedRealtime() - whenStarted)/1000
                val summary = "PASS $name durationSec=$elapsed pssKB=$pssBefore->${samplePss()} $detail"
                outcomes.add(summary)
                passed++
                Log.i(TAG, summary.take(900))
            } catch (e: Throwable) {
                failed++
                val detail = "FAIL $name ${e.javaClass.simpleName}: ${e.message.orEmpty().take(360)}"
                outcomes.add(detail)
                Log.e(TAG, detail, e)
                capture("fail-$failed-${name.replace(Regex("[^a-zA-Z0-9]"),"-")}")
                assertSameProcessAndActivity(name)
                // Keep the process alive after each bounded failure; later steps reveal
                // whether the earlier failure left the navigation session unstable.
            } finally {
                returnToBrowsingByRemote(name)
            }
        }

        phase("Paramount-Adjacent-16") { ParamountAdjacentSearchAudit.run(ins, activity) }
        phase("Search-Watch-9-Movie-Series-Live") { SearchWatchReturnAudit.run(ins, activity) }
        phase("Search-Detail-Back-100") { SearchReturnStressAudit.run(ins, activity) }
        phase("Real-Two-Pane-Live-Multiview") { KnownWorkingLiveMultiviewAudit.run(ins, activity) }
        phase("Series-24-Shows-72-Seasons") { SeriesMassLiveUiAudit.run(ins, activity) }
        phase("Real-Movie-Episode-Playback-50") { RealEmulatorPlaybackStressAudit.run(ins, activity) }
        phase("Live-Source-Video-35") { LiveWorkingChannelsDiscoveryAudit.run(ins, activity) }
        phase("Search-Watch-Retests-AFTER-Stress") { SearchWatchReturnAudit.run(ins, activity) }
        phase("Paramount-Adjacent-Retests-AFTER-Stress") {
            ParamountAdjacentSearchAudit.run(ins, activity)
        }
        phase("Unified-Header-After-Stress") { UnifiedTopHeaderAudit.run(ins, activity) }

        val seconds=(SystemClock.elapsedRealtime()-started)/1000
        val summary="Uninterrupted single-process PID=$pid, Activity unchanged, " +
            "phasesPassed=$passed phasesFailed=$failed totalPhases=${outcomes.size} " +
            "elapsedSeconds=$seconds finalPssKB=${samplePss()}"
        File(dir,"results-private.txt").writeText(summary + "\n" + outcomes.joinToString("\n"))
        capture("end-of-uninterrupted-session")
        Log.i(TAG, summary)
        check(failed==0) {
            "Not ready for public release: $summary. " +
                "Failures: ${outcomes.filter { it.startsWith("FAIL") }.joinToString(" | ")}"
        }
        return "PASS $summary"
    }
}
