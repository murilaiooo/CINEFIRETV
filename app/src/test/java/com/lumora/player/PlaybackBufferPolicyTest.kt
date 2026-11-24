package com.lumora.player

import org.junit.Assert.*
import org.junit.Test
import javax.net.ssl.SSLHandshakeException

class PlaybackBufferPolicyTest {
    @Test fun oldExtraPreferenceMapsWithoutDataMigration() {
        assertEquals(BufferProfile.STABLE, BufferProfile.fromPreference(null, true))
        assertEquals(BufferProfile.BALANCED, BufferProfile.fromPreference(null, false))
        assertEquals(BufferProfile.FAST, BufferProfile.fromPreference("FAST", true))
    }
    @Test fun stableVodHasLongerCeilingButMemoryAlwaysBounded() {
        val live = PlaybackBufferPolicy.budget(BufferProfile.STABLE,true,192,true,false)
        val vod = PlaybackBufferPolicy.budget(BufferProfile.STABLE,false,192,true,false)
        assertTrue(vod.maxMs > live.maxMs)
        assertEquals(64 * 1024 * 1024, vod.bytes)
        assertEquals(vod.bytes, live.bytes)
        assertTrue(PlaybackBufferPolicy.budget(BufferProfile.STABLE,false,512,false,true).bytes < vod.bytes)
    }
    @Test fun shortLiveWindowCannotDemandTenSecondsBeforeStarting() {
        val live = PlaybackBufferPolicy.budget(BufferProfile.STABLE,true,192,true,false)
        assertEquals(1250L, live.startupMs(true,2500))
        assertEquals(10_000L, live.startupMs(true,null))
    }
    @Test fun recoveryBudgetIsFiniteUntilExplicitReset() {
        val budget = PlaybackRecoveryBudget(4)
        repeat(4) { assertTrue(budget.take()) }
        assertFalse(budget.take())
        assertFalse(budget.take())
        budget.reset()
        assertTrue(budget.take())
    }
    @Test fun deterministicErrorsDoNotRetrySameUrl() {
        assertEquals(PlaybackFailure.TLS,PlaybackFailurePolicy.classify(2001,SSLHandshakeException("fixture")))
        assertEquals(PlaybackFailure.CODEC, PlaybackFailurePolicy.classify(4003))
        assertEquals(PlaybackFailure.DRM, PlaybackFailurePolicy.classify(6001))
        assertEquals(PlaybackFailure.INVALID_MEDIA, PlaybackFailurePolicy.classify(3001))
        assertEquals(PlaybackFailure.NETWORK, PlaybackFailurePolicy.classify(2002))
    }
    @Test fun readThroughCacheRejectsSignedAndNonProgressiveInputs() {
        assertTrue(VodReadThroughCache.eligible("https://example.invalid/movie.mp4",null,false,false))
        assertFalse(VodReadThroughCache.eligible("https://example.invalid/movie.mp4?token=x",null,false,false))
        assertFalse(VodReadThroughCache.eligible("https://example.invalid/live.m3u8",null,false,false))
        assertFalse(VodReadThroughCache.eligible("https://example.invalid/movie.mp4",null,true,false))
        assertFalse(VodReadThroughCache.eligible("https://example.invalid/movie.mp4",null,false,true))
    }
}
