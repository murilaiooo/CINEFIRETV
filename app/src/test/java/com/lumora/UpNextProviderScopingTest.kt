package com.lumora

import com.lumora.model.Channel
import com.lumora.model.MediaType
import org.junit.Assert.*
import org.junit.Test

class UpNextProviderScopingTest {
    private fun episode(provider: String, id: String = "77", categoryId: String = "42") =
        Channel(id = id, name = "Episode", url = "https://example.invalid/$provider/$id",
            mediaType = MediaType.SERIES, categoryId = categoryId,
            sourceProviderId = provider, episodeNum = 2)

    @Test fun `completed series trails with reused category id stay in separate cache scopes`() {
        val a = episode("provider-a")
        val b = episode("provider-b")
        assertNotEquals(upNextSeriesScope(a), upNextSeriesScope(b))
        assertEquals(upNextSeriesScope(a), upNextSeriesScope(a.copy(name = "Renamed")))
    }

    @Test fun `up next episode queue ignores display-name changes and isolates providers`() {
        val a = episode("provider-a")
        val b = episode("provider-b")
        assertNotEquals(upNextEpisodeScope(a), upNextEpisodeScope(b))
        assertEquals(upNextEpisodeScope(a), upNextEpisodeScope(a.copy(name = "Show - S01E02")))
    }
}
