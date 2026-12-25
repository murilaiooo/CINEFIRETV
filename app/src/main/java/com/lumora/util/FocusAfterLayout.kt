package com.lumora.util

import androidx.core.view.doOnPreDraw
import androidx.recyclerview.widget.RecyclerView

/**
 * Runs [tryFocus] now and, while it fails, again after each of the next layout passes.
 *
 * `scrollToPosition` only asks for a layout. Several `post` calls can all run before that layout
 * happens, and focus is then lost because the target row does not exist yet. Waiting for the
 * frame itself does not depend on how fast the device is.
 */
internal fun RecyclerView.focusAfterLayout(attempts: Int = 6, tryFocus: () -> Boolean) {
    if (tryFocus() || attempts <= 0) return
    doOnPreDraw { focusAfterLayout(attempts - 1, tryFocus) }
    requestLayout()
    invalidate()
}
