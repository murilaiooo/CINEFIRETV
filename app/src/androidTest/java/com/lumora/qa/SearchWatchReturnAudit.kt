package com.lumora.qa

import android.app.Instrumentation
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
import com.lumora.adapter.EpisodeAdapter
import com.lumora.adapter.SearchResultItem
import com.lumora.adapter.SearchResultsAdapter
import com.lumora.catalog.ui.CatalogTopBar
import com.lumora.model.MediaType
import com.lumora.selectHome
import java.io.File
import java.io.FileOutputStream

/**
 * The user-reported path, not just search -> details:
 * type in instant Live/Movie/Series search -> click rendered result -> watch ->
 * remote BACK across player controls, player, details -> restored interactive search
 * -> choose a different title. No restarts and no direct showPlayerFor().
 *
 * Uses previously confirmed available sources in the same Android 9 emulator.
 */
internal object SearchWatchReturnAudit {
    private const val TAG = "SearchWatchReturnQA"
    private data class Pick(val query:String, val type:MediaType)
    private val picks = listOf(
        Pick("Pulp Fiction",MediaType.MOVIE),
        Pick("Breaking Bad",MediaType.SERIES),
        Pick("CazeTV",MediaType.LIVE),
        Pick("John Wick",MediaType.MOVIE),
        Pick("Dexter",MediaType.SERIES),
        Pick("Red Bull TV BR",MediaType.LIVE),
        Pick("Interstellar",MediaType.MOVIE),
        Pick("The Mentalist",MediaType.SERIES),
        Pick("AgroMais",MediaType.LIVE),
    )
    fun run(ins:Instrumentation, activity:MainActivity):String {
        fun <T> main(block:()->T):T=ins.onMainThread(block)
        fun await(label:String, timeout:Long=18_000, condition:()->Boolean) {
            val deadline=SystemClock.elapsedRealtime()+timeout
            while(SystemClock.elapsedRealtime()<deadline) {
                if(main(condition))return
                SystemClock.sleep(160)
            }
            val diag=main {
                val p=activity.playerManager.getExoPlayer()
                "search=${activity.activeSearchOverlay?.view?.isShown} " +
                "query=${activity.activeSearchOverlay?.view?.findViewById<EditText>(R.id.searchInput)?.text} " +
                "detail=${activity.isContentDetailVisible} player=${activity.isPlayerVisible} " +
                "controls=${activity.binding.controlsOverlay.isShown} " +
                "focus=${activity.window.decorView.findFocus()?.javaClass?.simpleName} " +
                "focusShown=${activity.window.decorView.findFocus()?.isShown} " +
                "video=${p.isPlaying} state=${p.playbackState} frames=${p.videoDecoderCounters?.renderedOutputBufferCount} " +
                "resumeDialog=${activity.resumePromptDialog?.isShowing} failureDialog=${activity.playbackFailureDialog?.isShowing}"
            }
            error("$label timed out: $diag")
        }
        fun remote(code:Int) {
            ins.sendKeyDownUpSync(code)
            SystemClock.sleep(170)
        }
        fun chooseResumeIfVisible(caseIndex:Int):Boolean = main {
            val prompt=activity.resumePromptDialog?.takeIf{it.isShowing} ?: return@main false
            val choice = if(caseIndex%2==0) android.app.AlertDialog.BUTTON_NEGATIVE
                else android.app.AlertDialog.BUTTON_POSITIVE
            check(prompt.getButton(choice)?.performClick()==true) {
                "Resume prompt choice cannot be clicked"
            }
            Log.i(TAG, "answered resume dialog on case ${caseIndex+1}")
            true
        }
        fun within(parent:View,focused:View?):Boolean {
            var node=focused
            while(node!=null) {
                if(node===parent) return true
                node=node.parent as? View
            }
            return false
        }
        val evidence=File(activity.getExternalFilesDir(null),"qa-search-watch-return").apply{mkdirs()}
        fun shot(name:String) {
            ins.uiAutomation.takeScreenshot()?.let { bmp ->
                FileOutputStream(File(evidence,name)).use { out ->
                    bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,90,out)
                }
                bmp.recycle()
            }
        }
        main { activity.selectHome() }
        await("native Home") { activity.catalogBrowser?.isShown==true }
        val bar=main {
            val browser=activity.catalogBrowser ?: error("No native catalog")
            (0 until browser.childCount).map{browser.getChildAt(it)}
                .filterIsInstance<CatalogTopBar>().single()
        }
        main { check(bar.navButtons[CatalogTopBar.SEARCH].requestFocus()) }
        remote(KeyEvent.KEYCODE_DPAD_CENTER)
        await("instant unified Search") {
            activity.activeSearchOverlay?.view?.findViewById<EditText>(R.id.searchInput)?.isShown == true
        }
        var passed=0
        var backPresses=0
        var focusMoves=0
        val start=SystemClock.elapsedRealtime()
        try {
            for((i,pick) in picks.withIndex()) {
                val overlay=main {
                    activity.activeSearchOverlay?.view ?: error("Missing search overlay at $i")
                }
                val field=overlay.findViewById<EditText>(R.id.searchInput)
                val grid=overlay.findViewById<RecyclerView>(R.id.searchResults)
                val filter=when(pick.type) {
                    MediaType.MOVIE -> R.id.searchFilterFilms
                    MediaType.SERIES -> R.id.searchFilterSeries
                    else -> R.id.searchFilterLive
                }
                main {
                    check(overlay.findViewById<View>(filter).performClick())
                    field.setText(pick.query)
                }
                await("type-filtered results ${pick.query}",30_000) {
                    val adapter=grid.adapter as SearchResultsAdapter
                    activity.activeSearchOverlay?.view===overlay && grid.isShown &&
                        adapter.currentList.filterIsInstance<SearchResultItem.Media>()
                            .any { it.channel.mediaType == pick.type &&
                                it.channel.name.contains(pick.query,ignoreCase=true) }
                }
                val position=main {
                    val adapter=grid.adapter as SearchResultsAdapter
                    adapter.currentList.indexOfFirst { item ->
                        item is SearchResultItem.Media &&
                            item.channel.mediaType==pick.type &&
                            item.channel.name.contains(pick.query,ignoreCase=true)
                    }
                }
                check(position>=0)
                main {
                    (grid.layoutManager as GridLayoutManager)
                        .scrollToPositionWithOffset(position,0)
                }
                await("visible correct search tile ${pick.query}",10_000) {
                    grid.findViewHolderForAdapterPosition(position)?.itemView?.isShown==true
                }
                val selected=main {
                    ((grid.adapter as SearchResultsAdapter).currentList[position]
                        as SearchResultItem.Media).channel
                }
                // Async result merges may recycle a holder between 'isShown' and the
                // next main-thread block. Treat the holder as ephemeral and click only
                // if the currently bound item still matches the selected channel.
                // Never crash the QA process with a !! due to RecyclerView recycling.
                await("stable visible tile click ${pick.query}",10_000) {
                    val current=(grid.adapter as SearchResultsAdapter)
                        .currentList.getOrNull(position) as? SearchResultItem.Media
                    val holder=grid.findViewHolderForAdapterPosition(position)
                    val tile=holder?.itemView
                    current?.channel?.id==selected.id &&
                        tile?.isShown==true && tile.requestFocus() && tile.performClick()
                }
                if(pick.type!=MediaType.LIVE) {
                    await("correct detail ${pick.query}",20_000) {
                        activity.isContentDetailVisible &&
                            activity.binding.detailTitle.text.toString()
                                .contains(pick.query,ignoreCase=true)
                    }
                    if(pick.type==MediaType.MOVIE) {
                        await("visible Play button ${pick.query}",20_000) {
                            activity.binding.detailPlayButton.isShown
                        }
                        main {
                            check(activity.binding.detailPlayButton.performClick()) {
                                "Movie Play button not clickable"
                            }
                        }
                    } else {
                        await("season 1 ${pick.query}",22_000) {
                            activity.binding.detailSeasonRow.childCount>=1 &&
                                (activity.binding.detailItemsList.adapter as? EpisodeAdapter)
                                    ?.currentList?.isNotEmpty()==true
                        }
                        main {
                            val chip=activity.binding.detailSeasonRow.getChildAt(0)
                                .findViewById<View>(R.id.seasonChipLabel)
                            check(chip.performClick())
                        }
                        await("episode 1 ${pick.query}",22_000) {
                            (activity.binding.detailItemsList.adapter as? EpisodeAdapter)
                                ?.currentList?.firstOrNull()?.episodeNum==1
                        }
                        main { activity.binding.detailItemsList.scrollToPosition(0) }
                        await("episode row 1 shown ${pick.query}",10_000) {
                            activity.binding.detailItemsList
                                .findViewHolderForAdapterPosition(0)?.itemView?.isShown==true
                        }
                        main {
                            check(activity.binding.detailItemsList
                                .findViewHolderForAdapterPosition(0)!!.itemView.performClick())
                        }
                    }
                }
                await("player opened ${pick.query}",30_000) {
                    activity.isPlayerVisible && activity.nowPlayingChannel!=null
                }
                // Resume playback is a genuine modal prompt for an already-watched title.
                // Back cannot dismiss the player while this non-cancelable dialog owns the
                // window; select one of the two real visible buttons first, alternating
                // "Do início" and "Continuar", then run the user's full Back flow.
                chooseResumeIfVisible(i)
                // Some streams become READY before the saved resume prompt arrives. A
                // modal can therefore appear during buffering or just before Back.
                // Handle every real prompt in this test instead of treating it as a
                // player navigation failure. On this path the user chooses a button.
                SystemClock.sleep(450)
                chooseResumeIfVisible(i)
                // Live streams have discontinuous HLS wallclock, so verify decoded frames
                // increasing rather than currentPosition advancing through a DVR window.
                var observedVideo=false
                var prevFrame=-1
                val playbackDeadline=SystemClock.elapsedRealtime()+24_000
                while(SystemClock.elapsedRealtime()<playbackDeadline) {
                    if(chooseResumeIfVisible(i)) SystemClock.sleep(300)
                    val sample=main {
                        val player=activity.playerManager.getExoPlayer()
                        Triple(
                            player.isPlaying && player.playbackState==Player.STATE_READY,
                            player.videoDecoderCounters?.renderedOutputBufferCount ?: 0,
                            activity.nowPlayingChannel?.name.orEmpty(),
                        )
                    }
                    if(sample.first && sample.second>prevFrame && prevFrame>=0 &&
                        sample.third.isNotBlank()
                    ) {observedVideo=true;break}
                    prevFrame=sample.second
                    SystemClock.sleep(350)
                }
                check(observedVideo) { "No decoded playback for ${pick.query}" }
                if(i in listOf(0,2,5,8)) shot("playing-${i+1}.png")
                // Remote Back can first dismiss the player's visible controls, then
                // stop video and reveal detail (VOD), then restore the search dialog.
                var backAtMost=5
                while(backAtMost-->0 &&
                    !main { activity.activeSearchOverlay?.view?.isShown==true }
                ) {
                    if (chooseResumeIfVisible(i)) {
                        SystemClock.sleep(280)
                        continue
                    }
                    val before=main {
                        "player=${activity.isPlayerVisible},detail=${activity.isContentDetailVisible}," +
                        "controls=${activity.binding.controlsOverlay.isShown}"
                    }
                    remote(KeyEvent.KEYCODE_BACK)
                    backPresses++
                    SystemClock.sleep(420)
                    val after=main {
                        "player=${activity.isPlayerVisible},detail=${activity.isContentDetailVisible}," +
                        "controls=${activity.binding.controlsOverlay.isShown}"
                    }
                    Log.i(TAG,"BACK ${pick.query} $before -> $after")
                }
                await("Search restored after watching ${pick.query}",18_000) {
                    activity.activeSearchOverlay?.view?.isShown==true &&
                        !activity.isPlayerVisible && !activity.isContentDetailVisible
                }
                await("original query preserved ${pick.query}",8_000) {
                    activity.activeSearchOverlay?.view
                        ?.findViewById<EditText>(R.id.searchInput)
                        ?.text?.toString()==pick.query
                }
                await("interactive search focus ${pick.query}",8_000) {
                    val root=activity.activeSearchOverlay?.view ?: return@await false
                    val focus=activity.window.decorView.findFocus()
                    focus?.isShown==true && within(root,focus)
                }
                // Verify it is possible to navigate right/left/up/down and to
                // immediately search for the NEXT item, without pressing Back and
                // accidentally leaving Search.
                for(key in listOf(KeyEvent.KEYCODE_DPAD_RIGHT,KeyEvent.KEYCODE_DPAD_LEFT,
                    KeyEvent.KEYCODE_DPAD_DOWN,KeyEvent.KEYCODE_DPAD_UP)) {
                    remote(key)
                    focusMoves++
                    check(main {
                        val root=activity.activeSearchOverlay?.view
                        val focus=activity.window.decorView.findFocus()
                        root?.isShown==true && focus?.isShown==true && within(root,focus)
                    }) { "D-pad $key escaped Search after ${pick.query}" }
                }
                passed++
                Log.i(TAG,"case=${i+1}/${picks.size} PASS kind=${pick.type} " +
                    "query=${pick.query} video=true back=$backPresses focusMoves=$focusMoves")
                if(i in listOf(2,5,8)) shot("restored-${i+1}.png")
            }
            return "PASS ${picks.size}/${picks.size} real Search->watch->Back->Search " +
                "(3 movies,3 episodes,3 live channels), remoteBack=$backPresses " +
                "responsiveFocusMoves=$focusMoves timeSec=${(SystemClock.elapsedRealtime()-start)/1000}"
        } catch(e:Throwable) {
            Log.e(TAG,"FAIL after $passed/${picks.size}: ${e.message}")
            shot("FAIL-after-$passed.png")
            throw e
        }
    }
}
