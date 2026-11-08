// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** Issue #34: request accounting never records credentials, ids or query strings. */
class NetworkStatsTest {
    @Test fun templatesDropIdsCredentialsAndDeepPaths() {
        assertEquals("panel.example/player_api.php",
            NetworkStats.template("panel.example", listOf("player_api.php")))
        assertEquals("panel.example/movie/*/*",
            NetworkStats.template("panel.example", listOf("movie", "user123", "pass456", "9001.mkv")))
        assertEquals("api.themoviedb.org/*/movie/*",
            NetworkStats.template("api.themoviedb.org", listOf("3", "movie", "550", "credits")))
        // Letters-only Xtream credentials are masked by position, not by their shape.
        assertEquals("panel.example/live/*/*",
            NetworkStats.template("panel.example", listOf("live", "joao", "segredo", "77.ts")))
        assertEquals("panel.example/*", NetworkStats.template("panel.example", listOf("JoaoSilva")))
        val secret = "eyJhbGciOiJIUzI1NiJ9abcdefabcdef"
        assertFalse(NetworkStats.template("cdn.example", listOf("hls", secret, "index.m3u8")).contains(secret))
    }
}
