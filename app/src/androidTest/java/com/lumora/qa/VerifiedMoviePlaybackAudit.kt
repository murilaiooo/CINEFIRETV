package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.util.Log
import com.lumora.FoundSource
import com.lumora.MainActivity
import com.lumora.StreamResolver
import com.lumora.StreamSourceHealth
import com.lumora.catalog.ImportedMovieSources
import com.lumora.model.Channel
import com.lumora.model.MediaType

/**
 * Source-health truth audit: real movie links, real MainActivity + Media3 player,
 * real direct-source resolver. No mocked streams and no physical-TV activity.
 */
internal object VerifiedMoviePlaybackAudit {
    private const val TAG = "VerifiedMoviePlayback"
    private const val GREEN = "\uD83D\uDFE2"
    private const val RED = "\uD83D\uDD34"
    private const val YELLOW = "\uD83D\uDFE1"

    fun run(instrumentation: Instrumentation, activity: MainActivity): String {
        val titles = listOf(
            Triple("155", "The Dark Knight", "2008"),
            Triple("157336", "Interstellar", "2014"),
            Triple("278", "The Shawshank Redemption", "1994"),
            Triple("238", "The Godfather", "1972"),
            Triple("27205", "Inception", "2010"),
            Triple("680", "Pulp Fiction", "1994"),
            Triple("324857", "Spider-Man: Into the Spider-Verse", "2018"),
            Triple("244786", "Whiplash", "2014"),
            Triple("624860", "The Matrix Resurrections", "2021"),
            Triple("245891", "John Wick", "2014"),
        )
        val health = StreamSourceHealth(activity)
        val index = ImportedMovieSources.get(activity)
        SystemClock.sleep(750L)
        var confirmed = 0
        val results = mutableListOf<String>()
        for ((id, name, year) in titles) {
            val movie = Channel(
                id = "tmdb:movie:$id", name = name, url = "",
                mediaType = MediaType.MOVIE, tmdbId = id, year = year,
            )
            val imported = index.sourceFor(movie) ?: error("No user-supplied stream for $id")
            val source = FoundSource.FromImported(imported)
            val previous = health.status(source)
            // Start the real in-app source resolver on the main/UI thread.
            instrumentation.runOnMainSync {
                StreamResolver(
                    activity, movie, season = null, episode = null, onResolved = null,
                    onlySource = source,
                ).start()
            }
            val deadline = SystemClock.elapsedRealtime() + 15_000L
            var state = health.status(source)
            while (SystemClock.elapsedRealtime() < deadline) {
                state = health.status(source)
                if (state == GREEN || state == RED) break
                SystemClock.sleep(350L)
            }
            val info = "$name ($year) TMDB=$id $previous -> $state"
            Log.i(TAG, info)
            results += info
            if (state == GREEN) confirmed++
            // No fake green from a successful *different* movie.
            if (id != "496243") {
                val unplayed = Channel(
                    id = "tmdb:movie:496243", name = "Parasite", url = "",
                    mediaType = MediaType.MOVIE, tmdbId = "496243", year = "2019",
                )
                val comparison = FoundSource.FromImported(index.sourceFor(unplayed)!!)
                if (health.status(comparison) == GREEN) {
                    error("Unplayed Parasite inherited another movie's success")
                }
            }
        }
        val report = "verified=$confirmed/${titles.size}; " + results.joinToString(" | ")
        Log.i(TAG, report)
        check(confirmed == titles.size) { report }
        return "PASS actualMoviePlayback=true confirmed=$confirmed titles=${titles.size} " +
            "noCrossTitleGreen=true Media3Resolver=true"
    }
}
