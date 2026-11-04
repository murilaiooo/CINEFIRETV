package com.lumora

import com.lumora.model.Channel
import com.lumora.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VodGenreShelvesTest {
    private fun film(id: String, category: String? = null, genres: List<String>? = emptyList()) =
        Channel(id = id, name = id, url = "", mediaType = MediaType.MOVIE,
            categoryName = category, genres = genres)

    @Test fun oneTitleMayAppearInMultipleGenresWithoutProviderShelves() {
        val shelves = buildVodGenreShelves(listOf(
            film("multi", category = "Netflix", genres = listOf("Action", "Drama")),
            film("comedy", category = "Prime Video", genres = listOf("Comedy"))
        ))
        assertEquals(listOf("multi"), shelves.first { it.title == "Action" }.items.map { it.id })
        assertEquals(listOf("multi"), shelves.first { it.title == "Drama" }.items.map { it.id })
        assertEquals(listOf("comedy"), shelves.first { it.title == "Comedy" }.items.map { it.id })
        assertFalse(shelves.any { it.title == "Netflix" || it.title == "Prime Video" })
    }

    @Test fun legacyCachedCardsWithoutGenreFieldStillAppear() {
        val shelves = buildVodGenreShelves(listOf(film("legacy", category = "Drama", genres = null)))
        assertEquals(listOf("legacy"), shelves.first { it.title == "Drama" }.items.map { it.id })
    }

    @Test fun providerGenreCategoryStillClassifiesButUnmatchedTitlesRemainVisible() {
        val shelves = buildVodGenreShelves(listOf(
            film("panel", category = "4K ACTION & ADVENTURE"),
            film("unknown", category = "Provider-ABC")
        ))
        assertTrue(shelves.first { it.title == "Action" }.items.any { it.id == "panel" })
        assertEquals(listOf("unknown"), shelves.first { it.title == "Other" }.items.map { it.id })
    }
}
