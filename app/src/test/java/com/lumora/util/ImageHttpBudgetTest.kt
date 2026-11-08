// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora.util

import org.junit.Assert.assertEquals
import org.junit.Test

/** Issue #31: artwork disk budget follows real free space and never eats the last GiB. */
class ImageHttpBudgetTest {
    private val mib = 1024L * 1024

    @Test fun budgetIsAQuarterOfSpaceAboveTheFloorCappedAt256MiB() {
        assertEquals(256 * mib, ImageHttp.budgetFor(8L * 1024 * mib))      // 8 GiB free
        assertEquals(256 * mib, ImageHttp.budgetFor(2048 * mib))           // 2 GiB free -> cap
        assertEquals(128 * mib, ImageHttp.budgetFor(1536 * mib))           // 1.5 GiB free
        assertEquals(16 * mib, ImageHttp.budgetFor(1024 * mib + 10 * mib)) // just above floor
        assertEquals(16 * mib, ImageHttp.budgetFor(300 * mib))             // below floor: minimal
        assertEquals(16 * mib, ImageHttp.budgetFor(0))
    }
}
