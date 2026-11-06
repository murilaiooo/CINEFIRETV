package com.lumora

import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.model.matchesPlaybackRequest
import com.lumora.model.vodAlternativeCandidates
import com.lumora.model.deadStreamScopedKey
import com.lumora.model.playbackSourceIdentity
import com.lumora.model.streamFindSessionActive
import org.junit.Assert.*
import org.junit.Test

class PlaybackSourceIdentityTest {
    private fun film(provider: String, id: String = "42", name: String = "The Same Film") =
        Channel(
            id = id,
            name = name,
            url = "https://example.invalid/$provider/$id",
            sourceProviderId = provider,
            mediaType = MediaType.MOVIE
        )

    @Test fun `stale playback callback must not match the same numeric id from another provider`() {
        val previous = film("provider-a")
        val current = film("provider-b", name = "Another Film")
        assertFalse(current.matchesPlaybackRequest(previous))
        assertTrue(previous.matchesPlaybackRequest(previous.copy()))
    }

    @Test fun `failover considers same numeric id from another provider an alternate source`() {
        val current = film("provider-a")
        val alternate = film("provider-b")
        val unrelated = film("provider-c", name = "Different Title")
        val candidates = vodAlternativeCandidates(listOf(current, alternate), current)
        assertEquals(listOf(alternate), candidates)
        assertEquals(listOf(alternate), vodAlternativeCandidates(listOf(current, alternate), current,
            setOf(unrelated.playbackSourceIdentity())))
        assertTrue(vodAlternativeCandidates(listOf(current, alternate), current,
            setOf(alternate.playbackSourceIdentity())).isEmpty())
    }

    @Test fun `delayed stream search cannot replace an exited or superseded selection`() {
        val original = film("provider-a")
        val different = film("provider-b")
        assertTrue(streamFindSessionActive(9, 9, null, null, true))
        assertFalse(streamFindSessionActive(10, 9, null, null, true))
        assertFalse(streamFindSessionActive(9, 9, null, null, false))
        assertTrue(streamFindSessionActive(9, 9, original, original.copy(), false))
        assertFalse(streamFindSessionActive(9, 9, different, original, false))
        assertFalse(streamFindSessionActive(10, 9, original, original, true))
        assertFalse(streamFindSessionActive(9, 9, null, original, false))
    }

    @Test fun `dead-stream cooldown must be scoped to provider and media type`() {
        val a = film("provider-a")
        val b = film("provider-b")
        assertNotEquals(a.deadStreamScopedKey(), b.deadStreamScopedKey())
        assertEquals(a.deadStreamScopedKey(), a.copy(url = "https://example.invalid/renewed").deadStreamScopedKey())
    }
}
