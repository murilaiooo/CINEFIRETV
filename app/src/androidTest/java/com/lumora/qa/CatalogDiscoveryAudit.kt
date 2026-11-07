package com.lumora.qa

import android.app.Activity
import android.app.Instrumentation
import android.graphics.Bitmap
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.selectHome
import com.lumora.hasProviderConfigured
import com.lumora.hasLiveIptvProvider
import com.lumora.hasProviderlessSource
import com.lumora.showSearchDialog
import com.lumora.model.Channel
import com.lumora.model.CatalogIdentityKey
import com.lumora.catalog.ui.CatalogTileView
import com.lumora.model.MediaType
import java.io.File

/** Real remote input and view focus assertions; never activates a detail Play action. */
internal class CatalogDiscoveryAudit(private val instrumentation:Instrumentation,private val activity:MainActivity) {
    private var keys=0
    private var returns=0
    private fun <T> main(block:()->T):T=if(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())block()else instrumentation.onMainThread(block)
    private fun views(root:View):Sequence<View> = sequence {
        yield(root);if(root is ViewGroup)for(i in 0 until root.childCount)yieldAll(views(root.getChildAt(i)))
    }
    private fun valid():Boolean=main {
        val root=activity.catalogBrowser?.activeCatalogDialog?.window?.decorView?:activity.window.decorView
        val focus=root.findFocus()
        root.hasWindowFocus()&&focus!=null&&focus.isShown&&focus.isAttachedToWindow&&focus.isFocusable&&focus.hasFocus()
    }
    private fun await(label:String,seconds:Int=20,condition:()->Boolean){
        val deadline=SystemClock.elapsedRealtime()+seconds*1000L
        while(SystemClock.elapsedRealtime()<deadline){if(condition())return;SystemClock.sleep(100)}
        capture("failure-$label")
        error("Catalog timeout: $label; focus="+main{activity.currentFocus?.javaClass?.simpleName+":"+activity.currentFocus?.contentDescription})
    }
    private fun press(key:Int,pause:Long=130){
        instrumentation.sendKeyDownUpSync(key);keys++;SystemClock.sleep(pause)
        await("focus-after-$key",5){valid()||main{activity.isContentDetailVisible}}
        check(!main{activity.isPlayerVisible}){"Unexpected playback during browsing"}
    }
    private fun capture(name:String){
        if (!name.startsWith("failure")) {
            val deadline = SystemClock.elapsedRealtime() + 2_500
            while (SystemClock.elapsedRealtime() < deadline && !main {
                val browser = activity.catalogBrowser
                browser == null || !browser.isShown || views(browser).any {
                    it is CatalogTileView && it.isShown && it.hasArtwork
                }
            }) SystemClock.sleep(100)
        }
        val folder=File(activity.getExternalFilesDir(null),"catalog-qa").apply{mkdirs()}
        instrumentation.uiAutomation.takeScreenshot()?.let{bitmap->File(folder,"$name.png").outputStream().use{bitmap.compress(Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()}
    }
    private fun nav(stringId:Int){
        val text=activity.getString(stringId)
        val target=main{views(activity.window.decorView).filterIsInstance<TextView>().firstOrNull{it.isShown&&it.isFocusable&&it.tag=="catalog-navigation"&&it.text.toString()==text}}
            ?:error("Navigation missing: $text")
        // One setup focus per scenario; all subsequent movement uses real remote keys.
        main{check(target.requestFocus())};press(KeyEvent.KEYCODE_DPAD_CENTER)
    }
    private fun tiles()=main{activity.catalogBrowser?.let{views(it).filterIsInstance<CatalogTileView>().filter{v->v.isShown&&v.catalogItem!=null&&android.graphics.Rect().let{r->v.getGlobalVisibleRect(r)&&r.height()>activity.resources.displayMetrics.density*40}}.toList()}.orEmpty()}
    private fun selectTile():CatalogTileView {
        val deadline=SystemClock.elapsedRealtime()+40_000
        while(tiles().isEmpty()&&SystemClock.elapsedRealtime()<deadline){press(KeyEvent.KEYCODE_DPAD_DOWN,250)}
        await("catalog-tiles",5){tiles().isNotEmpty()}
        val tile=tiles().first();main{check(tile.requestFocus())};return tile
    }
    private fun detailRoundTrip(){
        val before=main{activity.currentFocus};val tile=before as? CatalogTileView?:return
        if (main { tile.catalogItem?.id?.startsWith("tmdb:") != true || tile.catalogItem?.url?.isNotBlank() == true }) return
        val identity=main{tile.tag};val id=tile.id
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("detail-open"){main{activity.isContentDetailVisible}}
        SystemClock.sleep(150)
        press(KeyEvent.KEYCODE_BACK)
        await("detail-exact-return"){valid()&&main{activity.currentFocus?.id==id&&activity.currentFocus?.tag==identity}}
        returns++
    }
    fun run(seconds:Int):String {
        main{activity.selectHome()}
        await("native-home"){main{activity.catalogBrowser?.isShown==true}&&valid()}
        nav(R.string.catalog_home)
        await("hero-metadata",45){main{activity.catalogBrowser?.let{root->views(root).any{it.isShown&&it.contentDescription?.toString()?.startsWith(activity.getString(R.string.catalog_play)+": ")==true}}==true}}
        capture("01-home")
        press(KeyEvent.KEYCODE_DPAD_DOWN);press(KeyEvent.KEYCODE_DPAD_RIGHT);press(KeyEvent.KEYCODE_DPAD_LEFT)
        val primaryLabel = activity.getString(R.string.catalog_play) + ": "
        val featured = main {
            views(activity.catalogBrowser!!).filter {
                it.isShown && it.isFocusable && it.contentDescription?.toString()?.startsWith(primaryLabel) == true
            }.first()
        }
        val initialFeature = main { featured.contentDescription.toString() }
        val second = main {
            val label = activity.getString(R.string.catalog_next_featured, 2, 7) + ": "
            views(activity.catalogBrowser!!).first { it.isShown && it.contentDescription?.toString()?.startsWith(label) == true }
        }
        main { check(second.requestFocus()) }
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("featured-selection") { main { featured.contentDescription.toString() != initialFeature } }
        capture("01b-featured-selection")
        repeat(4){press(KeyEvent.KEYCODE_DPAD_DOWN)}
        repeat(8){
            val visible=main{activity.catalogBrowser?.let{views(it).filterIsInstance<CatalogTileView>().any{v->v.catalogProvider!=null&&v.isShown}}==true}
            if(!visible)press(KeyEvent.KEYCODE_DPAD_UP,180)
        }
        await("provider-tiles",30){main{activity.catalogBrowser?.let{views(it).filterIsInstance<CatalogTileView>().any{v->v.catalogProvider!=null&&v.isShown}}==true}}
        val provider=main{views(activity.catalogBrowser!!).filterIsInstance<CatalogTileView>().first{it.catalogProvider!=null&&it.isShown}}
        main{check(provider.requestFocus())};repeat(12){press(KeyEvent.KEYCODE_DPAD_RIGHT,90)};repeat(12){press(KeyEvent.KEYCODE_DPAD_LEFT,90)}
        press(KeyEvent.KEYCODE_DPAD_UP)
        await("provider-region-header") { main { (activity.currentFocus as? TextView)?.text?.toString()?.contains(activity.getString(R.string.catalog_region, "").trim()) == true } }
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        await("provider-card-after-header") { main { (activity.currentFocus as? CatalogTileView)?.catalogProvider != null } }
        capture("02-provider-row");press(KeyEvent.KEYCODE_DPAD_CENTER)
        selectTile();await("provider-movie-type"){tiles().all{it.catalogItem?.mediaType==MediaType.MOVIE}}
        capture("03-provider-movies");detailRoundTrip()
        press(KeyEvent.KEYCODE_BACK)
        nav(R.string.catalog_movies);selectTile();capture("04-movies");detailRoundTrip()
        nav(R.string.catalog_series);selectTile();capture("05-series");detailRoundTrip()
        nav(R.string.catalog_home);repeat(9){press(KeyEvent.KEYCODE_DPAD_DOWN,180)};capture("06-home-shelves")
        val deadline=SystemClock.elapsedRealtime()+seconds*1000L
        val directions=intArrayOf(KeyEvent.KEYCODE_DPAD_RIGHT,KeyEvent.KEYCODE_DPAD_RIGHT,KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_LEFT,KeyEvent.KEYCODE_DPAD_DOWN,KeyEvent.KEYCODE_DPAD_RIGHT,KeyEvent.KEYCODE_DPAD_UP,KeyEvent.KEYCODE_DPAD_LEFT)
        var round=0
        while(SystemClock.elapsedRealtime()<deadline){
            for(key in directions)press(key,80)
            if(round%4==0&&main{activity.currentFocus is CatalogTileView&&(activity.currentFocus as CatalogTileView).catalogItem!=null})detailRoundTrip()
            if(round%12==0){nav(if(round%24==0)R.string.catalog_movies else R.string.catalog_series);selectTile()}
            round++
        }
        val start = SystemClock.uptimeMillis()
        repeat(10) { count ->
            instrumentation.sendKeySync(KeyEvent(start, SystemClock.uptimeMillis(), KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, count))
            keys++
            SystemClock.sleep(40)
        }
        instrumentation.sendKeySync(KeyEvent(start, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT, 0))
        await("focus-after-key-repeat") { valid() }
        capture("07-after-stress")
        return "PASS nativeCatalog=true keys=$keys exactDetailReturns=$returns featuredSelection=true rounds=$round durationSeconds=$seconds providerRow=true movieSeriesSeparation=true keyRepeat=true playbackNotInvoked=true"
    }
    private fun dialog()=main{activity.catalogBrowser?.activeCatalogDialog}
    private fun root()=activity.catalogBrowser?.activeCatalogDialog?.window?.decorView?:activity.window.decorView
    private fun control(label:String,description:Boolean=false):View?=main {
        views(root()).firstOrNull{it.isShown&&it.isFocusable&&if(description)it.contentDescription?.toString()==label else it is TextView&&it.text.toString()==label}
    }
    private fun click(label:String,description:Boolean=false){
        await("control-$label",15){control(label,description)!=null}
        main{check(control(label,description)!!.requestFocus())};press(KeyEvent.KEYCODE_DPAD_CENTER)
    }
    private fun filterBar(){
        main{activity.catalogBrowser?.let{browser->views(browser).filterIsInstance<androidx.recyclerview.widget.RecyclerView>().first().scrollToPosition(0)}}
        SystemClock.sleep(250)
        val target=main{views(activity.catalogBrowser!!).filterIsInstance<TextView>().first{it.isFocusable&&it.tag=="catalog-navigation"&&it.text.toString()==activity.getString(R.string.catalog_movies)}}
        main{check(target.requestFocus())};press(KeyEvent.KEYCODE_DPAD_DOWN);press(KeyEvent.KEYCODE_DPAD_DOWN)
    }
    private fun option(label: String) {
        await("filter-dialog") { dialog() != null }
        val index = main {
            val adapter = dialog()!!.listView.adapter
            (0 until adapter.count).first { adapter.getItem(it).toString() == label }
        }
        option(index)
    }

    private fun option(index:Int){
        await("filter-dialog"){dialog()!=null}
        main{val list=dialog()!!.listView;list.setSelection(0);check(list.requestFocus())}
        repeat(index){press(KeyEvent.KEYCODE_DPAD_DOWN,80)}
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("filter-dismiss"){dialog()==null}
    }
    fun runControls():String {
        main{activity.selectHome()};await("native-start"){main{activity.catalogBrowser?.isShown==true}}
        nav(R.string.catalog_movies);selectTile()
        filterBar();click(activity.getString(R.string.catalog_collections));option(0)
        selectTile()
        check(tiles().all { it.catalogItem?.mediaType == MediaType.MOVIE })
        capture("controls-00-movie-collection")
        press(KeyEvent.KEYCODE_BACK)
        filterBar();click(activity.getString(R.string.catalog_genre));option(1)
        selectTile();capture("controls-01-genre")
        filterBar();click(activity.getString(R.string.catalog_year));option(2)
        selectTile();capture("controls-01b-year")
        filterBar();click(activity.getString(R.string.catalog_popular));option(activity.getString(R.string.catalog_top_rated))
        selectTile();capture("controls-02-top-rated")
        filterBar();click(activity.getString(R.string.catalog_provider));option(1)
        selectTile();capture("controls-03-provider-filter")
        filterBar();click(activity.getString(R.string.catalog_series));selectTile()
        check(tiles().all{it.catalogItem?.mediaType==MediaType.SERIES}){"Provider type switch retained movie results"}
        capture("controls-04-provider-series");detailRoundTrip()
        verifyRegionChange()
        // Pagination uses bounded pages and must leave an actual card focused after loading.
        nav(R.string.catalog_movies);selectTile()
        main{activity.catalogBrowser?.let{browser->val list=views(browser).filterIsInstance<androidx.recyclerview.widget.RecyclerView>().first();list.scrollToPosition(list.adapter!!.itemCount-1)}}
        click(activity.getString(R.string.catalog_next));await("page-focus",30){valid()&&main{activity.currentFocus is CatalogTileView}}
        capture("controls-05-page-two");detailRoundTrip()
        // Search uses the real native keyboard keys, and never opens the system IME.
        click(activity.getString(R.string.catalog_search),true)
        await("search-dialog"){dialog()!=null}
        val field=main{views(root()).filterIsInstance<android.widget.EditText>().single()}
        main{field.setText("")}
        for(letter in "INTERSTELLAR")click(letter.toString())
        check(main{field.text.toString()}=="INTERSTELLAR"){"Keyboard did not enter the requested query"}
        click(activity.getString(R.string.catalog_search_apply))
        await("search-results",40){tiles().any{it.catalogItem?.id=="tmdb:movie:157336"}}
        val film=tiles().first{it.catalogItem?.id=="tmdb:movie:157336"};main{film.requestFocus()}
        capture("controls-06-search");detailRoundTrip()
        click(activity.getString(R.string.catalog_search),true);await("search-dialog-two"){dialog()!=null}
        main{views(root()).filterIsInstance<android.widget.EditText>().single().setText("Breaking Bad")}
        click(activity.getString(R.string.catalog_search_apply))
        await("series-search",40){tiles().any{it.catalogItem?.id=="tmdb:tv:1396"}}
        main{tiles().first{it.catalogItem?.id=="tmdb:tv:1396"}.requestFocus()};press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("series-seasons",30){main{activity.findViewById<ViewGroup>(R.id.detailSeasonRow)?.childCount?:0}>1}
        capture("controls-07-series-episodes")
        val chips=main{views(activity.findViewById(R.id.detailSeasonRow)).filter{it.id==R.id.seasonChipLabel}.toList()}
        main{check(chips[1].requestFocus())};press(KeyEvent.KEYCODE_DPAD_CENTER);press(KeyEvent.KEYCODE_DPAD_DOWN)
        check(valid());capture("controls-08-season-two");press(KeyEvent.KEYCODE_BACK)
        await("series-return"){main{activity.catalogBrowser?.isShown==true}&&valid()}
        return "PASS catalogControls=true editorialCollection=true genre=true year=true region=true sorting=true providerFilter=true providerSeriesSwitch=true pageTwoCardFocus=true nativeKeyboard=true search=true seriesSeasons=true keys=$keys exactDetailReturns=$returns playbackNotInvoked=true"
    }

    fun runSourceFree():String {
        check(activity.packageName=="com.lumora.catalogqa")
        main { check(!activity.hasProviderConfigured() && !activity.hasProviderlessSource()) }
        await("source-free-home",45) { main {
            activity.catalogBrowser?.let { browser -> browser.isShown && views(browser).any {
                it.isShown && it.contentDescription?.toString()?.startsWith(activity.getString(R.string.catalog_play) + ": ") == true
            } } == true
        } }
        capture("sourcefree-01-home")
        selectTile()
        check(main { activity.allChannels.isEmpty() })
        nav(R.string.catalog_movies);val movie=selectTile()
        val identity=main{movie.tag};press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("source-free-movie-detail",30){main{activity.isContentDetailVisible&&activity.findViewById<TextView>(R.id.detailStatus).text.toString()==activity.getString(R.string.catalog_no_source)}}
        check(main{!activity.findViewById<View>(R.id.detailPlayButton).isShown}){"A source-free movie advertised playback"}
        capture("sourcefree-02-unavailable-movie");press(KeyEvent.KEYCODE_BACK)
        await("source-free-movie-return"){main{activity.currentFocus?.tag==identity&&activity.allChannels.isEmpty()}}
        nav(R.string.catalog_series);selectTile();capture("sourcefree-03-series")
        check(main{activity.allChannels.isEmpty()}){"Discovery polluted the playback-source catalog"}
        // The extra top destination exists even when there is no Live source.
        val liveControl=control(activity.getString(R.string.catalog_live))?:error("Live TV top navigation missing")
        main{liveControl.requestFocus()};instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER);keys++
        await("source-free-live-state",10){instrumentation.uiAutomation.rootInActiveWindow?.findAccessibilityNodeInfosByText(activity.getString(R.string.catalog_live_empty))?.isNotEmpty()==true}
        capture("sourcefree-04-live-setup-state");instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);keys++
        await("source-free-live-return"){valid()&&main{activity.catalogBrowser?.isShown==true}}
        return "PASS sourceFreeCatalog=true package=com.lumora.catalogqa playbackChannels=0 home=true movies=true series=true unavailableDetails=true exactReturn=true liveTopNavigation=true noDataReset=true keys=$keys"
    }

    fun runPlayback(): String {
        check(activity.packageName == "com.lumora.debug")
        val file = File(activity.filesDir, "qa-playback/qa_english_audio.mp4")
        check(file.isFile) { "Install the documented local QA playback fixture" }
        main { activity.selectHome() }
        await("native-home") { valid() && main { activity.catalogBrowser?.isShown == true } }
        nav(R.string.catalog_movies)
        val tile = selectTile()
        val item = checkNotNull(main { tile.catalogItem })
        val identity = main { tile.tag }
        val source = Channel(
            id = "catalog-qa-local-source",
            name = item.name,
            url = android.net.Uri.fromFile(file).toString(),
            mediaType = MediaType.MOVIE,
            tmdbId = checkNotNull(item.tmdbId),
            year = item.year,
        )
        val saved = main { activity.allChannels }
        val fixtureSources = listOf(source) + saved
        main { activity.allChannels = fixtureSources }
        try {
            press(KeyEvent.KEYCODE_DPAD_CENTER)
            await("local-source-detail") { main {
                activity.isContentDetailVisible && activity.findViewById<View>(R.id.detailPlayButton).isShown
            } }
            main { check(activity.findViewById<View>(R.id.detailPlayButton).requestFocus()) }
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
            keys++
            await("local-source-playing", 30) { main {
                activity.isPlayerVisible && activity.nowPlayingChannel?.url == source.url && activity.playerManager.isPlaying
            } }
            capture("integration-03-local-playback")
            repeat(3) {
                if (main { activity.isPlayerVisible }) {
                    instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                    keys++
                    SystemClock.sleep(350)
                }
            }
            await("local-source-back-to-detail") { main { !activity.isPlayerVisible && activity.isContentDetailVisible } }
            press(KeyEvent.KEYCODE_BACK)
            await("local-source-exact-return") { main { activity.currentFocus?.tag == identity } }
        } finally {
            main { if (activity.allChannels === fixtureSources) activity.allChannels = saved }
        }
        return "PASS catalogPlayback=true matchedByTmdb=true localMediaPlaying=true playerDetailBack=true exactCatalogReturn=true keys=$keys"
    }

    private fun verifyRegionChange() {
        val prefs = activity.getSharedPreferences("catalog_discovery", Activity.MODE_PRIVATE)
        val original = prefs.getString("region", null)
        val initial = original ?: java.util.Locale.getDefault().country.takeIf { it.length == 2 } ?: "US"
        val alternate = if (initial == "BR") "US" else "BR"
        fun change(from: String, to: String) {
            filterBar()
            click(activity.getString(R.string.catalog_region, from))
            await("regions-loaded", 30) { dialog() != null }
            val index = main {
                val list = dialog()!!.listView
                (0 until list.adapter.count).first { list.adapter.getItem(it).toString().endsWith("($to)") }
            }
            main {
                val list = dialog()!!.listView
                list.setSelectionFromTop(index, 0)
                check(list.requestFocus())
            }
            await("region-highlight-$to") { main { dialog()?.listView?.selectedItemPosition == index } }
            press(KeyEvent.KEYCODE_DPAD_CENTER)
            await("region-$to") { prefs.getString("region", null) == to && dialog() == null }
            selectTile()
        }
        try {
            change(initial, alternate)
            capture("controls-04b-region")
            change(alternate, initial)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("region") else editor.putString("region", original)
            check(editor.commit())
        }
    }

    fun runIntegration(): String {
        main { activity.selectHome() }
        await("native-home") { valid() && main { activity.catalogBrowser?.isShown == true } }
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_SEARCH)
        keys++
        await("hardware-catalog-search") { main { dialog()?.window?.currentFocus?.isShown == true } }
        val initialKey = main { dialog()?.window?.currentFocus }
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
        keys++
        await("hardware-search-keyboard-moves") { main {
            val focus = dialog()?.window?.currentFocus
            focus != null && focus !== initialKey && focus.isShown
        } }
        capture("integration-01-hardware-search")
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        keys++
        await("hardware-search-back") { dialog() == null && valid() }
        nav(R.string.catalog_movies)
        val tile = selectTile()
        val identity = main { tile.tag }
        click(activity.getString(R.string.catalog_settings), true)
        await("settings-container") { main { activity.activeSettingsOverlay != null && activity.findViewById<View>(R.id.settingsContainer).isShown } }
        press(KeyEvent.KEYCODE_BACK)
        await("settings-route-return") { main { activity.catalogBrowser?.isShown == true && activity.currentFocus?.tag == identity } }
        main { activity.showSearchDialog() }
        await("legacy-search-container") { main { activity.activeSearchOverlay != null && activity.findViewById<View>(R.id.searchContainer).isShown } }
        press(KeyEvent.KEYCODE_BACK)
        await("legacy-search-route-return") { main { activity.catalogBrowser?.isShown == true && activity.currentFocus?.tag == identity } }
        val liveControl = control(activity.getString(R.string.catalog_live)) ?: error("Live TV top navigation missing")
        if (!main { activity.hasLiveIptvProvider() }) {
            main { check(liveControl.requestFocus()) }
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
            keys++
            await("live-tv-setup") { instrumentation.uiAutomation.rootInActiveWindow?.findAccessibilityNodeInfosByText(activity.getString(R.string.catalog_live_empty))?.isNotEmpty() == true }
            capture("integration-02-live-setup")
            press(KeyEvent.KEYCODE_BACK)
            return "PASS integration=true hardwareCatalogSearch=true settingsVisible=true sourceSearchVisible=true exactOverlayReturn=true liveSetup=true keys=$keys"
        }
        nav(R.string.catalog_live)
        await("live-tv-shelf", 40) { main { activity.catalogBrowser?.isShown != true && activity.findViewById<View>(R.id.liveRow).isShown && activity.liveChannels.isNotEmpty() } }
        repeat(3) { if (main { (activity.currentFocus?.tag as? CatalogIdentityKey)?.type != MediaType.LIVE }) press(KeyEvent.KEYCODE_DPAD_DOWN) }
        await("live-card-focus") { main { (activity.currentFocus?.tag as? CatalogIdentityKey)?.type == MediaType.LIVE } }
        repeat(18) { press(if (it % 5 == 0) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_RIGHT, 90) }
        check(main { (activity.currentFocus?.tag as? CatalogIdentityKey)?.type == MediaType.LIVE })
        capture("integration-02-live")
        return "PASS integration=true hardwareCatalogSearch=true settingsVisible=true sourceSearchVisible=true exactOverlayReturn=true liveSeparate=true liveDpad=true keys=$keys"
    }

}
