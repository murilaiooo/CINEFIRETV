package com.lumora.qa

import android.os.SystemClock
import com.lumora.FetchResult
import com.lumora.MainActivity
import com.lumora.fetchM3uChannels
import com.lumora.versionChipLabel
import com.lumora.StreamSourceProbe
import com.lumora.catalog.ImportedMovieSources
import com.lumora.cache.ChannelCache
import com.lumora.data.IptvProviderStore
import com.lumora.model.Channel
import com.lumora.model.liveSourceKey
import com.lumora.model.IptvProviderConfig
import com.lumora.model.MediaType
import com.lumora.parser.M3uParser
import com.lumora.util.groupLiveQualityVersions
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.withTimeout
import java.io.File

/**
 * Emulator-only installation/verification of user-supplied local media catalogs.
 * The URLs are kept only in the app's storage, never checked into source control.
 * Not a remote stream uptime or playback certification.
 */
internal object PrivateMediaImportAudit {
    private const val PROVIDER_ID = "owner-zlive-verified-20261108"
    private const val MOVIE_INDEX = "cinejoy_movie_sources.txt"
    private const val LIVE_PLAYLIST = "zlive_verified.m3u"

    fun run(activity: MainActivity, install: Boolean): String {
        val root = File(activity.getExternalFilesDir(null) ?: error("No private external files directory"), "imports")
        val movieFile = File(root, MOVIE_INDEX)
        val liveFile = File(root, LIVE_PLAYLIST)
        check(movieFile.isFile && liveFile.isFile) { "Missing private media imports" }
        val added = movieFile.bufferedReader(Charsets.UTF_8).use(ImportedMovieSources::parse)
        check(added.size == 3256) { "Expected 3256 additional linked movies, got ${added.size}" }
        val movies = ImportedMovieSources.get(activity)
        check(movies.size >= added.size + 500) { "Old packaged sources may have been replaced" }
        fun film(id: String, name: String, year: String) = Channel(
            id = "tmdb:movie:$id", name = name, url = "", mediaType = MediaType.MOVIE,
            tmdbId = id, year = year,
        )
        check(movies.sourceFor(film("205596", "The Imitation Game", "2014")) != null)
        check(movies.sourceFor(film("155", "The Dark Knight", "2008")) != null)
        check(movies.sourceFor(film("1483525", "Possible Love", "2026")) == null)
        val importedChannels = liveFile.inputStream().bufferedReader(Charsets.UTF_8).use {
            M3uParser.parse(it).channels
        }
        check(importedChannels.size == 256)
        check(importedChannels.all { it.mediaType == MediaType.LIVE && it.url.startsWith("https://") })
        check(importedChannels.none { it.name.contains("[broken]", ignoreCase = true) })
        val (reps, versions) = groupLiveQualityVersions(importedChannels)
        val espn = reps.firstOrNull { it.name == "ESPN" } ?: error("ESPN card not found")
        check(versions[espn.liveSourceKey()]?.size == 2) { "ESPN Backup did not group with ESPN" }
        val sky = reps.firstOrNull { it.name == "Sky Sports F1" } ?: error("Sky F1 card not found")
        check((versions[sky.liveSourceKey()]?.size ?: 0) >= 3) { "Sky F1 alternative versions missing" }

        val configured = IptvProviderStore.load(activity.prefs)
        val oldCount = configured.size
        val matching = configured.firstOrNull { it.id == PROVIDER_ID }
        if (install) {
            val config = IptvProviderConfig(
                id = PROVIDER_ID, type = "m3u", name = "zLive (canais verificados)",
                enabled = true, liveEnabled = true, moviesEnabled = false, seriesEnabled = false,
                backup = false, url = liveFile.absolutePath,
            )
            IptvProviderStore.upsert(activity.prefs, config)
            // Android instrumentation ends its target process immediately after finishing.
            // Flush the preceding asynchronous provider write to disk first.
            check(activity.prefs.edit().putBoolean("private_zlive_import_saved", true).commit()) {
                "Cannot persist imported provider configuration"
            }
            // This instrumentation adds a local source without going through the Settings UI,
            // whose normal provider-add flow performs a forced catalog refresh. Preserve the
            // entire existing disk cache and add only the new provider rows, so a cold restart
            // immediately displays them without requiring slow network calls to other providers.
            runBlocking {
                withTimeout(30_000) { activity.providerLoadJob?.cancelAndJoin() }
            }
            val cachedChannels = ChannelCache.load(activity)
                ?: error("Refusing to overwrite an absent catalog cache")
            check(cachedChannels.isNotEmpty()) { "Refusing to overwrite an empty catalog cache" }
            val appended = importedChannels.map { it.copy(sourceProviderId = PROVIDER_ID) }
            val preserved = cachedChannels.filterNot { it.sourceProviderId == PROVIDER_ID }
            ChannelCache.save(activity, preserved + appended)
        } else {
            check(matching != null && matching.enabled) { "Imported live provider is missing or disabled" }
            check(matching.url == liveFile.absolutePath) { "Saved playlist location differs" }
            val result = runBlocking { activity.fetchM3uChannels(matching) }
            check(result is FetchResult.Success && result.channels.size == 256) {
                "M3U provider did not produce 256 LIVE channels"
            }
            val deadline = SystemClock.elapsedRealtime() + 60_000
            fun importedVersionsVisible(): Boolean = activity.liveChannels.any { card ->
                card.sourceProviderId == PROVIDER_ID ||
                    activity.liveVersions[card.liveSourceKey()].orEmpty().any { it.sourceProviderId == PROVIDER_ID }
            }
            while (SystemClock.elapsedRealtime() < deadline) {
                if (activity.allChannels.count { it.sourceProviderId == PROVIDER_ID } == 256 &&
                    importedVersionsVisible()) break
                SystemClock.sleep(250)
            }
            check(activity.allChannels.count { it.sourceProviderId == PROVIDER_ID } == 256) {
                "Imported provider has not appeared in merged runtime catalog"
            }
            check(importedVersionsVisible()) {
                "Imported Live TV cards not visible (live=${activity.liveChannels.size}, " +
                    "groups=${activity.liveVersions.size}, total=${activity.allChannels.size})"
            }
        }
        val providerCount = IptvProviderStore.load(activity.prefs).size
        check(providerCount == oldCount + if (install && matching == null) 1 else 0) {
            "Other configured provider count changed unexpectedly: $oldCount -> $providerCount"
        }
        return "PASS privateMediaImport installed=$install addedMovieLinks=${added.size} totalMovieLinks=${movies.size} " +
            "liveImported=${importedChannels.size} liveCards=${reps.size} alternateGroups=${versions.size} " +
            "providersBefore=$oldCount providersAfter=$providerCount"
    }

    /** Tests several new links as HLS media (not just HTTP 200), without claiming full playback. */
    fun probe(activity: MainActivity): String {
        val index = ImportedMovieSources.get(activity)
        val examples = listOf(
            Triple("205596", "The Imitation Game", "2014"),
            Triple("767", "Harry Potter and the Half-Blood Prince", "2009"),
            Triple("475557", "Joker", "2019"),
        )
        val films = examples.map { (id, title, year) ->
            val item = Channel(id = "tmdb:movie:$id", name = title, url = "",
                mediaType = MediaType.MOVIE, year = year, tmdbId = id)
            val source = index.sourceFor(item) ?: error("Imported movie source not found: TMDB $id")
            check(activity.versionChipLabel(source, 0) == "Cinejoy") { "Movie source chip label missing" }
            title to source
        }
        val livePath = File(File(activity.getExternalFilesDir(null), "imports"), LIVE_PLAYLIST)
        val channels = livePath.bufferedReader(Charsets.UTF_8).use { M3uParser.parse(it).channels }
        val live = listOf("ABC", "CNN", "ESPN").map { name ->
            name to (channels.firstOrNull { it.name == name } ?: error("Missing LIVE sample $name"))
        }
        val filmResults = films.map { (name, source) ->
            name to runBlocking { StreamSourceProbe.checkChannel(source) }.name
        }
        val liveResults = live.map { (name, source) ->
            name to runBlocking { StreamSourceProbe.checkChannel(source) }.name
        }
        val movieLine = filmResults.joinToString(",") { "${it.first}:${it.second}" }
        val liveLine = liveResults.joinToString(",") { "${it.first}:${it.second}" }
        return "PASS sourceMetadata=true sourceChips=Cinejoy filmPreflight=[$movieLine] livePreflight=[$liveLine] " +
            "note=AVAILABLE-means-media-bytes-not-full-playback"
    }
}
