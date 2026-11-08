package com.lumora.qa

import android.app.Instrumentation
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.catalog.ui.CatalogTileView
import com.lumora.selectHome
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Real D-pad: Movies / Series top-to-bottom-to-top, same process, no Play or data wipe. */
internal object CatalogVerticalRoundTripAudit {
    private data class Point(
        val row: Int, val type: Int, val offset: Int, val scrollRange: Int,
        val visible: Boolean, val description: String, val focusClass: String
    ) {
        fun json() = JSONObject().put("row", row).put("type", type)
            .put("offset", offset).put("range", scrollRange).put("visible", visible)
            .put("label", description.take(100)).put("view", focusClass)
    }
    private fun <T> main(instrumentation: Instrumentation, callback: () -> T): T =
        instrumentation.onMainThread(callback)

    private fun children(root: View): Sequence<View> = sequence {
        yield(root)
        if (root is ViewGroup) for (i in 0 until root.childCount) yieldAll(children(root.getChildAt(i)))
    }
    private fun focus(inst: Instrumentation, activity: MainActivity): Point = main(inst) {
        val browser = activity.catalogBrowser ?: error("No catalog browser")
        val feed = children(browser).filterIsInstance<RecyclerView>().first()
        val focused = activity.currentFocus
        val holder = focused?.let { feed.findContainingViewHolder(it) }
        val row = holder?.bindingAdapterPosition ?: -1
        val type = if (row in 0 until (feed.adapter?.itemCount ?: 0))
            feed.adapter!!.getItemViewType(row) else -1
        Point(row, type, feed.computeVerticalScrollOffset(), feed.computeVerticalScrollRange(),
            focused?.isShown == true && focused.hasFocus() && focused.isAttachedToWindow,
            when (focused) {
                is TextView -> focused.text.toString()
                is CatalogTileView -> focused.contentDescription?.toString().orEmpty()
                else -> focused?.contentDescription?.toString().orEmpty()
            }, focused?.javaClass?.simpleName ?: "null")
    }
    private fun snap(inst: Instrumentation, activity: MainActivity, filename: String) {
        val folder = File(activity.getExternalFilesDir(null), "qa-vertical").apply { mkdirs() }
        inst.uiAutomation.takeScreenshot()?.let { bitmap ->
            File(folder, filename).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 90, it) }
            bitmap.recycle()
        }
    }
    private fun press(inst: Instrumentation, key: Int) {
        inst.sendKeyDownUpSync(key)
        SystemClock.sleep(135)
    }
    private fun waitFocus(inst: Instrumentation, activity: MainActivity) {
        val until = SystemClock.elapsedRealtime() + 1_000
        while (SystemClock.elapsedRealtime() < until) {
            if (focus(inst, activity).visible) return
            SystemClock.sleep(40)
        }
    }
    fun run(inst: Instrumentation, activity: MainActivity): String {
        main(inst) { activity.selectHome() }
        val trace = JSONArray()
        val output = ArrayList<String>()
        for ((label, resId) in listOf("movies" to R.string.catalog_movies, "series" to R.string.catalog_series)) {
            val button = main(inst) {
                children(activity.window.decorView).filterIsInstance<TextView>().first {
                    it.isShown && it.isFocusable && it.tag == "catalog-navigation" &&
                        it.text.toString() == activity.getString(resId)
                }
            }
            main(inst) { check(button.requestFocus()) }
            press(inst, KeyEvent.KEYCODE_DPAD_CENTER)
            val until = SystemClock.elapsedRealtime() + 35_000
            while (SystemClock.elapsedRealtime() < until) {
                val ready = main(inst) {
                    val browser = activity.catalogBrowser ?: return@main false
                    children(browser).filterIsInstance<RecyclerView>().first().adapter
                        ?.let { list -> (0 until list.itemCount).count { list.getItemViewType(it) == 5 } >= 10 } == true
                }
                if (ready) break
                SystemClock.sleep(140)
            }
            val count = main(inst) {
                val feed = children(activity.catalogBrowser!!).filterIsInstance<RecyclerView>().first()
                val list = feed.adapter!!
                (0 until list.itemCount).count { list.getItemViewType(it) == 5 }
            }
            check(count >= 10) { "$label catalog cards were not loaded (count=$count)" }
            val initial = focus(inst, activity)
            snap(inst, activity, "$label-00-start.png")
            var maxRow = initial.row
            var minRow = Int.MAX_VALUE
            var badFocus = 0
            var inversions = 0
            var previous = initial
            for (step in 1..40) {
                press(inst, KeyEvent.KEYCODE_DPAD_DOWN)
                waitFocus(inst, activity)
                val s = focus(inst, activity)
                maxRow = maxOf(maxRow, s.row)
                if (!s.visible) badFocus++
                if (previous.row >= 0 && s.row >= 0 && s.row < previous.row) inversions++
                trace.put(JSONObject().put("tab", label).put("phase", "down").put("step", step)
                    .put("before", previous.json()).put("after", s.json()))
                previous = s
            }
            snap(inst, activity, "$label-01-bottom.png")
            var upInversions = 0
            for (step in 1..40) {
                press(inst, KeyEvent.KEYCODE_DPAD_UP)
                waitFocus(inst, activity)
                val s = focus(inst, activity)
                if (!s.visible) badFocus++
                if (s.row >= 0) minRow = minOf(minRow, s.row)
                if (previous.row >= 0 && s.row >= 0 && s.row > previous.row) upInversions++
                trace.put(JSONObject().put("tab", label).put("phase", "up").put("step", step)
                    .put("before", previous.json()).put("after", s.json()))
                previous = s
            }
            snap(inst, activity, "$label-02-top.png")
            output += "$label cards=$count maxRow=$maxRow minRow=$minRow lastRow=${previous.row} " +
                "lostFocus=$badFocus downReverse=$inversions upReverse=$upInversions"
        }
        val folder = File(activity.getExternalFilesDir(null), "qa-vertical")
        File(folder, "vertical-trace.json").writeText(trace.toString(2))
        return "VERTICAL_QA " + output.joinToString(" | ") +
            " screenshots=6 steps=160 trace=qa-vertical/vertical-trace.json"
    }
}
