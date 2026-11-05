package com.lumora.qa

import android.app.Activity
import android.app.Instrumentation
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import com.lumora.R
import java.util.concurrent.atomic.AtomicReference

/**
 * Bounded Android TV Home focus smoke. Only the synthetic com.lumora.debug
 * emulator is allowed by Issue20ViewStressInstrumentation before this runs.
 * Focus setup is explicit; every navigation movement uses real D-pad key input.
 * No OK is sent to a Play button and no user content is opened.
 */
internal object Issue20HomeFocusAudit {
    private data class FocusState(
        val id: Int = View.NO_ID,
        val valid: Boolean = false,
        val homeShown: Boolean = false,
        val heroPlayShown: Boolean = false,
        val windowFocused: Boolean = false,
        val detailsShown: Boolean = false,
        val myListShown: Boolean = false,
    )

    fun run(instrumentation: Instrumentation, activity: Activity): String {
        var keys = 0
        fun snapshot(): FocusState {
            val result = AtomicReference(FocusState())
            instrumentation.onMainThread {
                val focus = activity.window.decorView.findFocus()
                val homeContent = activity.findViewById<View>(R.id.homeContent)
                result.set(FocusState(
                    id = focus?.id ?: View.NO_ID,
                    valid = activity.hasWindowFocus() && focus != null && focus.isAttachedToWindow &&
                        focus.isShown && focus.isFocusable && focus.hasFocus(),
                    homeShown = homeContent?.isShown == true,
                    heroPlayShown = activity.findViewById<View>(R.id.homeHeroPlay)?.isShown == true,
                    windowFocused = activity.hasWindowFocus(),
                    detailsShown = activity.findViewById<View>(R.id.homeHeroDetails)?.isShown == true,
                    myListShown = activity.findViewById<View>(R.id.homeHeroMyList)?.isShown == true,
                ))
            }
            return result.get()
        }
        fun await(label: String, timeoutMs: Long = 5_000L, predicate: (FocusState) -> Boolean): FocusState {
            val deadline = SystemClock.elapsedRealtime() + timeoutMs
            var last = FocusState()
            do {
                last = snapshot()
                if (predicate(last)) return last
                SystemClock.sleep(100)
            } while (SystemClock.elapsedRealtime() < deadline)
            runCatching {
                val folder = java.io.File(activity.getExternalFilesDir(null), "issue20-home-diagnostics").apply { mkdirs() }
                instrumentation.uiAutomation.takeScreenshot()?.let { bitmap ->
                    java.io.File(folder, "home-failure.png").outputStream().use {
                        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                    }
                    bitmap.recycle()
                }
            }
            error("Home $label focus timeout: $last")
        }
        fun press(key: Int): FocusState {
            instrumentation.sendKeyDownUpSync(key)
            keys++
            SystemClock.sleep(180)
            return await("after key=$key", 3_000L) { it.valid }
        }

        instrumentation.onMainThread {
            val homeTab = activity.findViewById<View>(R.id.tabHome)
            check(homeTab != null && homeTab.isShown && homeTab.isFocusable)
            check(homeTab.requestFocus()) { "Cannot focus Home navigation tab" }
        }
        await("tab setup") { it.valid && it.id == R.id.tabHome }
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("Home selected", 12_000L) { it.valid && it.homeShown }

        await("hero loaded", 15_000L) { it.valid && it.homeShown && it.heroPlayShown }
        // Enter from an explicit tab position after asynchronous hero setup settles.
        // TV uses DOWN from the top bar; the portrait side rail uses RIGHT.
        instrumentation.onMainThread { check(activity.findViewById<View>(R.id.tabHome).requestFocus()) }
        await("loaded Home tab") { it.valid && it.id == R.id.tabHome }
        val entryKey = if (activity.resources.getBoolean(R.bool.nav_top_bar))
            KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_RIGHT
        press(entryKey)
        val entered = await("content entry", 8_000L) {
            it.valid && it.homeShown && it.id != R.id.tabHome
        }
        check(entered.id == R.id.homeHeroPlay) {
            "Home content entry did not focus the hero Play action (id=${entered.id})"
        }
        // Verify the real hero-action order and deterministic focus restoration,
        // without activating either Play or Details.
        check(entered.detailsShown || entered.myListShown) {
            "No secondary hero action is visible"
        }
        val expectedRight = if (entered.detailsShown) R.id.homeHeroDetails else R.id.homeHeroMyList
        val secondary = press(KeyEvent.KEYCODE_DPAD_RIGHT)
        check(secondary.id == expectedRight) {
            "Home RIGHT from Play did not focus the next visible action (expected=$expectedRight actual=${secondary.id})"
        }
        val playReturn = press(KeyEvent.KEYCODE_DPAD_LEFT)
        check(playReturn.id == R.id.homeHeroPlay) {
            "Home LEFT from secondary action did not restore Play (id=${playReturn.id})"
        }
        val down = press(KeyEvent.KEYCODE_DPAD_DOWN)
        check(down.homeShown)
        val up = press(KeyEvent.KEYCODE_DPAD_UP)
        check(up.homeShown)
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        keys++
        val backDeadline = SystemClock.elapsedRealtime() + 5_000
        val finished = AtomicReference(false)
        do {
            instrumentation.onMainThread { finished.set(activity.isFinishing || activity.isDestroyed) }
            if (finished.get()) break
            SystemClock.sleep(80)
        } while (SystemClock.elapsedRealtime() < backDeadline)
        check(finished.get()) { "Root Home Back did not finish the Activity" }
        return "PASS screen=Home keys=$keys nextVisibleActionFocus=true detailsShown=${entered.detailsShown} leftRestoresPlay=true " +
            "verticalFocusIds=${down.id},${up.id} focusAttachedVisibleBeforeBack=true rootBackFinishesActivity=true"
    }
}
