package com.lumora

import com.lumora.StreamSourceProbe.Kind
import org.junit.Assert.*
import org.junit.Test

class SourceKindTest {
    @Test fun recognisesPlaylistsWhateverTheAddressSays() {
        assertEquals(Kind.HLS, StreamSourceProbe.kindOf("application/octet-stream", "#EXTM3U\n#EXT-X-VERSION:3"))
        assertEquals(Kind.HLS, StreamSourceProbe.kindOf("text/html", "\uFEFF\n#EXTM3U"))
        assertEquals(Kind.DASH, StreamSourceProbe.kindOf("text/plain", "<?xml version=\"1.0\"?><MPD>"))
        assertEquals(Kind.WEB_PAGE, StreamSourceProbe.kindOf("text/html", "<!DOCTYPE html>"))
        assertEquals(Kind.WEB_PAGE, StreamSourceProbe.kindOf("application/json", "{\"error\":1}"))
        assertEquals(Kind.OTHER, StreamSourceProbe.kindOf("video/mp4", "    ftypisom"))
    }
    @Test fun webPagesDoNotSpendTheAttemptsButTheSearchStillEnds() {
        val budget = SourceAttemptBudget(3)
        repeat(3) { assertTrue(budget.take("page$it")); budget.forgive() }
        assertFalse(budget.exhausted)
        repeat(3) { assertTrue(budget.take("film$it")); budget.forgive() }
        assertTrue(budget.exhausted)
        assertFalse(budget.take("another"))
    }
}
