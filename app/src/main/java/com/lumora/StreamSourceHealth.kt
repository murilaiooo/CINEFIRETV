package com.lumora

import android.content.Context
import android.content.SharedPreferences
import com.lumora.model.Channel

/** Evidence is per candidate, never a provider-wide availability claim. Only hashes are persisted. */
internal class StreamSourceHealth(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("cinefire_source_health", Context.MODE_PRIVATE)

    init {
        synchronized(migrationLock) {
            if (!prefs.getBoolean("health_schema_v3",false)) {
                // Legacy search keys contained raw URLs/tokens. Drop only the obsolete health cache.
                val edit = prefs.edit()
                prefs.all.keys.filter { it.startsWith("verified:v2:") || it.startsWith("fail:") ||
                    it.startsWith("probe:v1:") || it.startsWith("probe_fail:v1:") ||
                    it.startsWith("ok_count:") || it.startsWith("fail_count:") }.forEach { edit.remove(it) }
                edit.putBoolean("health_schema_v3",true).apply()
            }
        }
    }
    private fun played(id: String) = prefs.getLong("played3:$id",0)
    private fun failedAt(id: String) = prefs.getLong("failed3:$id",0)
    private fun checked(id: String) = prefs.getLong("checked3:$id",0)
    private fun probeFailed(id: String) = prefs.getLong("probeFailed3:$id",0)

    private fun recordPlayed(id: String, now: Long) = prefs.edit().putLong("played3:$id",now)
        .remove("failed3:$id").apply()
    private fun recordFailed(id: String, now: Long) = prefs.edit().putLong("failed3:$id",now).apply()
    private fun recordProbe(id: String, now: Long, success: Boolean) {
        prefs.edit().putLong(if (success) "checked3:$id" else "probeFailed3:$id",now).apply()
    }

    fun confirmed(source: FoundSource, now: Long = System.currentTimeMillis()) {
        recordPlayed(source.key(),now)
        updateFamily(source,now,1)
    }
    fun failed(source: FoundSource, now: Long = System.currentTimeMillis()) {
        recordFailed(source.key(),now)
        updateFamily(source,now,-1)
    }
    private fun updateFamily(source: FoundSource, now: Long, direction: Int) {
        val key = sourceDigest(source.familyKey())
        val last = prefs.getLong("familyAt3:$key",0)
        val old = if (SourceEvidencePolicy.recent(last,now,24L*60*60*1000))
            prefs.getInt("familyScore3:$key",0) else 0
        prefs.edit().putLong("familyAt3:$key",now)
            .putInt("familyScore3:$key",(old+direction).coerceIn(-4,4)).apply()
    }

    fun preflightPassed(source: FoundSource, now: Long = System.currentTimeMillis()) = recordProbe(source.key(),now,true)
    fun preflightFailed(source: FoundSource, now: Long = System.currentTimeMillis()) = recordProbe(source.key(),now,false)
    private fun needsProbe(id: String, now: Long): Boolean =
        !SourceEvidencePolicy.recent(maxOf(played(id),failedAt(id),checked(id),probeFailed(id)),now,SourceEvidencePolicy.PROBE_TTL)
    fun needsProbe(source: FoundSource, now: Long = System.currentTimeMillis()) = needsProbe(source.key(),now)

    private fun statusForKey(id: String, now: Long): SourceAvailability =
        SourceEvidencePolicy.status(played(id),failedAt(id),checked(id),probeFailed(id),now)
    private fun SourceAvailability.dot(): String = when(this) {
        SourceAvailability.PLAYABLE -> "\uD83D\uDFE2"
        SourceAvailability.FAILED -> "\uD83D\uDD34"
        SourceAvailability.UNKNOWN -> "\uD83D\uDFE1"
    }
    fun status(source: FoundSource, now: Long = System.currentTimeMillis()) = statusForKey(source.key(),now).dot()

    fun priority(source: FoundSource, now: Long = System.currentTimeMillis()): Int {
        val key = source.key()
        val state = statusForKey(key,now)
        if (state == SourceAvailability.FAILED) return -1000
        val family = sourceDigest(source.familyKey())
        val familyScore = if (SourceEvidencePolicy.recent(prefs.getLong("familyAt3:$family",0),now,24L*60*60*1000))
            prefs.getInt("familyScore3:$family",0)*10 else 0
        val preferred = if (source is FoundSource.FromImported) 300 else 0
        val evidence = if (state == SourceAvailability.PLAYABLE) 120
            else if (SourceEvidencePolicy.recent(checked(key),now,SourceEvidencePolicy.PROBE_TTL)) 10 else 0
        return preferred + evidence + familyScore - performancePenalty(key,now)
    }

    private fun performancePenalty(id: String, now: Long): Int {
        if (!SourceEvidencePolicy.recent(prefs.getLong("sampleAt3:$id",0),now,SourceEvidencePolicy.PLAYABLE_TTL)) return 0
        val first = prefs.getLong("firstFrame3:$id",0)
        val stall = prefs.getLong("stall3:$id",0)
        return (first/1000 + stall/1000).coerceIn(0,40).toInt()
    }
    fun sample(id: String, firstFrameMs: Long, stallMs: Long, now: Long = System.currentTimeMillis()) {
        if (!id.startsWith("candidate:v3:")) return
        prefs.edit().putLong("sampleAt3:$id",now)
            .putLong("firstFrame3:$id",firstFrameMs.coerceIn(0,120_000))
            .putLong("stall3:$id",stallMs.coerceIn(0,600_000)).apply()
    }
    fun failureClass(id: String, kind: CandidateFailure) {
        if (id.startsWith("candidate:v3:")) prefs.edit().putString("failureKind3:$id",kind.name).apply()
    }
    fun channelKey(channel: Channel): String = channel.streamCandidate().id
    fun channelConfirmed(channel: Channel, now: Long = System.currentTimeMillis()) = recordPlayed(channelKey(channel),now)
    fun channelFailed(channel: Channel, now: Long = System.currentTimeMillis()) = recordFailed(channelKey(channel),now)
    fun channelPreflightPassed(channel: Channel, now: Long = System.currentTimeMillis()) = recordProbe(channelKey(channel),now,true)
    fun channelPreflightFailed(channel: Channel, now: Long = System.currentTimeMillis()) = recordProbe(channelKey(channel),now,false)
    fun channelNeedsProbe(channel: Channel, now: Long = System.currentTimeMillis()): Boolean =
        isAllowedNonTorrentDirectUrl(channel.url) && needsProbe(channelKey(channel),now)
    fun channelStatus(channel: Channel, now: Long = System.currentTimeMillis()) = statusForKey(channelKey(channel),now).dot()
    fun channelPriority(channel: Channel, now: Long = System.currentTimeMillis()): Int =
        when (statusForKey(channelKey(channel),now)) {
            SourceAvailability.PLAYABLE -> 120 - performancePenalty(channelKey(channel),now)
            SourceAvailability.FAILED -> -1000
            SourceAvailability.UNKNOWN -> 0
        }

    companion object { private val migrationLock = Any() }
}
