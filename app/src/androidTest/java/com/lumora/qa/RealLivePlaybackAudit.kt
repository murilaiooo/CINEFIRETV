package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.util.Log
import android.view.View
import androidx.media3.common.Player
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.adapter.ShelfAdapter
import com.lumora.hidePlayer
import com.lumora.leaveNativeDiscovery
import com.lumora.selectHome
import com.lumora.selectTab
import java.io.File
import java.io.FileOutputStream

/**
 * Real emulator Live TV playback. Clicks actual visible channel cards, not direct
 * playerManager.playUrl(). Does not modify any hidden-channel/provider settings.
 * Failures of external streams are evidence, not a reason to auto-hide anything.
 */
internal object RealLivePlaybackAudit {
    private const val TAG = "RealLivePlaybackQA"
    data class Candidate(val shelf: Int, val card: Int, val id: String)
    fun run(ins: Instrumentation, activity: MainActivity): String {
        fun <T> main(block: () -> T): T = ins.onMainThread(block)
        fun await(label: String, timeout: Long = 7_000, ok: () -> Boolean) {
            val end=SystemClock.elapsedRealtime()+timeout
            while(SystemClock.elapsedRealtime()<end) {
                if(main(ok))return
                SystemClock.sleep(130)
            }
            error("Timeout: $label")
        }
        // Enter Live the way a viewer does: native Home header -> Live via D-pad OK.
        // Direct selectTab(0) from an unfinished cold start can be replaced by the
        // app's deferred Home start-screen selection, producing a false "no channels".
        main { activity.selectHome() }
        await("native Home shown",30_000) {
            activity.catalogBrowser?.isShown == true && activity.showingHome &&
                activity.liveChannels.isNotEmpty() && activity.providerLoadJob?.isActive != true
        }
        val top=main {
            val browser=activity.catalogBrowser ?: error("No native Home")
            (0 until browser.childCount).map { browser.getChildAt(it) }
                .filterIsInstance<com.lumora.catalog.ui.CatalogTopBar>().single()
        }
        main { check(top.navButtons[1].requestFocus()) { "Cannot focus native Live tab" } }
        ins.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_DPAD_CENTER)
        await("Live grid opened",25_000) {
            !activity.showingHome && activity.binding.liveShelves.isShown &&
                activity.binding.liveShelves.adapter is ShelfAdapter
        }
        val list=activity.binding.liveShelves
        // Live catalogue derivation is asynchronous after cold startup. The adapter
        // exists before provider and channel rows are assigned. Do not interpret an
        // initially empty adapter as proof that every IPTV provider has no streams.
        try {
            await("Live categories with configured URLs",45_000) {
                (list.adapter as? ShelfAdapter)?.currentList?.any { shelf ->
                    shelf.items.any { it.url.isNotBlank() }
                } == true
            }
        } catch(e:Throwable) {
            val diag=main {
                val rows=(list.adapter as? ShelfAdapter)?.currentList.orEmpty()
                "liveChannels=${activity.liveChannels.size} allChannels=${activity.allChannels.size} " +
                    "shelves=${rows.size} cards=${rows.sumOf{it.items.size}} " +
                    "withUrl=${rows.sumOf{it.items.count{item->item.url.isNotBlank()}}} " +
                    "shelvesShown=${list.isShown} contentRowShown=${activity.binding.contentRow.isShown} " +
                    "providerLoadActive=${activity.providerLoadJob?.isActive} " +
                    "activeTab=${activity.activeTab} showingHome=${activity.showingHome}"
            }
            error("Live cards were not loaded: $diag")
        }
        val candidates=main {
            val rows=(list.adapter as ShelfAdapter).currentList
            rows.withIndex().mapNotNull { (idx,row) ->
                val card=row.items.indexOfFirst { it.url.isNotBlank() }
                if (card>=0) Candidate(idx,card,row.items[card].id) else null
            }.take(8)
        }
        check(candidates.size>=4) { "Only ${candidates.size} real Live categories have direct source URLs" }
        val dir=File(activity.getExternalFilesDir(null),"qa-live-playback").apply { mkdirs() }
        var clicked=0
        var verified=0
        var renderedShots=0
        val failures=mutableListOf<String>()
        for ((index,which) in candidates.withIndex()) {
            try {
                main {
                    if (activity.isPlayerVisible) activity.hidePlayer()
                    activity.leaveNativeDiscovery()
                    activity.selectTab(0)
                    list.scrollToPosition(which.shelf)
                }
                await("Live shelf $index",8_000) {
                    list.findViewHolderForAdapterPosition(which.shelf) is ShelfAdapter.ShelfViewHolder
                }
                val row=main {
                    (list.findViewHolderForAdapterPosition(which.shelf) as ShelfAdapter.ShelfViewHolder)
                        .itemsList
                }
                main { row.scrollToPosition(which.card) }
                await("Live card $index",8_000) {
                    row.findViewHolderForAdapterPosition(which.card)?.itemView?.isShown == true
                }
                main {
                    val card=row.findViewHolderForAdapterPosition(which.card)!!.itemView
                    check(card.performClick()) { "Live card did not accept OK" }
                }
                clicked++
                await("Live player identity $index",12_000) {
                    activity.isPlayerVisible && activity.nowPlayingChannel?.id == which.id
                }
                val end=SystemClock.elapsedRealtime()+15_000
                var first: Long?=null
                var frames=0
                var advance=0L
                while(SystemClock.elapsedRealtime()<end) {
                    val sample=main {
                        val player=activity.playerManager.getExoPlayer()
                        Triple(player.playbackState==Player.STATE_READY&&player.isPlaying,
                            player.currentPosition,player.videoDecoderCounters?.renderedOutputBufferCount?:0)
                    }
                    frames=sample.third
                    if(sample.first) {
                        if(first==null) first=sample.second
                        advance=sample.second-(first?:sample.second)
                        if(advance>=1000 && frames>0)break
                    } else first=null
                    SystemClock.sleep(250)
                }
                check(advance>=1000 && frames>0) { "No confirmed rendering in 15s; progress=$advance frames=$frames" }
                verified++
                ins.uiAutomation.takeScreenshot()?.let { image ->
                    FileOutputStream(File(dir,"live-$index.png")).use {
                        image.compress(android.graphics.Bitmap.CompressFormat.PNG,90,it)
                    }
                    image.recycle()
                    renderedShots++
                }
                Log.i(TAG, "Live ${index+1}/${candidates.size} PASS progressMs=$advance frames=$frames")
            } catch(e:Throwable) {
                val type=e.message.orEmpty().take(170)
                failures += "sample${index+1}:$type"
                Log.e(TAG,"Live ${index+1}/${candidates.size} FAIL $type")
            } finally {
                main { if (activity.isPlayerVisible) activity.hidePlayer() }
                SystemClock.sleep(220)
            }
        }
        val report="Live actual visible card clicks=$clicked/${candidates.size}, " +
            "Media3 verified video=$verified/${candidates.size}, screenshots=$renderedShots, " +
            "failureSamples=${failures.joinToString(";")}"
        Log.i(TAG,report)
        check(verified==candidates.size) { report }
        return "PASS $report"
    }
}
