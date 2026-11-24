package com.lumora.util

import com.lumora.model.Channel
import com.lumora.model.liveSourceKey
import com.lumora.model.MediaType
import org.junit.Assert.*
import org.junit.Test

class LiveAlternativeVersionTest {
    private fun live(name: String, id: String) = Channel(
        id = "https://example.org/$id.m3u8", name = name, url = "https://example.org/$id.m3u8",
        mediaType = MediaType.LIVE, sourceProviderId = "zlive-user-import",
    )

    @Test fun `backup and test variants are alternative versions not duplicate cards`() {
        val inputs = listOf(
            live("ESPN", "espn"), live("ESPN Backup", "espn-alt"), live("ESPN2", "espn2"),
            live("Sky Sports F1", "sky"), live("Sky Sports F1 FHD", "sky-fhd"),
            live("Sky Sports F1 FHD Backup 3", "sky-alt"),
            live("DAZN F1 FHD Test Backup", "dazn-alt"), live("DAZN F1", "dazn"),
        )
        val (cards, versions) = groupLiveQualityVersions(inputs)
        assertEquals(4, cards.size)
        assertEquals(2, versions[cards.first { it.name == "ESPN" }.liveSourceKey()]!!.size)
        assertTrue(cards.any { it.name == "ESPN2" })
        assertEquals(3, versions[cards.first { it.name == "Sky Sports F1" }.liveSourceKey()]!!.size)
        assertEquals(2, versions[cards.first { it.name == "DAZN F1" }.liveSourceKey()]!!.size)
        assertTrue(versions.values.flatten().any { it.name.endsWith("Backup 3") })
    }

    @Test fun `different geographic feeds stay independent`() {
        val (cards, _) = groupLiveQualityVersions(listOf(
            live("Cartoon Network UK", "uk"), live("Cartoon Network US Backup", "us"),
        ))
        assertEquals(2, cards.size)
    }
}
