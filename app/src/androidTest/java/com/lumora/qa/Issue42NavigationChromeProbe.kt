package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.view.KeyEvent
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.catalog.CatalogKind
import com.lumora.catalog.ui.CatalogTopBar
import com.lumora.showNativeDiscovery

internal object Issue42NavigationChromeProbe {
    fun run(instrumentation: Instrumentation, activity: MainActivity, case: String): String {
        fun <T> main(action: () -> T): T = instrumentation.onMainThread(action)
        fun press(key: Int) = instrumentation.sendKeyDownUpSync(key)
        fun await(label: String, predicate: () -> Boolean) {
            val deadline = SystemClock.uptimeMillis() + 5_000L
            while (SystemClock.uptimeMillis() < deadline) {
                if (main(predicate)) return
                SystemClock.sleep(50)
            }
            error(label)
        }

        main { activity.showNativeDiscovery(CatalogKind.SERIES) }
        val header = main {
            val catalog = checkNotNull(activity.catalogBrowser)
            (0 until catalog.childCount).map(catalog::getChildAt).filterIsInstance<CatalogTopBar>().single()
        }
        await("Series header never became visible") { header.isShown }
        when (case) {
            "order" -> {
                main {
                    header.setSportsAvailable(true)
                    header.focus(CatalogTopBar.HOME)
                }
                await("Home tab never received focus") { header.navButtons[CatalogTopBar.HOME].hasFocus() }
                for (label in listOf(R.string.catalog_live, R.string.catalog_movies,
                    R.string.catalog_series, R.string.tab_sports, R.string.catalog_search, R.string.catalog_settings)) {
                    press(KeyEvent.KEYCODE_DPAD_RIGHT)
                    check(main { activity.currentFocus?.contentDescription == activity.getString(label) }) {
                        "Wrong remote order at ${activity.resources.getResourceEntryName(label)}"
                    }
                }
            }
            "search" -> {
                val search = main { header.navButtons[CatalogTopBar.SEARCH] }
                main { header.focus(CatalogTopBar.SEARCH) }
                await("Search action never received focus") { search.hasFocus() }
                press(KeyEvent.KEYCODE_DPAD_CENTER)
                await("Search overlay never opened") { activity.activeSearchOverlay != null }
                press(KeyEvent.KEYCODE_BACK)
                await("Back failed to return to the Search action on Series") {
                    activity.activeSearchOverlay == null && search.hasFocus() &&
                        header.navButtons[CatalogTopBar.SERIES].isSelected
                }
                press(KeyEvent.KEYCODE_DPAD_RIGHT)
                await("Settings was unreachable from the restored Search action") {
                    header.navButtons[CatalogTopBar.SETTINGS].hasFocus()
                }
            }
            "settings" -> {
                val settings = main { header.navButtons[CatalogTopBar.SETTINGS] }
                main { header.focus(CatalogTopBar.SETTINGS) }
                await("Settings action never received focus") { settings.hasFocus() }
                press(KeyEvent.KEYCODE_DPAD_CENTER)
                await("Settings overlay never opened") { activity.activeSettingsOverlay != null }
                press(KeyEvent.KEYCODE_BACK)
                await("Back failed to return to the Settings action on Series") {
                    activity.activeSettingsOverlay == null && settings.hasFocus() &&
                        header.navButtons[CatalogTopBar.SERIES].isSelected
                }
            }
            else -> error("Unsupported navigation case")
        }
        return "PASS navigationchrome case=$case"
    }
}
