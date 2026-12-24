package com.lumora.qa

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Debug
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.lumora.R
import java.util.concurrent.atomic.AtomicReference

/**
 * Issue #20 Android 9 stress: in-process View focus inspection, real D-pad input.
 *
 * Android 9's external `uiautomator dump` intermittently fails with "null root
 * node" / "could not get idle state" on animations. That is an accessibility
 * collector failure, not evidence that focus was lost. This runner uses the
 * Activity's actual focused View through runOnMainSync instead.
 *
 * Install/run ONLY on the verified synthetic com.lumora.debug ranchu emulator.
 * It refuses media Play: OK is sent only from a focused QA Movie poster and the
 * detail page's focused Play action is always left with Back.
 *
 * adb shell am instrument -w -e durationSeconds 20 \
 *   com.lumora.debug.test/com.lumora.qa.Issue20ViewStressInstrumentation
 */
class Issue20ViewStressInstrumentation : Instrumentation() {
    private var options = Bundle()

    private data class Focus(val kind: String, val title: String? = null)
    private var keyCount = 0

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        options = arguments ?: Bundle()
        start()
    }

    override fun onStart() {
        super.onStart()
        val result = Bundle()
        var resultCode = Activity.RESULT_CANCELED
        try {
            val mode = options.getString("testMode", "navigation")
            if (mode == "migrationbackup") {
                result.putString("summary", Issue41HistoricalBackupProbe.run(this))
                resultCode = Activity.RESULT_OK
                return
            }
            if (mode == "jsplugins") {
                val run = org.junit.runner.JUnitCore.runClasses(
                    com.lumora.plugin.js.JsPluginEngineTest::class.java,
                    com.lumora.plugin.js.HostExceptionPropagationTest::class.java
                )
                val failures = run.failures.joinToString("; ") { "${it.testHeader}: ${it.message}" }
                result.putString("summary", "ran=${run.runCount} skipped=${run.ignoreCount} failed=${run.failureCount} $failures")
                if (run.wasSuccessful()) resultCode = Activity.RESULT_OK
                return
            }
            check(mode == "navigation" || mode == "backup" || mode in FOCUS_MODES) { "Unsupported testMode: $mode" }
            val expectedPackage = if (mode == "catalogsourcefree") "com.lumora.catalogqa" else if (mode == "backup" || mode == "empty") "com.lumora.qa" else "com.lumora.debug"
            check(targetContext.packageName == expectedPackage) {
                "Unsafe target: expected isolated package $expectedPackage"
            }
            check(Build.VERSION.SDK_INT == 28 && Build.HARDWARE == "ranchu") {
                "Unsafe device: requires the Android 9 ranchu emulator"
            }
            // QA probes share the runner declared in the corresponding test APK.
            // Backup mode can run only against the separate com.lumora.qa app sandbox.
            if (mode == "backup") {
                val summary = Issue20BackupRestoreProbe.run(this)
                Log.i(TAG, summary)
                result.putString("summary", summary)
                resultCode = Activity.RESULT_OK
                return
            }
            val seconds = options.getString("durationSeconds", "20").toIntOrNull()
            require(seconds != null && seconds in 10..3600) {
                "durationSeconds must be between 10 and 3600"
            }

            val intent = Intent(Intent.ACTION_MAIN).apply {
                setClassName(targetContext.packageName, "com.lumora.MainActivity")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            val activity = startActivitySync(intent)
            if (mode in FOCUS_MODES) {
                val summary = if (mode == "topheader") UnifiedTopHeaderAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "navigationchrome") Issue42NavigationChromeProbe.run(
                    this, activity as com.lumora.MainActivity, options.getString("navCase", "order")
                )
                else if (mode == "liveshelfreturn") Issue42LiveShelfReturnProbe.run(
                    this, activity as com.lumora.MainActivity, options.getString("liveReturn", "shelf")
                )
                else if (mode == "issue49subtitle") Issue49SubtitlePlaybackAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "issue48real") Issue48RealSportsAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "issue48sports") Issue48SportsAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "issue47search" || mode == "issue47controlled") Issue47SearchAudit.run(this, activity as com.lumora.MainActivity, mode == "issue47search")
                else if (mode == "realsession") RealSessionAudit.run(this, activity as com.lumora.MainActivity, options)
                else if (mode == "versiondots") PlayerVersionDotsAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "realplaybackstress") RealEmulatorPlaybackStressAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "focusprobe") FocusProbeAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "nativelifecycle") NativeDiscoveryLifecycleAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "realliveplayback") RealLivePlaybackAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "liveaudit") LiveStreamHealthAudit.run(this, activity as com.lumora.MainActivity, options)
                else if (mode == "privateimport" || mode == "privateverify")
                    PrivateMediaImportAudit.run(activity as com.lumora.MainActivity, mode == "privateimport")
                else if (mode == "privateprobe") PrivateMediaImportAudit.probe(activity as com.lumora.MainActivity)
                else if (mode == "catalogonline") CatalogOnlineProbe.run(activity as com.lumora.MainActivity)
                else if (mode == "catalogvertical") CatalogVerticalRoundTripAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "liveshelfgrid") LiveCategorySeeAllAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "livetabselector") LiveTabSelectorAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "liveallcategories") LiveAllCategoriesNavigationAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "livepartialrow") LivePartialLastRowAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "liveworking") LiveWorkingChannelsDiscoveryAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "knownmultiview") KnownWorkingLiveMultiviewAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "searchreturn") SearchReturnStressAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "searchwatchreturn") SearchWatchReturnAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "paramountprobe") ParamountLiveSearchProbe.run(this, activity as com.lumora.MainActivity)
                else if (mode == "paramountadjacent") ParamountAdjacentSearchAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "uninterruptedqa") UninterruptedPublicQaAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "resumeonback") ResumePromptBackAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "searchedges") SearchEdgeFlowsAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "seriesrowplayback") SeriesRowToPlayerAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "seriesmasslive") SeriesMassLiveUiAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "seriesui") SeriesSeasonsUiAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "seriesplayback") SeriesEpisodePlaybackAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "unifiedsearch") UnifiedSearchAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "sourcepreflight") SourcePreflightAudit.run(activity as com.lumora.MainActivity)
                else if (mode == "moviehealthplayback")
                    VerifiedMoviePlaybackAudit.run(this, activity as com.lumora.MainActivity)
                else if (mode == "sourcehealth") SourceHealthAudit.run(activity as com.lumora.MainActivity)
                else if (mode == "catalogintegration") CatalogDiscoveryAudit(this, activity as com.lumora.MainActivity).runIntegration()
                    else if (mode == "catalogplayback") CatalogDiscoveryAudit(this, activity as com.lumora.MainActivity).runPlayback()
                    else if (mode == "catalogsourcefree") CatalogDiscoveryAudit(this, activity as com.lumora.MainActivity).runSourceFree()
                    else if (mode == "catalogcontrols") CatalogDiscoveryAudit(this, activity as com.lumora.MainActivity).runControls()
                    else if (mode == "catalog") CatalogDiscoveryAudit(this, activity as com.lumora.MainActivity).run(seconds)
                    else if (mode == "home") Issue20HomeFocusAudit.run(this, activity)
                    else if (mode == "live") Issue20LiveFocusAudit.run(this, activity)
                    else if (mode == "tls") Issue20TlsAudit.run(this)
                    else Issue20ExperienceAudit(this, activity as com.lumora.MainActivity).run(mode)
                Log.i(TAG, summary)
                result.putString("summary", summary)
                resultCode = Activity.RESULT_OK
                return
            }
            navigateToSyntheticMovie(activity)
            val started = SystemClock.elapsedRealtime()
            val deadline = started + seconds * 1000L
            var cycles = 0
            var minPss = Int.MAX_VALUE
            var maxPss = 0
            var lastReport = started - 45_000L
            val expectedTitle = awaitFocus(activity, "movie", null, 5_000).title

            Log.i(TAG, "START durationSeconds=$seconds movie=$expectedTitle")
            while (SystemClock.elapsedRealtime() < deadline) {
                val before = awaitFocus(activity, "movie", expectedTitle, 2_500)
                check(before.title?.startsWith("QA Movie ") == true)
                press(KeyEvent.KEYCODE_DPAD_CENTER)
                awaitFocus(activity, "detail", null, 3_000)

                // Back returns to the exact same title; never invoke detail Play.
                press(KeyEvent.KEYCODE_BACK)
                awaitFocus(activity, "movie", expectedTitle, 3_000)
                press(KeyEvent.KEYCODE_DPAD_RIGHT)
                press(KeyEvent.KEYCODE_DPAD_LEFT)
                if ((cycles + 1) % 5 == 0) {
                    press(KeyEvent.KEYCODE_DPAD_UP)
                    press(KeyEvent.KEYCODE_DPAD_DOWN)
                }
                cycles++

                val now = SystemClock.elapsedRealtime()
                if (now - lastReport >= 45_000L) {
                    lastReport = now
                    val mem = Debug.MemoryInfo()
                    Debug.getMemoryInfo(mem)
                    minPss = minOf(minPss, mem.totalPss)
                    maxPss = maxOf(maxPss, mem.totalPss)
                    Log.i(TAG, "PROGRESS seconds=${(now - started) / 1000} " +
                        "cycles=$cycles keys=$keyCount pssKb=${mem.totalPss}")
                }
            }
            val summary = "PASS durationSeconds=$seconds cycles=$cycles keys=$keyCount " +
                "minPssKb=$minPss maxPssKb=$maxPss"
            Log.i(TAG, summary)
            result.putString("summary", summary)
            resultCode = Activity.RESULT_OK
        } catch (failure: Throwable) {
            val message = "FAIL navigationKeys=$keyCount: ${failure.message ?: failure.javaClass.simpleName}"
            Log.e(TAG, message, failure)
            result.putString("summary", message)
        } finally {
            finish(resultCode, result)
        }
    }

    private fun navigateToSyntheticMovie(activity: Activity) {
        // Cold-start Live card -> top nav -> Movies -> first movie poster.
        // The initial DOWN is guarded: it only handles a root with no useful focus.
        if (snapshot(activity).kind != "live") {
            press(KeyEvent.KEYCODE_DPAD_DOWN)
        }
        awaitFocus(activity, "live", null, 15_000)
        for (key in intArrayOf(
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_DPAD_DOWN,
        )) press(key)
        awaitFocus(activity, "movie", null, 8_000)
    }

    private fun press(key: Int) {
        sendKeyDownUpSync(key)
        keyCount++
        // Let RecyclerView commit focus and layout without waiting for global
        // UiAutomation "idle", which can never arrive while animations run.
        Thread.sleep(160)
    }

    private fun awaitFocus(
        activity: Activity,
        expectedKind: String,
        expectedTitle: String?,
        timeoutMs: Long,
    ): Focus {
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        var last = Focus("none")
        do {
            last = snapshot(activity)
            if (last.kind == expectedKind &&
                (expectedTitle == null || last.title == expectedTitle)
            ) return last
            Thread.sleep(100)
        } while (SystemClock.elapsedRealtime() < deadline)
        error("Expected $expectedKind/$expectedTitle, got ${last.kind}/${last.title}")
    }

    private fun snapshot(activity: Activity): Focus {
        val result = AtomicReference(Focus("none"))
        runOnMainSync {
            val focused = activity.window.decorView.findFocus()
            val title = findSyntheticTitle(focused)
            val kind = when {
                focused?.id == R.id.detailPlayButton -> "detail"
                focused?.isClickable == true && title?.startsWith("QA Movie ") == true -> "movie"
                focused?.isClickable == true && title?.startsWith("QA Live Channel ") == true -> "live"
                else -> "other"
            }
            result.set(Focus(kind, title))
        }
        return result.get()
    }

    private fun findSyntheticTitle(view: View?): String? {
        if (view is TextView) {
            val title = view.text?.toString().orEmpty()
            if (title.startsWith("QA Movie ") || title.startsWith("QA Live Channel ")) {
                return title
            }
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                findSyntheticTitle(view.getChildAt(index))?.let { return it }
            }
        }
        return null
    }

    companion object {
        private const val TAG = "Issue20ViewStress"
        private val FOCUS_MODES = setOf(
            "issue47search", "issue47controlled",
            "issue48real", "issue48sports",
            "issue49subtitle", "realsession",
            "liveshelfreturn",
            "navigationchrome",
            "topheader", "privateimport", "privateverify", "privateprobe", "catalogonline", "catalogvertical", "liveshelfgrid", "livetabselector", "liveallcategories", "livepartialrow", "liveaudit", "versiondots", "focusprobe", "nativelifecycle", "realliveplayback", "liveworking", "knownmultiview", "searchreturn", "searchwatchreturn", "paramountprobe", "paramountadjacent", "uninterruptedqa", "resumeonback", "searchedges", "realplaybackstress", "seriesrowplayback", "seriesmasslive", "seriesui", "seriesplayback", "unifiedsearch", "sourcepreflight", "moviehealthplayback", "sourcehealth", "catalogintegration", "catalogplayback", "catalogsourcefree", "catalogcontrols", "catalog", "home", "live", "movies", "series", "search", "earlysearch",
            "playback", "playercontrols", "playertracks", "playerstress", "lifecycle", "settings", "secondary", "empty", "tls", "captionlayout", "largevod", "largelive",
        )
    }
}
