package com.lumora.catalog.ui

import android.content.Context
import android.os.Parcelable
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lumora.R
import com.lumora.catalog.*
import com.lumora.model.Channel
import com.lumora.model.MediaType
import kotlinx.coroutines.*
import org.json.JSONObject
import java.lang.ref.WeakReference
import java.util.Locale

/** Native discovery surface. Sources enter only through the detail callback, never title inclusion. */
internal class CatalogBrowserView(context:Context,private val repository:CatalogRepository,
    private val scope:CoroutineScope,private val openTitle:(Channel)->Unit,
    private val playTitle:(Channel)->Unit,private val resumeTitle:(Channel)->Unit,
    private val favoriteTitle:(Channel)->Unit,private val live:()->Unit,private val sports:()->Unit,
    private val search:()->Unit,private val settings:()->Unit,private val library:(CatalogKind)->Unit,
    private val routeChanged:(CatalogKind?)->Unit,
    private val configure:(()->Unit)->Unit,private val history:()->List<Channel>,
    private val progressFor: (Channel) -> ResumeProgress?):FrameLayout(context),CatalogFeedActions {
    private class State(val kind:CatalogKind?,val query:CatalogQuery?=null,val title:String?=null,
        val search:String?=null,val curated:CatalogSection?=null) {
        var hero:List<Channel> = emptyList();var logos:Map<String,String> = emptyMap()
        var page:CatalogPage?=null;var requestedPage=1;var loading=false;var error:Throwable?=null
        var sections:LinkedHashMap<String,CatalogSection> = linkedMapOf()
        var scroll:Parcelable?=null;var focusKey="hero";var focusIndex=0
        var focused=WeakReference<View>(null)
    }
    private val prefs=context.getSharedPreferences("catalog_discovery",Context.MODE_PRIVATE)
    private var regionCode=prefs.getString("region",null)?.takeIf{it.matches(Regex("[A-Z]{2}"))}
        ?:Locale.getDefault().country.takeIf{it.matches(Regex("[A-Z]{2}"))}?:"US"
    private val images=CatalogImages(scope)
    private val feed=RecyclerView(context).apply {
        layoutManager=GridLayoutManager(context,7);clipToPadding=false;clipChildren=false
        setPadding(context.dp(32),context.dp(72),context.dp(32),context.dp(32));itemAnimator=null
        isFocusable=false;descendantFocusability=FOCUS_AFTER_DESCENDANTS
    }
    private val adapter=CatalogFeedAdapter(feed,images,scope,this)
    private val topBar = CatalogTopBar(
        context,
        CatalogTopBar.Actions(
            home = { show(null) },
            live = live,
            sports = sports,
            movies = { show(CatalogKind.MOVIE) },
            series = { show(CatalogKind.SERIES) },
            // One shared, instant-results Search for Live, Movies and Series.
            // Do not open the old submit-only metadata dialog from this header.
            search = search,
            settings = settings,
        ),
        onDown = { focusContent() },
    )
    private val navButtons get() = topBar.navButtons
    private val jobs=LinkedHashMap<String,Job>()
    private val providerFailures=HashSet<String>()
    private var pendingPageFocus:State?=null
    private val directory=HashMap<String,List<CatalogProvider>>()
    private val genreDirectory=HashMap<CatalogKind,List<CatalogGenre>>()
    private var providers:List<CatalogProvider> = emptyList()
    private var homeInitialized=false
    private var home=State(null)
    private var movies=State(CatalogKind.MOVIE,CatalogQuery(CatalogKind.MOVIE,region=regionCode))
    private var shows=State(CatalogKind.SERIES,CatalogQuery(CatalogKind.SERIES,region=regionCode))
    private var state=home
    private val trail=ArrayDeque<State>()
    internal var activeCatalogDialog:AlertDialog?=null
        private set
    private data class RouteRestore(val state: State, val focus: Boolean) {
        // Taken now: rows drawn on the way back can take focus and overwrite the remembered place.
        val key = state.focusKey
        val index = state.focusIndex
    }
    private var routeRestore: RouteRestore? = null
    init {
        setBackgroundColor(context.color(R.color.canvas));id=View.generateViewId();isFocusable=false
        feed.adapter=adapter
        (feed.layoutManager as GridLayoutManager).spanSizeLookup=object:GridLayoutManager.SpanSizeLookup(){
            override fun getSpanSize(position:Int)=if(adapter.currentList.getOrNull(position) is CatalogFeedRow.Card)1 else 7
        }
        addView(feed,LayoutParams(-1,-1))
        feed.addOnScrollListener(object:RecyclerView.OnScrollListener(){
            override fun onScrolled(recyclerView:RecyclerView,dx:Int,dy:Int)=updateTopBarBackdrop()
        })
        feed.addOnLayoutChangeListener { _,_,_,_,_,_,_,_,_ -> updateTopBarBackdrop() }
        addView(topBar,LayoutParams(-1,context.dp(72),Gravity.TOP))
        // Check the local calendar day even if the TV leaves Home open overnight.
        // This does not contact TMDB when today's featured refresh already succeeded.
        scope.launch {
            while(isActive) {
                delay(15 * 60_000L)
                if(isShown && windowVisibility==View.VISIBLE && state===home) {
                    loadHero(home,CatalogKind.MOVIE)
                }
            }
        }
    }
    private fun updateTopBarBackdrop() {
        val hero=(0 until feed.childCount).map(feed::getChildAt).firstOrNull{it is CatalogHeroView}
        topBar.setBackdrop(if(hero==null)1f else (-hero.top).toFloat()/context.dp(96))
    }
    fun show(kind:CatalogKind?,takeFocus:Boolean=true) {
        val next=when(kind){null->home;CatalogKind.MOVIE->movies;CatalogKind.SERIES->shows}
        if (state !== next) {
            remember()
            cancelRequests()
            trail.clear()
            state = next
            routeRestore = RouteRestore(next, focus = false)
        }
        visibility = View.VISIBLE
        routeChanged(state.kind)
        refreshPersonalization()
        render()
        ensureData()
        if (takeFocus) post { focusNavigation() }
    }
    fun refreshPersonalization(){if(state===home&&home.sections.isNotEmpty()){updateContinue();render()}}
    fun suspendBrowsing() {
        remember()
        cancelRequests()
        visibility = View.GONE
    }

    /** Android lets a view inside a hidden parent take focus. A delayed restore would then leave
     *  OK acting on this page from behind another one, so a hidden page accepts none. */
    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        descendantFocusability = if (isVisible) FOCUS_AFTER_DESCENDANTS else FOCUS_BLOCK_DESCENDANTS
    }

    val currentKind: CatalogKind? get() = state.kind

    fun focusedNavigationIndex(): Int? = navButtons.indexOfFirst { it.hasFocus() }.takeIf { it >= 0 }

    fun resumeBrowsing(navigationFocus: Int? = null) {
        visibility = View.VISIBLE
        routeChanged(state.kind)
        routeRestore = RouteRestore(state, focus = navigationFocus == null)
        refreshPersonalization()
        render()
        ensureData()
        if (navigationFocus != null) {
            val resumedState = state
            post { if (isShown && state === resumedState) topBar.focus(navigationFocus) }
        }
    }

    fun openSearch() { post { if (isShown) search() } }
    fun restoreFocus():Boolean {
        if(visibility!=View.VISIBLE)return false
        val view=state.focused.get()
        if(view?.isAttachedToWindow==true&&view.isShown){view.post{view.requestFocus()};return true}
        post{adapter.restore(state.focusKey,state.focusIndex)};return true
    }
    fun back():Boolean {
        if(visibility!=View.VISIBLE)return false
        if (trail.isNotEmpty()) {
            remember()
            cancelRequests()
            state = trail.removeLast()
            routeChanged(state.kind)
            routeRestore = RouteRestore(state, focus = true)
            render()
            ensureData()
            return true
        }
        if(state!==home){show(null);return true}
        val manager=feed.layoutManager as GridLayoutManager
        if(manager.findFirstVisibleItemPosition()>0){feed.smoothScrollToPosition(0);focusNavigation();return true}
        return false
    }
    private fun remember(){state.scroll=feed.layoutManager?.onSaveInstanceState()}
    /** Opens [next]. With [keepFilter] the remote stays on the filter just used, ready for another. */
    private fun push(next: State, keepFilter: Boolean = false) {
        if (keepFilter && state.focusKey == "filters") {
            next.focusKey = state.focusKey
            next.focusIndex = state.focusIndex
        }
        val onFilter = next.focusKey == "filters"
        remember()
        cancelRequests()
        if (trail.size >= 12) trail.removeFirst()
        trail.addLast(state)
        state = next
        routeChanged(next.kind)
        routeRestore = RouteRestore(next, focus = onFilter)
        render()
        ensureData()
        if (!onFilter) post { if (state === next) focusNavigation() }
    }

    private fun cancelRequests() {
        adapter.cancelPendingFocus()
        pendingPageFocus = null
        routeRestore = null
        jobs.values.toList().forEach { it.cancel() }
        jobs.clear()
        state.loading = false
        state.sections.replaceAll { _, section ->
            if (section.loading) section.copy(loading = false) else section
        }
    }
    private fun launch(key:String,block:suspend()->Unit){if(jobs[key]?.isActive==true)return
        val job=scope.launch(start=CoroutineStart.LAZY){block()}
        jobs[key]=job;job.invokeOnCompletion{if(jobs[key]===job)jobs.remove(key)};job.start()}
    private fun ensureData(){
        val s=state
        if(s.kind==null&&s.search==null){
            if(!homeInitialized)initHome()
            loadHero(s,CatalogKind.MOVIE)
            loadProviders(CatalogKind.MOVIE);loadProviders(CatalogKind.SERIES)
        }else {
            if(s.curated!=null){if(s.page==null)loadCurated(s);return}
            if(s.page==null&&!s.loading)loadPage(s,1)
            if(s.search==null&&s.hero.isEmpty()&&s.query?.providerId==null)loadHero(s,s.kind?:CatalogKind.MOVIE)
            s.kind?.let{kind->
                loadProviders(kind);loadGenres(kind)
                if(s.search==null&&s.query?.let{it.providerId==null&&it.genreId==null&&it.year==null&&it.sort==CatalogSort.POPULAR}==true&&s.sections.isEmpty()) {
                    val sort=if(kind==CatalogKind.MOVIE)CatalogSort.UPCOMING else CatalogSort.ON_AIR
                    val id = "calendar:${kind.path}"
                    s.sections[id] = CatalogSection(id,context.getString(if(kind==CatalogKind.MOVIE)R.string.catalog_upcoming else R.string.catalog_on_air),CatalogQuery(kind,sort,region=regionCode),kind=kind,landscape=kind==CatalogKind.MOVIE)
                    render()
                }
            }
        }
    }
    private fun initHome(){
        homeInitialized=true
        fun add(id:String,title:Int,q:CatalogQuery){home.sections[id]=CatalogSection(id,context.getString(title),q,kind=q.kind)}
        updateContinue()
        add("trending-movies",R.string.catalog_trending_movies,CatalogQuery(CatalogKind.MOVIE,CatalogSort.TRENDING,region=regionCode))
        add("trending-series",R.string.catalog_trending_series,CatalogQuery(CatalogKind.SERIES,CatalogSort.TRENDING,region=regionCode))
        for (kind in CatalogKind.values()) {
            val awards = awardsCollection(kind)
            home.sections[awards.id] = awards
        }
        add("top-movies",R.string.catalog_top_movies,CatalogQuery(CatalogKind.MOVIE,CatalogSort.TOP_RATED,region=regionCode))
        add("top-series",R.string.catalog_top_series,CatalogQuery(CatalogKind.SERIES,CatalogSort.TOP_RATED,region=regionCode))
        loadGenres(CatalogKind.MOVIE);loadGenres(CatalogKind.SERIES)
    }
    private val awardIds by lazy {
        val json = JSONObject(context.assets.open("catalog_awards.json").bufferedReader().use { it.readText() })
        CatalogKind.values().associateWith { kind ->
            val entries = json.getJSONArray(if (kind == CatalogKind.MOVIE) "movies" else "series")
            (0 until entries.length()).map { entries.getJSONObject(it).getInt("tmdb_id") }
        }
    }

    private fun awardsCollection(kind: CatalogKind): CatalogSection {
        val movie = kind == CatalogKind.MOVIE
        return CatalogSection(
            "awards-${kind.path}",
            context.getString(if (movie) R.string.catalog_award_movies else R.string.catalog_award_series),
            ids = awardIds.getValue(kind),
            kind = kind,
            subtitle = context.getString(if (movie) R.string.catalog_award_movies_note else R.string.catalog_award_series_note),
        )
    }

    private fun openCollections(kind: CatalogKind) {
        val awards = awardsCollection(kind)
        val collections = listOf(awards) + home.sections.values.filter { it.kind == kind && it.id.startsWith("genre:") }
        choose(context.getString(R.string.catalog_collections), collections.map { it.title }) { browse(collections[it]) }
    }

    private fun updateContinue(){
        val items = history().filter { it.mediaType != MediaType.LIVE }.distinctBy { it.id }
        if (items.isEmpty()) home.sections.remove("continue")
        else home.sections["continue"] = CatalogSection(
            "continue", context.getString(R.string.catalog_continue), items = items, loaded = true, landscape = true,
            resumeProgress = items.mapNotNull { item -> progressFor(item)?.let { item.id to it } }.toMap(),
        )
        val seed = items.firstOrNull { it.tmdbId?.toIntOrNull() != null }
        val seedId = seed?.tmdbId?.toIntOrNull()
        if (seed == null || seedId == null) {
            home.sections.remove("because")
        } else {
            val kind = if (seed.mediaType == MediaType.SERIES) CatalogKind.SERIES else CatalogKind.MOVIE
            val query = CatalogQuery(kind, region = regionCode, recommendationId = seedId)
            if (home.sections["because"]?.query != query) {
                jobs.remove("section:because")?.cancel()
                home.sections["because"] = CatalogSection("because", context.getString(R.string.catalog_because, seed.name), query, kind = kind)
            }
        }
    }
    private fun loadHero(s:State,kind:CatalogKind){
        val now=System.currentTimeMillis()
        val today=CatalogHeroDailyPolicy.localDay(now)
        val region=regionCode
        val successKey="hero_daily_success_${kind.path}_$region"
        val attemptKey="hero_daily_attempt_${kind.path}_$region"
        val lastSuccess=prefs.getString(successKey,null)
        val due=CatalogHeroDailyPolicy.needsRefresh(
            today,lastSuccess,prefs.getLong(attemptKey,0L),now
        )
        // Today's successful list stays in memory as the carousel rotates. When offline,
        // wait an hour between failed daily attempts rather than retrying on every focus.
        // With no list on screen there is nothing to protect: an attempt cut short by closing
        // the app used to leave the banner on its loading note for that whole hour.
        if(s.hero.isNotEmpty()&&!due)return
        launch("hero"){
            if(due)prefs.edit().putLong(attemptKey,now).apply()
            try{
                // A forced daily fetch must bypass yesterday's still-fresh (30 min) cache.
                val page=repository.page(CatalogQuery(kind,CatalogSort.TRENDING,region=region),forceRefresh=due)
                val incoming=page.items.take(7)
                if(incoming.isEmpty())return@launch
                // A failed refresh may return a disk snapshot. Never replace a visible
                // carousel with stale data, but use it on a cold offline launch.
                if(!page.stale||s.hero.isEmpty()){
                    val previous=s.hero.associateBy{it.id}
                    s.hero=incoming.map{previous[it.id]?:it}
                    s.error=null
                    val ids=s.hero.map{it.id}.toSet()
                    s.logos=s.logos.filterKeys{it in ids}
                    if(s===home){s.sections["trending-movies"]?.let{
                        s.sections[it.id]=it.copy(items=page.items,loaded=true,loading=false,error=null)
                    }}
                    if(state===s)render()
                }
                // Mark success only for a real TMDB response, not an offline cache fallback.
                if(due&&!page.stale&&!page.fromCache)
                    prefs.edit().putString(successKey,today).apply()
                if(page.stale&&s.hero.isNotEmpty())return@launch
                for(item in incoming){
                    currentCoroutineContext().ensureActive()
                    val id=item.tmdbId?.toIntOrNull()?:continue
                    val full=runCatching{repository.title(kind,id)}.getOrNull()
                    currentCoroutineContext().ensureActive()
                    if(full!=null&&s.hero.any{it.id==full.id}){
                        s.hero=s.hero.map{if(it.id==full.id)full else it}
                        if(state===s)render()
                    }
                    val logo=runCatching{repository.titleLogo(kind,id)}.getOrNull()
                    currentCoroutineContext().ensureActive()
                    if(logo!=null&&s.hero.any{it.id==item.id}){
                        s.logos=s.logos+(item.id to logo)
                        if(state===s)render()
                    }
                }
            }catch(e:CancellationException){throw e}catch(e:Exception){
                // Keep the last successful selections on any network or TMDB error.
                if(s.page==null&&s.hero.isEmpty())s.error=e
                if(state===s)render()
            }
        }
    }
    private fun loadProviders(kind:CatalogKind){
        val key="$regionCode:${kind.path}"
        if (directory.containsKey(key)) {
            mergeProviders()
            if (state === home) addProviderSections()
            return
        }
        launch("providers:$key"){
            try{directory[key]=repository.providers(kind,regionCode);providerFailures.remove(key);mergeProviders();if(state===home)addProviderSections();render()}
            catch(e:CancellationException){throw e}catch(_:Exception){providerFailures.add(key);render()}
        }
    }
    private fun mergeProviders(){providers=CatalogKind.values().flatMap{directory["$regionCode:${it.path}"].orEmpty()}.distinctBy{it.id}.sortedWith(compareBy<CatalogProvider>{it.priority}.thenBy{it.name})}
    private fun addProviderSections(){
        for (kind in CatalogKind.values()) {
            val provider = directory["$regionCode:${kind.path}"]?.firstOrNull() ?: continue
            val id = "provider-${kind.path}"
            if (home.sections.containsKey(id)) continue
            home.sections[id]=CatalogSection(id,context.getString(if(kind==CatalogKind.MOVIE)R.string.catalog_on_movies else R.string.catalog_on_series,provider.name),
                CatalogQuery(kind,providerId=provider.id,region=regionCode),kind=kind)
        }
    }
    private fun loadGenres(kind:CatalogKind){
        if(genreDirectory.containsKey(kind)){addGenreSections(kind);return}
        launch("genres:${kind.path}"){
            try{genreDirectory[kind]=repository.genres(kind);addGenreSections(kind);render()}
            catch(e:CancellationException){throw e}catch(_:Exception){}
        }
    }
    private fun addGenreSections(kind:CatalogKind){
        val wanted=if(kind==CatalogKind.MOVIE)listOf(28,53,99)else listOf(18,10765)
        genreDirectory[kind].orEmpty().filter{it.id in wanted}.forEach{genre->
            val id="genre:${kind.path}:${genre.id}";if(!home.sections.containsKey(id))home.sections[id]=CatalogSection(id,genre.name,
                CatalogQuery(kind,genreId=genre.id,region=regionCode),kind=kind)
        }
    }
    override fun load(section:CatalogSection){
        val owner = state
        // This callback is posted by a holder. Its section may belong to the previous tab.
        if (owner.sections[section.id] != section || section.loading || section.loaded) return
        owner.sections[section.id] = section.copy(loading = true)
        launch("section:${section.id}"){
            try{
                val items=if(section.query!=null)repository.page(section.query).items else coroutineScope{section.ids.map{id->async{repository.title(section.kind,id)}}.awaitAll().filterNotNull()}
                owner.sections[section.id]=section.copy(items=items,loaded=true)
            }catch(e:CancellationException){throw e}catch(e:Exception){owner.sections[section.id]=section.copy(error=errorText(e))}
            if(state===owner)render()
        }
    }
    private fun loadCurated(s:State){
        s.loading=true;render()
        launch("curated"){
            try{val section=s.curated?:return@launch
                val items=coroutineScope{section.ids.map{id->async{repository.title(section.kind,id)}}.awaitAll().filterNotNull()}
                s.page=CatalogPage(items,1,1,items.size);s.error=null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                s.error = e
            } finally {
                if (currentCoroutineContext().isActive) {
                    s.loading = false
                    if (state === s) render()
                }
            }
        }
    }
    private fun loadPage(s:State,number:Int){
        if (s.loading) return
        s.requestedPage = number
        s.loading = true
        s.error = null
        render()
        launch("page"){
            try {
                val page=if(s.kind==null&&s.search!=null)coroutineScope{
                    val results=CatalogKind.values().map{kind->async{repository.page(CatalogQuery(kind,region=regionCode,search=s.search),number)}}.awaitAll()
                    CatalogPage(results.flatMap{it.items}.distinctBy{it.id},number,results.maxOf{it.totalPages},results.sumOf{it.totalResults},results.all{it.fromCache},results.any{it.stale})
                }else repository.page(s.query?:CatalogQuery(s.kind?:CatalogKind.MOVIE,region=regionCode,search=s.search),number)
                s.page=page;s.error=null
            }catch(e:CancellationException){throw e}catch(e:Exception){s.error=e}
            finally {
                if (currentCoroutineContext().isActive) {
                    s.loading = false
                    if (state === s) render()
                }
            }
        }
    }
    private fun render(){
        if(visibility!=View.VISIBLE)return
        val s=state;val rows=ArrayList<CatalogFeedRow>()
        val isHome=s.kind==null&&s.search==null
        val selected = navigationIndex()
        navButtons.forEachIndexed{i,v->v.isSelected=i==selected}
        if(s.search==null&&s.curated==null&&s.query?.providerId==null&&(s.hero.isNotEmpty()||repository.hasKey()&&s.error==null))rows.add(CatalogFeedRow.Hero(s.hero,s.logos))
        else if(isHome)rows.add(CatalogFeedRow.Heading(context.getString(R.string.catalog_home)))
        if(!repository.hasKey()&&s.hero.isEmpty()&&s.page==null){rows.add(CatalogFeedRow.Message(context.getString(R.string.catalog_no_key),context.getString(R.string.catalog_configure)){configure{retry()}})}
        else if(s.error!=null){rows.add(CatalogFeedRow.Message(errorText(s.error!!),context.getString(R.string.catalog_retry)){retry()})}
        if(isHome&&(repository.hasKey()||s.hero.isNotEmpty())){
            s.sections["continue"]?.let{rows.add(CatalogFeedRow.Shelf(it))}
            rows.add(CatalogFeedRow.Providers(providers,regionCode,CatalogKind.values().all{directory.containsKey("$regionCode:${it.path}")||providerFailures.contains("$regionCode:${it.path}")},providers.isEmpty()&&providerFailures.any{it.startsWith("$regionCode:")}))
            val ordered=listOf("because","trending-movies","trending-series","provider-movie","provider-tv","awards-movie","awards-tv","top-movies","top-series")
            val sections=ordered.mapNotNull{s.sections[it]}+s.sections.values.filter{it.id.startsWith("genre:")}
            val signatures=ArrayList<Set<String>>()
            sections.forEach{section->
                val ids=section.items.map{it.id}.toSet()
                val duplicate=ids.isNotEmpty()&&signatures.any{old->old.intersect(ids).size.toDouble()/maxOf(old.size,ids.size).coerceAtLeast(1)>0.85}
                if(!duplicate&&(!section.loaded||section.items.isNotEmpty())){rows.add(CatalogFeedRow.Shelf(section));if(ids.isNotEmpty())signatures.add(ids)}
            }
        }else if(!isHome){
            val provider = providers.firstOrNull { it.id == s.query?.providerId }
            // The selected tab already names the section; only narrower pages need a heading.
            val plainSection = provider == null && s.title == null && s.search == null
            if (!plainSection) rows.add(CatalogFeedRow.Heading(
                provider?.name ?: s.title ?: s.search?.let { "${context.getString(R.string.catalog_search)}: $it" }
                    ?: context.getString(if (s.kind == CatalogKind.MOVIE) R.string.catalog_movies else R.string.catalog_series),
                null,
                provider?.logoUrl,
            ))
            filterLabels().takeIf { it.isNotEmpty() }?.let { labels ->
                val selectedKind = if (s.query?.providerId == null) null else if (s.kind == CatalogKind.MOVIE) "movie" else "tv"
                rows.add(CatalogFeedRow.Filters(labels, selectedKind))
            }
            val calendarShelf = s.sections.values.firstOrNull { it.id.startsWith("calendar:") }
            calendarShelf?.let { rows.add(CatalogFeedRow.Shelf(it)) }
            if(s.loading)rows.add(CatalogFeedRow.Message(context.getString(R.string.catalog_loading)))
            if(s.page?.stale==true)rows.add(CatalogFeedRow.Message(context.getString(R.string.catalog_cached),context.getString(R.string.catalog_retry)){retry()})
            val page=s.page
            if(page!=null){
                if(page.items.isEmpty())rows.add(CatalogFeedRow.Message(context.getString(R.string.catalog_empty),context.getString(R.string.catalog_reset)){reset()})
                else if (calendarShelf != null) {
                    rows.add(CatalogFeedRow.Heading(sortName(s.query?.sort ?: CatalogSort.POPULAR)))
                }
                rows.addAll(page.items.map{CatalogFeedRow.Card(it)})
                rows.add(CatalogFeedRow.Footer(page.number,page.totalPages,page.totalResults))
            }
        }
        adapter.submitList(rows){
            if(state!==s)return@submitList
            routeRestore?.takeIf { it.state === s }?.let { restore ->
                routeRestore = null
                val scroll = s.scroll
                if (scroll == null) feed.scrollToPosition(0) else feed.layoutManager?.onRestoreInstanceState(scroll)
                if (restore.focus) feed.post { if (state === s) adapter.restore(restore.key, restore.index) }
            }
            if (pendingPageFocus === s && !s.loading) {
                pendingPageFocus = null
                val target = if (s.error != null) rows.firstOrNull { it is CatalogFeedRow.Message && it.action != null }
                    else rows.firstOrNull { it is CatalogFeedRow.Card }
                target?.let { adapter.restore(it.key) }
            }
        }
    }
    private fun filterLabels():List<Pair<String,String>> {
        val q=state.query
        if (state.search != null || state.curated != null || q?.recommendationId != null) return emptyList()
        return buildList {
            if(q?.providerId!=null){add("movie" to context.getString(R.string.catalog_movies));add("tv" to context.getString(R.string.catalog_series))}
            if(state.search==null&&state.curated==null){
                add("genre" to (genreDirectory[state.kind]?.firstOrNull{it.id==q?.genreId}?.name?:context.getString(R.string.catalog_genre)))
                add("year" to (q?.year?.toString()?:context.getString(R.string.catalog_year)))
                add("sort" to sortName(q?.sort?:CatalogSort.POPULAR))
                add("provider" to (providers.firstOrNull{it.id==q?.providerId}?.name?:context.getString(R.string.catalog_provider)))
            }
            if (q?.providerId == null) add("collections" to context.getString(R.string.catalog_collections))
            if (q?.providerId == null) add("library" to context.getString(R.string.catalog_my_library))
            add("region" to context.getString(R.string.catalog_region,regionCode))
            if (q != null && (q.genreId != null || q.year != null || q.providerId != null || q.sort != CatalogSort.POPULAR))
                add("reset" to context.getString(R.string.catalog_reset))
        }
    }
    private fun sortName(sort:CatalogSort)=context.getString(when(sort){
        CatalogSort.POPULAR->R.string.catalog_popular;CatalogSort.TRENDING->R.string.catalog_trending;CatalogSort.TOP_RATED->R.string.catalog_top_rated
        CatalogSort.NEWEST->R.string.catalog_newest;CatalogSort.UPCOMING->R.string.catalog_upcoming;CatalogSort.ON_AIR->R.string.catalog_on_air})
    override fun filter(key:String){
        val q=state.query
        when(key){
            "region"->region();"reset"->reset()
            "collections" -> state.kind?.let(::openCollections)
            "library" -> state.kind?.let(library)
            "retryProviders"->{providerFailures.removeAll{it.startsWith("$regionCode:")};loadProviders(CatalogKind.MOVIE);loadProviders(CatalogKind.SERIES)}
            "movie","tv"->{val kind=if(key=="movie")CatalogKind.MOVIE else CatalogKind.SERIES;push(State(kind,q?.copy(kind=kind,genreId=q.genreId?.takeIf{id->genreDirectory[kind].orEmpty().any{it.id==id}}),state.title))}
            "genre"->{val values=genreDirectory[state.kind].orEmpty();choose(context.getString(R.string.catalog_genre),listOf(context.getString(R.string.catalog_all))+values.map{it.name},values.indexOfFirst{it.id==q?.genreId}+1){index->change(q!!.copy(genreId=values.getOrNull(index-1)?.id))}}
            "provider" -> {
                val kind = q?.kind ?: return
                val values = directory["$regionCode:${kind.path}"].orEmpty()
                choose(context.getString(R.string.catalog_provider), listOf(context.getString(R.string.catalog_all)) + values.map { it.name }, values.indexOfFirst { it.id == q.providerId } + 1) { index ->
                    change(q.copy(providerId = values.getOrNull(index - 1)?.id))
                }
            }
            "sort" -> {
                val query = q ?: return
                val ranked = query.genreId == null && query.providerId == null && query.year == null
                val options = CatalogSort.values().filter { sort ->
                    when (sort) {
                        CatalogSort.TRENDING -> ranked
                        CatalogSort.ON_AIR -> ranked && query.kind == CatalogKind.SERIES
                        else -> true
                    }
                }
                choose(context.getString(R.string.catalog_sort), options.map(::sortName), options.indexOf(query.sort)) { change(query.copy(sort = options[it])) }
            }
            "year"->{val now=java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);val years=(now+1 downTo 1900).toList();choose(context.getString(R.string.catalog_year),listOf(context.getString(R.string.catalog_all))+years.map{it.toString()},years.indexOf(q?.year)+1){change(q!!.copy(year=years.getOrNull(it-1)))}}
        }
    }
    private fun change(query:CatalogQuery){val adjusted=if(query.sort in listOf(CatalogSort.TRENDING, CatalogSort.ON_AIR)&&(query.genreId!=null||query.providerId!=null||query.year!=null))query.copy(sort=CatalogSort.POPULAR)else query;push(State(adjusted.kind,adjusted,state.title),keepFilter=true)}
    private fun reset(){val kind=state.kind?:CatalogKind.MOVIE;push(State(kind,CatalogQuery(kind,region=regionCode)),keepFilter=true)}
    private fun display(dialog:AlertDialog){activeCatalogDialog=dialog;dialog.setOnDismissListener{if(activeCatalogDialog===dialog)activeCatalogDialog=null};dialog.show()}
    /** A list to pick from. With [current] the option in use is marked and the list opens on it. */
    private fun choose(title: String, labels: List<String>, current: Int = -1, selected: (Int) -> Unit) {
        val dialog = AlertDialog.Builder(context).setTitle(title).setNegativeButton(R.string.catalog_cancel, null)
        if (current < 0) {
            display(dialog.setItems(labels.toTypedArray()) { _, index -> selected(index) }.create())
            return
        }
        dialog.setSingleChoiceItems(labels.toTypedArray(), current) { shown, index ->
            shown.dismiss()
            if (index != current) selected(index)
        }
        display(dialog.create())
    }
    override fun region(){launch("regions"){
        try{val regions=repository.regions();choose(context.getString(R.string.catalog_region,regionCode),regions.map{"${it.name} (${it.code})"},regions.indexOfFirst{it.code==regionCode}){index->
            regionCode=regions[index].code;prefs.edit().putString("region",regionCode).apply();cancelRequests();providers=emptyList();directory.clear();providerFailures.clear();trail.clear()
            val kind=state.kind;homeInitialized=false;home=State(null);movies=State(CatalogKind.MOVIE,CatalogQuery(CatalogKind.MOVIE,region=regionCode));shows=State(CatalogKind.SERIES,CatalogQuery(CatalogKind.SERIES,region=regionCode));show(kind)
        }}catch(e:CancellationException){throw e}catch(e:Exception){AlertDialog.Builder(context).setMessage(errorText(e)).setPositiveButton(R.string.catalog_retry){_,_->region()}.setNegativeButton(R.string.catalog_cancel,null).show()}
    }}
    private fun retry(){
        cancelRequests();state.error=null
        if(state===home){home.sections.replaceAll{_,v->if(v.error!=null)v.copy(error=null,loaded=false)else v};ensureData();render()}
        else if(state.curated!=null)loadCurated(state)else loadPage(state,state.requestedPage)
    }
    private fun errorText(error:Throwable)=context.getString(if(error is CatalogFailure&&error.httpCode in listOf(401,403))R.string.catalog_key_error else R.string.catalog_error)
    private fun focusContent(){
        val first=(feed.layoutManager as GridLayoutManager).findFirstVisibleItemPosition().coerceAtLeast(0)
        val row=adapter.currentList.drop(first).firstOrNull{it is CatalogFeedRow.Hero&&it.items.isNotEmpty() || it is CatalogFeedRow.Filters || it is CatalogFeedRow.Providers || it is CatalogFeedRow.Card || it is CatalogFeedRow.Message&&it.action!=null || it is CatalogFeedRow.Shelf}
        if(row!=null)adapter.restore(row.key,state.focusIndex)else focusNavigation()
    }
    override fun open(item: Channel, resume: Boolean) {
        remember()
        if (resume || state.curated?.id == "continue") resumeTitle(item) else openTitle(item)
    }

    override fun play(item: Channel) {
        remember()
        playTitle(item)
    }
    override fun favorite(item:Channel){favoriteTitle(item)}
    override fun browse(section:CatalogSection){
        if(section.id=="continue"){val next=State(CatalogKind.MOVIE,title=section.title,curated=section);next.page=CatalogPage(section.items,1,1,section.items.size);push(next);return}
        push(State(section.query?.kind?:section.kind,section.query,section.title,curated=section.takeIf{it.query==null}))
    }
    override fun provider(provider: CatalogProvider) {
        val movieDirectory = directory["$regionCode:${CatalogKind.MOVIE.path}"]
        val kind = if (movieDirectory != null && movieDirectory.none { it.id == provider.id }) CatalogKind.SERIES else CatalogKind.MOVIE
        push(State(kind, CatalogQuery(kind, providerId = provider.id, region = regionCode), provider.name))
    }
    override fun page(direction: Int) {
        if (state.loading) return
        val page = state.page ?: return
        val next = page.number + direction
        if (next !in 1..page.totalPages) return
        pendingPageFocus = state
        loadPage(state, next)
    }
    private fun navigationIndex(): Int = when {
        state.search != null -> CatalogTopBar.SEARCH
        state.kind == CatalogKind.MOVIE -> CatalogTopBar.MOVIES
        state.kind == CatalogKind.SERIES -> CatalogTopBar.SERIES
        else -> CatalogTopBar.HOME
    }

    fun setSportsAvailable(available: Boolean) = topBar.setSportsAvailable(available)

    override fun focusNavigation() {
        // When going UP from the hero into the persistent navigation, return
        // the viewport to the actual beginning. Otherwise the hero remains
        // half clipped underneath the top bar after traversing a long page.
        if (feed.findFocus() != null) {
            adapter.cancelPendingFocus()
            feed.stopScroll()
            (feed.layoutManager as GridLayoutManager).scrollToPositionWithOffset(0, 0)
        }
        navButtons[navigationIndex()].requestFocus()
    }
    override fun focused(view:View,key:String,index:Int){state.focused=WeakReference(view);state.focusKey=key;state.focusIndex=index}
}
