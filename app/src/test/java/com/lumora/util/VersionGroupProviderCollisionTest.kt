package com.lumora.util

import com.lumora.model.Channel
import com.lumora.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Test

/** Independent provider catalogs often reuse Xtream's numeric media identifiers. */
class VersionGroupProviderCollisionTest {
    private fun item(id: String, title: String, provider: String, type: MediaType, poster: Boolean = false) =
        Channel(
            id = id,
            name = title,
            url = "https://example.invalid/${provider}/${id}",
            posterUrl = if (poster) "https://example.invalid/poster/${provider}" else null,
            sourceProviderId = provider,
            mediaType = type
        )

    private fun collidingItems(type: MediaType) = listOf(
        item("42", "TOP - Alpha", "provider-a", type, poster = true),
        item("43", "HD - Alpha", "provider-a", type),
        item("42", "TOP - Beta", "provider-b", type, poster = true),
        item("44", "HD - Beta", "provider-b", type)
    )

    @Test fun `movies from different providers with same representative id keep both version groups`() {
        val (cards, versions) = groupDuplicateMovies(collidingItems(MediaType.MOVIE))
        assertEquals(2, cards.size)
        assertEquals(2, versions.size)
        assertEquals(setOf("provider-a", "provider-b"),
            versions.values.map { group -> group.first().sourceProviderId }.toSet())
        assertEquals("provider-a", versionGroupContaining(versions, cards.first())?.first()?.sourceProviderId)
        assertEquals("provider-b", versionGroupContaining(versions, cards.last())?.first()?.sourceProviderId)
    }

    @Test fun `series from different providers with same representative id keep both episode sources`() {
        val (cards, versions) = groupDuplicateSeries(collidingItems(MediaType.SERIES))
        assertEquals(2, cards.size)
        assertEquals(2, versions.size)
        assertEquals(setOf("provider-a", "provider-b"),
            versions.values.map { group -> group.first().sourceProviderId }.toSet())
        assertEquals("provider-a", versionGroupContaining(versions, cards.first())?.first()?.sourceProviderId)
        assertEquals("provider-b", versionGroupContaining(versions, cards.last())?.first()?.sourceProviderId)
    }
}
