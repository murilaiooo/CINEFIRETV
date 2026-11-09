package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.media3.common.Player
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.adapter.SearchResultItem
import com.lumora.adapter.SearchResultsAdapter
import com.lumora.catalog.ui.CatalogTopBar
import com.lumora.model.MediaType
import com.lumora.selectHome
import java.io.File
import java.io.FileOutputStream

/**
 * Reproduces: Search "paramount" -> click first Live TV result -> watch ->
 * Back -> click another adjacent Paramount without retyping query or leaving Search.
 * Strictly remote directional navigation and actual tile selection after restore.
 */
internal object ParamountAdjacentSearchAudit {
    private const val TAG = "ParamountAdjacentQA"
    fun run(ins:Instrumentation, activity:MainActivity):String {
        fun <T> main(block:()->T):T=ins.onMainThread(block)
        fun await(label:String, timeout:Long=14000, condition:()->Boolean) {
            val deadline=SystemClock.elapsedRealtime()+timeout
            while(SystemClock.elapsedRealtime()<deadline) {
                if(main(condition))return
                SystemClock.sleep(140)
            }
            val diag=main {
                val root=activity.activeSearchOverlay?.view
                val list=root?.findViewById<RecyclerView>(R.id.searchResults)
                val focus=activity.window.decorView.findFocus()
                val pos=if(focus!=null)list?.findContainingViewHolder(focus)?.bindingAdapterPosition else null
                "query="+root?.findViewById<EditText>(R.id.searchInput)?.text+
                    " search="+root?.isShown+" player="+activity.isPlayerVisible+
                    " focus="+focus?.javaClass?.simpleName+" focusPos="+pos+
                    " count="+list?.adapter?.itemCount+
                    " activeChannel="+activity.nowPlayingChannel?.name
            }
            error("Timed out "+label+" "+diag)
        }
        fun press(code:Int) { ins.sendKeyDownUpSync(code);SystemClock.sleep(180) }
        val dir=File(activity.getExternalFilesDir(null),"qa-paramount-adjacent").apply{mkdirs()}
        fun shot(label:String) {
            ins.uiAutomation.takeScreenshot()?.let{image->
                FileOutputStream(File(dir,label+".png")).use{f->
                    image.compress(android.graphics.Bitmap.CompressFormat.PNG,88,f)
                }
                image.recycle()
            }
        }
        main{activity.selectHome()}
        await("Home") {
            activity.catalogBrowser?.isShown==true &&
                activity.liveChannels.count{it.name.contains("paramount",true)}>=2
        }
        val header=main{
            val browser=activity.catalogBrowser!!
            (0 until browser.childCount).map{browser.getChildAt(it)}
                .filterIsInstance<CatalogTopBar>().single()
        }
        main{check(header.navButtons[CatalogTopBar.SEARCH].requestFocus())}
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("instant search"){activity.activeSearchOverlay?.view?.isShown==true}
        val initial=main{activity.activeSearchOverlay!!.view}
        main{
            initial.findViewById<View>(R.id.searchFilterLive).performClick()
            initial.findViewById<EditText>(R.id.searchInput).setText("paramount")
        }
        await("Paramount live tiles",25000){
            val list=activity.activeSearchOverlay?.view?.findViewById<RecyclerView>(R.id.searchResults)
            val items=(list?.adapter as? SearchResultsAdapter)?.currentList.orEmpty()
            list?.isShown==true && items.filterIsInstance<SearchResultItem.Media>()
                .count{it.channel.mediaType==MediaType.LIVE &&
                    it.channel.name.contains("paramount",true)}>=3
        }
        val initialNames=main{
            (initial.findViewById<RecyclerView>(R.id.searchResults).adapter
                as SearchResultsAdapter).currentList.filterIsInstance<SearchResultItem.Media>()
                .map{it.channel.name}
        }
        Log.i(TAG,"four actual candidates "+initialNames)
        check(initialNames.size>=3)
        val checks=16
        var rendered=0
        var rightKeys=0
        var actualClicks=0
        var completed=0
        var noVideo=0
        try {
            for(cycle in 0 until checks){
                val pos=cycle%initialNames.size
                val next=(pos+1)%initialNames.size
                val searchRoot=main{activity.activeSearchOverlay?.view ?: error("Search not present")}
                val results=searchRoot.findViewById<RecyclerView>(R.id.searchResults)
                await("fresh Paramount result list",12000){
                    val items=(results.adapter as SearchResultsAdapter).currentList
                    items.size>=initialNames.size && results.isShown
                }
                main{
                    (results.layoutManager as GridLayoutManager).scrollToPositionWithOffset(pos,0)
                }
                await("expected tile attached",9000){
                    results.findViewHolderForAdapterPosition(pos)?.itemView?.isShown==true
                }
                val channel=main{
                    ((results.adapter as SearchResultsAdapter).currentList[pos]
                        as SearchResultItem.Media).channel
                }
                check(channel.name==initialNames[pos]){"Result order changed unexpectedly"}
                main {
                    val tile=results.findViewHolderForAdapterPosition(pos)!!.itemView
                    check(tile.requestFocus()){"Cannot focus Paramount result"}
                }
                press(KeyEvent.KEYCODE_DPAD_CENTER)
                actualClicks++
                await("selected correct Paramount player",15000){
                    activity.isPlayerVisible && activity.nowPlayingChannel?.id==channel.id
                }
                var decoded=false
                var last=-1
                val until=SystemClock.elapsedRealtime()+6500
                while(SystemClock.elapsedRealtime()<until){
                    val sample=main{
                        val p=activity.playerManager.getExoPlayer()
                        Triple(p.playbackState==Player.STATE_READY && p.isPlaying,
                            p.videoDecoderCounters?.renderedOutputBufferCount ?: 0,
                            activity.nowPlayingChannel?.id==channel.id)
                    }
                    if(sample.first && sample.third && last>=0 && sample.second>last){
                        decoded=true; break
                    }
                    last=sample.second
                    SystemClock.sleep(350)
                }
                if(decoded) rendered++ else noVideo++
                if(cycle==0)shot("first-paramount-player")
                // Remote Back may first close player controls. Neither Back nor
                // restoration may leave an invisible focused view behind.
                var backs=0
                while(backs<4 && !main{activity.activeSearchOverlay?.view?.isShown==true}){
                    press(KeyEvent.KEYCODE_BACK)
                    backs++
                    SystemClock.sleep(230)
                }
                await("same Search after Back",12000){
                    val root=activity.activeSearchOverlay?.view
                    root?.isShown==true && !activity.isPlayerVisible &&
                        root.findViewById<EditText>(R.id.searchInput).text.toString()=="paramount"
                }
                await("restored results",12000){
                    val root=activity.activeSearchOverlay?.view
                    val list=root?.findViewById<RecyclerView>(R.id.searchResults)
                    list?.isShown==true &&
                        ((list.adapter as? SearchResultsAdapter)?.itemCount ?: 0) >= initialNames.size
                }
                val root=main{activity.activeSearchOverlay!!.view}
                val grid=root.findViewById<RecyclerView>(R.id.searchResults)
                val focused=main{
                    val focus=activity.window.decorView.findFocus()
                    if(focus==null)RecyclerView.NO_POSITION
                    else runCatching{
                        grid.findContainingViewHolder(focus)?.bindingAdapterPosition
                            ?: RecyclerView.NO_POSITION
                    }.getOrDefault(RecyclerView.NO_POSITION)
                }
                Log.i(TAG,"cycle "+(cycle+1)+"/"+checks+" after Back name="+channel.name+
                    " decoded="+decoded+" focusPos="+focused+" expected="+pos)
                if(cycle==0)shot("first-paramount-return")
                // Strict regression: Back should restore focus to the poster selected
                // previously, so RIGHT moves to the next Paramount immediately.
                check(focused==pos) {
                    "SEARCH_FOCUS_LOST: returning from "+channel.name+
                        " focused "+focused+" instead of result "+pos+
                        "; pressing RIGHT would not select adjacent Paramount"
                }
                if(next==0){
                    // Cycling across the row boundary is not a RIGHT press.
                    // For the final->first cycle use UP to filter and DOWN to first.
                    main{check(grid.findViewHolderForAdapterPosition(0)?.itemView?.requestFocus()==true)}
                } else {
                    press(KeyEvent.KEYCODE_DPAD_RIGHT)
                    rightKeys++
                    await("adjacent Paramount selected by remote RIGHT",4500){
                        val f=activity.window.decorView.findFocus()
                        f!=null && grid.findContainingViewHolder(f)
                            ?.bindingAdapterPosition==next
                    }
                }
                val nextChannel=main{
                    ((grid.adapter as SearchResultsAdapter).currentList[next]
                        as SearchResultItem.Media).channel
                }
                press(KeyEvent.KEYCODE_DPAD_CENTER)
                actualClicks++
                await("second adjacent channel identity",15000){
                    activity.isPlayerVisible && activity.nowPlayingChannel?.id==nextChannel.id
                }
                Log.i(TAG,"adjacent click succeeded "+channel.name+" -> "+nextChannel.name)
                var backs2=0
                while(backs2<4 && !main{activity.activeSearchOverlay?.view?.isShown==true}){
                    press(KeyEvent.KEYCODE_BACK); backs2++;SystemClock.sleep(220)
                }
                await("search after adjacent selection",13000) {
                    activity.activeSearchOverlay?.view?.isShown==true &&
                        !activity.isPlayerVisible &&
                        activity.activeSearchOverlay?.view
                            ?.findViewById<EditText>(R.id.searchInput)
                            ?.text?.toString()=="paramount"
                }
                completed++
                if(cycle==checks-1)shot("final-search")
            }
            return "PASS "+completed+"/"+checks+" adjacent Paramount switching loops "+
                "realClicks="+actualClicks+" decoded="+rendered+" notDecoded="+noVideo+
                " remoteRight="+rightKeys+" exactChannelIds=true"
        }catch(e:Throwable){
            Log.e(TAG,"FAIL after "+completed+"/"+checks+" loops: "+e.message)
            shot("FAIL-after-"+completed)
            throw e
        }
    }
}
