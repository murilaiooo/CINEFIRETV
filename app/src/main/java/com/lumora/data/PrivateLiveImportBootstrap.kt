package com.lumora.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.lumora.cache.ChannelCache
import com.lumora.model.IptvProviderConfig
import com.lumora.model.MediaType
import com.lumora.parser.M3uParser
import java.io.File

/**
 * Adds the owner's externally imported Live TV playlist once, without touching
 * existing providers, hide decisions, subscriptions, plugins or personal data.
 *
 * The playlist is delivered out-of-band to the app-specific files directory.
 * Private URLs are never embedded into the release APK or the Git repository.
 */
internal object PrivateLiveImportBootstrap {
    private const val TAG = "PrivateLiveImport"
    internal const val PROVIDER_ID = "owner-zlive-verified-20261108"
    private const val COMPLETED_KEY = "owner_private_zlive_bootstrap_v1"
    private const val PLAYLIST = "imports/zlive_verified.m3u"

    fun installIfPresent(context: Context, prefs: SharedPreferences) {
        if (prefs.getBoolean(COMPLETED_KEY, false)) return
        val root = context.getExternalFilesDir(null) ?: return
        val playlist = File(root, PLAYLIST)
        if (!playlist.isFile) return
        try {
            // Parse before writing any preferences/cache so a partial or malformed file
            // cannot replace the current catalog.
            val imported = playlist.bufferedReader(Charsets.UTF_8).use {
                M3uParser.parse(it).channels
            }.filter { it.mediaType == MediaType.LIVE && it.url.startsWith("https://") }
            if (imported.isEmpty()) {
                Log.w(TAG, "Optional private playlist has no usable Live TV entries")
                return
            }
            val alreadyAdded = IptvProviderStore.load(prefs)
                .any { it.id == PROVIDER_ID }

            if (!alreadyAdded) {
                // Maintain the last known catalog, including providers that are currently
                // offline. A full forced network refresh could otherwise drop their rows.
                val cached = ChannelCache.load(context)
                if (!cached.isNullOrEmpty()) {
                    val preserved = cached.filterNot { it.sourceProviderId == PROVIDER_ID }
                    ChannelCache.save(context, preserved + imported.map {
                        it.copy(sourceProviderId = PROVIDER_ID)
                    })
                }
                IptvProviderStore.upsert(prefs, IptvProviderConfig(
                    id = PROVIDER_ID,
                    type = "m3u",
                    name = "zLive (canais verificados)",
                    enabled = true,
                    liveEnabled = true,
                    moviesEnabled = false,
                    seriesEnabled = false,
                    backup = false,
                    url = playlist.absolutePath,
                ))
            }
            // commit() makes the provider's earlier apply() durable as well. Do not
            // auto-recreate it after a user intentionally removes/disables it.
            if (!prefs.edit().putBoolean(COMPLETED_KEY, true).commit()) {
                Log.e(TAG, "Could not persist private Live import marker")
            }
            Log.i(TAG, "Private Live import ready: entries=${imported.size} preconfigured=$alreadyAdded")
        } catch (e: Exception) {
            // An optional user-supplied file may be unavailable/corrupt. Never block
            // the primary app or replace existing providers on such failures.
            Log.e(TAG, "Private Live TV import failed; current setup left intact", e)
        }
    }
}
