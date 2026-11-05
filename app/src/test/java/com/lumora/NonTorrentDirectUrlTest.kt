package com.lumora

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NonTorrentDirectUrlTest {
    @Test fun allowsOrdinaryHttpStreaming() {
        assertTrue(isAllowedNonTorrentDirectUrl("https://cdn.example.org/movie.m3u8?token=abc"))
        assertTrue(isAllowedNonTorrentDirectUrl("http://cdn.example.org/movie.mp4"))
        assertTrue(isAllowedNonTorrentDirectUrl("https://cdn.example.org/movie.mkv?signature=a%2Fb"))
    }

    @Test fun rejectsMagnetAndTorrentMedia() {
        assertFalse(isAllowedNonTorrentDirectUrl("magnet:?xt=urn:btih:1234"))
        assertFalse(isAllowedNonTorrentDirectUrl("https://cdn.example.org/release.torrent"))
        assertFalse(isAllowedNonTorrentDirectUrl("https://cdn.example.org/release.TORRENT?key=abc"))
        assertFalse(isAllowedNonTorrentDirectUrl("https://cdn.example.org/?src=magnet%3A%3Fxt%3Durn%3Abtih%3A1234"))
        assertFalse(isAllowedNonTorrentDirectUrl("https://cdn.example.org/file?xt=urn:btih:1234"))
        assertFalse(isAllowedNonTorrentDirectUrl("content://downloads/123"))
    }
}
