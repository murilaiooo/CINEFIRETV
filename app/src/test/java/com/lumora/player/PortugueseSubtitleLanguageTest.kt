package com.lumora.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PortugueseSubtitleLanguageTest {
    @Test fun selectedPortugueseDubDisablesAutomaticSubtitles() {
        assertEquals(PortugueseSubtitleLanguage.PlaybackAction.NO_SUBTITLES,
            PortugueseSubtitleLanguage.playbackAction(listOf("pt-BR" to "Português"), true))
        assertEquals(PortugueseSubtitleLanguage.PlaybackAction.NO_SUBTITLES,
            PortugueseSubtitleLanguage.playbackAction(listOf("por" to null), false))
        assertEquals(PortugueseSubtitleLanguage.PlaybackAction.NO_SUBTITLES,
            PortugueseSubtitleLanguage.playbackAction(listOf(null to "Áudio brasileiro"), false))
    }

    @Test fun foreignAudioUsesEmbeddedPortugueseBeforeOnlineSearch() {
        assertEquals(PortugueseSubtitleLanguage.PlaybackAction.USE_EMBEDDED,
            PortugueseSubtitleLanguage.playbackAction(listOf("en" to "English"), true))
        assertEquals(PortugueseSubtitleLanguage.PlaybackAction.SEARCH_ONLINE,
            PortugueseSubtitleLanguage.playbackAction(listOf("en" to "English"), false))
    }

    @Test fun unselectedPortugueseTrackDoesNotSuppressSearch() {
        assertEquals(PortugueseSubtitleLanguage.PlaybackAction.SEARCH_ONLINE,
            PortugueseSubtitleLanguage.playbackAction(listOf("es" to "Español"), false))
    }

    @Test fun unknownAudioIsSearchedButExplicitForeignLanguageWinsOverMisleadingLabel() {
        assertEquals(PortugueseSubtitleLanguage.PlaybackAction.SEARCH_ONLINE,
            PortugueseSubtitleLanguage.playbackAction(emptyList(), false))
        assertEquals(PortugueseSubtitleLanguage.PlaybackAction.SEARCH_ONLINE,
            PortugueseSubtitleLanguage.playbackAction(listOf("eng" to "Portuguese commentary"), false))
    }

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
    @Test fun explicitForeignSubtitleLanguageWinsOverConflictingLabel() {
        assertEquals(Int.MAX_VALUE, PortugueseSubtitleLanguage.rank("en", "Portuguese commentary"))
        assertEquals(Int.MAX_VALUE, PortugueseSubtitleLanguage.rank("es-419", "Brazilian Portuguese"))
    }

    @Test fun brazilianVariantsAndUnknownLabelsAreRecognized() {
        assertEquals(0, PortugueseSubtitleLanguage.rank("por-BR", null))
        assertEquals(0, PortugueseSubtitleLanguage.rank("pt-Latn-BR", null))
        assertEquals(0, PortugueseSubtitleLanguage.rank("und", "Portuguese (Brazil)"))
        assertEquals(0, PortugueseSubtitleLanguage.rank("pt", "Portuguese (Brazil)"))
        assertEquals(1, PortugueseSubtitleLanguage.rank("pt-PT", "Brazilian Portuguese"))
    }

    @Test fun unsupportedPortugueseTrackNeverWins() {
        assertEquals(Int.MAX_VALUE, PortugueseSubtitleLanguage.trackScore("pt-BR", null, false, false, false))
        assertEquals(1, PortugueseSubtitleLanguage.trackScore("pt-PT", null, true, false, false))
        assertEquals(Int.MAX_VALUE, PortugueseSubtitleLanguage.trackScore("en", null, true, false, false))
    }

    @Test fun preferFullNonSdhCaptionsAmongSupportedTracks() {
        assertEquals(0, PortugueseSubtitleLanguage.trackScore("pt-BR", null, true, false, false))
        assertTrue(PortugueseSubtitleLanguage.trackScore("pt-PT", null, true, false, false) <
            PortugueseSubtitleLanguage.trackScore("pt-BR", null, true, true, false))
        assertTrue(PortugueseSubtitleLanguage.trackScore("pt-PT", null, true, false, false) <
            PortugueseSubtitleLanguage.trackScore("pt-BR", null, true, false, true))
    }

}
