package com.cinefiretv.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PortugueseSubtitleLanguageTest {
    @Test fun ptBrIsPreferred() {
        assertEquals(0, PortugueseSubtitleLanguage.rank("pt-BR", null))
        assertEquals(0, PortugueseSubtitleLanguage.rank("pob", "Português"))
        assertEquals(0, PortugueseSubtitleLanguage.rank("und", "Português brasileiro"))
    }

    @Test fun ptGenericIsSecondChoice() {
        assertEquals(1, PortugueseSubtitleLanguage.rank("pt", null))
        assertEquals(1, PortugueseSubtitleLanguage.rank("por", null))
        assertEquals(1, PortugueseSubtitleLanguage.rank(null, "Portuguese"))
    }

    @Test fun foreignTracksAreNotMisidentified() {
        assertEquals(Int.MAX_VALUE, PortugueseSubtitleLanguage.rank("en", "English"))
        assertEquals(Int.MAX_VALUE, PortugueseSubtitleLanguage.rank("es", "Español"))
        assertTrue(PortugueseSubtitleLanguage.rank("pt-BR", null) <
            PortugueseSubtitleLanguage.rank("pt", null))
    }
}
