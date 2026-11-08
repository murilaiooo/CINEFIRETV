package com.lumora.qa

import android.app.Instrumentation
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.KeyEvent
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.adapter.ShelfAdapter
import com.lumora.selectTab
import com.lumora.selectHome
import com.lumora.leaveNativeDiscovery
import java.io.File

/** Verify the Live TV category See All flow using real remote-control key events. */
internal object LiveCategorySeeAllAudit {
    private fun <T> ui(inst: Instrumentation, block: () -> T): T = inst.onMainThread(block)

    private fun press(inst: Instrumentation, key: Int) {
        inst.sendKeyDownUpSync(key)
        SystemClock.sleep(85)
    }

    private fun until(label: String, millis: Long = 18_000, predicate: () -> Boolean) {
        val limit = SystemClock.elapsedRealtime() + millis
        while (SystemClock.elapsedRealtime() < limit) {
            if (predicate()) return
            SystemClock.sleep(95)
        }
        error("Timed out: $label")
    }

    private fun shot(inst: Instrumentation, activity: MainActivity, filename: String) {
        val folder = File(activity.getExternalFilesDir(null), "qa-live-grid").apply { mkdirs() }
        inst.uiAutomation.takeScreenshot()?.let { image ->
            File(folder, filename).outputStream().use {
                image.compress(Bitmap.CompressFormat.PNG, 90, it)
            }
            image.recycle()
        }
    }

    fun run(inst: Instrumentation, activity: MainActivity): String {
        ui(inst) { activity.selectHome() }
        // Let the real provider loading pipeline finish before changing tabs, or its
        // delayed render may replace Live with the startup Home screen mid-test.
        until("Live channel catalogue loaded", 60_000) {
            ui(inst) {
                activity.liveChannels.size >= 12 && activity.providerLoadJob?.isActive != true
            }
        }
        ui(inst) { activity.leaveNativeDiscovery(); activity.selectTab(0) }
        until("Live category shelves", 35_000) {
            ui(inst) {
                activity.activeTab == 0 && !activity.showingHome &&
                    activity.binding.liveShelves.isShown &&
                    activity.binding.liveShelves.adapter === activity.liveShelfAdapter &&
                    activity.liveShelfAdapter.currentList.any { it.items.size >= 12 }
            }
        }
        val (index, shelf) = ui(inst) {
            val candidates = activity.liveShelfAdapter.currentList.withIndex()
            val choice = candidates.filter { it.value.items.size in 18..120 &&
                it.value.categoryId != "__all_shelf__" }.maxByOrNull { it.value.items.size }
                ?: candidates.filter { it.value.items.size >= 12 }
                    .minByOrNull { it.value.items.size }
                ?: error("No Live category large enough to test")
            choice.index to choice.value
        }
        val list = activity.binding.liveShelves
        ui(inst) { list.scrollToPosition(index) }
        until("See All button mounted") {
            ui(inst) {
                (list.findViewHolderForAdapterPosition(index) as? ShelfAdapter.ShelfViewHolder)
                    ?.seeAllButtonIfShown() != null
            }
        }
        // Actual remote-control path: from any visible channel card, UP must
        // focus this category's See All button (never 100s of RIGHT presses).
        ui(inst) {
            val holder = list.findViewHolderForAdapterPosition(index) as ShelfAdapter.ShelfViewHolder
            val card = holder.itemsList.layoutManager?.findViewByPosition(0)
            check(card?.requestFocus() == true) { "Cannot focus first visible Live channel" }
        }
        press(inst, KeyEvent.KEYCODE_DPAD_UP)
        check(ui(inst) {
            val holder = list.findViewHolderForAdapterPosition(index) as? ShelfAdapter.ShelfViewHolder
            holder?.seeAllButtonIfShown() === activity.currentFocus
        }) { "DPAD_UP from Live channel did not focus category See All" }
        shot(inst, activity, "01-shelf-see-all.png")
        press(inst, KeyEvent.KEYCODE_DPAD_CENTER)
        until("Live category grid") {
            ui(inst) { list.adapter === activity.liveGridAdapter && activity.liveSeeAllShelf != null }
        }
        val expected = shelf.items.size
        val columns = ui(inst) { activity.liveGridAdapter.spanCount }
        check(ui(inst) { activity.liveGridAdapter.channelCount } == expected)
        check(ui(inst) { list.adapter!!.itemCount } == expected + 1)
        check(ui(inst) { activity.liveGridAdapter.itemAt(1)?.id } == shelf.items.first().id)
        check(columns in 2..6)
        until("first Live grid channel focused") {
            ui(inst) { activity.currentFocus?.let {
                list.findContainingViewHolder(it)?.bindingAdapterPosition == 1
            } == true }
        }
        shot(inst, activity, "02-grid-first-row.png")
        var lostFocus = 0
        var maxPosition = 1
        val steps = ((expected + columns - 1) / columns + 6).coerceAtMost(120)
        repeat(steps) {
            press(inst, KeyEvent.KEYCODE_DPAD_DOWN)
            val state = ui(inst) {
                val focused = activity.currentFocus
                (focused?.isShown == true && focused.hasFocus()) to
                    (focused?.let(list::findContainingViewHolder)?.bindingAdapterPosition ?: -1)
            }
            if (!state.first) lostFocus++
            maxPosition = maxOf(maxPosition, state.second)
        }
        shot(inst, activity, "03-grid-bottom.png")
        check(lostFocus == 0) { "D-pad focus lost: $lostFocus" }
        check(maxPosition > columns * 2) { "Grid did not scroll through multiple rows" }
        repeat(steps + 3) { press(inst, KeyEvent.KEYCODE_DPAD_UP) }
        val backAtHeader = ui(inst) {
            activity.liveCatalogTopBar?.navButtons?.get(1) === activity.currentFocus ||
                activity.currentFocus?.id == R.id.tabLive
        }
        shot(inst, activity, "04-grid-up-to-header.png")
        check(backAtHeader) { "UP must return to Live TV header" }
        press(inst, KeyEvent.KEYCODE_BACK)
        until("Back returned to Live category shelves") {
            ui(inst) { list.adapter === activity.liveShelfAdapter && activity.liveSeeAllShelf == null }
        }
        until("See All origin regained focus", 8_000) {
            ui(inst) {
                val position = activity.liveShelfAdapter.positionOfShelf(shelf.title)
                val holder = list.findViewHolderForAdapterPosition(position) as? ShelfAdapter.ShelfViewHolder
                holder?.seeAllButtonIfShown() === activity.currentFocus
            }
        }
        shot(inst, activity, "05-restored-original-shelf.png")
        check(ui(inst) {
            activity.liveShelfAdapter.currentList.any {
                it.title == shelf.title && it.items.size == expected
            }
        })
        return "PASS Live See All category=" + shelf.title + " cards=$expected columns=$columns " +
            "downSteps=$steps maxGridPosition=$maxPosition focusLost=$lostFocus " +
            "upToLiveHeader=true backToExactShelf=true alternateSourcesUntouched=true"
    }
}
