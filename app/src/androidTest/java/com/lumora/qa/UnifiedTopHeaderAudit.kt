package com.lumora.qa

import android.app.Instrumentation
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import com.lumora.MainActivity
import com.lumora.catalog.CatalogKind
import com.lumora.catalog.ui.CatalogTopBar
import com.lumora.showNativeDiscovery
import java.io.File
import java.io.FileOutputStream

/**
 * Real Android TV UI audit. Navigate the shared top bar, compare geometry
 * and focus across Home -> Live TV -> Movies -> Series -> Live TV.
 */
internal object UnifiedTopHeaderAudit {
    fun run(ins: Instrumentation, activity: MainActivity): String {
        fun <T> main(action: () -> T): T = ins.onMainThread(action)
        fun waitFor(label: String, timeout: Long = 15_000, predicate: () -> Boolean) {
            val end = SystemClock.elapsedRealtime() + timeout
            while (SystemClock.elapsedRealtime() < end) {
                if (predicate()) return
                SystemClock.sleep(150)
            }
            val diagnostics = main {
                "activeTab=${activity.activeTab} liveHeaderShown=${activity.liveCatalogTopBar?.isShown} " +
                    "liveHeaderSelected=${activity.liveCatalogTopBar?.navButtons?.getOrNull(1)?.isSelected} " +
                    "catalogShown=${activity.catalogBrowser?.isShown} legacyRailShown=${activity.binding.navRail.isShown} " +
                    "contentShown=${activity.binding.contentRow.isShown} shelvesShown=${activity.binding.liveShelves.isShown} " +
                    "channels=${activity.liveChannels.size} loading=${activity.providerLoadJob?.isActive} " +
                    "dialogWindowFocus=${activity.hasWindowFocus()}"
            }
            error("Failed to reach $label: $diagnostics")
        }
        fun native(): CatalogTopBar {
            val b = activity.catalogBrowser ?: error("No native browser")
            return (0 until b.childCount).map { b.getChildAt(it) }
                .filterIsInstance<CatalogTopBar>().single()
        }
        fun location(bar: CatalogTopBar): List<Int> = main {
            val coords = IntArray(2)
            bar.getLocationOnScreen(coords)
            listOf(coords[0], coords[1], bar.width, bar.height)
        }
        fun capture(name: String) {
            val image = ins.uiAutomation.takeScreenshot() ?: error("Screenshot unavailable")
            val dest = File(activity.getExternalFilesDir(null), "qa-shared-topbar")
            dest.mkdirs()
            FileOutputStream(File(dest, "$name.png")).use {
                image.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            image.recycle()
        }
        fun activate(header: CatalogTopBar, destination: Int) {
            main { check(header.navButtons[destination].requestFocus()) }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
        }
        main { activity.showNativeDiscovery(null) }
        waitFor("native Home") { main {
            activity.catalogBrowser?.isShown == true && native().navButtons[0].isSelected
        }}
        val nativeHeader = main { native() }
        check(main { nativeHeader.navButtons.size == CatalogTopBar.SETTINGS + 1 && nativeHeader.isShown })
        capture("01-native-home")
        val originalGeometry = location(nativeHeader)

        activate(nativeHeader, CatalogTopBar.LIVE)
        waitFor("shared Live TV header") { main {
            activity.liveCatalogTopBar?.isShown == true &&
                activity.liveCatalogTopBar?.navButtons?.get(1)?.isSelected == true &&
                activity.catalogBrowser?.visibility == View.GONE &&
                activity.binding.navRail.visibility == View.GONE
        }}
        waitFor("actual Live TV content", 45_000) { main {
            activity.binding.contentRow.isShown &&
                (activity.binding.liveShelves.isShown || activity.binding.liveGuideColumn.isShown)
        }}
        val liveHeader = main { activity.liveCatalogTopBar ?: error("Live header missing") }
        check(nativeHeader !== liveHeader)
        check(liveHeader::class == nativeHeader::class)
        check(main { liveHeader.navButtons.size == nativeHeader.navButtons.size })
        val liveGeometry = location(liveHeader)
        check(originalGeometry == liveGeometry) {
            "Header moved/resized between Home and Live: $originalGeometry vs $liveGeometry"
        }
        capture("02-live-tv")

        activate(liveHeader, CatalogTopBar.MOVIES)
        waitFor("native Movies") { main {
            activity.catalogBrowser?.isShown == true &&
                nativeHeader.navButtons[CatalogTopBar.MOVIES].isSelected &&
                liveHeader.visibility == View.GONE
        }}
        capture("03-movies")

        activate(nativeHeader, CatalogTopBar.SERIES)
        waitFor("native Series") { main {
            activity.catalogBrowser?.isShown == true &&
                nativeHeader.navButtons[CatalogTopBar.SERIES].isSelected
        }}
        capture("04-series")

        activate(nativeHeader, CatalogTopBar.LIVE)
        waitFor("return to Live") { main {
            liveHeader.isShown && liveHeader.navButtons[1].isSelected &&
                activity.catalogBrowser?.visibility == View.GONE
        }}
        waitFor("actual Live TV content after return", 45_000) { main {
            activity.binding.contentRow.isShown &&
                (activity.binding.liveShelves.isShown || activity.binding.liveGuideColumn.isShown)
        }}
        check(location(liveHeader) == originalGeometry)
        capture("05-live-return")

        activate(liveHeader, CatalogTopBar.SPORTS)
        waitFor("Sports with shared catalog header") { main {
            liveHeader.isShown && activity.sportsScreen?.isShown == true &&
                liveHeader.navButtons[CatalogTopBar.SPORTS].isSelected &&
                activity.binding.navRail.visibility == View.GONE
        }}
        capture("06-sports")
        activate(liveHeader, CatalogTopBar.HOME)
        waitFor("Home after Sports") { main {
            activity.catalogBrowser?.isShown == true &&
                nativeHeader.navButtons[0].isSelected && liveHeader.visibility == View.GONE
        }}
        return "PASS sharedTopHeader=true routes=HomeLiveMoviesSeriesLiveSportsHome " +
            "sameClass=true sameGeometry=true sameButtonCount=true " +
            "liveContentVisible=true sportsHeaderAligned=true " +
            "noSimultaneousHeaders=true oldNavigationHidden=true screenshots=6"
    }
}
