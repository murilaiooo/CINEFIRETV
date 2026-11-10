package com.lumora.player

/**
 * How long to wait before replaying a single-source live channel's exact URL after a hard
 * player error, or null when the retries are spent.
 *
 * A transport failure (timeout, reset, 5xx, 429, 509 throttle) often clears within seconds,
 * so it gets the full escalating schedule. A definitive HTTP refusal (403 Forbidden, 404, 410)
 * almost never does: the full 5 s + 15 s + 30 s schedule left the viewer on a black screen for
 * roughly a minute before the error dialog appeared. Those get one short retry (some panels
 * answer 403 for a moment while a previous connection is still being released) and then the
 * terminal Retry/Back choices.
 */
internal object LiveRetryPolicy {
    private val TRANSIENT_DELAYS_MS = longArrayOf(5_000L, 15_000L, 30_000L)
    private const val DEFINITIVE_DELAY_MS = 2_000L

    private fun isDefinitiveHttpRefusal(httpStatus: Int?): Boolean =
        httpStatus != null && httpStatus in 400..499 && httpStatus != 408 && httpStatus != 429

    fun delayFor(attempt: Int, httpStatus: Int?): Long? {
        if (attempt < 0) return null
        if (isDefinitiveHttpRefusal(httpStatus)) {
            return if (attempt == 0) DEFINITIVE_DELAY_MS else null
        }
        return TRANSIENT_DELAYS_MS.getOrNull(attempt)
    }
}
