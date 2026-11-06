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
}
