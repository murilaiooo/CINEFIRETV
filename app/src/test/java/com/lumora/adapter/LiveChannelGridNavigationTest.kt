package com.lumora.adapter

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveChannelGridNavigationTest {
    @Test fun incompleteLastRowRemainsReachableFromEveryColumnAbove() {
        // With 5 columns and 118 channels, the last row has 3 channels.
        // DOWN from cells 113 and 114 (columns 4 and 5 of the previous row)
        // must not be swallowed: focus search can land on channel 118.
        assertFalse(isLastLiveGridRow(113, 5, 118))
        assertFalse(isLastLiveGridRow(114, 5, 118))
        assertTrue(isLastLiveGridRow(115, 5, 118))
        assertTrue(isLastLiveGridRow(116, 5, 118))
        assertTrue(isLastLiveGridRow(117, 5, 118))
    }

    @Test fun fullFinalRowAndSingleChannelAreBounded() {
        assertFalse(isLastLiveGridRow(9, 5, 15))
        assertTrue(isLastLiveGridRow(10, 5, 15))
        assertTrue(isLastLiveGridRow(14, 5, 15))
        assertTrue(isLastLiveGridRow(0, 5, 1))
        assertFalse(isLastLiveGridRow(0, 5, 0))
        assertFalse(isLastLiveGridRow(-1, 5, 15))
        assertFalse(isLastLiveGridRow(0, 0, 15))
    }

    @Test fun anyGridWidthChecksRowsNotFlatIndex() {
        for (columns in 2..6) {
            for (count in 1..(columns * 4 + 1)) {
                for (index in 0 until count) {
                    val lastRow = (count - 1) / columns
                    assertTrue(
                        "index=" + index + " columns=" + columns + " count=" + count,
                        isLastLiveGridRow(index, columns, count) ==
                            (index / columns == lastRow)
                    )
                }
            }
        }
    }
}
