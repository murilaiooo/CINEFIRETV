package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.view.View
import androidx.media3.common.Player
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.adapter.EpisodeAdapter
import com.lumora.catalog.ImportedSeriesSources
import com.lumora.hidePlayer
import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.showContentDetail

/**
 * Tap the ACTUAL EpisodeAdapter row -> FindStream -> Media3, not a direct
 * StreamResolver call. Checks deep-season and non-first-episode selection.
 */
internal object SeriesRowToPlayerAudit {
    data class Pick(val id: String, val name: String, val year: String, val season: Int, val episode: Int)
    fun run(ins: Instrumentation, activity: MainActivity): String {
        val samples = listOf(
            Pick("5920", "The Mentalist", "2008", 2, 1),
            Pick("48866", "The 100", "2014", 7, 1),
            Pick("1396", "Breaking Bad", "2008", 3, 5),
        )
        val index = ImportedSeriesSources.get(activity)
        fun <T> main(block: () -> T): T = ins.onMainThread(block)
        fun await(label: String, timeoutMs: Long = 35_000, predicate: () -> Boolean) {
            val timeout = SystemClock.elapsedRealtime() + timeoutMs
            while (SystemClock.elapsedRealtime() < timeout) {
                if (predicate()) return
                SystemClock.sleep(180)
            }
            error("Timed out $label, nowPlaying=${main { activity.nowPlayingChannel }}")
        }
        val proof = mutableListOf<String>()
        for (pick in samples) {
            val show = Channel(
                id = "tmdb:tv:${pick.id}", name = pick.name, year = pick.year,
                url = "", mediaType = MediaType.SERIES, tmdbId = pick.id,
            )
            val desired = index.sourceFor(show, pick.season, pick.episode)
                ?: error("Actual imported episode missing ${pick.name} S${pick.season}E${pick.episode}")
            main { activity.showContentDetail(show) }
            await("${pick.name} season chips") {
                main {
                    activity.binding.detailSeasonRow.childCount >= pick.season &&
                        (activity.binding.detailItemsList.adapter as? EpisodeAdapter)
                            ?.currentList?.isNotEmpty() == true
                }
            }
            main {
                val season = activity.binding.detailSeasonRow.getChildAt(pick.season - 1)
                    .findViewById<View>(R.id.seasonChipLabel)
                check(season.performClick())
            }
            await("${pick.name} target episode list") {
                main {
                    val episodes = (activity.binding.detailItemsList.adapter as? EpisodeAdapter)
                        ?.currentList.orEmpty()
                    episodes.size >= pick.episode &&
                        episodes.all { it.tmdbId == pick.id && it.season == pick.season } &&
                        episodes[pick.episode - 1].episodeNum == pick.episode
                }
            }
            main {
                activity.binding.detailItemsList.scrollToPosition(pick.episode - 1)
            }
            await("${pick.name} row rendered", 5_000) {
                main {
                    activity.binding.detailItemsList.findViewHolderForAdapterPosition(pick.episode - 1)
                        ?.itemView?.isShown == true
                }
            }
            main {
                val row = activity.binding.detailItemsList
                    .findViewHolderForAdapterPosition(pick.episode - 1)
                    ?.itemView ?: error("Episode row not attached")
                check(row.performClick()) { "Row did not accept episode click" }
            }
            var startPosition: Long? = null
            var advancedMs = 0L
            var observedCorrect = false
            val stop = SystemClock.elapsedRealtime() + 32_000
            while (SystemClock.elapsedRealtime() < stop) {
                val snapshot = main {
                    val current = activity.nowPlayingChannel
                    val player = activity.playerManager.getExoPlayer()
                    val correct = current?.tmdbId == pick.id &&
                        current.season == pick.season &&
                        current.episodeNum == pick.episode &&
                        current.url == desired.url
                    Triple(correct && player.isPlaying && player.playbackState == Player.STATE_READY,
                        player.currentPosition, activity.isPlayerVisible)
                }
                if (snapshot.first && snapshot.third) {
                    if (startPosition == null) startPosition = snapshot.second
                    advancedMs = snapshot.second - (startPosition ?: snapshot.second)
                    if (advancedMs >= 1_500) {
                        observedCorrect = true
                        break
                    }
                } else startPosition = null
                SystemClock.sleep(250)
            }
            check(observedCorrect) {
                "Wrong episode after clicking ${pick.name} S${pick.season}E${pick.episode}: " +
                    "player=${main { activity.nowPlayingChannel }} advanced=$advancedMs"
            }
            proof += "${pick.name} S${pick.season}E${pick.episode} actualRowClick=true " +
                "matchedCinejoyUrl=true media3AdvancedMs=$advancedMs"
            main { activity.hidePlayer() }
            SystemClock.sleep(350)
        }
        return "PASS actualEpisodeRowToPlayer=true tests=${samples.size} " +
            "noWrongShowSeasonEpisode=true " + proof.joinToString(" | ")
    }
}
