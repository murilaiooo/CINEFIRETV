package com.lumora.qa

import com.lumora.catalog.ui.CatalogTopBar

import android.app.Instrumentation
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.widget.TextView
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.leaveNativeDiscovery
import com.lumora.selectHome
import com.lumora.selectTab

/** Checks the original Live TV dropdown, not an extra top-level Multiview tab. */
internal object LiveTabSelectorAudit {
    private fun <T> ui(inst: Instrumentation, action: () -> T): T = inst.onMainThread(action)
    private fun press(inst: Instrumentation, key: Int) {
        inst.sendKeyDownUpSync(key)
        SystemClock.sleep(120)
    }
    private fun waitFor(label: String, timeout: Long = 35_000, ready: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + timeout
        while (SystemClock.elapsedRealtime() < end) {
            if (ready()) return
            SystemClock.sleep(100)
        }
        error("Timed out waiting for " + label)
    }
    fun run(inst: Instrumentation, activity: MainActivity): String {
        ui(inst) { activity.selectHome() }
        waitFor("Live provider loaded", 60_000) {
            ui(inst) { activity.liveChannels.isNotEmpty() &&
                activity.providerLoadJob?.isActive != true }
        }
        ui(inst) { activity.leaveNativeDiscovery(); activity.selectTab(0) }
        waitFor("Live top navigation") {
            ui(inst) { activity.liveCatalogTopBar?.isShown == true }
        }
        val header = ui(inst) { activity.liveCatalogTopBar!! }
        val live = ui(inst) { header.navButtons[1] as TextView }
        val showChoice = ui(inst) { live.text.toString() }
        check(ui(inst) { live.compoundDrawablesRelative[2] != null }) { "Live selector missing arrow: $showChoice" }
        check(ui(inst) { header.navButtons.size == com.lumora.catalog.ui.CatalogTopBar.SETTINGS + 1 }) {
            "Multiview must be part of the existing selection, not a separate tab"
        }
        ui(inst) { check(live.requestFocus()) }
        press(inst, KeyEvent.KEYCODE_DPAD_CENTER)
        waitFor("Live TV selection opened") { ui(inst) {
            activity.liveTabMenu?.isShowing == true
        }}
        val option = ui(inst) {
            activity.liveTabMenu!!.contentView.findViewById<View>(R.id.liveMenuMultiview)
        }
        check(ui(inst) { option.isShown && option.isFocusable }) {
            "Multiview option not shown in Live TV menu"
        }
        check(ui(inst) {
            activity.liveTabMenu!!.contentView.findViewById<View>(R.id.liveMenuLive).isShown
        })
        press(inst, KeyEvent.KEYCODE_DPAD_UP)
        press(inst, KeyEvent.KEYCODE_DPAD_DOWN)
        check(ui(inst) { activity.liveTabMenu?.isShowing == true }) {
            "Live dropdown lost focus/window during D-pad navigation"
        }
        press(inst, KeyEvent.KEYCODE_BACK)
        waitFor("Live dropdown closed") { ui(inst) {
            activity.liveTabMenu?.isShowing != true
        }}
        check(ui(inst) { activity.activeTab == 0 && !activity.showingHome })
        return "PASS Live TV selection has Multiview in dropdown, " +
            "7 original tabs, chevron shown, D-pad UP/DOWN/BACK works"
    }
}
