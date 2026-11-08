// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora.util

import com.lumora.BaseApplication
import okhttp3.Cache
import okhttp3.OkHttpClient
import java.io.File

/**
 * Artwork has its own persistent HTTP disk cache (issue #31). Posters and backdrops used to
 * share the app's 50 MiB response cache with TMDB/EPG/catalog JSON, so a few category
 * sweeps evicted them and every app restart refetched artwork already seen. TMDB's image
 * CDN serves long-lived Cache-Control headers, so OkHttp can answer revisits from disk.
 *
 * The client shares the app client's connection pool, dispatcher and interceptors
 * (newBuilder), only the cache differs. Image URLs are public CDN paths; no credentials
 * are written to file names (OkHttp keys entries by an MD5 of the URL).
 */
object ImageHttp {
    private const val MIB = 1024L * 1024

    /** Never let artwork push the device below this much free space. */
    internal const val FREE_SPACE_FLOOR = 1024L * MIB
    internal const val MAX_BUDGET = 256L * MIB
    internal const val MIN_BUDGET = 16L * MIB

    /**
     * Disk budget from the storage actually free right now: a quarter of what is above
     * the floor, capped at 256 MiB. Below the floor only a minimal 16 MiB cache remains so
     * the current screen still benefits; OkHttp evicts LRU entries past the budget.
     */
    fun budgetFor(usableBytes: Long): Long =
        ((usableBytes - FREE_SPACE_FLOOR) / 4).coerceIn(MIN_BUDGET, MAX_BUDGET)

    private val cacheDir: File by lazy { File(BaseApplication.instance.cacheDir, "image_http_cache") }

    private val client: OkHttpClient by lazy {
        val dir = cacheDir.apply { mkdirs() }
        val budget = budgetFor(dir.usableSpace)
        android.util.Log.i("LumoraImages", "image disk cache budget=${budget / MIB} MiB free=${dir.usableSpace / MIB} MiB")
        BaseApplication.instance.okHttpClient.newBuilder()
            .cache(Cache(dir, budget))
            .build()
    }

    /** Hit/miss counters for QA evidence; null until the first artwork request. */
    fun statsLine(): String? = runCatching {
        if (!clientInitialized) return null
        val cache = client.cache ?: return null
        "image cache requests=${cache.requestCount()} network=${cache.networkCount()} hits=${cache.hitCount()} " +
            "size=${cache.size() / MIB}MiB/${cache.maxSize() / MIB}MiB"
    }.getOrNull()

    @Volatile private var clientInitialized = false

    /** The client, marking it initialised for [statsLine]. */
    fun http(): OkHttpClient = client.also { clientInitialized = true }
}
