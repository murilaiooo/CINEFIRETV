package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.adapter.SearchResultItem
import com.lumora.catalog.ui.CatalogTopBar
import com.lumora.model.MediaType
import com.lumora.selectHome

/** Search edge cases: rapid typing, filters, no results, Back during loading, D-pad. */
internal object SearchEdgeFlowsAudit {
    private const val TAG = "SearchEdgesQA"
    fun run(ins:Instrumentation,activity:MainActivity):String {
        fun <T> main(block:()->T):T=ins.onMainThread(block)
        fun await(label:String,timeout:Long=20_000,check:()->Boolean){
            val end=SystemClock.elapsedRealtime()+timeout
            while(SystemClock.elapsedRealtime()<end) {
                if(main(check))return
                SystemClock.sleep(130)
            }
            val s=main {
                val root=activity.activeSearchOverlay?.view
                val grid=root?.findViewById<RecyclerView>(R.id.searchResults)
                "overlay=${root?.isShown} query=${root?.findViewById<EditText>(R.id.searchInput)?.text} " +
                "results=${activity.searchAllResults.size} attached=${grid?.childCount} " +
                "focus=${activity.window.decorView.findFocus()?.javaClass?.simpleName}"
            }
            error("$label timed out: $s")
        }
        main {activity.selectHome()}
        await("native TV Home") {activity.catalogBrowser?.isShown==true}
        val bar=main {
            val root=activity.catalogBrowser!!
            (0 until root.childCount).map{root.getChildAt(it)}.filterIsInstance<CatalogTopBar>().single()
        }
        fun open() {
            main {check(bar.navButtons[CatalogTopBar.SEARCH].performClick())}
            await("instant search opened") {
                activity.activeSearchOverlay?.view?.findViewById<EditText>(R.id.searchInput)?.isShown==true
            }
        }
        fun set(filter:Int,query:String) {
            main {
                val root=activity.activeSearchOverlay?.view ?: error("Missing Search")
                check(root.findViewById<View>(filter).performClick())
                root.findViewById<EditText>(R.id.searchInput).setText(query)
            }
        }
        fun results(query:String,type:MediaType){
            await("fresh $type results for $query",30_000) {
                val root=activity.activeSearchOverlay?.view
                root?.findViewById<RecyclerView>(R.id.searchResults)?.isShown==true &&
                    activity.searchAllResults.filterIsInstance<SearchResultItem.Media>().any {
                        it.channel.mediaType==type &&
                            sameWords(it.channel.name,query)
                    }
            }
        }
        fun back()=ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        val start=SystemClock.elapsedRealtime()
        var assertions=0
        open()
        // A nonexistent query must present a readable, focus-safe empty state.
        set(R.id.searchFilterAll,"zzzz-qa-no-match-9999999")
        await("empty result text",35_000) {
            val root=activity.activeSearchOverlay?.view
            val status=root?.findViewById<TextView>(R.id.searchStatus)
            root != null && status?.isShown==true &&
                status.text.toString().contains("zzzz-qa-no-match-9999999",true) &&
                root.findViewById<RecyclerView>(R.id.searchResults)?.isShown!=true
        }
        assertions++
        // Actual Fire remote OK on the custom left keyboard must append a letter.
        main {
            val root=activity.activeSearchOverlay!!.view
            root.findViewById<EditText>(R.id.searchInput).setText("")
            val keyboard=root.findViewById<com.lumora.ui.OnScreenKeyboard>(R.id.searchKeyboard)
            check(keyboard.firstKey()?.requestFocus()==true)
        }
        ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
        await("remote keyboard input typed",5_000) {
            activity.activeSearchOverlay?.view?.findViewById<EditText>(R.id.searchInput)
                ?.text?.isNotEmpty()==true
        }
        assertions++
        // Three distinct content filters with a rapid change before the previous
        // debounce can execute; only the last query and filter may publish.
        repeat(10) { i ->
            for(query in listOf("Par","Paras","Parasite","Bre","Break","Breaking Bad","Caz","CazeTV")){
                main{activity.activeSearchOverlay!!.view
                    .findViewById<EditText>(R.id.searchInput).setText(query)}
            }
            val type=when(i%3){0->MediaType.MOVIE;1->MediaType.SERIES;else->MediaType.LIVE}
            val query=when(type) {
                MediaType.MOVIE->"Pulp Fiction"
                MediaType.SERIES->"Breaking Bad"
                else->"CazeTV"
            }
            val filter=when(type) {
                MediaType.MOVIE->R.id.searchFilterFilms
                MediaType.SERIES->R.id.searchFilterSeries
                else->R.id.searchFilterLive
            }
            set(filter,query)
            results(query,type)
            SystemClock.sleep(350)
            check(main {
                val root=activity.activeSearchOverlay!!.view
                root.findViewById<EditText>(R.id.searchInput).text.toString()==query &&
                    root.findViewById<View>(filter).isSelected &&
                    activity.searchAllResults.filterIsInstance<SearchResultItem.Media>()
                        .all{it.channel.mediaType==type}
            }) {"Stale filter/query contaminated iteration $i"}
            assertions++
            Log.i(TAG, "rapidQuery iteration=${i+1}/10 PASS kind=$type")
        }
        // Switch from an in-flight remote query straight out with Back. Reopening
        // must not show the previous overlay or allow a delayed result to steal focus.
        set(R.id.searchFilterAll,"interstellar")
        back()
        await("Back while search pending closes overlay") {
            activity.activeSearchOverlay==null
        }
        assertions++
        open()
        main {
            val root=activity.activeSearchOverlay!!.view
            check(root.findViewById<EditText>(R.id.searchInput).text.isEmpty())
            val f=activity.window.decorView.findFocus()
            check(f?.isShown==true){"Search focus missing after reopen"}
        }
        assertions++
        set(R.id.searchFilterSeries,"Dexter")
        results("Dexter",MediaType.SERIES)
        assertions++
        val secs=(SystemClock.elapsedRealtime()-start)/1000
        return "PASS Search edge coverage: empty state, remote typing, " +
            "10 rapid multi-query filter switches (80 intermediate text changes), " +
            "Back during pending request, reopen focus/query, 3 media kinds; " +
            "checks=$assertions elapsedSeconds=$secs"
    }
}

/** "Cazé TV" answers "CazeTV": search ignores accents and spaces. */
private fun sameWords(name: String, query: String): Boolean {
    fun plain(t: String) = java.text.Normalizer.normalize(t, java.text.Normalizer.Form.NFD).filter { it.isLetterOrDigit() }.lowercase()
    return plain(name).contains(plain(query))
}
