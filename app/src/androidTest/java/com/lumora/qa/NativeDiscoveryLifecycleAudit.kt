package com.lumora.qa

import android.accessibilityservice.AccessibilityService
import android.app.Instrumentation
import android.os.Debug
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import com.lumora.MainActivity
import com.lumora.catalog.ui.CatalogTopBar
import com.lumora.selectHome
import com.lumora.usesNativeDiscovery

/** Real native catalog UI and Android launcher lifecycle; emulator-only, read-only. */
internal object NativeDiscoveryLifecycleAudit {
    fun run(ins: Instrumentation, activity: MainActivity): String {
        check(activity.usesNativeDiscovery()) { "TV native catalog required" }
        fun <T> main(action: () -> T): T = ins.onMainThread(action)
        fun await(label: String, duration: Long = 15_000L, predicate: () -> Boolean) {
            val stop = SystemClock.elapsedRealtime() + duration
            while (SystemClock.elapsedRealtime() < stop) {
                if (main(predicate)) return
                SystemClock.sleep(120)
            }
            error("$label: nativeVisible=${main{activity.catalogBrowser?.isShown}} " +
                "focused=${main{activity.window.decorView.findFocus()?.javaClass?.simpleName}} " +
                "activeTab=${main{activity.activeTab}} showingHome=${main{activity.showingHome}}")
        }
        main { activity.selectHome() }
        await("native Home visible") { activity.catalogBrowser?.isShown == true && activity.showingHome }
        val browser = main { activity.catalogBrowser ?: error("No native catalog") }
        val bar = main {
            (0 until browser.childCount).map { browser.getChildAt(it) }
                .filterIsInstance<CatalogTopBar>().single()
        }
        val buttons = bar.navButtons
        check(buttons.size == 7)
        fun key(code: Int) { ins.sendKeyDownUpSync(code); SystemClock.sleep(140) }
        await("Home focused") {
            buttons[0].isShown && buttons[0].isSelected && buttons[0].hasFocus()
        }
        // Walk with D-pad, not a direct route call, to find where focus actually lands.
        key(KeyEvent.KEYCODE_DPAD_RIGHT)
        await("Live tab focused") { buttons[1].hasFocus() }
        key(KeyEvent.KEYCODE_DPAD_RIGHT)
        await("Movies tab focused") { buttons[2].hasFocus() }
        key(KeyEvent.KEYCODE_DPAD_CENTER)
        await("Movies route") {
            activity.activeTab == 2 && browser.isShown && buttons[2].isSelected &&
                activity.window.decorView.findFocus()?.isShown == true
        }
        key(KeyEvent.KEYCODE_DPAD_RIGHT)
        await("Series tab focused") { buttons[3].hasFocus() }
        key(KeyEvent.KEYCODE_DPAD_CENTER)
        await("Series route") {
            activity.activeTab == 1 && browser.isShown && buttons[3].isSelected &&
                activity.window.decorView.findFocus()?.isShown == true
        }
        key(KeyEvent.KEYCODE_BACK)
        await("Series Back returns native Home") {
            activity.showingHome && browser.isShown && buttons[0].isSelected &&
                activity.window.decorView.findFocus()?.isShown == true
        }
        val memory = mutableListOf<Long>()
        repeat(3) { cycle ->
            check(ins.uiAutomation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)) {
                "Emulator HOME was rejected"
            }
            await("background cycle=$cycle") { !activity.hasWindowFocus() }
            val resume = activity.packageManager.getLaunchIntentForPackage(activity.packageName)!!
                .apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                        android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
            ins.targetContext.startActivity(resume)
            await("native focus restored cycle=$cycle") {
                activity.hasWindowFocus() && browser.isShown &&
                    activity.window.decorView.findFocus()?.isShown == true
            }
            memory += Debug.getPss()
        }
        return "PASS nativeCatalogHomeMoviesSeries=true DpadNavigation=true " +
            "SeriesBackHome=true launcherHomeResume=3 noHiddenFocus=true pssKb=$memory"
    }
}
