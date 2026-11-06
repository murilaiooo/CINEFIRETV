package com.lumora.cache

import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.model.playbackProgressKey
import org.junit.Assert.*
import org.junit.Test

class PlaybackPositionMigrationTest {
    private data class Progress(val channel: Channel?, val timestamp: Long)
    private fun film(provider: String, id: String = "42") = Channel(
        id = id, name = "Film $provider", url = "https://example.invalid/$provider/$id",
        mediaType = MediaType.MOVIE, sourceProviderId = provider
    )

    @Test fun `provider-scoped playback keys distinguish overlapping numeric ids`() {
        val a = film("a")
        val b = film("b")
        assertNotEquals(a.playbackProgressKey(), b.playbackProgressKey())
        assertEquals(a.playbackProgressKey(), a.copy(url = "https://example.invalid/renewed").playbackProgressKey())
    }

    @Test fun `legacy progress with source snapshot is migrated without changing the data`() {
        val a = film("a")
        val old = Progress(a, 123L)
        val noSnapshot = Progress(null, 456L)
        val entries = mutableMapOf("42" to old, "unknown" to noSnapshot)
        assertTrue(rekeyLegacyPlaybackPositions(entries, { it.channel }, { it.timestamp }))
        assertFalse(entries.containsKey("42"))
        assertSame(old, entries[a.playbackProgressKey()])
        assertSame(noSnapshot, entries["unknown"])
    }

    @Test fun `newer scoped entry takes priority over older legacy entry`() {
        val a = film("a")
        val older = Progress(a, 100L)
        val newer = Progress(a, 200L)
        val entries = mutableMapOf("42" to older, a.playbackProgressKey() to newer)
        assertTrue(rekeyLegacyPlaybackPositions(entries, { it.channel }, { it.timestamp }))
        assertSame(newer, entries[a.playbackProgressKey()])
        assertEquals(1, entries.size)
    }
}
