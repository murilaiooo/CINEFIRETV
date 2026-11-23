package com.lumora.qa

import android.app.Instrumentation
import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.adapter.ShelfAdapter
import com.lumora.model.Channel
import com.lumora.model.ContentShelf
import com.lumora.model.playbackSourceIdentity
import com.lumora.selectTab
import java.io.File

/** Exercises the real Live card and Back listeners with an in-memory catalog and local video. */
internal object Issue42LiveShelfReturnProbe {
    fun run(ins: Instrumentation, activity: MainActivity, mode: String): String {
        require(mode == "shelf" || mode == "grid")
        val fromGrid = mode == "grid"
        fun <T> main(block: () -> T): T = ins.onMainThread(block)
        fun await(message: String, timeoutMs: Long = 8_000, predicate: () -> Boolean) {
            val deadline = SystemClock.uptimeMillis() + timeoutMs
            while (SystemClock.uptimeMillis() < deadline) {
                if (main(predicate)) return
                SystemClock.sleep(50)
            }
            error(message)
        }
        val clip = File(activity.filesDir, "qa-playback/qa_english_audio.mp4")
        check(clip.isFile && clip.length() > 0) { "Local video fixture is missing" }
        val source = Channel(id = "qa-42-live-a", name = "QA Live fixture", url = Uri.fromFile(clip).toString())
        val other = source.copy(id = "qa-42-live-b", name = "QA neighboring channel")
        val duplicate = ContentShelf("QA Duplicate", listOf(source), categoryId = "qa-duplicate")
        val origin = ContentShelf("QA Source Shelf", listOf(other, source), categoryId = "qa-origin")
        val filler = (0..7).map { ContentShelf("QA Spacer $it", listOf(other), categoryId = "qa-spacer-$it") }
        val shelves = activity.binding.liveShelves
        val adapter = activity.liveShelfAdapter
        val grid = activity.liveGridAdapter
        fun row(position: Int) = (shelves.findViewHolderForAdapterPosition(position) as? ShelfAdapter.ShelfViewHolder)?.itemsList
        fun card(position: Int, column: Int) = row(position)?.layoutManager?.findViewByPosition(column)
        fun capture(name: String) {
            ins.waitForIdleSync()
            // Focus can land before the compositor presents the frame without the player surface.
            SystemClock.sleep(250)
            val dir = File(checkNotNull(activity.getExternalFilesDir(null)), "qa-live-$mode-return")
            val image = checkNotNull(ins.uiAutomation.takeScreenshot())
            try {
                dir.mkdirs()
                File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
            } finally {
                image.recycle()
            }
        }
        await("Startup did not reach a browse screen", 60_000) {
            activity.providerLoadJob?.isActive != true &&
                (activity.catalogBrowser?.isShown == true || shelves.isShown || activity.binding.emptyState.isShown)
        }
        main { activity.selectTab(0) }
        await("Live browse was not laid out", 20_000) { shelves.isShown && shelves.adapter === adapter }
        main {
            activity.liveChannels = listOf(source, other)
            adapter.submitList(listOf(duplicate, origin))
            shelves.scrollToPosition(0)
        }
        await("Origin shelf was not laid out") { adapter.currentList.getOrNull(1) == origin && card(1, 0)?.isShown == true }
        main { check(card(1, 0)?.requestFocus() == true) }
        if (fromGrid) {
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_UP)
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
            await("See All did not focus its first channel") {
                shelves.adapter === grid && shelves.findViewHolderForAdapterPosition(1)?.itemView?.hasFocus() == true
            }
        }
        ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
        val original = main {
            val target = if (fromGrid) shelves.findViewHolderForAdapterPosition(2)?.itemView else card(1, 1)
            checkNotNull(target).also { check(it.hasFocus()) { "D-pad did not reach the origin card" } }
        }
        capture("01-before-play")
        ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
        await("Live fixture did not decode a video frame", 15_000) {
            activity.isPlayerVisible && activity.nowPlayingChannel?.id == source.id &&
                (activity.playerManager.getExoPlayer().videoDecoderCounters?.renderedOutputBufferCount ?: 0) > 0
        }

        val renamedOrigin = origin.copy(title = "QA Source Shelf Updated", items = listOf(source, other))
        val rebuiltGrid = renamedOrigin.copy(items = List(80) { other.copy(id = "qa-42-grid-$it") } + source)
        main {
            shelves.adapter = null
            if (fromGrid) {
                activity.liveSeeAllShelf = rebuiltGrid
                grid.show(rebuiltGrid.title, rebuiltGrid.items, grid.spanCount)
                shelves.adapter = grid
            } else {
                adapter.submitList(null)
                shelves.adapter = adapter
                adapter.submitList(listOf(duplicate) + filler + renamedOrigin)
            }
            shelves.scrollToPosition(0)
            check(!original.isAttachedToWindow) { "The original card survived the adapter rebuild" }
        }
        ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        if (main { activity.isPlayerVisible }) ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        fun returnedToOrigin(): Boolean {
            val current = activity.currentFocus
            val restoredRow = current?.let(shelves::findContainingViewHolder)?.bindingAdapterPosition
                ?: RecyclerView.NO_POSITION
            val originalCategory = if (fromGrid) {
                shelves.adapter === grid && activity.liveSeeAllShelf?.categoryId == "qa-origin" &&
                    restoredRow == rebuiltGrid.items.size
            } else {
                shelves.adapter === adapter && adapter.currentList.getOrNull(restoredRow)?.categoryId == "qa-origin"
            }
            return !activity.isPlayerVisible && current?.tag == source.playbackSourceIdentity() && originalCategory
        }
        await("Back did not restore the original Live $mode and source", predicate = ::returnedToOrigin)
        capture("02-after-back")
        check(main(::returnedToOrigin)) { "Focus moved before the restored Live $mode was presented" }
        return "PASS liveshelfreturn mode=$mode decodedFrame=true exactCategoryAndSource=true"
    }
}
