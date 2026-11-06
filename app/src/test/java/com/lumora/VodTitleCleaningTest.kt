// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora

import com.lumora.util.cleanVodTitle
import org.junit.Assert.assertEquals
import org.junit.Test

/** Preserve sequel/episode numbers when stripping IPTV source tags. */
class VodTitleCleaningTest {
    @Test fun `a one-digit film sequel number is part of the title`() {
        assertEquals("A Lenda de Hei 2 - 2025", cleanVodTitle("A Lenda de Hei 2 - 2025"))
    }

    @Test fun `quality tags can be removed without losing a sequel number`() {
        assertEquals("A Lenda de Hei 2 - 2025",
            cleanVodTitle("4K-AMZ - A Lenda de Hei 2 - 2025"))
    }

    @Test fun `a numbered film part remains distinguishable from the original`() {
        assertEquals("Movie 3 - Finale", cleanVodTitle("Movie 3 - Finale"))
    }

    @Test fun `a colon inside a genuine series title must not erase its first word`() {
        assertEquals("Avatar: Seven Havens", cleanVodTitle("Avatar: Seven Havens"))
        assertEquals("Balaraw: Blood Island", cleanVodTitle("Balaraw: Blood Island"))
        assertEquals("IT: Chapter Two", cleanVodTitle("IT: Chapter Two"))
    }

    @Test fun `known source and region prefixes are still removed`() {
        assertEquals("Avatar: Seven Havens", cleanVodTitle("PRIME: Avatar: Seven Havens"))
        assertEquals("Balaraw: Blood Island", cleanVodTitle("UK| Balaraw: Blood Island"))
        assertEquals("Movie", cleanVodTitle("BR: Movie"))
    }
}
