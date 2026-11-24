package com.lumora.subtitles

import androidx.media3.common.MimeTypes
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SubtitleFilesTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun srtShiftChangesCueTimesButNotDialogue() = runBlocking {
        val original = tmp.newFile("sample.srt")
        original.writeText("1\n00:00:01,000 --> 00:00:03,000\nClock 00:00:02,000\n")
        val shifted = SubtitleFiles.shift(original, 500) ?: error("SRT shift failed")
        assertTrue(shifted.readText().contains("00:00:01,500 --> 00:00:03,500"))
        assertTrue(shifted.readText().contains("Clock 00:00:02,000"))
        assertTrue(original.readText().contains("00:00:01,000"))
    }

    @Test fun vttShiftPreservesCueSettingsAndClampsNegativeStart() = runBlocking {
        val original = tmp.newFile("sample.vtt")
        original.writeText("WEBVTT\n\n00:01.000 --> 00:03.000 align:start\nQA text\n")
        val shifted = SubtitleFiles.shift(original, -1500) ?: error("VTT shift failed")
        assertTrue(shifted.readText().contains("00:00:00.000 --> 00:00:01.500 align:start"))
        assertEquals(MimeTypes.TEXT_VTT, SubtitleFiles.mimeTypeFor(original))
    }

    @Test fun assUsesSsaDecoderButIsNotRetimedBySrtParser() = runBlocking {
        val original = tmp.newFile("sample.ass")
        original.writeText("[Events]\nDialogue: 0,0:00:01.00,0:00:03.00,Default,QA\n")
        assertEquals(MimeTypes.TEXT_SSA, SubtitleFiles.mimeTypeFor(original))
        assertNull(SubtitleFiles.shift(original, 500))
    }
}
