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
            .putLong("ok:$key", now)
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
     * Minimal picker indicator:
     * green: recently played OR a direct source returned by the current source search;
     * red: its actual playback failed recently; yellow: the plugin still needs resolving.
     * A green discovery is a responsiveness hint, not a promise that all segments decode.
     */
    fun status(source: FoundSource, now: Long = System.currentTimeMillis()): String {
        val ok = prefs.getLong("ok:${source.key()}", 0)
        val fail = prefs.getLong("fail:${source.key()}", 0)
        return when {
            fail > ok && now - fail in 0..FAILURE_TTL_MS -> "\uD83D\uDD34"
            ok > fail && now - ok in 0..STATUS_TTL_MS -> "\uD83D\uDFE2"
            source is FoundSource.FromImported -> "\uD83D\uDFE2"
            source is FoundSource.FromSite -> "\uD83D\uDFE2"
            source is FoundSource.FromStremio && source.stream.url != null && !source.isTorrent -> "\uD83D\uDFE2"
            else -> "\uD83D\uDFE1"
        }
    }

    fun priority(source: FoundSource, now: Long = System.currentTimeMillis()): Int {
        val ok = prefs.getLong("ok:${source.key()}", 0)
        val fail = prefs.getLong("fail:${source.key()}", 0)
        val titleScore = when {
            fail > ok && now - fail in 0..FAILURE_TTL_MS -> -400
            ok > fail && now - ok in 0..STATUS_TTL_MS -> 35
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
        private const val STATUS_TTL_MS = 7L * 24 * 60 * 60 * 1000
        private const val FAILURE_TTL_MS = 60L * 60 * 1000
    }
}
