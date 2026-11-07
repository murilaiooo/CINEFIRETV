package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.view.View
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.adapter.EpisodeAdapter
import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.showContentDetail

/**
 * Navigate real TMDB season chips and verify exact episode counts and identifiers.
 * Designed to catch list recycling or an in-flight season fetch updating the wrong show.
 */
internal object SeriesSeasonsUiAudit {
    private data class Show(
        val id: String, val title: String, val year: String,
        val totalSeasons: Int, val expectations: List<Pair<Int, Int>>,
    )

    fun run(ins: Instrumentation, activity: MainActivity): String {
        fun <T> main(block: () -> T): T = ins.onMainThread(block)
        fun waitFor(label: String, timeout: Long = 45_000, ok: () -> Boolean) {
            val end = SystemClock.elapsedRealtime() + timeout
            while (SystemClock.elapsedRealtime() < end) {
                if (ok()) return
                SystemClock.sleep(150)
            }
            val state = main {
                val adapter = activity.binding.detailItemsList.adapter as? EpisodeAdapter
                "chips=${activity.binding.detailSeasonRow.childCount}, " +
                    "visible=${activity.isContentDetailVisible}, " +
                    "episodes=${adapter?.currentList?.size}, status=${activity.binding.detailStatus.text}"
            }
            error("$label: $state")
        }

        val shows = listOf(
            Show("5920", "The Mentalist", "2008", 7, listOf(1 to 23, 2 to 23, 7 to 13)),
            Show("48866", "The 100", "2014", 7, listOf(1 to 13, 2 to 16, 7 to 16)),
            Show("19885", "Sherlock", "2010", 4, listOf(1 to 3, 2 to 3, 4 to 3)),
        )
        var seasonsChecked = 0
        val details = mutableListOf<String>()

        for (show in shows) {
            val channel = Channel(
                id = "tmdb:tv:${show.id}", name = show.title, year = show.year, url = "",
                mediaType = MediaType.SERIES, tmdbId = show.id,
            )
            main { activity.showContentDetail(channel) }
            waitFor("${show.title} season bar") {
                main {
                    activity.binding.detailSeasonRow.childCount == show.totalSeasons &&
                        (activity.binding.detailItemsList.adapter as? EpisodeAdapter)
                            ?.currentList?.isNotEmpty() == true
                }
            }
            for ((season, expectedCount) in show.expectations) {
                main {
                    val chip = activity.binding.detailSeasonRow.getChildAt(season - 1)
                        .findViewById<View>(R.id.seasonChipLabel)
                    check(chip.performClick()) { "Unable to select ${show.title} S$season" }
                }
                waitFor("${show.title} S$season episodes") {
                    main {
                        val list = (activity.binding.detailItemsList.adapter as? EpisodeAdapter)
                            ?.currentList.orEmpty()
                        list.size == expectedCount &&
                            list.all {
                                it.season == season && it.tmdbId == show.id &&
                                    it.mediaType == MediaType.SERIES
                            } &&
                            list.mapNotNull { it.episodeNum }.toSet() == (1..expectedCount).toSet()
                    }
                }
                seasonsChecked++
                details += "${show.title} S$season: $expectedCount"
            }
        }
        return "PASS realSeriesUi=true shows=${shows.size} seasonsChecked=$seasonsChecked " +
            "noCrossShowOrSeasonEpisodes=true " + details.joinToString(" | ")
    }
}
