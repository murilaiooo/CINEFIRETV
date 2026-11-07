package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.util.Log
import com.lumora.FoundSource
import com.lumora.MainActivity
import com.lumora.StreamResolver
import com.lumora.StreamSourceHealth
import com.lumora.catalog.ImportedSeriesSources
import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.tmdbSeasonsFor
import kotlinx.coroutines.runBlocking

/** Real TMDB season trees and a small real Media3 playback sample; emulator only. */
internal object SeriesEpisodePlaybackAudit {
    private const val TAG = "SeriesEpisodePlayback"
    private const val GREEN = "\uD83D\uDFE2"

    private data class Selection(
        val id: String, val title: String, val year: String,
        val season: Int, val episode: Int,
    ) {
        fun channel() = Channel(
            id = "tmdb:tv:$id", name = title, year = year, url = "",
            mediaType = MediaType.SERIES, tmdbId = id,
        )
    }

    fun run(instrumentation: Instrumentation, activity: MainActivity): String {
        val index = ImportedSeriesSources.get(activity)
        check(index.seriesCount == 110 && index.episodeCount == 10213)

        // Different seasons for each series, including later-season gaps, are checked
        // against the actual TMDB catalog's season indices before playing anything.
        val shows = listOf(
            Selection("5920", "The Mentalist", "2008", 2, 1),
            Selection("48866", "The 100", "2014", 7, 1),
            Selection("19885", "Sherlock", "2010", 4, 2),
        )
        val inventory = mutableListOf<String>()
        for (pick in shows) {
            val seasons = runBlocking { activity.tmdbSeasonsFor(pick.channel(), eagerDetails = false) }
            check(seasons.size >= pick.season) { "Wrong seasons for ${pick.title}: ${seasons.size}" }
            val one = seasons.firstOrNull { (label, eps) ->
                eps.firstOrNull()?.season == pick.season
            } ?: error("TMDB season ${pick.season} absent for ${pick.title}")
            val episode = one.second.firstOrNull { it.episodeNum == pick.episode }
                ?: error("TMDB E${pick.episode} absent in ${pick.title} S${pick.season}")
            check(episode.id == "${pick.channel().id}:s${pick.season}e${pick.episode}")
            check(episode.tmdbId == pick.id && episode.season == pick.season)
            check(seasons.none { (_, eps) -> eps.any { it.season == 0 } })
            val url = index.sourceFor(pick.channel(), pick.season, pick.episode)?.url
                ?: error("Missing imported source for ${pick.title}")
            inventory += "${pick.title}: ${seasons.size} seasons, S${pick.season}E${pick.episode}, url=${url.substringAfterLast("/hls/").substringBefore("/")}"
        }
        val health = StreamSourceHealth(activity)
        var played = 0
        val playback = mutableListOf<String>()
        for (pick in shows) {
            val item = pick.channel()
            val src = FoundSource.FromImported(index.sourceFor(item, pick.season, pick.episode)!!)
            instrumentation.runOnMainSync {
                StreamResolver(
                    activity, item, season = pick.season, episode = pick.episode,
                    onResolved = null, onlySource = src,
                ).start()
            }
            val deadline = SystemClock.elapsedRealtime() + 24_000L
            var state = health.status(src)
            while (SystemClock.elapsedRealtime() < deadline) {
                state = health.status(src)
                if (state == GREEN) break
                if (state == "\uD83D\uDD34") break
                SystemClock.sleep(350)
            }
            val current = instrumentation.onMainThread { activity.nowPlayingChannel }
            val correct = current?.episodeNum == pick.episode &&
                current.season == pick.season &&
                current.url == src.channel.url &&
                current.tmdbId == pick.id
            val line = "${pick.title} S${pick.season}E${pick.episode}: status=$state exactMetadata=$correct"
            Log.i(TAG, line)
            playback += line
            check(correct) { "Cross-episode/cross-series playback: $line; player=$current" }
            check(state == GREEN) { "Stream did not confirm video: $line" }
            played++
        }
        val summary = "PASS realSeriesCatalog=true tmdbSeasonTrees=${shows.size} " +
            "realEpisodesPlaying=$played exactSeasonEpisode=true mirroredSpecialsSkipped=true " +
            "catalog=${inventory.joinToString(" | ")} playback=${playback.joinToString(" | ")}"
        Log.i(TAG, summary)
        return summary
    }
}
