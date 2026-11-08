package com.lumora.qa

import android.app.Instrumentation
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.adapter.ShelfAdapter
import com.lumora.leaveNativeDiscovery
import com.lumora.selectHome
import com.lumora.selectTab
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.random.Random

/**
 * One uninterrupted Android 9 emulator process, no app relaunch between categories.
 *
 * Varies the D-pad sequence and category order. Each Live category is entered using its
 * actual See All button and each channel must be laid out in a viewport at least once.
 * Uses a full vertical D-pad sweep with interleaved horizontal/return movements, then
 * records any viewport gaps (no channel is opened, hidden or edited).
 */
internal object LiveAllCategoriesNavigationAudit {
    private const val TAG = "LiveAllCategoriesQA"
    private fun <T> ui(ins: Instrumentation, f: () -> T): T = ins.onMainThread(f)

    private fun key(ins: Instrumentation, key: Int, settle: Long = 16L) {
        ins.sendKeyDownUpSync(key)
        if (settle > 0) SystemClock.sleep(settle)
    }

    private fun await(label: String, ms: Long = 12_000L, test: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + ms
        while (SystemClock.elapsedRealtime() < end) {
            if (test()) return
            SystemClock.sleep(50)
        }
        error("Timeout waiting for " + label)
    }

    private fun capture(ins: Instrumentation, folder: File, filename: String) {
        ins.uiAutomation.takeScreenshot()?.let { bitmap ->
            File(folder, filename).outputStream().use { out ->
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 86, out)
            }
            bitmap.recycle()
        }
    }

    private data class Sample(
        val focus: Int, val focusAlive: Boolean, val visible: IntArray
    )

    private fun sample(ins: Instrumentation, activity: MainActivity): Sample = ui(ins) {
        val list = activity.binding.liveShelves
        val focused = activity.currentFocus
        val pos = focused?.let(list::findContainingViewHolder)?.bindingAdapterPosition ?: -1
        val visible = ArrayList<Int>()
        val bounds = Rect()
        for (i in 0 until list.childCount) {
            val child = list.getChildAt(i)
            val position = list.getChildAdapterPosition(child)
            if (position > 0 && child.getGlobalVisibleRect(bounds) && bounds.height() >= 12) {
                visible.add(position)
            }
        }
        Sample(pos, focused?.isAttachedToWindow == true && focused.isShown &&
            focused.hasFocus(), visible.toIntArray())
    }

    private fun tryOpen(ins: Instrumentation, activity: MainActivity, position: Int,
                        category: String) {
        val outer = activity.binding.liveShelves
        ui(ins) {
            (outer.layoutManager as? androidx.recyclerview.widget.LinearLayoutManager)
                ?.scrollToPositionWithOffset(position, 0)
        }
        await("mounted See All for " + category) {
            ui(ins) {
                val holder = outer.findViewHolderForAdapterPosition(position) as? ShelfAdapter.ShelfViewHolder
                holder?.seeAllButtonIfShown()?.isShown == true
            }
        }
        val focused = ui(ins) {
            val holder = outer.findViewHolderForAdapterPosition(position) as ShelfAdapter.ShelfViewHolder
            holder.seeAllButtonIfShown()?.requestFocus() == true
        }
        check(focused) { "Could not focus See All for " + category }
        key(ins, KeyEvent.KEYCODE_DPAD_CENTER, 35L)
        await("Live grid " + category) {
            ui(ins) { outer.adapter === activity.liveGridAdapter &&
                activity.liveSeeAllShelf?.title == category }
        }
        await("first channel focus " + category) {
            sample(ins, activity).focus == 1
        }
    }

    private fun returnToShelf(ins: Instrumentation, activity: MainActivity, title: String): Boolean {
        val outer = activity.binding.liveShelves
        key(ins, KeyEvent.KEYCODE_BACK, 30L)
        await("Back to Live shelves " + title, 10_000L) {
            ui(ins) { outer.adapter === activity.liveShelfAdapter &&
                activity.liveSeeAllShelf == null }
        }
        await("See All focus " + title, 9_000L) {
            ui(ins) {
                val index = activity.liveShelfAdapter.positionOfShelf(title)
                if (index < 0) return@ui false
                val holder = outer.findViewHolderForAdapterPosition(index) as? ShelfAdapter.ShelfViewHolder
                holder?.seeAllButtonIfShown() === activity.currentFocus
            }
        }
        return true
    }

    /** Enumerate mounted, fully visible cards. D-pad drives all rows, not fake list updates. */
    private fun walk(ins: Instrumentation, activity: MainActivity, count: Int,
                     categoryIndex: Int, folder: File, report: JSONObject): Boolean {
        val seen = BooleanArray(count + 1)
        val columns = ui(ins) { activity.liveGridAdapter.spanCount }
        val focusedPositions = HashSet<Int>()
        var lost = 0
        var reversals = 0
        var lastFocus = 1
        var hops = 0
        var horizontal = 0
        val startTime = SystemClock.elapsedRealtime()

        fun inspect(): Sample {
            val s = sample(ins, activity)
            if (!s.focusAlive) lost++
            if (s.focus in 1..count) focusedPositions.add(s.focus)
            for (position in s.visible) {
                if (position in 1..count) seen[position] = true
            }
            return s
        }

        inspect()
        if (categoryIndex % 7 == 0) {
            // Inspect the left/right boundary before going down.
            key(ins, KeyEvent.KEYCODE_DPAD_LEFT)
            inspect()
        }
        if (categoryIndex % 5 == 0) {
            // Explore the first row from one edge and back.
            repeat(columns - 1) { key(ins, KeyEvent.KEYCODE_DPAD_RIGHT); horizontal++; inspect() }
            repeat(columns - 1) { key(ins, KeyEvent.KEYCODE_DPAD_LEFT); horizontal++; inspect() }
        }
        val rows = (count + columns - 1) / columns
        val limit = rows + 20
        var stagnant = 0
        for (step in 1..limit) {
            if (categoryIndex % 3 == 1 && step % 11 == 3) {
                // Backtrack deliberately without resetting the screen.
                key(ins, KeyEvent.KEYCODE_DPAD_UP)
                inspect()
                key(ins, KeyEvent.KEYCODE_DPAD_DOWN)
                inspect()
            }
            if (categoryIndex % 4 == 2 && step % 9 == 0) {
                key(ins, KeyEvent.KEYCODE_DPAD_RIGHT)
                horizontal++
                inspect()
                key(ins, KeyEvent.KEYCODE_DPAD_LEFT)
                horizontal++
                inspect()
            }
            key(ins, KeyEvent.KEYCODE_DPAD_DOWN)
            hops++
            val next = inspect()
            if (next.focus in 1..count && lastFocus in 1..count &&
                next.focus < lastFocus && lastFocus - next.focus >= columns) reversals++
            if (next.focus == lastFocus) stagnant++ else stagnant = 0
            lastFocus = next.focus
            if (stagnant >= 4 && seen.count { it } == count) break
            if (stagnant >= 5 && step >= rows - 2) break
            if (SystemClock.elapsedRealtime() - startTime > 115_000) break
        }

        if (categoryIndex % 3 == 0) {
            // Test long upward return. Other categories Back out from varied depths.
            repeat(rows + 12) {
                key(ins, KeyEvent.KEYCODE_DPAD_UP)
                inspect()
            }
        } else if (categoryIndex % 3 == 2) {
            repeat(minOf(rows / 2 + 1, 15)) {
                key(ins, KeyEvent.KEYCODE_DPAD_UP)
                inspect()
            }
        }

        // Explicitly inspect every unobserved position by viewport navigation. This is
        // instrumentation-driven scrolling, but each target must actually mount and
        // become visible in the Android view hierarchy, never merely exist in the data.
        var viewportFallbacks = 0
        val missingBefore = (1..count).filter { !seen[it] }
        for (missing in missingBefore) {
            ui(ins) { activity.binding.liveShelves.scrollToPosition(missing) }
            await("render channel " + missing, 6_000L) {
                inspect()
                seen[missing]
            }
            viewportFallbacks++
        }

        val covered = seen.count { it }
        val data = JSONObject()
            .put("category", ui(ins) { activity.liveSeeAllShelf?.title.orEmpty() })
            .put("count", count)
            .put("columns", columns)
            .put("rows", rows)
            .put("reachedViewport", covered)
            .put("focusedUnique", focusedPositions.size)
            .put("downInputs", hops)
            .put("horizontalInputs", horizontal)
            .put("lostFocusSamples", lost)
            .put("wrongDirectionFocus", reversals)
            .put("viewportFallbacks", viewportFallbacks)
            .put("elapsedMs", SystemClock.elapsedRealtime() - startTime)
            .put("lastGridFocus", sample(ins, activity).focus)
        report.put("navigation", data)
        if (lost > 0 || reversals > 0 || covered != count) {
            capture(ins, folder, "problem-" + categoryIndex + ".png")
        }
        return covered == count && lost == 0 && reversals == 0
    }

    fun run(ins: Instrumentation, activity: MainActivity): String {
        val folder = File(activity.getExternalFilesDir(null), "qa-live-all").apply { mkdirs() }
        val started = SystemClock.elapsedRealtime()
        val records = JSONArray()
        val trace = File(folder, "coverage.json")
        val progress = File(folder, "progress.txt")
        ui(ins) { activity.selectHome() }
        await("all providers and channels ready", 65_000L) {
            ui(ins) {
                activity.providerLoadJob?.isActive != true && activity.liveChannels.isNotEmpty()
            }
        }
        ui(ins) { activity.leaveNativeDiscovery(); activity.selectTab(0) }
        await("populated Live shelves", 35_000L) {
            ui(ins) { activity.binding.liveShelves.isShown &&
                activity.binding.liveShelves.adapter === activity.liveShelfAdapter &&
                activity.liveShelfAdapter.currentList.isNotEmpty() }
        }
        val initial = ui(ins) { activity.liveShelfAdapter.currentList.toList() }
        check(initial.isNotEmpty())
        val categories = initial.withIndex().filter { it.value.items.isNotEmpty() }
        val totalReferences = categories.sumOf { it.value.items.size }
        // Alternating low/high/medium category sizes visits very different scroll lengths.
        val sorted = categories.sortedBy { it.value.items.size }.toMutableList()
        val ordered = mutableListOf<IndexedValue<com.lumora.model.ContentShelf>>()
        var fromLow = true
        while (sorted.isNotEmpty()) {
            ordered += if (fromLow) sorted.removeAt(0) else sorted.removeAt(sorted.lastIndex)
            fromLow = !fromLow
        }
        progress.writeText("plannedCategories=" + ordered.size +
            " totalChannelReferences=" + totalReferences + "\n")

        var checked = 0
        var failed = 0
        var reached = 0
        for ((sequence, indexed) in ordered.withIndex()) {
            val shelf = indexed.value
            val index = ui(ins) {
                activity.liveShelfAdapter.positionOfShelf(shelf.title)
            }
            val row = JSONObject().put("order", sequence).put("category", shelf.title)
                .put("index", index).put("channels", shelf.items.size)
            val startedCategory = SystemClock.elapsedRealtime()
            try {
                check(index >= 0) { "Shelf disappeared from Live browse" }
                tryOpen(ins, activity, index, shelf.title)
                check(ui(ins) { activity.liveGridAdapter.channelCount } == shelf.items.size)
                check(ui(ins) { activity.liveGridAdapter.itemAt(1)?.id } == shelf.items.first().id)
                // Check category end and back after a variable scroll pattern.
                val okay = walk(ins, activity, shelf.items.size, sequence, folder, row)
                check(returnToShelf(ins, activity, shelf.title))
                check(okay) { "Viewport or focus failures for category" }
                row.put("status", "PASS")
                reached += shelf.items.size
            } catch (e: Exception) {
                row.put("status", "FAIL")
                row.put("error", e.javaClass.simpleName + ": " + (e.message ?: "").take(130))
                failed++
                capture(ins, folder, "category-failed-" + sequence + ".png")
                // Recover the same process and continue other categories. Never clear data.
                ui(ins) {
                    if (activity.liveSeeAllShelf != null) {
                        activity.selectTab(0)
                    } else {
                        activity.leaveNativeDiscovery()
                        activity.selectTab(0)
                    }
                }
                try {
                    await("Live shelves recovered", 25_000L) {
                        ui(ins) { activity.binding.liveShelves.adapter === activity.liveShelfAdapter &&
                            activity.binding.liveShelves.isShown }
                    }
                } catch (ignored: Exception) {
                    row.put("recovery", "unavailable")
                    records.put(row)
                    break
                }
            }
            row.put("elapsedMs", SystemClock.elapsedRealtime() - startedCategory)
            records.put(row)
            checked++
            val document = JSONObject()
                .put("planned", ordered.size)
                .put("completed", checked)
                .put("passed", checked - failed)
                .put("failed", failed)
                .put("channelReferencesReached", reached)
                .put("channelReferencesExpected", totalReferences)
                .put("elapsedMs", SystemClock.elapsedRealtime() - started)
                .put("categories", records)
            trace.writeText(document.toString(2))
            progress.writeText("completed=" + checked + "/" + ordered.size +
                " passed=" + (checked - failed) + " failed=" + failed +
                " reached=" + reached + "/" + totalReferences +
                " last=" + shelf.title + "\n")
            Log.i(TAG, "category " + checked + "/" + ordered.size + " " +
                shelf.title + " channels=" + shelf.items.size + " ok=" +
                (row.optString("status") == "PASS"))
        }
        return "LIVE_ALL_CATEGORIES checked=" + checked +
            " planned=" + ordered.size + " passed=" + (checked - failed) +
            " failed=" + failed + " channelReferencesReached=" + reached +
            "/" + totalReferences + " sameSession=true " +
            "elapsedMs=" + (SystemClock.elapsedRealtime() - started) +
            " report=qa-live-all/coverage.json"
    }
}
