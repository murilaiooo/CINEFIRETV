package com.lumora.catalog

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * One successful refresh per local calendar day, including when the app stays open
 * overnight. Failed attempts are rate-limited so an offline TV keeps its last hero
 * without retrying on every focus or catalog navigation event.
 */
internal object CatalogHeroDailyPolicy {
    const val RETRY_AFTER_FAILURE_MS = 60L * 60L * 1000L

    fun localDay(nowMs: Long, zone: TimeZone = TimeZone.getDefault()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = zone }.format(Date(nowMs))

    fun needsRefresh(
        today: String,
        lastSuccessfulDay: String?,
        lastAttemptMs: Long,
        nowMs: Long,
        zone: TimeZone = TimeZone.getDefault(),
    ): Boolean {
        if (lastSuccessfulDay == today) return false
        return lastAttemptMs <= 0L ||
            // Yesterday's attempt must never postpone today's first check.
            localDay(lastAttemptMs, zone) != today ||
            nowMs < lastAttemptMs ||
            nowMs - lastAttemptMs >= RETRY_AFTER_FAILURE_MS
    }

    /** Do not jump to another highlighted film when the daily list is reordered. */
    fun preservedIndex(previousId: String?, newIds: List<String>, previousIndex: Int): Int {
        if (newIds.isEmpty()) return 0
        val matching = previousId?.let { newIds.indexOf(it) } ?: -1
        return if (matching >= 0) matching else previousIndex.coerceIn(0, newIds.lastIndex)
    }
}
