package com.lumora.util

import com.lumora.data.LiveChannelHideStore
import com.lumora.model.Channel
import com.lumora.model.liveSourceKey
import com.lumora.model.MediaType
import com.lumora.parser.M3uParser
import org.junit.Assert.*
import org.junit.Test

class VerifiedLiveSourcesRegressionTest {
    private fun source(provider: String, url: String, name: String = "Sports Example") =
        Channel(id = url, url = url, name = name, mediaType = MediaType.LIVE, sourceProviderId = provider)

    @Test fun `two verified providers make one card and two selectable sources`() {
        val old = source("owner-existing", "https://example.net/a.m3u8")
        val imported = source("owner-sportsbite-list1-20261108", "https://example.net/247/a")
        val (cards, versions) = groupLiveQualityVersions(listOf(old, imported))
        assertEquals(1, cards.size)
        assertEquals(2, versions[cards.single().liveSourceKey()]?.size)
        assertEquals(setOf(old.url, imported.url), versions[cards.single().liveSourceKey()]?.map { it.url }?.toSet())
    }

    @Test fun `source-specific hide identity never overwrites prior provider`() {
        val old = source("owner-existing", "https://example.net/a.m3u8")
        val imported = source("owner-sportsbite-list1-20261108", "https://example.net/a.m3u8")
        assertNotEquals(LiveChannelHideStore.key(old), LiveChannelHideStore.key(imported))
    }

    @Test fun `imported copies group even with the saved global grouping preference off`() {
        val original = source("existing", "https://example.net/old.m3u8", "ABC USA")
        val imported = source("owner-sportsbite-list1-20261108", "https://example.net/247/abc", "ABC USA")
        val unrelated1 = source("existing", "https://example.net/a.m3u8", "Different")
        val unrelated2 = source("another", "https://example.net/b.m3u8", "Different")
        val (cards, versions) = groupImportedLiveSources(
            listOf(original, unrelated1, imported, unrelated2),
            setOf("owner-sportsbite-list1-20261108")
        )
        assertEquals(3, cards.size)
        assertEquals(2, cards.count { it.name == "Different" })
        assertEquals(2, versions.values.single().size)
        assertEquals(1, cards.count { it.name == "ABC USA" })
    }

    @Test fun `new Lista 2 sources become alternatives without changing existing grouping preference`() {
        val original = source("owner-zlive-verified-20261108", "https://example.net/z.m3u8", "Example TV")
        val fromList1 = source("owner-sportsbite-list1-20261108", "https://example.net/247/one", "Example TV")
        val fromList2 = source("owner-sportsbite-list2-20261108", "https://example.net/247/two", "Example TV")
        val (cards, groups) = groupImportedLiveSources(
            listOf(original, fromList1, fromList2),
            com.lumora.data.PrivateLiveImportBootstrap.ADDITIONAL_PROVIDER_IDS
        )
        assertEquals(1, cards.size)
        assertEquals(3, groups.values.single().size)
        assertEquals(3, groups.values.single().mapNotNull { it.sourceProviderId }.toSet().size)
        assertNotEquals(LiveChannelHideStore.key(original), LiveChannelHideStore.key(fromList2))
    }

    @Test fun `extensionless HLS import gets Media3 manifest hint`() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 tvg-type="live" group-title="Sports",Example
            #KODIPROP:inputstream.adaptive.manifest_type=hls
            https://example.net/247/example
        """.trimIndent()
        val channel = M3uParser.parse(playlist).channels.single()
        assertEquals(MediaType.LIVE, channel.mediaType)
        assertEquals("https://example.net/247/example", channel.id)
        assertEquals("hls", channel.manifestType)
    }
}
