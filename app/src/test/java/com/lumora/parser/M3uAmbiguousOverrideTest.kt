// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora.parser

import com.lumora.data.IptvProviderStore
import com.lumora.model.IptvProviderConfig
import com.lumora.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Issue #15: ambiguous M3U entries (no tvg-type, no Xtream path, no guide identity, no 24/7
 * marker and no VOD context) stay in Live TV by default; the provider-level owner override
 * turns exactly those entries - and nothing with a stronger signal - into Movies/Series.
 */
class M3uAmbiguousOverrideTest {
    private val playlist = """
        #EXTM3U
        #EXTINF:-1 group-title="Diversos",Ambiguous Title
        https://ex.com/vod/ambiguous.mp4
        #EXTINF:-1 group-title="Diversos",Ambiguous HLS
        https://ex.com/vod/ambiguous/index.m3u8
        #EXTINF:-1 group-title="Diversos",Some Show S01E03
        https://ex.com/vod/show-s01e03.mp4
        #EXTINF:-1 tvg-id="cine.br" group-title="Filmes",Cine Channel
        https://ex.com/live/cine.m3u8
        #EXTINF:-1 group-title="Filmes",Cine 24/7
        https://ex.com/live/cine247.mp4
        #EXTINF:-1 tvg-type="live" group-title="Diversos",Declared Live
        https://ex.com/declared.mp4
        #EXTINF:-1 group-title="Diversos",Xtream Live
        http://panel.example:8080/live/user/pass/101.ts
        #EXTINF:-1 group-title="Diversos",Xtream Film
        http://panel.example:8080/movie/user/pass/202.mkv
        #EXTINF:-1 group-title="Diversos",Xtream Episode
        http://panel.example:8080/series/user/pass/303.mkv
    """.trimIndent()

    private fun types(override: Boolean) =
        M3uParser.parse(playlist, ambiguousAsVod = override).channels.associate { it.name to it.mediaType }

    @Test fun defaultBehaviourIsDeterministicAndKeepsAmbiguousEntriesLive() {
        val t = types(override = false)
        assertEquals(MediaType.LIVE, t["Ambiguous Title"])
        assertEquals(MediaType.LIVE, t["Ambiguous HLS"])
        // An episode tag on a media file is VOD context even without the override.
        assertEquals(MediaType.SERIES, t["Some Show S01E03"])
        assertEquals(MediaType.LIVE, t["Cine Channel"])
        assertEquals(MediaType.LIVE, t["Cine 24/7"])
        assertEquals(MediaType.LIVE, t["Declared Live"])
        assertEquals(MediaType.LIVE, t["Xtream Live"])
        assertEquals(MediaType.MOVIE, t["Xtream Film"])
        assertEquals(MediaType.SERIES, t["Xtream Episode"])
        // Same input, same result: no network probe, no randomness.
        assertEquals(t, types(override = false))
    }

    @Test fun ownerOverrideOnlyRetypesTheAmbiguousEntries() {
        val off = types(override = false)
        val on = types(override = true)
        assertEquals(MediaType.MOVIE, on["Ambiguous Title"])
        assertEquals(MediaType.MOVIE, on["Ambiguous HLS"])
        assertEquals(MediaType.SERIES, on["Some Show S01E03"])
        // Every entry with a stronger signal is unchanged.
        for (name in listOf("Cine Channel", "Cine 24/7", "Declared Live", "Xtream Live", "Xtream Film", "Xtream Episode")) {
            assertEquals(name, off[name], on[name])
        }
    }

    @Test fun overrideIsStoredOnlyWhenSetAndOldConfigsReadAsOff() {
        val base = IptvProviderConfig(id = "p1", type = "m3u", name = "List", url = "https://ex.com/list.m3u")
        val json = IptvProviderStore.toJson(base)
        assertFalse(json.has("m3uAmbiguousAsVod"))
        assertFalse(IptvProviderStore.fromJson(json)!!.m3uAmbiguousAsVod)
        val on = IptvProviderStore.toJson(base.copy(m3uAmbiguousAsVod = true))
        assertTrue(IptvProviderStore.fromJson(on)!!.m3uAmbiguousAsVod)
        assertEquals(base.copy(m3uAmbiguousAsVod = true), IptvProviderStore.fromJson(on))
    }
}
