package com.lumora.sports

import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.model.playbackSourceIdentity

/** Conservative boundary between schedule metadata and a current playable lineup. */
internal object SportsSafety {
    const val LIVE_FRESH_MS = 5 * 60_000L
    private const val MAX_LIVE_AGE_MS = 8 * 60 * 60_000L

    fun currentFixture(fixture: SportsFixture, fetchedAt: Long, now: Long, today: Boolean): SportsFixture {
        val fresh = now - fetchedAt in 0..LIVE_FRESH_MS
        val plausibleLive = now - fixture.kickoff in 0..MAX_LIVE_AGE_MS
        return if (fixture.status.isLive && (!fresh || !plausibleLive || !today))
            fixture.copy(status = SportsStatus.UNCONFIRMED, statusText = null)
        else if (fixture.status == SportsStatus.SCHEDULED && fixture.kickoff < now - LIVE_FRESH_MS)
            fixture.copy(status = SportsStatus.UNCONFIRMED, statusText = null)
        else fixture
    }

    /** Raw EPG IDs cannot disambiguate conflicting provider rows. Fail closed. */
    fun unambiguousChannels(channels: Collection<Channel>): Map<String, Channel> =
        channels.filter { it.mediaType == MediaType.LIVE && it.id.isNotBlank() && it.url.isNotBlank() }
            .groupBy { it.id }.mapNotNull { (id, copies) ->
                copies.first().takeIf { copies.map { c -> Triple(c.playbackSourceIdentity(), c.url, c.tvgId) }.distinct().size == 1 }
                    ?.let { id to it }
            }.toMap()

    fun currentMatch(item: SportsMatchItem, fetchedAt: Long, now: Long, today: Boolean): SportsMatchItem {
        val fixture = currentFixture(item.fixture, fetchedAt, now, today)
        return if (fixture.status.isLive) item.copy(fixture = fixture)
        else item.copy(fixture = fixture, channels = emptyList(), guideTitles = emptyMap(), broadcastNames = emptyMap())
    }
}
