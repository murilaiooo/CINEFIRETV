package com.lumora

import android.content.Context
import android.content.SharedPreferences
import com.lumora.model.Channel
import java.security.MessageDigest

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
    fun status(source: FoundSource, now: Long = System.currentTimeMillis()): String =
        statusForKey(source.key(), now)

    private fun statusForKey(key: String, now: Long): String {
        val played = prefs.getLong("verified:v2:$key", 0)
        val checked = prefs.getLong("probe:v1:$key", 0)
        val failure = prefs.getLong("fail:$key", 0)
        val probeFailure = prefs.getLong("probe_fail:v1:$key", 0)
        val recentSuccess = maxOf(
            played.takeIf { now - it in 0..STATUS_TTL_MS } ?: 0L,
            checked.takeIf { now - it in 0..PREFLIGHT_TTL_MS } ?: 0L,
        )
        val recentFailure = maxOf(
            // A later successful playback permanently supersedes an older failure.
            // When success expires, the source becomes yellow, not falsely red again.
            failure.takeIf { it > played && now - it in 0..FAILURE_TTL_MS } ?: 0L,
            probeFailure.takeIf {
                it > maxOf(played, checked) && now - it in 0..PREFLIGHT_TTL_MS
            } ?: 0L,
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

    /** Exact library version identity, including its episode and stream URL. */
    fun channelKey(channel: Channel): String {
        val raw = "${channel.mediaType}|${channel.id}|${channel.season}|${channel.episodeNum}|${channel.url}"
        val scoped = if (channel.mediaType == com.lumora.model.MediaType.LIVE)
            raw + "|" + channel.sourceProviderId + "|" + channel.pluginId + "|" + channel.stalkerCmd else raw
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(scoped.toByteArray(Charsets.UTF_8))
            .take(12).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        return "library:v1:$digest"
    }

    fun channelConfirmed(channel: Channel, now: Long = System.currentTimeMillis()) {
        prefs.edit().putLong("verified:v2:${channelKey(channel)}", now).apply()
    }

    fun channelFailed(channel: Channel, now: Long = System.currentTimeMillis()) {
        prefs.edit().putLong("fail:${channelKey(channel)}", now).apply()
    }

    fun channelPreflightPassed(channel: Channel, now: Long = System.currentTimeMillis()) {
        prefs.edit().putLong("probe:v1:${channelKey(channel)}", now).apply()
    }

    fun channelPreflightFailed(channel: Channel, now: Long = System.currentTimeMillis()) {
        prefs.edit().putLong("probe_fail:v1:${channelKey(channel)}", now).apply()
    }

    fun channelNeedsProbe(channel: Channel, now: Long = System.currentTimeMillis()): Boolean {
        if (!channel.url.startsWith("http://", true) && !channel.url.startsWith("https://", true)) return false
        val key = channelKey(channel)
        val success = prefs.getLong("probe:v1:$key", 0)
        val failure = prefs.getLong("probe_fail:v1:$key", 0)
        val played = prefs.getLong("verified:v2:$key", 0)
        val playerFailure = prefs.getLong("fail:$key", 0)
        if (playerFailure > played && now - playerFailure in 0..FAILURE_TTL_MS) return false
        return now - maxOf(success, failure, played) !in 0..PREFLIGHT_TTL_MS
    }

    fun channelStatus(channel: Channel, now: Long = System.currentTimeMillis()): String =
        statusForKey(channelKey(channel), now)

    companion object {
        private const val STATUS_TTL_MS = 30L * 60 * 1000
        private const val PREFLIGHT_TTL_MS = 20L * 60 * 1000
        private const val FAILURE_TTL_MS = 60L * 60 * 1000
    }
}
