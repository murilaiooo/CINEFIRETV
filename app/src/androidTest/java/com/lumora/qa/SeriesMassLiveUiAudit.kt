package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.adapter.EpisodeAdapter
import com.lumora.catalog.ImportedSeriesSources
import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.showContentDetail
import java.io.File
import java.io.FileOutputStream

/**
 * Long, continuous real UI traversal of different TV series and seasons.
 * Checks the actual Android RecyclerView and season chips, not synthetic data.
 * No TV, IPTV, account changes, channel checks, or automated watched toggles.
 */
internal object SeriesMassLiveUiAudit {
    private const val TAG = "SeriesMassLiveQA"

    private data class Show(val tmdb: String, val title: String, val year: String)

    fun run(instrumentation: Instrumentation, activity: MainActivity): String {
        val shows = listOf(
            Show("5920", "The Mentalist", "2008"),
            Show("1695", "Monk", "2002"),
            Show("63333", "The Last Kingdom", "2015"),
            Show("48866", "The 100", "2014"),
            Show("60735", "The Flash", "2014"),
            Show("19885", "Sherlock", "2010"),
            Show("2316", "The Office", "2005"),
            Show("44217", "Vikings", "2013"),
            Show("1408", "House", "2004"),
            Show("78191", "You", "2018"),
            Show("46648", "True Detective", "2014"),
            Show("1411", "Person of Interest", "2011"),
            Show("108978", "Reacher", "2022"),
            Show("1399", "Game of Thrones", "2011"),
            Show("1396", "Breaking Bad", "2008"),
            Show("1405", "Dexter", "2006"),
            Show("1402", "The Walking Dead", "2010"),
            Show("60059", "Better Call Saul", "2015"),
            Show("66732", "Stranger Things", "2016"),
            Show("65494", "The Crown", "2016"),
            Show("4607", "Lost", "2004"),
            Show("1398", "The Sopranos", "1999"),
            Show("37680", "Suits", "2011"),
            Show("94997", "House of the Dragon", "2022"),
        )
        val imported = ImportedSeriesSources.get(activity)
        check(imported.seriesCount == 110 && imported.episodeCount == 10_213)
        var seasons = 0
        var episodeRows = 0
        var playableRows = 0
        var dpadKeys = 0
        var screenshots = 0
        val evidence = mutableListOf<String>()
        val started = SystemClock.elapsedRealtime()

        fun <T> main(block: () -> T): T = instrumentation.onMainThread(block)
        fun await(label: String, max: Long = 25_000L, predicate: () -> Boolean) {
            val end = SystemClock.elapsedRealtime() + max
            while (SystemClock.elapsedRealtime() < end) {
                if (predicate()) return
                SystemClock.sleep(120)
            }
            val detail = main {
                val adapter = activity.binding.detailItemsList.adapter as? EpisodeAdapter
                "visible=${activity.isContentDetailVisible}; chips=${activity.binding.detailSeasonRow.childCount}; episodes=${adapter?.currentList?.size}"
            }
            error("$label: $detail")
        }
        fun screenshot(tag: String) {
            try {
                val image = instrumentation.uiAutomation.takeScreenshot() ?: return
                val dir = File(activity.getExternalFilesDir(null), "series-mass-qa")
                dir.mkdirs()
                FileOutputStream(File(dir, tag + ".png")).use { image.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) }
                image.recycle()
                screenshots++
            } catch (e: Exception) {
                Log.w(TAG, "Screenshot capture was optional", e)
            }
        }

        for ((showIndex, show) in shows.withIndex()) {
            val base = Channel(
                id = "tmdb:tv:${show.tmdb}", name = show.title, year = show.year,
                mediaType = MediaType.SERIES, tmdbId = show.tmdb, url = "",
            )
            main { activity.showContentDetail(base) }
            await("Open ${show.title}") {
                main {
                    activity.isContentDetailVisible &&
                        activity.binding.detailTitle.text.toString().contains(show.title, ignoreCase = true) &&
                        activity.binding.detailSeasonRow.childCount > 0 &&
                        (activity.binding.detailItemsList.adapter as? EpisodeAdapter)?.currentList?.isNotEmpty() == true
                }
            }
            val count = main { activity.binding.detailSeasonRow.childCount }
            val indices = listOf(0, count / 2, count - 1).distinct()
            var showEpisodes = 0
            var showPlayable = 0
            for (idx in indices) {
                val season = idx + 1
                main {
                    val chip = activity.binding.detailSeasonRow.getChildAt(idx)
                        ?.findViewById<View>(R.id.seasonChipLabel)
                        ?: error("Missing season chip ${show.title}: S$season")
                    check(chip.performClick()) { "Cannot click season ${show.title} S$season" }
                }
                await("${show.title} S$season") {
                    main {
                        val episodes = (activity.binding.detailItemsList.adapter as? EpisodeAdapter)?.currentList.orEmpty()
                        episodes.isNotEmpty() &&
                            episodes.all { it.tmdbId == show.tmdb && it.season == season &&
                                it.mediaType == MediaType.SERIES } &&
                            episodes.mapNotNull { it.episodeNum }.distinct().size == episodes.size
                    }
                }
                val ep = main {
                    val rows = (activity.binding.detailItemsList.adapter as EpisodeAdapter).currentList
                    check(rows.mapNotNull { it.episodeNum } == (1..rows.size).toList()) {
                        "${show.title} S$season missing or swapped episode indices"
                    }
                    check(rows.all { it.id == "tmdb:tv:${show.tmdb}:s${season}e${it.episodeNum}" }) {
                        "${show.title} S$season crossed episode ID"
                    }
                    rows
                }
                seasons++
                episodeRows += ep.size
                showEpisodes += ep.size
                val found = ep.count {
                    val copy = imported.sourceFor(base, season, it.episodeNum) ?: return@count false
                    check(copy.id == "importedvod:series:${show.tmdb}:s${season}e${it.episodeNum}" &&
                        copy.season == season && copy.episodeNum == it.episodeNum &&
                        copy.tmdbId == show.tmdb && copy.url.startsWith("https://lightspeed.st/hls/"))
                    true
                }
                playableRows += found
                showPlayable += found

                // Exercise actual Android TV focus navigation without clicking watched
                // checkboxes, entering playback or altering saved viewing positions.
                val list = main { activity.binding.detailItemsList }
                main {
                    list.scrollToPosition((ep.size / 2).coerceAtLeast(0))
                }
                SystemClock.sleep(180)
                main {
                    list.findViewHolderForAdapterPosition(ep.size / 2)
                        ?.itemView?.requestFocus()
                }
                repeat(4) {
                    instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
                    instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_UP)
                    dpadKeys += 2
                }
                check(main { activity.isContentDetailVisible }) {
                    "${show.title} S$season detail disappeared after navigation"
                }
                check(main {
                    (activity.binding.detailItemsList.adapter as? EpisodeAdapter)?.currentList
                        ?.all { it.tmdbId == show.tmdb && it.season == season } == true
                }) {
                    "${show.title} S$season focus stress caused episode mix-up"
                }
                Log.i(TAG, "SEASON ${show.title} S$season: ${ep.size} episode rows, $found Cinejoy, keys=$dpadKeys")
            }
            if (showIndex % 4 == 0 || showIndex == shows.lastIndex) {
                screenshot("%02d-%s".format(showIndex + 1, show.title.replace(Regex("[^A-Za-z0-9]"), "-")))
            }
            val line = "SHOW ${showIndex + 1}/${shows.size} ${show.title} TMDB=${show.tmdb}, $count seasons, checked=${indices.size}, episodeRows=$showEpisodes, matched=$showPlayable"
            Log.i(TAG, line)
            evidence += line
            SystemClock.sleep(150)
        }

        val elapsed = (SystemClock.elapsedRealtime() - started) / 1000
        val summary = "PASS longContinuousSeriesUi=true shows=${shows.size} seasons=$seasons " +
            "differentEpisodeRows=$episodeRows importedMatched=$playableRows " +
            "dpadKeys=$dpadKeys screenshots=$screenshots elapsedSeconds=$elapsed " +
            "noMixedShowSeasonEpisode=true"
        Log.i(TAG, summary)
        return summary + "\n" + evidence.joinToString("\n")
    }
}
