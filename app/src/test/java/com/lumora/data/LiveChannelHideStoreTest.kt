package com.lumora.data

import android.content.SharedPreferences
import com.lumora.model.Channel
import com.lumora.model.MediaType
import org.junit.Assert.*
import org.junit.Test

private class InMemoryLiveAuditPrefs : SharedPreferences {
    private val values = mutableMapOf<String, Any?>()
    override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String>? =
        @Suppress("UNCHECKED_CAST") (values[key] as? MutableSet<String>)?.toMutableSet() ?: defValues
    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val staged = mutableMapOf<String, Any?>()
        private var wipe = false
        override fun putStringSet(key: String, v: MutableSet<String>?) = this.also { staged[key] = v?.toMutableSet() }
        override fun putString(key: String, v: String?) = this.also { staged[key] = v }
        override fun putInt(key: String, v: Int) = this.also { staged[key] = v }
        override fun putLong(key: String, v: Long) = this.also { staged[key] = v }
        override fun putFloat(key: String, v: Float) = this.also { staged[key] = v }
        override fun putBoolean(key: String, v: Boolean) = this.also { staged[key] = v }
        override fun remove(key: String) = this.also { staged[key] = null }
        override fun clear() = this.also { wipe = true }
        override fun apply() { if (wipe) values.clear(); staged.forEach { (k, v) -> if (v == null) values.remove(k) else values[k] = v } }
        override fun commit(): Boolean { apply(); return true }
    }
    override fun getAll(): MutableMap<String, *> = values
    override fun getString(key: String, defValue: String?): String? = values[key] as? String ?: defValue
    override fun getInt(key: String, defValue: Int) = values[key] as? Int ?: defValue
    override fun getLong(key: String, defValue: Long) = values[key] as? Long ?: defValue
    override fun getFloat(key: String, defValue: Float) = values[key] as? Float ?: defValue
    override fun getBoolean(key: String, defValue: Boolean) = values[key] as? Boolean ?: defValue
    override fun contains(key: String) = values.containsKey(key)
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
}

class LiveChannelHideStoreTest {
    private fun live(provider: String?, url: String, id: String = url, type: MediaType = MediaType.LIVE) =
        Channel(id = id, name = "Same title", url = url, sourceProviderId = provider, mediaType = type)

    /** Keys already stored on installed devices: a different spelling would bring hidden channels back. */
    @Test fun keyKeepsTheStoredSha256Spelling() {
        val expected = java.security.MessageDigest.getInstance("SHA-256")
            .digest("p\u0000id:42".toByteArray()).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        assertEquals(expected, LiveChannelHideStore.key(live("p", "https://example.com/x", id = "42")))
    }

    @Test fun hidingOneVersionDoesNotHideOtherProvidersOrVersions() {
        val prefs = InMemoryLiveAuditPrefs()
        val a = live("provider-a", "https://example.com/live/1.m3u8?id=1")
        val otherVersion = live("provider-a", "https://example.com/live/2.m3u8?id=2")
        val otherProvider = live("provider-b", "https://example.com/live/1.m3u8?id=1")
        LiveChannelHideStore.hide(prefs, a)
        assertEquals(listOf(otherVersion, otherProvider),
            LiveChannelHideStore.filterVisible(listOf(a, otherVersion, otherProvider), LiveChannelHideStore.getHidden(prefs)))
    }

    @Test fun rotatingTokenOrKodiHeaderRetainsSameSourceIdentityWithoutCredentials() {
        val before = live("p", "https://example.com/stream.m3u8?id=123&token=alpha|User-Agent=old")
        val after = live("p", "https://example.com/stream.m3u8?id=123&token=beta|User-Agent=new")
        val another = live("p", "https://example.com/stream.m3u8?id=124&token=alpha")
        val oldKey = LiveChannelHideStore.key(before)
        assertNotNull(oldKey)
        assertEquals(oldKey, LiveChannelHideStore.key(after))
        assertNotEquals(oldKey, LiveChannelHideStore.key(another))
        assertFalse(oldKey!!.contains("alpha"))
        assertFalse(oldKey.contains("example.com"))
    }

    @Test fun persistentHideRestoreOnlyAffectsLive() {
        val prefs = InMemoryLiveAuditPrefs()
        val channel = live("p", "https://a.example/live/1.m3u8")
        val movie = live("p", channel.url, type = MediaType.MOVIE)
        LiveChannelHideStore.hide(prefs, channel)
        val hiddenAfterRestart = LiveChannelHideStore.getHidden(prefs)
        assertEquals(listOf(movie), LiveChannelHideStore.filterVisible(listOf(channel, movie), hiddenAfterRestart))
        LiveChannelHideStore.restoreAll(prefs)
        assertEquals(listOf(channel, movie),
            LiveChannelHideStore.filterVisible(listOf(channel, movie), LiveChannelHideStore.getHidden(prefs)))
    }

    @Test fun bulkHideUpdatesOnlyRequestedStreams() {
        val prefs = InMemoryLiveAuditPrefs()
        val failed1 = live("p1", "https://example.com/failed1", id = "1")
        val failed2 = live("p2", "https://example.com/failed2", id = "2")
        val working = live("p2", "https://example.com/working", id = "3")
        assertEquals(2, LiveChannelHideStore.hideMany(prefs, listOf(failed1, failed2, failed1)))
        assertEquals(listOf(working), LiveChannelHideStore.filterVisible(
            listOf(failed1, working, failed2), LiveChannelHideStore.getHidden(prefs)
        ))
    }

    @Test fun auditImportByNameMustMatchOneProviderScopedVersion() {
        val a = live("one", "https://example.com/a", id = "1")
        val aDuplicate = a.copy()
        val b = live("two", "https://example.com/b", id = "2")
        val vod = live("three", "https://example.com/c", id = "3", type = MediaType.MOVIE)

        assertEquals(a, LiveChannelHideStore.uniqueMatchByName(listOf(a, aDuplicate), "Same title"))
        assertNull(LiveChannelHideStore.uniqueMatchByName(listOf(a, b), "Same title"))
        assertEquals(a, LiveChannelHideStore.uniqueMatchByName(listOf(vod, a), "Same title"))
        assertNull(LiveChannelHideStore.uniqueMatchByName(listOf(a), "Another channel"))
    }

    @Test fun unknownProviderOrEmptyStreamNeverGetsHidden() {
        val prefs = InMemoryLiveAuditPrefs()
        val unknown = live(null, "https://example.com/live/1")
        val empty = live("p", "", id = "")
        assertNull(LiveChannelHideStore.key(unknown))
        assertNull(LiveChannelHideStore.key(empty))
        LiveChannelHideStore.hide(prefs, unknown)
        LiveChannelHideStore.hide(prefs, empty)
        assertTrue(LiveChannelHideStore.getHidden(prefs).isEmpty())
    }
}
