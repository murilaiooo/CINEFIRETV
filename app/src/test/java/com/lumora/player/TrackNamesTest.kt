package com.lumora.player

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class TrackNamesTest {
    private val pt = Locale.forLanguageTag("pt-BR")
    private fun names(vararg t: PlayerTrack) = TrackNames.forPicker(t.toList(), "Faixa", pt)
    private fun track(language: String?, label: String?, channels: Int = 0) =
        PlayerTrack("id", "x", false, language, label, channels)

    @Test fun fileIdsGiveWayToTheLanguage() =
        assertEquals(listOf("Português (Brasil)"), names(track("pt-BR", "3171063")))
    @Test fun repeatedRowsAreNumbered() =
        assertEquals(listOf("Inglês  (1)", "Inglês  (2)"), names(track("en", null), track("en", null)))
    @Test fun audioWithoutLanguageStillReadsDifferently() =
        assertEquals(listOf("Faixa  ·  2.0  (1)", "Faixa  ·  2.0  (2)", "Inglês  ·  5.1"),
            names(track(null, "Stereo", 2), track("und", "Stereo", 2), track("en", "Surround", 6)))
    @Test fun theSameLanguageIsNotSaidTwice() =
        assertEquals(listOf("Português", "Inglês  ·  SDH", "Romeno"),
            names(track("pt", "Portuguese"), track("en", "English (SDH)"), track("ro", "Romanian")))
    @Test fun theUploadersSiteIsNotAName() =
        assertEquals(listOf("Faixa  ·  2.0", "Hindi  ·  5.1".replace("Hindi", Locale("hi").getDisplayName(pt).replaceFirstChar { it.titlecase(pt) })),
            names(track(null, "Example4u.Ag", 2), track("hi", "[www.example.com]", 6)))
    @Test fun usefulLabelsAreKeptOnce() =
        assertEquals(listOf("Inglês  ·  Comentário do diretor", "Português Dublado"),
            names(track("en", "Comentário do diretor"), track("pt", "Português Dublado")))
}
