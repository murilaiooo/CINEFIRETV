package com.lumora.util

import com.lumora.model.*
import com.lumora.data.LiveChannelHideStore
import com.lumora.parser.M3uParser
import org.junit.Assert.*
import org.junit.Test

class LiveInventoryIdentityTest {
    private fun channel(owner: String, id: String, name: String, group: String = "News", guide: String? = null) =
        Channel(id = id, name = name, url = "https://example.invalid/$owner/$id",
            sourceProviderId = owner, categoryId = "1", group = group, categoryName = group, tvgId = guide)

    @Test fun sameNumericIdsCannotOverwriteVersionGroups() {
        val a = channel("A", "42", "Alpha News HD")
        val b = channel("B", "42", "Beta News HD")
        val a2 = channel("C", "51", "Alpha News SD")
        val b2 = channel("D", "51", "Beta News SD")
        val (cards, versions) = groupLiveQualityVersions(listOf(a,b,a2,b2))
        assertEquals(2, cards.size)
        assertEquals(2, versions.size)
        assertEquals(setOf("A","C"), versionGroupContaining(versions,a)!!.map { it.sourceProviderId }.toSet())
        assertEquals(setOf("B","D"), versionGroupContaining(versions,b)!!.map { it.sourceProviderId }.toSet())
        assertNotEquals(a.scopedLiveCategoryKey(),b.scopedLiveCategoryKey())
        assertNotEquals(a.browseMemberKey(),b.browseMemberKey())
    }

    @Test fun eventsAndConflictingGuideIdentitiesStaySeparate() {
        val linear = channel("A","1","Example Sports HD","Sports","sports.us")
        val region = channel("B","1","Example Sports HD","Sports","sports.uk")
        val event = channel("C","1","Example Sports HD","Live Events")
        val (cards, versions) = groupLiveQualityVersions(listOf(linear,region,event))
        assertEquals(3,cards.size)
        assertTrue(versions.isEmpty())
        assertTrue(event.isLiveEvent())
        assertFalse(event.copy(name="Example Sports 24/7").isLiveEvent())
        assertFalse(event.copy(mediaType=MediaType.MOVIE).isLiveEvent())
    }

    @Test fun largeInventoryKeepsEveryExactSourceAndFiltersOnlyHiddenSource() {
        val all = (0 until 800).flatMap { i ->
            listOf(channel("xtream",i.toString(),"News Channel $i HD"),
                channel("m3u",i.toString(),"News Channel $i SD"))
        } + (0 until 40).map { i -> channel("stalker",i.toString(),"Event $i","Events") }
        val hidden = all[0]
        val visible = LiveChannelHideStore.filterVisible(all,setOf(LiveChannelHideStore.key(hidden)!!))
        assertEquals(1639, visible.size)
        val (cards, versions) = groupLiveQualityVersions(visible)
        val sources = cards.flatMap { versionGroupContaining(versions,it) ?: listOf(it) }
        assertEquals(visible.map { it.liveSourceKey() }.toSet(), sources.map { it.liveSourceKey() }.toSet())
        assertEquals(40, cards.count { it.isLiveEvent() })
        assertFalse(sources.any { it.liveSourceKey()==hidden.liveSourceKey() })
    }

    @Test fun explicitM3uEventStaysPlayableButSeparateFromLinear() {
        val event = M3uParser.parse("#EXTM3U\n#EXTINF:-1 tvg-type=\"live_event\",Game\nhttps://example.invalid/game.m3u8").channels.single()
        assertEquals(MediaType.LIVE,event.mediaType)
        assertTrue(event.isLiveEvent())
    }

    @Test fun legacyFavouritesSurviveButNewFavouritesAreScoped() {
        val a = channel("A","42","Alpha")
        val b = channel("B","42","Beta")
        assertTrue(a.matchesLiveFavourite(setOf("42")))
        assertTrue(b.matchesLiveFavourite(setOf("42")))
        assertTrue(a.matchesLiveFavourite(setOf(a.liveSourceKey())))
        assertFalse(b.matchesLiveFavourite(setOf(a.liveSourceKey())))
        assertFalse(a.matchesLiveFavourite(setOf("42","!"+a.liveSourceKey())))
        assertTrue(b.matchesLiveFavourite(setOf("42","!"+a.liveSourceKey())))
    }
}
