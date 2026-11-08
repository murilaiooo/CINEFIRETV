// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora.util

import android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
import android.content.ComponentCallbacks2.TRIM_MEMORY_COMPLETE
import android.content.ComponentCallbacks2.TRIM_MEMORY_MODERATE
import android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
import android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
import android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE
import android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
import org.junit.Assert.assertEquals
import org.junit.Test

/** Issue #35: artwork caches shrink with Android memory pressure and never grow from it. */
class ImageMemoryPressureTest {
    @Test fun keepFractionFollowsPressure() {
        assertEquals(1f, imageCacheKeepFraction(0))
        assertEquals(0.75f, imageCacheKeepFraction(TRIM_MEMORY_RUNNING_MODERATE))
        assertEquals(0.5f, imageCacheKeepFraction(TRIM_MEMORY_RUNNING_LOW))
        assertEquals(0f, imageCacheKeepFraction(TRIM_MEMORY_RUNNING_CRITICAL))
        assertEquals(0.5f, imageCacheKeepFraction(TRIM_MEMORY_UI_HIDDEN))
        assertEquals(0f, imageCacheKeepFraction(TRIM_MEMORY_BACKGROUND))
        assertEquals(0f, imageCacheKeepFraction(TRIM_MEMORY_MODERATE))
        assertEquals(0f, imageCacheKeepFraction(TRIM_MEMORY_COMPLETE))
    }
}
