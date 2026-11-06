package com.lumora.player.playback

import org.junit.Assert.*
import org.junit.Test

class LiveStreamTelemetryTest {
    @Test fun startsWithUnknownConnection() {
        val t = LiveStreamTelemetry()
        t.reset(1_000)
        val s = t.snapshot(2_000, 0)
        assertEquals(LiveStreamTelemetry.Phase.CONNECTING, s.phase)
        assertNull(s.networkMbps)
        assertFalse(s.firstFrameReceived)
        assertFalse(s.timedOutWithoutFrame)
    }

    @Test fun measuresRealNetworkSamplesAndExpiresThem() {
        val t = LiveStreamTelemetry()
        t.reset(1_000)
        t.networkSample(1_000_000, 1_000, 2_000)
        assertEquals(8.0, t.snapshot(2_100, 3_000).networkMbps!!, 0.01)
        assertEquals(3_000L, t.snapshot(2_100, 3_000).bufferedMs)
        assertNull(t.snapshot(11_000, 3_000).networkMbps)
    }

    @Test fun readyAloneIsNotProofOfVideo() {
        val t = LiveStreamTelemetry()
        t.reset(0)
        t.setPhase(LiveStreamTelemetry.Phase.READY)
        assertTrue(t.snapshot(10_000, 0).timedOutWithoutFrame)
        assertTrue(t.firstFrame())
        assertFalse(t.firstFrame())
        assertTrue(t.snapshot(10_001, 0).firstFrameReceived)
        assertFalse(t.snapshot(10_001, 0).timedOutWithoutFrame)
    }

    @Test fun staleVideoEventsCannotCertifyTheNewStream() {
        val t = LiveStreamTelemetry()
        t.reset(0)
        assertFalse(t.firstFrameForPeriod(44, 45, true))
        assertFalse(t.firstFrameForPeriod(45, 45, false))
        assertFalse(t.firstFrameForPeriod(null, 45, true))
        assertFalse(t.snapshot(10_000, 0).firstFrameReceived)
        assertTrue(t.firstFrameForPeriod(45, 45, true))
        assertTrue(t.snapshot(10_001, 0).firstFrameReceived)
        assertFalse(t.firstFrameForPeriod(45, 45, true))
    }

    @Test fun failureAndBufferingArePerStreamOnly() {
        val t = LiveStreamTelemetry()
        t.reset(0)
        t.setPhase(LiveStreamTelemetry.Phase.BUFFERING)
        assertEquals(LiveStreamTelemetry.Phase.BUFFERING, t.snapshot(3_000, 0).phase)
        t.fail("ERROR_CODE_IO_NETWORK_CONNECTION_FAILED")
        assertEquals("ERROR_CODE_IO_NETWORK_CONNECTION_FAILED", t.snapshot(10_000, 0).errorCode)
        t.reset(11_000)
        assertNull(t.snapshot(12_000, 0).errorCode)
        assertFalse(t.snapshot(12_000, 0).timedOutWithoutFrame)
    }
}
