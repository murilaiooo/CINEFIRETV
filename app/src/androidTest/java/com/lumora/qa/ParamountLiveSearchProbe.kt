package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.widget.EditText
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.adapter.SearchResultItem
import com.lumora.adapter.SearchResultsAdapter
import com.lumora.catalog.ui.CatalogTopBar
import com.lumora.model.MediaType
import com.lumora.selectHome

/** Real instant-Search Paramount live-channel inventory, names only. */
internal object ParamountLiveSearchProbe {
    fun run(ins:Instrumentation, activity:MainActivity):String {
        fun <T> main(block:()->T):T=ins.onMainThread(block)
        fun await(label:String, timeout:Long=15000, pred:()->Boolean) {
            val end=SystemClock.elapsedRealtime()+timeout
            while(SystemClock.elapsedRealtime()<end) {
                if(main(pred))return
                SystemClock.sleep(170)
            }
            error("Timeout "+label)
        }
        main { activity.selectHome() }
        await("native Home"){activity.catalogBrowser?.isShown==true &&
            activity.liveChannels.isNotEmpty() && activity.providerLoadJob?.isActive != true}
        val nativeHeader=main {
            val b=activity.catalogBrowser!!
            (0 until b.childCount).map{b.getChildAt(it)}
                .filterIsInstance<CatalogTopBar>().single()
        }
        main { check(nativeHeader.navButtons[CatalogTopBar.SEARCH].performClick()) }
        await("instant Search"){activity.activeSearchOverlay?.view?.isShown==true}
        val root=main{activity.activeSearchOverlay!!.view}
        val input=root.findViewById<EditText>(R.id.searchInput)
        val grid=root.findViewById<RecyclerView>(R.id.searchResults)
        main { root.findViewById<View>(R.id.searchFilterLive).performClick();input.setText("paramount") }
        await("Paramount result merge",25000) {
            activity.activeSearchOverlay?.view===root && grid.isShown &&
                (grid.adapter as SearchResultsAdapter).currentList.isNotEmpty()
        }
        SystemClock.sleep(2500)
        val names=main{
            (grid.adapter as SearchResultsAdapter).currentList.mapIndexedNotNull{ i,item ->
                if(item is SearchResultItem.Media && item.channel.mediaType==MediaType.LIVE)
                    i.toString()+":"+item.channel.name.take(90) else null
            }
        }
        val sourceNames=main{
            activity.liveChannels.filter{it.name.contains("paramount",ignoreCase=true)}
                .map{it.name.take(90)}
        }
        Log.i("ParamountProbeQA","liveNames total="+sourceNames.size+" "+sourceNames)
        Log.i("ParamountProbeQA","displayed "+names.size+": "+names.take(30))
        return "PASS liveMatches="+sourceNames.size+", shown="+names.size+
            ", examples="+names.take(9).joinToString(" | ")
    }
}
