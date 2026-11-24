package com.lumora.player

/** Memory budgets are allocator targets, not a promise of an exact total process RSS. */
internal enum class BufferProfile { FAST, BALANCED, STABLE;
    companion object {
        fun fromPreference(value: String?, legacyExtra: Boolean): BufferProfile =
            entries.firstOrNull { it.name == value } ?: if (legacyExtra) STABLE else BALANCED
    }
}

internal data class BufferBudget(val minMs: Long, val maxMs: Long, val startMs: Long,
    val rebufferMs: Long, val bytes: Int) {
    fun startupMs(rebuffering: Boolean, targetLiveOffsetMs: Long?): Long {
        val desired = if (rebuffering) rebufferMs else startMs
        // Media3's target reflects the real manifest/default live edge. Never demand
        // more than half that offset to start, which could deadlock on a short window.
        return if (targetLiveOffsetMs != null && targetLiveOffsetMs > 0)
            minOf(desired, (targetLiveOffsetMs / 2).coerceAtLeast(250))
        else desired
    }
}

internal object PlaybackBufferPolicy {
    private const val MIB = 1024 * 1024
    fun budget(profile: BufferProfile, live: Boolean, memoryClassMb: Int, lowRam: Boolean,
        small: Boolean): BufferBudget {
        if (small) return BufferBudget(8_000, 20_000, 1_000, 2_000, 24 * MIB)
        val upperMb = when (profile) {
            BufferProfile.FAST -> 64
            BufferProfile.BALANCED -> 128
            BufferProfile.STABLE -> 160
        }
        val deviceMb = (memoryClassMb / 3).coerceIn(24, if (lowRam) 64 else 160)
        val bytes = minOf(upperMb, deviceMb) * MIB
        return when (profile) {
            BufferProfile.FAST -> if (live) BufferBudget(8_000, 30_000, 1_000, 3_000, bytes)
                else BufferBudget(15_000, 45_000, 1_500, 3_000, bytes)
            BufferProfile.BALANCED -> if (live) BufferBudget(20_000, 75_000, 2_500, 8_000, bytes)
                else BufferBudget(35_000, 120_000, 2_500, 5_000, bytes)
            BufferProfile.STABLE -> if (live) BufferBudget(30_000, 150_000, 2_500, 10_000, bytes)
                else BufferBudget(50_000, 300_000, 3_000, 8_000, bytes)
        }
    }
}
