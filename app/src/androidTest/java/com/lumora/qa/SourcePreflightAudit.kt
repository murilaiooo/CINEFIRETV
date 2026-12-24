package com.lumora.qa

import android.util.Log
import com.lumora.FoundSource
import com.lumora.MainActivity
import com.lumora.StreamSourceHealth
import com.lumora.StreamSourceProbe
import com.lumora.catalog.ImportedMovieSources
import com.lumora.model.Channel
import com.lumora.model.MediaType
import kotlinx.coroutines.runBlocking

/** Real, non-playing HLS verification against six distinct supplied movie URLs. */
internal object SourcePreflightAudit {
    private const val TAG = "SourcePreflightAudit"
    private const val GREEN = "\uD83D\uDFE2"

    fun run(activity: MainActivity): String {
        val titles = listOf(
            Triple("496243", "Parasite", "2019"),
            Triple("68718", "Django Unchained", "2012"),
            Triple("76341", "Mad Max: Fury Road", "2015"),
            Triple("862", "Toy Story", "1995"),
            Triple("8587", "The Lion King", "1994"),
            Triple("545611", "Everything Everywhere All at Once", "2022"),
        )
        val health = StreamSourceHealth(activity)
        val index = ImportedMovieSources.get(activity)
        val sources = titles.map { (id, name, year) ->
            val movie = Channel(
                id = "tmdb:movie:$id", name = name, url = "",
                mediaType = MediaType.MOVIE, tmdbId = id, year = year,
            )
            FoundSource.FromImported(index.sourceFor(movie) ?: error("Missing actual movie $id"))
        }
        var validated = 0
        val evidence = mutableListOf<String>()
        val comparisonInitial = health.status(sources.last())
        for ((i, source) in sources.withIndex()) {
            val initial = health.status(source)
            val result = runBlocking { StreamSourceProbe.check(source) }
            if (result == StreamSourceProbe.Result.AVAILABLE) {
                health.preflightPassed(source)
                validated++
                check(health.status(source) != GREEN || initial == GREEN) { "Preflight incorrectly turned green: ${titles[i].second}" }
            }
            // A passed remote probe for film A must not turn another film B green.
            val untestedOther = sources.last()
            if (i < sources.lastIndex) {
                check(health.status(untestedOther) == comparisonInitial) {
                    "Untested last movie changed status due to a different movie's check"
                }
            }
            val line = "${titles[i].second} TMDB=${titles[i].first}: $initial -> $result -> ${health.status(source)}"
            Log.i(TAG, line)
            evidence += line
        }
        // Same real HLS URL with the known invalid Origin must never pass verification.
        val original = sources.first()
        val malformed = FoundSource.FromImported(
            original.channel.copy(streamHeaders = mapOf(
                "Referer" to "https://cinejoy.pk/",
                "Origin" to "https://cinejoy.pk/",
            ))
        )
        val rejected = runBlocking { StreamSourceProbe.check(malformed) }
        Log.i(TAG, "Invalid-Origin negative control=$rejected")
        check(rejected != StreamSourceProbe.Result.AVAILABLE) {
            "Malformed Origin unexpectedly yielded valid video bytes"
        }
        val report = "remotePreflight=$validated/${sources.size} invalidOrigin=$rejected " +
            evidence.joinToString(" | ")
        Log.i(TAG, report)
        check(validated == sources.size) { report }
        return "PASS sourcePreflight=true realMediaBytes=$validated films=${sources.size} " +
            "withoutPlayer=true noCrossMovieGreen=true badOriginRejected=true"
    }
}
