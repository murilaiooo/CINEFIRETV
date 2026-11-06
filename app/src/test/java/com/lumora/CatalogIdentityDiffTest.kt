// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora

import com.lumora.adapter.EpisodeAdapter
import com.lumora.adapter.PosterGridAdapter
import com.lumora.adapter.SearchResultItem
import com.lumora.adapter.SearchResultsAdapter
import com.lumora.model.Channel
import com.lumora.model.MediaType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Regression for stale/wrong VOD rows after provider or category changes. */
class CatalogIdentityDiffTest {
    private fun item(
        id: String = "",
        url: String = "",
        provider: String? = "provider-a",
        type: MediaType = MediaType.SERIES,
        name: String = "Series"
    ) = Channel(id = id, url = url, name = name, sourceProviderId = provider, mediaType = type)

    private fun assertAllDifferent(a: Channel, b: Channel) {
        assertFalse(PosterGridAdapter.DiffCallback().areItemsTheSame(a, b))
        assertFalse(SearchResultsAdapter.DiffCallback().areItemsTheSame(
            SearchResultItem.Media(a), SearchResultItem.Media(b)
        ))
        assertFalse(EpisodeAdapter.DiffCallback().areItemsTheSame(a, b))
    }

    @Test fun `url-less series are distinct when their IDs differ`() {
        assertAllDifferent(item(id = "show-1"), item(id = "show-2"))
    }

    @Test fun `different providers never share a catalog row identity`() {
        assertAllDifferent(item(id = "42", provider = "source-a"),
            item(id = "42", provider = "source-b"))
    }

    @Test fun `blank URLs and blank IDs do not invent a shared identity`() {
        assertAllDifferent(item(name = "Series A"), item(name = "Series B"))
    }

    @Test fun `different titled items sharing a stream URL stay distinct by ID`() {
        assertAllDifferent(item(id = "movie-a", url = "https://example.test/vod"),
            item(id = "movie-b", url = "https://example.test/vod"))
    }

    @Test fun `same provider and ID remain stable through metadata refresh`() {
        val before = item(id = "show-1", name = "Original")
        val after = item(id = "show-1", name = "Updated")
        assertTrue(PosterGridAdapter.DiffCallback().areItemsTheSame(before, after))
        assertTrue(SearchResultsAdapter.DiffCallback().areItemsTheSame(
            SearchResultItem.Media(before), SearchResultItem.Media(after)
        ))
        assertTrue(EpisodeAdapter.DiffCallback().areItemsTheSame(before, after))
    }
}
