package com.lumora

import android.content.Context
import android.content.SharedPreferences

/**
 * Persistent playback history without slow network probes. READY / first rendered frame proves
 * a working source; a source search result by itself does not.
 * Per-title failure does not mark the entire provider offline.
 */
internal class StreamSourceHealth(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("cinefire_source_health", Context.MODE_PRIVATE)

    fun confirmed(source: FoundSource, now: Long = System.currentTimeMillis()) {
        val key = source.key()
        val family = source.familyKey()
        prefs.edit()
            // v2: older READY-only successes must not be shown as confirmed green.
            .putLong("verified:v2:$key", now)
            .putInt("ok_count:$family", (prefs.getInt("ok_count:$family", 0) + 1).coerceAtMost(1000))
            .apply()
    }

    fun failed(source: FoundSource, now: Long = System.currentTimeMillis()) {
        val key = source.key()
        val family = source.familyKey()
        prefs.edit()
            .putLong("fail:$key", now)
            .putInt("fail_count:$family", (prefs.getInt("fail_count:$family", 0) + 1).coerceAtMost(1000))
            .apply()
    }

    /**
     * Stream preflight evidence: media playlist + first actual segment, without opening
     * the player. This is not a playback confirmation and expires quickly.
     */
    fun preflightPassed(source: FoundSource, now: Long = System.currentTimeMillis()) {
        prefs.edit().putLong("probe:v1:${source.key()}", now).apply()
    }

    fun preflightFailed(source: FoundSource, now: Long = System.currentTimeMillis()) {
        prefs.edit().putLong("probe_fail:v1:${source.key()}", now).apply()
    }

    fun needsProbe(source: FoundSource, now: Long = System.currentTimeMillis()): Boolean {
        val success = prefs.getLong("probe:v1:${source.key()}", 0)
        val failure = prefs.getLong("probe_fail:v1:${source.key()}", 0)
        val played = prefs.getLong("verified:v2:${source.key()}", 0)
        val playerFailure = prefs.getLong("fail:${source.key()}", 0)
        // If the real player failed, a successful GET of some bytes is NOT proof
        // the source can decode. Retain red until a real playback succeeds.
        if (playerFailure > played && now - playerFailure in 0..FAILURE_TTL_MS) return false
        return now - maxOf(success, failure, played) !in 0..PREFLIGHT_TTL_MS
    }

    /** Only actual playback or verified MEDIA BYTES are green, never search results. */
    fun status(source: FoundSource, now: Long = System.currentTimeMillis()): String {
        val played = prefs.getLong("verified:v2:${source.key()}", 0)
        val checked = prefs.getLong("probe:v1:${source.key()}", 0)
        val failure = prefs.getLong("fail:${source.key()}", 0)
        val probeFailure = prefs.getLong("probe_fail:v1:${source.key()}", 0)
        val recentSuccess = maxOf(
            played.takeIf { now - it in 0..STATUS_TTL_MS } ?: 0L,
            checked.takeIf { now - it in 0..PREFLIGHT_TTL_MS } ?: 0L,
        )
        val recentFailure = maxOf(
            failure.takeIf { now - it in 0..FAILURE_TTL_MS } ?: 0L,
            probeFailure.takeIf { now - it in 0..PREFLIGHT_TTL_MS } ?: 0L,
        )
        return when {
            // A later network probe cannot erase an actual decoder/player failure.
            failure > played && now - failure in 0..FAILURE_TTL_MS -> "\uD83D\uDD34"
            recentFailure > recentSuccess -> "\uD83D\uDD34"
            recentSuccess > 0 -> "\uD83D\uDFE2"
            else -> "\uD83D\uDFE1"
        }
    }

    fun priority(source: FoundSource, now: Long = System.currentTimeMillis()): Int {
        val titleScore = when (status(source, now)) {
            "\uD83D\uDD34" -> -400
            "\uD83D\uDFE2" -> 35
            else -> 0
        }
        val cinejoyBonus = if (source is FoundSource.FromImported) 300 else 0
        val family = source.familyKey()
        val good = prefs.getInt("ok_count:$family", 0)
        val bad = prefs.getInt("fail_count:$family", 0)
        val familyScore = ((good - bad).coerceIn(-4, 4) * 15)
        return cinejoyBonus + titleScore + familyScore
    }

    companion object {
        private const val STATUS_TTL_MS = 30L * 60 * 1000
        private const val PREFLIGHT_TTL_MS = 20L * 60 * 1000
        private const val FAILURE_TTL_MS = 60L * 60 * 1000
    }
}
