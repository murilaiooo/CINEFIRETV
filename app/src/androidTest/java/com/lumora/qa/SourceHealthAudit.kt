package com.lumora.qa

import android.content.Context
import com.lumora.MainActivity
import com.lumora.FoundSource
import com.lumora.StreamSourceHealth
import com.lumora.key
import com.lumora.familyKey
import com.lumora.catalog.ImportedMovieSources
import com.lumora.model.Channel
import com.lumora.model.MediaType

/** Android-9 QA against actual user-supplied movie IDs, without playing or inventing URLs. */
internal object SourceHealthAudit {
    fun run(activity: MainActivity): String {
        fun movie(id: String, name: String): FoundSource.FromImported {
            val channel = Channel(
                id = "tmdb:movie:$id", name = name, url = "",
                mediaType = MediaType.MOVIE, tmdbId = id,
            )
            val imported = ImportedMovieSources.get(activity).sourceFor(channel)
                ?: error("No real imported HLS for $id")
            return FoundSource.FromImported(imported)
        }
        val matrix = movie("603", "The Matrix")
        val parasite = movie("496243", "Parasite")
        val localVersion = matrix.channel
        val differentVersion = localVersion.copy(url = parasite.channel.url)
        val otherEpisode = localVersion.copy(season = 2, episodeNum = 2)
        val keysForLibrary = listOf(localVersion, differentVersion, otherEpisode)
        val prefs = activity.getSharedPreferences("cinefire_source_health", Context.MODE_PRIVATE)
        val healthForKeys = StreamSourceHealth(activity)
        val localKeys = keysForLibrary.flatMap { channel ->
            val key = healthForKeys.channelKey(channel)
            listOf("verified:v2:$key", "fail:$key", "probe:v1:$key", "probe_fail:v1:$key")
        }
        val keys = localKeys + listOf(
            "verified:v2:${matrix.key()}", "fail:${matrix.key()}",
            "probe:v1:${matrix.key()}", "probe_fail:v1:${matrix.key()}",
            "verified:v2:${parasite.key()}", "fail:${parasite.key()}",
            "probe:v1:${parasite.key()}", "probe_fail:v1:${parasite.key()}",
            "ok_count:${matrix.familyKey()}", "fail_count:${matrix.familyKey()}",
        )
        val backup = keys.associateWith { prefs.all[it] }
        val now = System.currentTimeMillis()
        try {
            prefs.edit().apply { keys.forEach { remove(it) } }.commit()
            val health = StreamSourceHealth(activity)
            check(health.status(matrix, now) == "\uD83D\uDFE1") { "Unplayed stream must be yellow" }
            check(health.priority(matrix, now) == 300)
            // The in-player Versions menu tracks direct provider copies separately,
            // without pretending a discovered URL is already playable.
            check(health.channelKey(localVersion) != health.channelKey(differentVersion))
            check(health.channelKey(localVersion) != health.channelKey(otherEpisode))
            check(health.channelStatus(localVersion, now) == "\uD83D\uDFE1")
            health.channelPreflightPassed(localVersion, now)
            check(health.channelStatus(localVersion, now) == "\uD83D\uDFE2")
            check(health.channelStatus(differentVersion, now) == "\uD83D\uDFE1")
            check(health.channelStatus(otherEpisode, now) == "\uD83D\uDFE1")
            health.channelFailed(localVersion, now + 1000)
            check(health.channelStatus(localVersion, now + 1000) == "\uD83D\uDD34")
            health.channelPreflightPassed(localVersion, now + 2000)
            check(health.channelStatus(localVersion, now + 2000) == "\uD83D\uDD34") {
                "HTTP preflight cannot erase an actual player failure"
            }
            health.channelConfirmed(localVersion, now + 3000)
            check(health.channelStatus(localVersion, now + 3000) == "\uD83D\uDFE2")
            check(health.channelStatus(localVersion, now + 31L * 60 * 1000) == "\uD83D\uDFE1")
            health.failed(matrix, now)
            check(health.status(matrix, now) == "\uD83D\uDD34")
            check(health.priority(matrix, now) < 0)
            check(health.status(parasite, now) == "\uD83D\uDFE1") {
                "One dead movie must not mark another Cinejoy movie offline"
            }
            health.confirmed(matrix, now + 1000)
            check(health.status(matrix, now + 1000) == "\uD83D\uDFE2")
            check(health.priority(matrix, now + 1000) >= 300)
            check(health.status(matrix, now + 8L * 24 * 3600 * 1000) == "\uD83D\uDFE1") {
                "Expired playback proof must not stay green"
            }
            check(health.status(parasite, now + 1000) == "\uD83D\uDFE1") {
                "Successful playback of movie A must not turn movie B green"
            }
        } finally {
            prefs.edit().apply {
                backup.forEach { (key, value) ->
                    when (value) {
                        null -> remove(key)
                        is Int -> putInt(key, value)
                        is Long -> putLong(key, value)
                        else -> error("Unexpected stored value type: $key")
                    }
                }
            }.commit()
        }
        return "PASS sourceHealth=true actualTmdb603=true actualTmdb496243=true " +
            "unplayedYellow=true redOnFailure=true verifiedPlaybackGreen=true " +
            "proofExpirationYellow=true perMovieSuccessFailureIsolation=true persistedStateRestored=true"
    }
}
