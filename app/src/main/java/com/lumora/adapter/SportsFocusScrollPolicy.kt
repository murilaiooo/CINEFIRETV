package com.lumora.adapter

/**
 * RecyclerView child coordinates are local to the list. Its own `top` and `bottom`
 * are parent coordinates and must never be compared to an itemView's local bounds.
 *
 * Keep a focused event card entirely inside the list's visible padded viewport.
 * A negative delta moves the content toward the bottom; a positive one moves it up.
 */
internal object SportsFocusScrollPolicy {
    fun deltaPx(
        itemTopPx: Int,
        itemBottomPx: Int,
        viewportHeightPx: Int,
        paddingTopPx: Int,
        paddingBottomPx: Int
    ): Int {
        val visibleTop = paddingTopPx
        val visibleBottom = (viewportHeightPx - paddingBottomPx).coerceAtLeast(visibleTop)
        return when {
            itemTopPx < visibleTop -> itemTopPx - visibleTop
            itemBottomPx > visibleBottom -> itemBottomPx - visibleBottom
            else -> 0
        }
    }
}
