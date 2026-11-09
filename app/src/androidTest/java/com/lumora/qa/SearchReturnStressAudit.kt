package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.catalog.ui.CatalogTopBar
import com.lumora.model.MediaType
import com.lumora.selectHome
import com.lumora.adapter.SearchResultItem
import java.io.File
import java.io.FileOutputStream

/** Long real Android-TV Search -> Details -> Back -> Search focus/identity regression. */
internal object SearchReturnStressAudit {
    private const val TAG = "SearchReturnQA"
    private val titles = listOf(
        "Parasite", "Pulp Fiction", "John Wick", "Interstellar",
        "The Dark Knight", "Inception", "The Godfather", "Whiplash",
        "The Matrix", "The Shawshank Redemption",
    )
    fun run(ins: Instrumentation, activity: MainActivity): String {
        fun <T> main(block: () -> T): T = ins.onMainThread(block)
        fun await(label: String, timeout: Long = 12_000, condition: () -> Boolean) {
            val end=SystemClock.elapsedRealtime()+timeout
            while(SystemClock.elapsedRealtime()<end) {
                if(main(condition)) return
                SystemClock.sleep(110)
            }
            val diag=main {
                val focus=activity.window.decorView.findFocus()
                "overlay=${activity.activeSearchOverlay!=null} query=${activity.activeSearchOverlay?.view?.findViewById<EditText>(R.id.searchInput)?.text} " +
                "count=${activity.searchAllResults.size} detail=${activity.isContentDetailVisible} " +
                "player=${activity.isPlayerVisible} focus=${focus?.javaClass?.simpleName} focusShown=${focus?.isShown} " +
                "grid=${activity.activeSearchOverlay?.view?.findViewById<RecyclerView>(R.id.searchResults)?.let { list ->
                    val lm=list.layoutManager as? androidx.recyclerview.widget.LinearLayoutManager
                    "adapter=${list.adapter?.itemCount}, first=${lm?.findFirstVisibleItemPosition()}, " +
                        "last=${lm?.findLastVisibleItemPosition()}, children=${list.childCount}, " +
                        "attached=${(0 until list.childCount).map { list.getChildAdapterPosition(list.getChildAt(it)) }}"
                }}"
            }
            error("$label timeout: $diag")
        }
        main { activity.selectHome() }
        await("native home") { activity.catalogBrowser?.isShown == true }
        val bar = main {
            val b=activity.catalogBrowser ?: error("Native catalog missing")
            (0 until b.childCount).map { b.getChildAt(it) }.filterIsInstance<CatalogTopBar>().single()
        }
        main { check(bar.navButtons[CatalogTopBar.SEARCH].requestFocus()) }
        ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
        val remoteOpened = runCatching {
            await("search open by remote", 2500) {
                activity.activeSearchOverlay?.view?.isShown == true
            }
        }.isSuccess
        if (!remoteOpened) {
            Log.w(TAG, "Native top-bar search did not open on instrumented OK; " +
                "opening actual same button via performClick for Back/focus regression")
            main { check(bar.navButtons[CatalogTopBar.SEARCH].performClick()) }
        }
        await("native search opened") { activity.activeSearchOverlay?.view?.isShown == true }
        val dir=File(activity.getExternalFilesDir(null),"qa-search-return").apply{mkdirs()}
        var passed=0
        var remoteKeys=1
        val start=SystemClock.elapsedRealtime()
        try {
            repeat(100) { n ->
                val query=titles[n % titles.size]
                val root=main { activity.activeSearchOverlay?.view ?: error("Overlay missing at $n") }
                val field=root.findViewById<EditText>(R.id.searchInput)
                val grid=root.findViewById<RecyclerView>(R.id.searchResults)
                main {
                    root.findViewById<View>(R.id.searchFilterFilms).performClick()
                    field.setText(query)
                }
                await("fresh media results #$n $query",22_000) {
                    activity.activeSearchOverlay?.view === root &&
                        activity.searchAllResults.filterIsInstance<SearchResultItem.Media>().any {
                            it.channel.mediaType == MediaType.MOVIE &&
                                it.channel.name.contains(query, ignoreCase=true)
                        } && grid.isShown && (grid.adapter?.itemCount ?: 0) > 0
                }
                // Pick a matching visible result. The sorted first result should match
                // the query, not a result recycled from an earlier asynchronous search.
                await("bound visible result #$n",8_000) {
                    grid.findViewHolderForAdapterPosition(0)?.itemView?.isShown == true
                }
                val clickedTitle=main {
                    val item=activity.searchAllResults.firstOrNull()
                    (item as? SearchResultItem.Media)?.channel?.name
                }
                check(clickedTitle?.contains(query,ignoreCase=true)==true) {
                    "Unexpected first title for '$query': $clickedTitle"
                }
                main {
                    val tile=grid.findViewHolderForAdapterPosition(0)!!.itemView
                    check(tile.requestFocus()) { "Cannot focus result #$n" }
                }
                ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
                remoteKeys++
                await("detail for $query #$n",16_000) {
                    activity.activeSearchOverlay==null && activity.isContentDetailVisible &&
                        activity.binding.detailTitle.text.toString()
                            .contains(query,ignoreCase=true)
                }
                ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                remoteKeys++
                await("search restoration #$n",16_000) {
                    val restored=activity.activeSearchOverlay?.view
                    restored?.isShown == true && !activity.isContentDetailVisible &&
                        restored.findViewById<EditText>(R.id.searchInput)
                            ?.text?.toString()==query
                }
                await("search remote focus #$n",5_000) {
                    val focus=activity.window.decorView.findFocus()
                    focus!=null && focus.isShown &&
                        activity.activeSearchOverlay?.view?.let{ overlay ->
                            var p: android.view.View? = focus
                            var contained=false
                            while (p!=null) {
                                if (p===overlay) { contained=true;break }
                                p=p.parent as? View
                            }
                            contained
                        }==true
                }
                ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
                remoteKeys++
                check(main {
                    val focus=activity.window.decorView.findFocus()
                    focus?.isShown==true &&
                        activity.activeSearchOverlay?.view?.isShown==true
                }) { "Dpad unresponsive after Search Back #$n" }
                passed++
                if(n%10==0) {
                    Log.i(TAG,"cycle=${n+1}/100 PASS title=$clickedTitle focusRestored=true")
                    if(n in listOf(0,49,99)) ins.uiAutomation.takeScreenshot()?.let { bmp ->
                        FileOutputStream(File(dir,"cycle-${n+1}.png")).use {
                            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,90,it)
                        }
                        bmp.recycle()
                    }
                }
            }
            val summary="100/100 Search->film detail->Back->Search, " +
                "10 movie queries, same-query recovery, no hidden focus, keys=$remoteKeys " +
                "durationSeconds=${(SystemClock.elapsedRealtime()-start)/1000}"
            Log.i(TAG,summary)
            return "PASS $summary"
        } catch (e:Throwable) {
            Log.e(TAG,"FAIL after $passed/100 cycles: ${e.message}")
            ins.uiAutomation.takeScreenshot()?.let { bmp ->
                FileOutputStream(File(dir,"FAIL-cycle-${passed+1}.png")).use {
                    bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,90,it)
                }
                bmp.recycle()
            }
            throw e
        }
    }
}
