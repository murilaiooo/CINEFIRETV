package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.view.KeyEvent
import androidx.recyclerview.widget.GridLayoutManager
import com.lumora.MainActivity
import com.lumora.adapter.ShelfAdapter
import com.lumora.leaveNativeDiscovery
import com.lumora.selectHome
import com.lumora.selectTab

/** Navigation edge case: incomplete last Live grid row remains reachable by D-pad. */
internal object LivePartialLastRowAudit {
    private fun <T> ui(ins: Instrumentation, cb: () -> T): T = ins.onMainThread(cb)
    private fun press(ins: Instrumentation, code: Int) {
        ins.sendKeyDownUpSync(code)
        SystemClock.sleep(85)
    }
    private fun await(label: String, cb: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + 25_000
        while (SystemClock.elapsedRealtime() < end) {
            if (cb()) return
            SystemClock.sleep(90)
        }
        error("Timed out: " + label)
    }

    fun run(ins: Instrumentation, activity: MainActivity): String {
        ui(ins) { activity.selectHome() }
        await("Live loaded") { ui(ins) {
            activity.liveChannels.isNotEmpty() && activity.providerLoadJob?.isActive != true
        }}
        ui(ins) { activity.leaveNativeDiscovery(); activity.selectTab(0) }
        val list = activity.binding.liveShelves
        await("shelves") { ui(ins) {
            list.adapter === activity.liveShelfAdapter &&
                activity.liveShelfAdapter.currentList.isNotEmpty()
        }}
        val pair = ui(ins) {
            val sections = activity.liveShelfAdapter.currentList.withIndex()
            // A number of channels not divisible by 2, 3, or 5 guarantees an
            // incomplete final row for every supported grid width (2..6).
            val selected = sections.first { item ->
                val size = item.value.items.size
                size in 20..200 && size % 2 != 0 && size % 3 != 0 && size % 5 != 0
            }
            selected.index to selected.value
        }
        val (shelfPosition, shelf) = pair
        ui(ins) {
            (list.layoutManager as androidx.recyclerview.widget.LinearLayoutManager)
                .scrollToPositionWithOffset(shelfPosition, 0)
        }
        await("see all mounted") { ui(ins) {
            (list.findViewHolderForAdapterPosition(shelfPosition) as? ShelfAdapter.ShelfViewHolder)
                ?.seeAllButtonIfShown()?.isShown == true
        }}
        ui(ins) {
            check((list.findViewHolderForAdapterPosition(shelfPosition)
                as ShelfAdapter.ShelfViewHolder).seeAllButtonIfShown()!!.requestFocus())
        }
        press(ins, KeyEvent.KEYCODE_DPAD_CENTER)
        await("category grid") { ui(ins) {
            list.adapter === activity.liveGridAdapter
        }}
        val count = ui(ins) { activity.liveGridAdapter.channelCount }
        val columns = ui(ins) { activity.liveGridAdapter.spanCount }
        val remaining = count % columns
        check(remaining in 1 until columns) {
            "Test requires partial last row, count=" + count + " columns=" + columns
        }
        val lastRowStart = (count / columns) * columns
        val lastFullRowStart = lastRowStart - columns
        var testedColumns = 0
        for (column in remaining until columns) {
            val originIndex = lastFullRowStart + column
            val originAdapterPos = originIndex + 1
            val targetAdapterPos = lastRowStart + remaining // Last channel in final row.
            ui(ins) {
                (list.layoutManager as GridLayoutManager)
                    .scrollToPositionWithOffset(originAdapterPos, 0)
            }
            await("origin card mounted") { ui(ins) {
                list.findViewHolderForAdapterPosition(originAdapterPos)?.itemView?.isShown == true
            }}
            ui(ins) {
                check(list.findViewHolderForAdapterPosition(originAdapterPos)!!.itemView.requestFocus())
            }
            press(ins, KeyEvent.KEYCODE_DPAD_DOWN)
            val actual = ui(ins) {
                activity.currentFocus?.let(list::findContainingViewHolder)?.bindingAdapterPosition ?: -1
            }
            check(actual in lastRowStart + 1..count) {
                "DOWN from rightmost full row column " + column +
                    " cannot reach partial last row. focus position=" + actual +
                    " needed in=" + (lastRowStart + 1) + ".." + count
            }
            press(ins, KeyEvent.KEYCODE_DPAD_DOWN)
            val stillLastRow = ui(ins) {
                activity.currentFocus?.let(list::findContainingViewHolder)?.bindingAdapterPosition ?: -1
            }
            check(stillLastRow in lastRowStart + 1..count)
            testedColumns++
        }
        check(testedColumns > 0)
        press(ins, KeyEvent.KEYCODE_BACK)
        await("back to original shelf") { ui(ins) {
            activity.liveSeeAllShelf == null && list.adapter === activity.liveShelfAdapter
        }}
        return "PASS Live partial row category=" + shelf.title + " channels=" + count +
            " columns=" + columns + " lastRowCells=" + remaining +
            " testedFromMissingColumns=" + testedColumns + " back=true"
    }
}
