package com.lumora

import com.lumora.model.Channel
import org.junit.Assert.*
import org.junit.Test

class UnifiedCandidatePolicyTest {
    @Test fun credentialsArePrivateAndIdentityIsScoped() {
        val a = Channel(id="42",name="Fixture",url="https://example.invalid/secret",
            sourceProviderId="a",streamHeaders=mapOf("Authorization" to "private-token"))
        val b = a.copy(sourceProviderId="b")
        val c = a.copy(streamHeaders=mapOf("Authorization" to "different-token"))
        assertNotEquals(a.streamCandidate().id,b.streamCandidate().id)
        assertNotEquals(a.streamCandidate().id,c.streamCandidate().id)
        assertFalse(a.streamCandidate().toString().contains("secret"))
        assertFalse(a.streamCandidate().transport.toString().contains("private-token"))
        assertEquals(a.streamCandidate().id,a.streamCandidate().id)
    }
    @Test fun greenRequiresPlaybackAndDecays() {
        val now = 10_000_000L
        assertEquals(SourceAvailability.UNKNOWN,SourceEvidencePolicy.status(0,0,now,0,now))
        assertEquals(SourceAvailability.PLAYABLE,SourceEvidencePolicy.status(now,0,0,0,now))
        assertEquals(SourceAvailability.FAILED,SourceEvidencePolicy.status(now-1000,now,now,0,now))
        assertEquals(SourceAvailability.UNKNOWN,SourceEvidencePolicy.status(0,now,0,0,now+SourceEvidencePolicy.FAILURE_TTL+1))
        assertFalse(SourceEvidencePolicy.playbackVerified(false,false,5000,true))
        assertFalse(SourceEvidencePolicy.playbackVerified(true,false,100,true))
        assertTrue(SourceEvidencePolicy.playbackVerified(true,false,1500,true))
        assertTrue(SourceEvidencePolicy.playbackVerified(false,true,1500,true))
        assertFalse(SourceEvidencePolicy.playbackVerified(true,false,1500,false))
    }
    @Test fun fallbackBudgetNeverRepeatsAndStops() {
        val b=SourceAttemptBudget(3)
        assertTrue(b.take("a")); assertFalse(b.take("a"))
        assertTrue(b.take("b")); assertTrue(b.take("c"))
        assertTrue(b.exhausted); assertFalse(b.take("d"))
    }
    @Test fun failureTaxonomyIsTypedAndResolutionHintIsNotProof() {
        assertEquals(CandidateFailure.HTTP_AUTH,candidateFailure(403,2004))
        assertEquals(CandidateFailure.HTTP_MISSING,candidateFailure(404,2004))
        assertEquals(CandidateFailure.TIMEOUT,candidateFailure(null,2002))
        assertEquals(CandidateFailure.CODEC,candidateFailure(null,4003))
        assertEquals(2160,candidateResolution("Fixture 4K"))
        assertNull(candidateResolution("Fixture"))
    }
    @Test fun expiredFailureDoesNotReviveOlderGreen() {
        val now = 10_000_000L
        val failed = now-SourceEvidencePolicy.FAILURE_TTL-1
        assertEquals(SourceAvailability.UNKNOWN,SourceEvidencePolicy.status(failed-1000,failed,0,0,now))
    }
    @Test fun probesDoNotForwardCredentialsToOtherOrigins() {
        val headers = mapOf("Authorization" to "private", "Cookie" to "session")
        assertEquals(headers,StreamSourceProbe.probeHeaders("https://example.invalid/a","https://example.invalid/b",headers))
        assertTrue(StreamSourceProbe.probeHeaders("https://example.invalid/a","https://other.invalid/b",headers).isEmpty())
        assertTrue(StreamSourceProbe.probeHeaders("https://example.invalid/a","http://example.invalid/b",headers).isEmpty())
    }
    @Test fun headerOrderDoesNotChangeKeyButCredentialsDo() {
        assertEquals(sourceHeaderIdentity(linkedMapOf("A" to "1","B" to "2")),
            sourceHeaderIdentity(linkedMapOf("b" to "2","a" to "1")))
        assertNotEquals(sourceHeaderIdentity(mapOf("A" to "1")),sourceHeaderIdentity(mapOf("A" to "2")))
    }
}
