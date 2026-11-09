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
 * Opt-in local playlists supplied out of band by the owner. Never bundle private URLs
 * in the APK, publish them in Git or replace the owner's existing providers or hides.
 *
 * Fixed provider IDs preserve source identity across rebuilds and playlist refreshes.
 * The one-shot marker prevents automatically recreating a provider the owner removed.
 */
internal object PrivateLiveImportBootstrap {
    private const val TAG = "PrivateLiveImport"
    internal const val PROVIDER_ID = "owner-zlive-verified-20261108"
    /** Additional imports still form source alternatives when global de-dup is disabled. */
    internal val ADDITIONAL_PROVIDER_IDS = setOf(
        "owner-sportsbite-list1-20261108", "owner-public-hls-list2-20261108",
        "owner-sportsbite-list2-20261108"
    )

    private data class ImportSpec(
        val providerId: String,
        val providerLabel: String,
        val playlistPath: String,
        val completedKey: String
    )

    private val IMPORTS = listOf(
        ImportSpec(
            providerId = PROVIDER_ID,
            providerLabel = "zLive (canais verificados)",
            playlistPath = "imports/zlive_verified.m3u",
            completedKey = "owner_private_zlive_bootstrap_v1"
        ),
        ImportSpec(
            providerId = "owner-sportsbite-list1-20261108",
            providerLabel = "SportsBite (Lista 1)",
            playlistPath = "imports/sportsbite_verified.m3u",
            completedKey = "owner_private_sportsbite_bootstrap_v1"
        ),
        ImportSpec(
            providerId = "owner-sportsbite-list2-20261108",
            providerLabel = "SportsBite (Lista 2, HLS confirmado)",
            playlistPath = "imports/sportsbite_lista2_verified_247.m3u",
            completedKey = "owner_private_sportsbite_list2_bootstrap_v1"
        ),
        ImportSpec(
            providerId = "owner-public-hls-list2-20261108",
            providerLabel = "HLS verificado (Lista 2)",
            playlistPath = "imports/lista2_public_hls.m3u",
            completedKey = "owner_private_list2_hls_bootstrap_v1"
        )
    )

    fun installIfPresent(context: Context, prefs: SharedPreferences) {
        val root = context.getExternalFilesDir(null) ?: return
        for (spec in IMPORTS) {
            if (prefs.getBoolean(spec.completedKey, false)) continue
            val playlist = File(root, spec.playlistPath)
            if (!playlist.isFile) continue
            try {
                // Validate the whole file before making any changes. Unknown or non-HTTPS
                // entries are excluded rather than pushed into a live playback catalog.
                val imported = playlist.bufferedReader(Charsets.UTF_8).use {
                    M3uParser.parse(it).channels
                }.filter { it.mediaType == MediaType.LIVE && it.url.startsWith("https://") }
                if (imported.isEmpty()) {
                    Log.w(TAG, "Optional private playlist has no supported Live TV entries")
                    continue
                }
                val alreadyAdded = IptvProviderStore.load(prefs).any { it.id == spec.providerId }
                if (!alreadyAdded) {
                    // Keep every cached source from every other provider, including offline
                    // providers. A network refresh would discard unrelated offline rows.
                    ChannelCache.load(context)?.let { cached ->
                        ChannelCache.save(context,
                            cached.filterNot { it.sourceProviderId == spec.providerId } +
                            imported.map { it.copy(sourceProviderId = spec.providerId) }
                        )
                    }
                    IptvProviderStore.upsert(prefs, IptvProviderConfig(
                        id = spec.providerId,
                        type = "m3u",
                        name = spec.providerLabel,
                        enabled = true,
                        liveEnabled = true,
                        moviesEnabled = false,
                        seriesEnabled = false,
                        backup = false,
                        url = playlist.absolutePath
                    ))
                }
                if (!prefs.edit().putBoolean(spec.completedKey, true).commit()) {
                    Log.e(TAG, "Could not persist private import marker")
                }
                Log.i(TAG, "Private Live import ready: entries=${imported.size} preconfigured=$alreadyAdded")
            } catch (e: Exception) {
                Log.e(TAG, "Private Live import failed; existing setup unchanged", e)
            }
        }
    }
}
