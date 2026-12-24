package com.lumora.cache

import android.content.Context
import android.content.ContextWrapper
import com.lumora.model.Channel
import com.lumora.model.MediaType
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DerivedLiveCacheTest {
    @get:Rule val folder = TemporaryFolder()

    private val context: Context by lazy {
        object : ContextWrapper(null) {
            override fun getFilesDir(): File = folder.root
        }
    }

    private fun live(id: String) =
        Channel(id = id, name = "Channel $id", url = "https://example.com/$id", sourceProviderId = "p", mediaType = MediaType.LIVE)

    private fun save(fingerprint: String, channels: List<Channel>) =
        DerivedCache.saveLive(context, fingerprint, DerivedCache.LiveSnapshot(channels, emptyMap()))

    @Test fun theCatalogueBeforeARefreshIsStillAnswered() {
        val before = listOf(live("1"), live("2"))
        val after = before + live("3")
        save("before", before)
        save("after", after)
        assertEquals(before, DerivedCache.loadLive(context, "before", before)?.channels)
        assertEquals(after, DerivedCache.loadLive(context, "after", after)?.channels)
    }

    @Test fun savingTheSameCatalogueAgainKeepsTheEarlierOne() {
        val a = listOf(live("1"))
        val b = listOf(live("2"))
        save("a", a); save("b", b); save("b", b)
        assertEquals(a, DerivedCache.loadLive(context, "a", a)?.channels)
    }

    @Test fun clearRemovesBoth() {
        val a = listOf(live("1"))
        save("a", a); save("b", a)
        DerivedCache.clear(context)
        assertNull(DerivedCache.loadLive(context, "a", a))
        assertNull(DerivedCache.loadLive(context, "b", a))
    }
}
