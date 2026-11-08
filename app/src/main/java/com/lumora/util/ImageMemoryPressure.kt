// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora.util

import android.content.ComponentCallbacks2

/**
 * How much of an in-memory artwork cache to keep for an Android trim-memory [level]
 * (issue #35). Fire OS 7 TVs have ~2 GB shared with the OS, GPU and 4K decoders, and the
 * app's two bitmap caches (posters up to 1/8 of the large heap, catalog art up to 24 MB)
 * were never released under pressure. Evicting only drops the cache's reference: bitmaps
 * still shown by a view stay alive and nothing is recycled, so no blank tiles.
 *
 * 1.0 = keep everything, 0.0 = drop the whole cache.
 */
fun imageCacheKeepFraction(level: Int): Float = when {
    level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> 0f // backgrounded and on the kill list
    level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> 0.5f // user left the app
    level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> 0f // foreground, about to kill others
    level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> 0.5f
    level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> 0.75f
    else -> 1f
}

/** Applies [imageCacheKeepFraction] to an [android.util.LruCache]. */
fun android.util.LruCache<*, *>.trimForMemoryLevel(level: Int) {
    val keep = imageCacheKeepFraction(level)
    when {
        keep <= 0f -> evictAll()
        keep < 1f -> trimToSize((maxSize() * keep).toInt())
    }
}
