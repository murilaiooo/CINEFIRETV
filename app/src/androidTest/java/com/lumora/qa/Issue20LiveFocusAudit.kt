package com.lumora.qa

import android.app.Activity
import android.app.Instrumentation
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.adapter.ShelfAdapter
import java.util.concurrent.atomic.AtomicReference

/**
 * Live TV D-pad focus audit against the preloaded synthetic debug catalogue.
 * This probe never presses OK on a channel, so it cannot open a stream.
 */
internal object Issue20LiveFocusAudit {
    private data class Focus(
        val id: Int = View.NO_ID,
        val title: String? = null,
        val valid: Boolean = false,
        val inShelves: Boolean = false,
        val shelvesShown: Boolean = false,
        val shelfTitle: String? = null,
        val shelfItems: Int = -1,
        val shelfIndex: Int = -1,
        val cardIndex: Int = -1,
        val rowItems: Int = -1,
        val rowChildren: Int = -1,
        val geometry: String = "",
        val rightTarget: String? = null,
        val windowFocused: Boolean = false,
        val menuShown: Boolean = false,
    )

    private fun findSyntheticTitle(view: View?): String? {
        if (view is TextView) {
            val value = view.text?.toString().orEmpty()
            if (value.startsWith("QA Live Channel ")) return value
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                findSyntheticTitle(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

    private fun within(view: View?, root: View?): Boolean {
        var current = view
        while (current != null) {
            if (current === root) return true
            current = current.parent as? View
        }
        return false
    }

    fun run(instrumentation: Instrumentation, activity: Activity): String {
        var keys = 0
        fun snapshot(): Focus {
            val state = AtomicReference(Focus())
            instrumentation.onMainThread {
                val focus = activity.window.decorView.findFocus()
                val shelves = activity.findViewById<RecyclerView>(R.id.liveShelves)
                val index = shelves?.findContainingViewHolder(focus)?.bindingAdapterPosition ?: -1
                val shelf = (shelves?.adapter as? ShelfAdapter)?.currentList?.getOrNull(index)
                val row = generateSequence(focus?.parent as? View) { it.parent as? View }
                    .filterIsInstance<RecyclerView>().firstOrNull()
                state.set(Focus(
                    id = focus?.id ?: View.NO_ID,
                    title = findSyntheticTitle(focus),
                    valid = focus != null && focus.isAttachedToWindow &&
                        focus.isShown && focus.isFocusable && focus.hasFocus(),
                    inShelves = within(focus, shelves),
                    shelvesShown = shelves?.isShown == true,
                    shelfTitle = shelf?.title,
                    shelfItems = shelf?.items?.size ?: -1,
                    shelfIndex = index,
                    cardIndex = focus?.let { row?.findContainingViewHolder(it)?.bindingAdapterPosition } ?: -1,
                    rowItems = row?.adapter?.itemCount ?: -1,
                    rowChildren = row?.childCount ?: -1,
                    geometry = "rowWidth=${row?.width} card=${focus?.left}..${focus?.right}",
                    rightTarget = findSyntheticTitle(focus?.focusSearch(View.FOCUS_RIGHT)),
                    windowFocused = activity.hasWindowFocus(),
                    menuShown = (activity as MainActivity).liveTabMenu?.isShowing == true,
                ))
            }
            return state.get()
        }
        fun await(label: String, timeoutMs: Long = 6_000, checkState: (Focus) -> Boolean): Focus {
            val deadline = SystemClock.elapsedRealtime() + timeoutMs
            var last = Focus()
            do {
                last = snapshot()
                if (checkState(last)) return last
                SystemClock.sleep(100)
            } while (SystemClock.elapsedRealtime() < deadline)
            error("Live " + label + " timeout: " + last)
        }
        fun press(key: Int): Focus {
            Log.i("Issue20LiveFocus", "BEFORE key=$key ${snapshot()}")
            instrumentation.sendKeyDownUpSync(key)
            keys++
            SystemClock.sleep(180)
            return await("key=" + key, 3_000) { it.menuShown || (it.valid && it.windowFocused) }.also {
                Log.i("Issue20LiveFocus", "AFTER key=$key $it")
            }
        }

        instrumentation.onMainThread {
            val tab = activity.findViewById<View>(R.id.tabLive)
            check(tab != null && tab.isShown && tab.isFocusable) { "Live tab unavailable" }
            check(tab.requestFocus()) { "Cannot focus Live tab" }
        }
        await("tab setup") { it.valid && it.windowFocused && it.id == R.id.tabLive }
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        val selected = await("Live selection", 15_000) { it.menuShown || it.shelvesShown }
        val menuBackTested = selected.menuShown
        if (menuBackTested) {
            // OK on selected Live opens a separate focus-owning window. The Activity
            // retains its previous card focus, which cannot receive injected keys.
            press(KeyEvent.KEYCODE_BACK)
            await("menu Back returns window") { !it.menuShown && it.windowFocused && it.valid }
        }
        val ready = await("shelves displayed", 15_000) {
            it.valid && it.windowFocused && !it.menuShown && it.shelvesShown
        }
        if (!ready.inShelves) press(KeyEvent.KEYCODE_DPAD_DOWN)
        var first = await("first synthetic card", 8_000) {
            it.valid && it.windowFocused && it.inShelves && it.title?.startsWith("QA Live Channel ") == true
        }
        var rowsVisited = 0
        while (first.rowItems < 2 && rowsVisited++ < 8) {
            val previous = first.shelfIndex
            press(KeyEvent.KEYCODE_DPAD_DOWN)
            first = await("multi-item shelf") {
                it.windowFocused && it.inShelves && it.shelfIndex > previous && it.title != null
            }
        }
        check(first.rowItems >= 2 && first.cardIndex < first.rowItems - 1) {
            "No horizontal neighbour at test entry: $first"
        }

        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        val next = await("next synthetic card from " + first, 4_000) {
            it.valid && it.windowFocused && it.inShelves && it.shelfIndex == first.shelfIndex &&
                it.cardIndex == first.cardIndex + 1 && it.title?.startsWith("QA Live Channel ") == true &&
                it.title != first.title
        }
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        val restored = await("return to original card", 4_000) {
            it.valid && it.windowFocused && it.inShelves && it.shelfIndex == first.shelfIndex &&
                it.cardIndex == first.cardIndex && it.title == first.title
        }
        check(restored.title == first.title && first.title != next.title)
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        val below = await("next shelf") {
            it.windowFocused && it.inShelves && it.shelfIndex == first.shelfIndex + 1 && it.title != null
        }
        press(KeyEvent.KEYCODE_DPAD_UP)
        await("previous shelf restored") {
            it.windowFocused && it.inShelves && it.shelfIndex == first.shelfIndex && it.title == first.title
        }
        return "PASS screen=Live keys=" + keys +
            " initialCard=" + first.title + " rightCard=" + next.title +
            " shelf=${first.shelfTitle} items=${first.rowItems} cardIndex=${first.cardIndex}" +
            " leftRestoresInitial=true downShelf=${below.shelfTitle} upRestoresInitial=true" +
            " menuBackTested=$menuBackTested windowFocused=true shelvesVisible=true"
    }
}
