// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora.diagnostics

import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Sanitized request accounting for the shared HTTP client (issue #34, debug builds).
 *
 * Every request is reduced to "host + path template": digits, long hex/base64-like runs and
 * anything after the third path segment are collapsed, and the query string, headers and
 * credentials are never read. That is enough to see which endpoints are called how often,
 * how many were served from the HTTP cache and how many repeated while one was in flight,
 * without writing a provider URL, user name, password or token anywhere.
 */
object NetworkStats {
    class Endpoint {
        val calls = AtomicLong()
        val cacheHits = AtomicLong()
        val failures = AtomicLong()
        val concurrentDuplicates = AtomicLong()
        val totalMs = AtomicLong()
        val maxMs = AtomicLong()
    }

    private val endpoints = ConcurrentHashMap<String, Endpoint>()
    private val inFlight = ConcurrentHashMap<String, AtomicLong>()

    /** Path roots whose following segments are credentials (Xtream /movie/<user>/<pass>/<id>). */
    private val CREDENTIAL_ROOTS = setOf("live", "movie", "series", "timeshift", "play", "hls", "stream")
    private val PLAIN_WORD = Regex("[a-z_][a-z_.-]{0,23}")

    /**
     * "host/a/b/c": at most three segments; a segment is kept only when it is a short
     * lower-case API word (no digits, no mixed case that could be a user name or token),
     * and nothing after a credential-carrying root is ever kept.
     */
    fun template(host: String, segments: List<String>): String {
        val kept = ArrayList<String>(3)
        var masked = false
        for (segment in segments.filter { it.isNotEmpty() }.take(3)) {
            val keep = !masked && PLAIN_WORD.matches(segment)
            kept += if (keep) segment else "*"
            if (segment in CREDENTIAL_ROOTS) masked = true
        }
        return host + "/" + kept.joinToString("/")
    }

    val interceptor = Interceptor { chain ->
        val request = chain.request()
        val url = request.url
        val key = request.method + " " + template(url.host, url.pathSegments)
        // Duplicate detection uses the full URL only as an in-memory map key, never logged.
        val exact = url.toString()
        val stats = endpoints.getOrPut(key) { Endpoint() }
        val running = inFlight.getOrPut(exact) { AtomicLong() }
        if (running.getAndIncrement() > 0) stats.concurrentDuplicates.incrementAndGet()
        val started = System.nanoTime()
        try {
            val response: Response = chain.proceed(request)
            stats.calls.incrementAndGet()
            if (response.cacheResponse != null && response.networkResponse == null) stats.cacheHits.incrementAndGet()
            if (!response.isSuccessful && response.code != 304) stats.failures.incrementAndGet()
            response
        } catch (e: java.io.IOException) {
            stats.calls.incrementAndGet()
            stats.failures.incrementAndGet()
            throw e
        } finally {
            val ms = (System.nanoTime() - started) / 1_000_000
            stats.totalMs.addAndGet(ms)
            stats.maxMs.accumulateAndGet(ms) { a, b -> maxOf(a, b) }
            if (running.decrementAndGet() <= 0L) inFlight.remove(exact, running)
        }
    }

    /** Busiest endpoints first, one line each. */
    fun report(limit: Int = 40): List<String> = endpoints.entries
        .sortedByDescending { it.value.calls.get() }
        .take(limit)
        .map { (key, s) ->
            val calls = s.calls.get().coerceAtLeast(1)
            "$key calls=${s.calls.get()} cacheHits=${s.cacheHits.get()} failures=${s.failures.get()} " +
                "concurrentDup=${s.concurrentDuplicates.get()} avgMs=${s.totalMs.get() / calls} maxMs=${s.maxMs.get()}"
        }

    fun reset() = endpoints.clear()
}
