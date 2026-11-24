package com.lumora.qa

import android.app.Instrumentation
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import androidx.media3.common.Player
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.StreamSourceHealth
import com.lumora.adapter.*
import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.model.playbackSourceIdentity
import com.lumora.selectHome
import com.lumora.showSearchDialog
import com.lumora.loadMoreSearchResults
import com.lumora.util.collapseM3uEpisodeRows
import java.io.File

/** Actual UI and one continuous Activity. Real stream failures are never retried by the probe. */
internal object Issue47SearchAudit {
    fun run(ins: Instrumentation, activity: MainActivity, includeReal: Boolean = true): String {
        fun <T> main(block: () -> T): T = ins.onMainThread(block)
        fun log(s: String) = Log.i("Issue47Audit", s)
        fun await(ms: Long, test: () -> Boolean): Boolean {
            val until = SystemClock.elapsedRealtime() + ms
            while (SystemClock.elapsedRealtime() < until) {
                if (main(test)) return true
                SystemClock.sleep(100)
            }
            return false
        }
        fun requireState(label: String, ms: Long = 15_000, test: () -> Boolean) {
            check(await(ms, test)) {
                main { "$label timeout; search=" + (activity.activeSearchOverlay != null) +
                    " query=" + activity.activeSearchOverlay?.view?.findViewById<EditText>(R.id.searchInput)?.text +
                    " player=" + activity.isPlayerVisible + " detail=" + activity.isContentDetailVisible +
                    " resultCount=" + activity.searchAllResults.size +
                    " focus=" + activity.currentFocus?.javaClass?.simpleName }
            }
        }
        fun remote(code: Int) { ins.sendKeyDownUpSync(code); SystemClock.sleep(90) }
        fun root(): View = checkNotNull(activity.activeSearchOverlay?.view)
        fun grid(): RecyclerView = root().findViewById(R.id.searchResults)
        fun adapter() = grid().adapter as SearchResultsAdapter
        fun focusedKey(): SearchResultKey? {
            val focus = activity.currentFocus ?: return null
            val position = grid().findContainingViewHolder(focus)?.bindingAdapterPosition ?: return null
            return adapter().currentList.getOrNull(position)?.searchResultKey()
        }
        fun query(text: String, filter: Int) {
            main {
                check(root().findViewById<View>(filter).performClick())
                root().findViewById<EditText>(R.id.searchInput).setText(text)
            }
            requireState("search $text", 25_000) {
                activity.searchCommittedRunId == activity.searchRunId && grid().isShown &&
                    adapter().currentList.any { it is SearchResultItem.Media && it.channel.name.contains(text, true) }
            }
        }
        fun focus(position: Int): SearchResultItem {
            main { (grid().layoutManager as GridLayoutManager).scrollToPositionWithOffset(position, 0) }
            requireState("attached row $position") { grid().findViewHolderForAdapterPosition(position)?.itemView?.isShown == true }
            val item = main {
                val value = adapter().currentList[position]
                check(grid().findViewHolderForAdapterPosition(position)!!.itemView.requestFocus())
                value
            }
            requireState("focused identity") { focusedKey() == item.searchResultKey() }
            return item
        }
        fun backToSearch(expected: SearchResultItem, text: String, filter: Int) {
            repeat(6) {
                if (main { activity.activeSearchOverlay?.view?.isShown != true }) remote(KeyEvent.KEYCODE_BACK)
            }
            requireState("exact Search Back $text", 18_000) {
                activity.activeSearchOverlay?.view?.isShown == true && !activity.isPlayerVisible &&
                    !activity.isContentDetailVisible &&
                    root().findViewById<EditText>(R.id.searchInput).text.toString() == text &&
                    root().findViewById<View>(filter).isSelected &&
                    activity.searchCommittedRunId == activity.searchRunId && focusedKey() == expected.searchResultKey()
            }
        }
        fun sampleVideo(ms: Long): Boolean {
            var first = -1
            return await(ms) {
                val p = activity.playerManager.getExoPlayer()
                val frames = p.videoDecoderCounters?.renderedOutputBufferCount ?: 0
                if (p.playbackState == Player.STATE_READY && p.isPlaying) {
                    if (first < 0) first = frames
                    frames > first && activity.binding.playerShutter.visibility == View.GONE
                } else false
            }
        }
        fun playSelected(item: SearchResultItem.Media, text: String, filter: Int, synthetic: Boolean): Boolean {
            remote(KeyEvent.KEYCODE_DPAD_CENTER)
            val ch = item.channel
            if (ch.mediaType != MediaType.LIVE) {
                requireState("detail $text") { activity.isContentDetailVisible }
                if (ch.mediaType == MediaType.MOVIE) {
                    requireState("Play available $text") { activity.binding.detailPlayButton.isShown }
                    main { check(activity.binding.detailPlayButton.requestFocus()) }
                } else {
                    requireState("episode available $text", 20_000) {
                        (activity.binding.detailItemsList.adapter as? EpisodeAdapter)?.currentList?.isNotEmpty() == true
                    }
                    main { activity.binding.detailItemsList.scrollToPosition(0) }
                    requireState("first episode attached") {
                        activity.binding.detailItemsList.findViewHolderForAdapterPosition(0)?.itemView?.isShown == true
                    }
                    main { check(activity.binding.detailItemsList.findViewHolderForAdapterPosition(0)!!.itemView.requestFocus()) }
                }
                remote(KeyEvent.KEYCODE_DPAD_CENTER)
            }
            requireState("player opened $text", 20_000) { activity.isPlayerVisible }
            if (ch.mediaType != MediaType.SERIES) {
                requireState("requested source identity") {
                    activity.nowPlayingChannel?.playbackSourceIdentity() == ch.playbackSourceIdentity()
                }
            } else {
                requireState("requested series episode") { activity.nowPlayingChannel?.episodeNum != null }
            }
            main { activity.resumePromptDialog?.takeIf { it.isShowing }?.getButton(android.app.AlertDialog.BUTTON_NEGATIVE)?.performClick() }
            val video = sampleVideo(if (synthetic) 8000 else 16000)
            log((if (video) "DECODED " else "NO_VIDEO ") + ch.name)
            backToSearch(item, text, filter)
            return video
        }
        requireState("catalog loaded", 60_000) { activity.liveChannels.isNotEmpty() && activity.providerLoadJob?.isActive != true }
        main { activity.selectHome(); activity.showSearchDialog() }
        requireState("unified search") { activity.activeSearchOverlay?.view?.isShown == true }
        val health = StreamSourceHealth(activity)
        val tested = HashSet<String>()
        var realAttempts = 0
        var realDecoded = 0
        var realBack = 0
        if (includeReal) {
        query("Paramount", R.id.searchFilterLive)
        val actual = main { adapter().currentList.filterIsInstance<SearchResultItem.Media>()
            .filter { it.channel.mediaType == MediaType.LIVE && it.channel.name.contains("paramount", true) }
            .take(8) }
        log("Paramount real candidates=" + actual.size)
        for (candidate in actual) {
            if (!tested.add(health.channelKey(candidate.channel)) || health.channelStatus(candidate.channel) == "\uD83D\uDD34") {
                log("SKIP recent failure or repeated source " + candidate.channel.name)
                continue
            }
            val pos = main { adapter().currentList.indexOfFirst { it.searchResultKey() == candidate.searchResultKey() } }
            if (pos < 0) continue
            val selected = focus(pos) as SearchResultItem.Media
            realAttempts++
            if (playSelected(selected, "Paramount", R.id.searchFilterLive, false)) realDecoded++
            realBack++
            // Actual D-pad movement after restored focus, without manually refocusing the old tile.
            remote(KeyEvent.KEYCODE_DPAD_RIGHT)
            requireState("D-pad remains in Search") { activity.activeSearchOverlay?.view?.isShown == true && activity.currentFocus?.isShown == true }
            if (realAttempts >= 4) break
        }
        }
        log("REAL attempts=$realAttempts decoded=$realDecoded exactBack=$realBack")
        val dir = File(activity.getExternalFilesDir(null), "issue48")
        val video = File(dir, "fixture.mp4")
        check(video.isFile)
        val run = System.currentTimeMillis().toString(36)
        val base = Channel(id = "qa47-$run", name = "QA47 $run", url = Uri.fromFile(video).toString(),
            mediaType = MediaType.LIVE, sourceProviderId = "qa47-fixture")
        val oldLive = main { activity.liveChannels }
        val oldFilms = main { activity.filmList }
        val oldSeries = main { activity.seriesList }
        val oldAll = main { activity.allChannels }
        val deep = List(10000) { i -> base.copy(id = "qa47-deep-$run-$i", name = "QA47Deep$run " + i.toString().padStart(5,'0')) }
        val lives = List(34) { i -> base.copy(id = "qa47-live-$run-$i", name = "QA47Live$run " + i.toString().padStart(2,'0')) }
        val films = List(33) { i -> base.copy(id = "qa47-film-$run-$i", name = "QA47Film$run " + i.toString().padStart(2,'0'), mediaType = MediaType.MOVIE) }
        val episodes = List(33) { i -> base.copy(id = "qa47-ep-$run-$i", name = "QA47Series$run " + i.toString().padStart(2,'0') + " S01E01",
            mediaType = MediaType.SERIES, season = 1, episodeNum = 1) }
        val series = collapseM3uEpisodeRows(episodes)
        try {
            main {
                activity.liveChannels = oldLive + deep + lives
                activity.filmList = oldFilms + films
                activity.seriesList = oldSeries + series
                activity.allChannels = oldAll + deep + lives + films + episodes
            }
            query("QA47Deep$run", R.id.searchFilterLive)
            requireState("10k exact local results") { activity.searchAllResults.size == 10000 }
            // Exercise real paging past the first 50 cards; jump to a deep page only after loading it.
            main {
                repeat(3) { activity.loadMoreSearchResults(adapter(), root().findViewById(R.id.searchStatus)) }
            }
            requireState("200 results bound") { adapter().itemCount >= 200 }
            val deepItem = focus(155) as SearchResultItem.Media
            check(playSelected(deepItem, "QA47Deep$run", R.id.searchFilterLive, true))
            requireState("deep page retained") { adapter().itemCount >= 200 && focusedKey() == deepItem.searchResultKey() }
            log("DEEP 10000 items, page 200, exact result 155 retained")
            var completed = 0
            var decoded = 0
            var failures = 0
            val start = SystemClock.elapsedRealtime()
            repeat(100) { i ->
                val n = i/3
                val (text,filter) = when (i%3) {
                    0 -> "QA47Live$run" to R.id.searchFilterLive
                    1 -> "QA47Film$run" to R.id.searchFilterFilms
                    else -> "QA47Series$run" to R.id.searchFilterSeries
                }
                query(text, filter)
                val item = focus(n) as SearchResultItem.Media
                val ok = playSelected(item, text, filter, true)
                if (ok) decoded++ else failures++
                completed++
                if (completed % 10 == 0) log("CYCLE $completed/100 decoded=$decoded failures=$failures")
                check(ok) { "Controlled fixture failed on unique source " + item.channel.name }
            }
            // One corrupt fixture produces a genuine decoder/container failure, not a mocked
            // error dialog. Never retry it. The existing Back route must return to this tile.
            val broken = File(dir, "broken47.mp4").apply { writeText("invalid media fixture") }
            val bad = base.copy(id = "qa47-error-$run", name = "QA47Error$run",
                url = Uri.fromFile(broken).toString())
            main { activity.liveChannels = activity.liveChannels + bad }
            query("QA47Error$run", R.id.searchFilterLive)
            val badItem = focus(0)
            remote(KeyEvent.KEYCODE_DPAD_CENTER)
            requireState("actual failed playback", 25_000) {
                activity.isPlayerVisible && (activity.playerManager.getExoPlayer().playerError != null ||
                    activity.playbackFailureDialog?.isShowing == true || activity.externalPlayerDialog?.isShowing == true)
            }
            backToSearch(badItem, "QA47Error$run", R.id.searchFilterLive)
            log("ERROR actual invalid media and exact Back PASS")
            // Old query cannot be activated while the debounce for a different query is pending.
            main {
                val input = root().findViewById<EditText>(R.id.searchInput)
                input.setText("QA47Deep$run")
                check(!grid().isShown) { "Old results remained visible during debounce" }
                input.setText("QA47Live$run")
                input.setText("QA47Film$run")
                root().findViewById<View>(R.id.searchFilterFilms).performClick()
            }
            requireState("rapid query and filter isolation") {
                activity.searchCommittedRunId == activity.searchRunId && grid().isShown &&
                    adapter().currentList.isNotEmpty() && adapter().currentList.all {
                        it is SearchResultItem.Media && it.channel.mediaType == MediaType.MOVIE &&
                            it.channel.name.contains("QA47Film$run")
                    }
            }
            log("RAPID stale result protection PASS")
            // Real metadata fetch; no provider playback repeated. Scroll through pages using
            // the same list demand callback, then verify a stable prefix and next-page cursor.
            query("Batman", R.id.searchFilterFilms)
            requireState("Batman initial metadata settles", 30_000) { activity.searchResultsComplete }
            var metadataPaged = false
            if (main { activity.searchNextMetadataPage != null }) {
                val firstPage = main { activity.searchAllResults.map { it.searchResultKey() } }
                val nextPage = main { activity.searchNextMetadataPage }
                main { activity.requestMoreSearchMetadata?.invoke() }
                requireState("real next metadata page", 30_000) {
                    activity.searchNextMetadataPage != nextPage && !activity.searchMetadataUnavailable
                }
                requireState("late page preserves result prefix") {
                    activity.searchAllResults.take(firstPage.size).map { it.searchResultKey() } == firstPage
                }
                metadataPaged = true
            }
            log("METADATA actual Batman additional page=" + metadataPaged +
                " total=" + main { activity.searchAllResults.size })
            return "PASS realAttempts=$realAttempts realDecoded=$realDecoded realBack=$realBack deep=10000 deepIndex=155 cycles=$completed decoded=$decoded failures=$failures actualErrorBack=true rapid=true metadataPaged=$metadataPaged durationMs=" +
                (SystemClock.elapsedRealtime()-start)
        } finally {
            main {
                activity.liveChannels = oldLive
                activity.filmList = oldFilms
                activity.seriesList = oldSeries
                activity.allChannels = oldAll
            }
        }
    }
}
