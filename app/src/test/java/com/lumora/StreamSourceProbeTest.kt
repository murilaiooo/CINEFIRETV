package com.lumora

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Preflight must reject error pages and empty/non-media payloads, even with HTTP 200. */
class StreamSourceProbeTest {
    @Test fun hlsMasterSelectsTheActualVariantUri() {
        val master = "#EXTM3U\n#EXT-X-MEDIA:TYPE=AUDIO,URI=\"audio/playlist.m3u8\"\n" +
            "#EXT-X-STREAM-INF:BANDWIDTH=853000,RESOLUTION=640x360\n360p/playlist.m3u8\n" +
            "#EXT-X-STREAM-INF:BANDWIDTH=8128000,RESOLUTION=1920x1080\n1080p/playlist.m3u8\n"
        assertEquals("360p/playlist.m3u8", StreamSourceProbe.firstVariant(master))
    }

    @Test fun hlsMediaPlaylistPicksFirstRealSegmentNotInitializationLine() {
        val playlist = "#EXTM3U\n#EXT-X-MAP:URI=\"init.png\"\n" +
            "#EXTINF:4.004,\nseg-v0.png\n#EXTINF:4.004,\nseg-v1.png\n"
        assertEquals("seg-v0.png", StreamSourceProbe.firstMediaSegment(playlist))
    }

    @Test fun disguisedMp4BytesPassButHtml200NeverPasses() {
        val mp4 = byteArrayOf(0, 0, 0, 28) + "ftypisom".toByteArray() + ByteArray(52)
        val cmaf = byteArrayOf(0, 0, 0, 24) + "stypmsdh".toByteArray() + ByteArray(52)
        assertTrue(StreamSourceProbe.looksLikeMediaBytes(mp4))
        assertTrue(StreamSourceProbe.looksLikeMediaBytes(cmaf))
        assertFalse(StreamSourceProbe.looksLikeMediaBytes(
            "<html><body>Removed 404</body></html>".toByteArray()
        ))
        assertFalse(StreamSourceProbe.looksLikeMediaBytes(ByteArray(0)))
    }
}
