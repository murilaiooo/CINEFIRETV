package com.lumora

import org.junit.Assert.*
import org.junit.Test

class WrongTitlePolicyTest {
    @Test fun rejectsOnlyAClearlyDifferentYear() {
        assertTrue(WrongTitlePolicy.statesAnotherYear("The.Matrix.1999.1080p", "Matrix", "1973"))
        assertFalse(WrongTitlePolicy.statesAnotherYear("The.Matrix.1999.1080p", "Matrix", "1999"))
        assertFalse(WrongTitlePolicy.statesAnotherYear("Matrix 2000", "Matrix", "1999"))
        assertFalse(WrongTitlePolicy.statesAnotherYear("Matrix Dublado", "Matrix", "1973"))
        assertFalse(WrongTitlePolicy.statesAnotherYear("Matrix 1999", "Matrix", null))
    }
    @Test fun titleNumbersAndResolutionsAreNotYears() {
        assertFalse(WrongTitlePolicy.statesAnotherYear("Blade Runner 2049 1080p", "Blade Runner 2049", "2017"))
        assertFalse(WrongTitlePolicy.statesAnotherYear("Filme 1920x1080 2009", "Filme", "2009"))
        assertFalse(WrongTitlePolicy.statesAnotherYear("Filme 2160p", "Filme", "2015"))
    }
    @Test fun lengthNeedsKnownValuesAndAWideGap() {
        val min = 60_000L
        assertTrue(WrongTitlePolicy.lengthIsAnotherFilm(6, 136 * min))
        assertTrue(WrongTitlePolicy.lengthIsAnotherFilm(136, 40 * min))
        assertFalse(WrongTitlePolicy.lengthIsAnotherFilm(178, 228 * min))
        assertFalse(WrongTitlePolicy.lengthIsAnotherFilm(136, 130 * min))
        assertFalse(WrongTitlePolicy.lengthIsAnotherFilm(null, 136 * min))
        assertFalse(WrongTitlePolicy.lengthIsAnotherFilm(0, 136 * min))
        assertFalse(WrongTitlePolicy.lengthIsAnotherFilm(136, -1L))
    }
}
