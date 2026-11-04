package com.lumora.adapter

import org.junit.Assert.assertEquals
import org.junit.Test

class SportsFocusScrollPolicyTest {
    @Test
    fun `fully visible focused card never scrolls just because the list is below the screen header`() {
        assertEquals(0, SportsFocusScrollPolicy.deltaPx(
            itemTopPx = 120, itemBottomPx = 430, viewportHeightPx = 528,
            paddingTopPx = 32, paddingBottomPx = 32
        ))
    }

    @Test
    fun `focused card hidden under top inset scrolls upward by the exact missing distance`() {
        assertEquals(-52, SportsFocusScrollPolicy.deltaPx(
            itemTopPx = -20, itemBottomPx = 270, viewportHeightPx = 528,
            paddingTopPx = 32, paddingBottomPx = 32
        ))
    }

    @Test
    fun `focused card below viewport scrolls downward by the overflow`() {
        assertEquals(44, SportsFocusScrollPolicy.deltaPx(
            itemTopPx = 320, itemBottomPx = 540, viewportHeightPx = 528,
            paddingTopPx = 32, paddingBottomPx = 32
        ))
    }

    @Test
    fun `exact inset edges require no repositioning`() {
        assertEquals(0, SportsFocusScrollPolicy.deltaPx(
            itemTopPx = 32, itemBottomPx = 496, viewportHeightPx = 528,
            paddingTopPx = 32, paddingBottomPx = 32
        ))
    }
}
