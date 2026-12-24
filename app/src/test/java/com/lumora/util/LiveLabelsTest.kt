package com.lumora.util

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class LiveLabelsTest {
    @Test fun notesAtTheEndAreLeftOut() {
        assertEquals("ESPN 4", LiveLabels.channel("ESPN 4 (1080p)"))
        assertEquals("Canal 38", LiveLabels.channel("Canal 38 (720p) [Not 24/7]"))
        assertEquals("ESPN (Brazil)", LiveLabels.channel("ESPN (Brazil) (1080p)"))
        assertEquals("(720p)", LiveLabels.channel("(720p)"))
    }

    @Test fun knownCategoriesAreTranslatedOnlyInPortuguese() {
        assertEquals("Esportes", LiveLabels.category("Sports", Locale("pt", "BR")))
        assertEquals("Sports", LiveLabels.category("Sports", Locale.ENGLISH))
        assertEquals("Canais do Murilo", LiveLabels.category("Canais do Murilo", Locale("pt", "BR")))
    }
}
