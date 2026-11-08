package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.view.ViewGroup
import androidx.media3.common.Player
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.multiviewPaneLimit
import com.lumora.openMultiview
import com.lumora.addMultiviewPane
import com.lumora.selectMultiviewPane
import com.lumora.promptChangeSelectedMultiviewPane
import com.lumora.exitMultiview
import com.lumora.model.MediaType
import java.io.File
import java.io.FileOutputStream

/**
 * Emulator-only multiview test on sources verified in the live working-source audit.
 * Preserves all provider/hidden channel settings and exits every pane at the end.
 * The picker test deliberately uses the existing UI (not direct playMultiviewPane).
 */
internal object KnownWorkingLiveMultiviewAudit {
    private const val TAG = "KnownLiveMultiviewQA"
    fun run(ins: Instrumentation, activity: MainActivity): String {
        fun <T> main(block: () -> T): T = ins.onMainThread(block)
        fun await(label: String, timeout: Long = 20_000, predicate: () -> Boolean) {
            val deadline = SystemClock.elapsedRealtime() + timeout
            while (SystemClock.elapsedRealtime() < deadline) {
                if (main(predicate)) return
                SystemClock.sleep(170)
            }
            error("Timeout $label: panes=${main { activity.multiviewPanes.size }} " +
                "multiview=${main { activity.isMultiviewVisible }}")
        }
        fun findRecycler(view: View): RecyclerView? {
            if (view is RecyclerView) return view
            if (view is ViewGroup) {
                for (i in 0 until view.childCount) {
                    findRecycler(view.getChildAt(i))?.let { return it }
                }
            }
            return null
        }
        fun drawSample(): Triple<Boolean,Int,Boolean> = run {
            val panes = activity.multiviewPanes
            val playing = panes.all { !it.released &&
                it.manager.getExoPlayer().playbackState == Player.STATE_READY &&
                it.manager.getExoPlayer().isPlaying }
            val count = panes.count { (it.manager.getExoPlayer()
                .videoDecoderCounters?.renderedOutputBufferCount ?: 0) > 8 }
            Triple(playing, count, panes.all { it.surface.isShown })
        }
        val dir=File(activity.getExternalFilesDir(null),"qa-live-working-channels").apply { mkdirs() }
        fun screenshot(name: String) {
            ins.uiAutomation.takeScreenshot()?.let { bitmap ->
                FileOutputStream(File(dir,name)).use {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,90,it)
                }
                bitmap.recycle()
            }
        }
        await("Live channel data",30_000) {
            activity.liveChannels.isNotEmpty() && activity.providerLoadJob?.isActive != true
        }
        val (first, second, third)=main {
            val channels=activity.liveChannels
            listOf(
                channels.first { it.name.startsWith("CazeTV") },
                channels.first { it.name.startsWith("Red Bull TV BR") },
                channels.first { it.name.startsWith("AgroMais") },
            )
        }
        check(first.id != second.id && first.id != third.id && second.id != third.id)
        check(main { activity.multiviewPaneLimit() }>=2) { "Configured multiview limit under 2" }
        try {
            main { activity.openMultiview(first) }
            await("first multiview pane decoded",25_000) {
                val p=activity.multiviewPanes.singleOrNull() ?: return@await false
                val player=p.manager.getExoPlayer()
                activity.isMultiviewVisible && player.isPlaying &&
                    (player.videoDecoderCounters?.renderedOutputBufferCount ?: 0)>5
            }
            main { activity.addMultiviewPane(second) }
            await("two playing panes",25_000) {
                activity.isMultiviewVisible && activity.multiviewPanes.size==2 &&
                    drawSample().first && drawSample().second==2 && drawSample().third
            }
            screenshot("multiview-two-known-working.png")
            val before=main { activity.multiviewPanes.first().channel.id }
            main {
                activity.selectMultiviewPane(1, takeFocus = true)
                activity.promptChangeSelectedMultiviewPane()
            }
            await("real Live browser in replace mode",15_000) {
                activity.isMultiviewAddMode && !activity.isMultiviewVisible &&
                    activity.multiviewReplacePaneIndex==1 &&
                    activity.binding.liveShelves.isShown
            }
            check(main { activity.multiviewPickerDialog == null }) {
                "Flat legacy channel picker unexpectedly appeared"
            }
            screenshot("multiview-replace-live-catalog.png")
            val outer=activity.binding.liveShelves
            val location=main {
                val shelves=(outer.adapter as com.lumora.adapter.ShelfAdapter).currentList
                shelves.withIndex().mapNotNull { (i,shelf) ->
                    val card=shelf.items.indexOfFirst { it.id==third.id }
                    if(card>=0) i to card else null
                }.firstOrNull() ?: error("Replacement source missing from Live browse")
            }
            main {
                (outer.layoutManager as? LinearLayoutManager)
                    ?.scrollToPositionWithOffset(location.first,0)
            }
            await("replacement shelf visible",12_000) {
                outer.findViewHolderForAdapterPosition(location.first)
                    ?.itemView?.isShown==true
            }
            val inner=main {
                (outer.findViewHolderForAdapterPosition(location.first)
                    as com.lumora.adapter.ShelfAdapter.ShelfViewHolder).itemsList
            }
            main { (inner.layoutManager as? LinearLayoutManager)
                ?.scrollToPositionWithOffset(location.second,0) }
            await("replacement channel tile visible",12_000) {
                inner.findViewHolderForAdapterPosition(location.second)
                    ?.itemView?.isShown==true
            }
            main {
                val tile=inner.findViewHolderForAdapterPosition(location.second)!!.itemView
                check(tile.requestFocus() && tile.performClick()) {
                    "Selecting Live channel for replacement did not work"
                }
            }
            await("selected pane replaced only",18_000) {
                val panes=activity.multiviewPanes
                panes.size==2 && panes[0].channel.id==before &&
                    panes[1].channel.id==third.id
            }
            await("both panes resumed after replace",25_000) {
                drawSample().first && drawSample().second==2 && drawSample().third
            }
            screenshot("multiview-after-replace.png")
            val result="PASS 2 concurrent decoded Live panes, original=${first.name}, " +
                "second=${second.name}, replacement=${third.name}, original pane preserved, " +
                "real picker selection, snapshots=3"
            Log.i(TAG,result)
            return result
        } finally {
            main {
                activity.multiviewPickerDialog?.dismiss()
                if (activity.isMultiviewVisible) activity.exitMultiview()
            }
        }
    }
}
