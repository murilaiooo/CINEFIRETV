package com.lumora.catalog.ui

import android.content.Context
import android.graphics.Rect
import android.os.Parcelable
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.recyclerview.widget.*
import androidx.recyclerview.widget.ListAdapter
import com.lumora.R
import com.lumora.catalog.CatalogProvider
import com.lumora.model.Channel
import com.lumora.model.playbackSourceIdentity
import kotlinx.coroutines.CoroutineScope

internal interface CatalogFeedActions {
    fun open(item:Channel, resume: Boolean = false)
    fun play(item: Channel)
    fun favorite(item:Channel)
    fun browse(section:CatalogSection)
    fun provider(provider:CatalogProvider)
    fun filter(key:String)
    fun region()
    fun load(section:CatalogSection)
    fun page(direction:Int)
    fun focusNavigation()
    fun focused(view:View,key:String,index:Int=0)
}

/** One recycled vertical grid; horizontal shelves retain their own offsets and selected card. */
internal class CatalogFeedAdapter(private val outer:RecyclerView,private val images:CatalogImages,
    private val scope:CoroutineScope,private val actions:CatalogFeedActions):ListAdapter<CatalogFeedRow,CatalogFeedAdapter.Holder>(object:DiffUtil.ItemCallback<CatalogFeedRow>() {
        override fun areItemsTheSame(a:CatalogFeedRow,b:CatalogFeedRow)=a.key==b.key
        override fun areContentsTheSame(a:CatalogFeedRow,b:CatalogFeedRow)=a==b
    }) {
    private val railStates=HashMap<String,Parcelable?>()
    private val railSelection=HashMap<String,Int>()
    private var focusRequest = 0

    fun cancelPendingFocus() { focusRequest++ }
    init {setHasStableIds(true)}
    override fun getItemId(position:Int):Long=currentList[position].key.fold(1125899906842597L){h,c->31*h+c.code}
    override fun getItemViewType(position:Int)=when(getItem(position)) {
        is CatalogFeedRow.Filters->7;is CatalogFeedRow.Hero->0;is CatalogFeedRow.Heading->1;is CatalogFeedRow.Message->2
        is CatalogFeedRow.Providers->3;is CatalogFeedRow.Shelf->4;is CatalogFeedRow.Card->5;is CatalogFeedRow.Footer->6
    }
    override fun onCreateViewHolder(parent:ViewGroup,type:Int):Holder {
        val c=parent.context
        return when(type) {
            0->{
                lateinit var holder:Holder
                val hero=CatalogHeroView(c,images,scope,{ actions.open(it) },actions::play,{actions.focused(it,"hero")},{move(holder.bindingAdapterPosition,1)},actions::focusNavigation)
                hero.layoutParams=(hero.layoutParams as RecyclerView.LayoutParams).apply{leftMargin=-c.dp(32);rightMargin=-c.dp(32);topMargin=-c.dp(72)}
                holder=HeroHolder(hero);holder
            }
            3,4->RailHolder(c)
            5->CardHolder(CatalogTileView(c))
            else->TextHolder(LinearLayout(c).apply{orientation=LinearLayout.VERTICAL;setPadding(0,c.dp(12),0,c.dp(12));layoutParams=RecyclerView.LayoutParams(-1,-2)})
        }
    }
    override fun onBindViewHolder(holder:Holder,position:Int){holder.bind(getItem(position))}
    override fun onViewRecycled(holder:Holder){holder.recycle();super.onViewRecycled(holder)}
    fun restore(key:String,index:Int=0){
        val position=currentList.indexOfFirst{it.key==key};if(position<0){actions.focusNavigation();return}
        railSelection[key]=index;focus(position)
    }
    fun move(position:Int,direction:Int){
        if (position !in currentList.indices) return
        var next=position+direction
        while(next in currentList.indices&&isNonInteractive(currentList[next]))next+=direction
        if(next<0){actions.focusNavigation();return};if(next>=itemCount)return
        focus(next)
    }
    private fun isNonInteractive(row:CatalogFeedRow)=row is CatalogFeedRow.Heading || row is CatalogFeedRow.Message&&row.action==null || row is CatalogFeedRow.Hero&&row.items.isEmpty()
    private fun focus(position: Int) {
        val row = currentList.getOrNull(position) ?: return
        if (isNonInteractive(row)) { move(position, 1); return }
        val request = ++focusRequest
        // D-pad moves must not start a new smooth scroll when the destination is
        // already mounted: that can reverse the scroll direction and bounce rows.
        // Stop an outdated animation, focus a visible row directly, and only
        // scroll when RecyclerView has not laid out the target yet.
        outer.stopScroll()
        val visible = outer.findViewHolderForAdapterPosition(position) as? Holder
        val bounds = Rect()
        val target = visible?.itemView
        // isShown can be true for a recycled/attached row whose card is mostly
        // outside the viewport. Focusing it makes RecyclerView scroll backwards
        // and then forwards during DOWN traversal.
        val inViewport = target != null && target.getGlobalVisibleRect(bounds) &&
            bounds.height() >= target.height * 0.8f &&
            (row is CatalogFeedRow.Hero || target.top >= outer.paddingTop - outer.context.dp(12))
        if (inViewport && visible?.focus() == true) return
        outer.scrollToPosition(position)
        fun attempt(remaining: Int) {
            if (request != focusRequest || !outer.isShown || currentList.getOrNull(position)?.key != row.key) return
            val holder=outer.findViewHolderForAdapterPosition(position) as? Holder
            if(holder?.focus()==true)return
            if(remaining>0)outer.postDelayed({attempt(remaining-1)},35)
        }
        outer.post{attempt(16)}
    }
    internal abstract inner class Holder(view:View):RecyclerView.ViewHolder(view) {
        abstract fun bind(row:CatalogFeedRow)
        open fun recycle(){}
        open fun focus():Boolean=itemView.requestFocus()
    }
    private inner class HeroHolder(private val hero:CatalogHeroView):Holder(hero){
        override fun bind(row:CatalogFeedRow){hero.bind(row as CatalogFeedRow.Hero)}
        override fun focus()=hero.primaryFocus().requestFocus()
        override fun recycle(){hero.recycle()}
    }
    private inner class CardHolder(private val tile:CatalogTileView):Holder(tile){
        override fun bind(row:CatalogFeedRow){
            val item=(row as CatalogFeedRow.Card).channel
            tile.bind(item,null,false,images)
            tile.setOnClickListener{actions.open(item)};tile.setOnLongClickListener{actions.favorite(item);true}
            tile.onFocusChangeListener=View.OnFocusChangeListener{v,has->if(has)actions.focused(v,row.key)}
            tile.setOnKeyListener{_,key,event->
                if(event.action!=KeyEvent.ACTION_DOWN)return@setOnKeyListener false
                val position = bindingAdapterPosition
                val first = currentList.indexOfFirst { it is CatalogFeedRow.Card }
                val last = currentList.indexOfLast { it is CatalogFeedRow.Card }
                if (first < 0 || position !in first..last) return@setOnKeyListener false
                val columns = (outer.layoutManager as GridLayoutManager).spanCount
                val offset = position - first
                when (key) {
                    KeyEvent.KEYCODE_DPAD_UP -> if (offset < columns) { move(first, -1); true } else false
                    KeyEvent.KEYCODE_DPAD_DOWN -> if (offset / columns == (last - first) / columns) { move(last, 1); true } else false
                    KeyEvent.KEYCODE_DPAD_LEFT -> offset % columns == 0
                    KeyEvent.KEYCODE_DPAD_RIGHT -> offset % columns == columns - 1 || position == last
                    else -> false
                }
            }
        }
        override fun recycle(){tile.clear(images)}
    }
    private inner class TextHolder(private val root:LinearLayout):Holder(root){
        private var target:View?=null
        private var filterBar:LinearLayout?=null
        private val headingImages=ArrayList<ImageView>()
        override fun recycle(){headingImages.forEach(images::clear);headingImages.clear()}
        override fun bind(row:CatalogFeedRow){
            // A page that arrives rebuilds this row: whoever was on it stays on it.
            val hadFocus=root.hasFocus()
            recycle();root.removeAllViews();target=null;filterBar=null;val c=root.context
            root.setPadding(0,c.dp(12),0,c.dp(12))
            when(row){
                is CatalogFeedRow.Filters->{
                    val scroll=HorizontalScrollView(c).apply{isHorizontalScrollBarEnabled=false}
                    val bar=LinearLayout(c).apply{orientation=LinearLayout.HORIZONTAL}
                    val remembered=(railSelection[row.key]?:0).coerceIn(0,(row.labels.size-1).coerceAtLeast(0))
                    row.labels.forEachIndexed{index,(key,label)->
                        val button=c.control(label){actions.filter(key)}
                        if (key == row.selectedKey) {
                            button.isSelected = true
                        }
                        bar.addView(button,LinearLayout.LayoutParams(-2,c.dp(38)).apply{rightMargin=c.dp(8)})
                        button.setOnKeyListener{_,code,event->if(event.action!=KeyEvent.ACTION_DOWN)false else when(code){
                            KeyEvent.KEYCODE_DPAD_UP->{move(bindingAdapterPosition,-1);true}
                            KeyEvent.KEYCODE_DPAD_DOWN->{move(bindingAdapterPosition,1);true}
                            else->false
                        }}
                        button.onFocusChangeListener=View.OnFocusChangeListener{v,has->if(has){railSelection[row.key]=index;actions.focused(v,row.key,index)}}
                        if(index==remembered)target=button
                    }
                    filterBar=bar;scroll.addView(bar);root.addView(scroll)
                }
                is CatalogFeedRow.Heading->{
                    val heading=LinearLayout(c).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
                    row.logoUrl?.let{url->
                        val logo=ImageView(c).apply{scaleType=ImageView.ScaleType.FIT_CENTER;background=c.surface(8);clipToOutline=true;importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO}
                        heading.addView(logo,LinearLayout.LayoutParams(c.dp(48),c.dp(48)).apply{rightMargin=c.dp(14)});headingImages.add(logo);images.load(logo,url)
                    }
                    heading.addView(c.label(row.text,22f,true));root.addView(heading);row.subtitle?.let{root.addView(c.label(it,12f).apply{setTextColor(c.color(R.color.text_secondary));setPadding(0,c.dp(8),0,0)})}
                }
                is CatalogFeedRow.Message->{
                    root.addView(c.label(row.text,15f).apply{setTextColor(c.color(R.color.text_secondary));setPadding(0,c.dp(10),0,c.dp(12))})
                    if(row.action!=null){val button=c.control(row.action){row.retry?.invoke()};root.addView(button,LinearLayout.LayoutParams(-2,c.dp(46)));target=button}
                }
                is CatalogFeedRow.Footer->{
                    val bar=LinearLayout(c).apply{gravity=Gravity.CENTER_VERTICAL;orientation=LinearLayout.HORIZONTAL}
                    val prev=c.control(c.getString(R.string.catalog_previous)){actions.page(-1)}
                    prev.isEnabled=row.page>1;prev.isFocusable=row.page>1;prev.alpha=if(row.page>1)1f else 0.35f
                    val next=c.control(c.getString(R.string.catalog_next)){actions.page(1)}
                    next.isEnabled=row.page<row.pages;next.isFocusable=row.page<row.pages;next.alpha=if(row.page<row.pages)1f else 0.35f
                    bar.addView(prev,LinearLayout.LayoutParams(-2,c.dp(46)))
                    bar.addView(c.label(c.getString(R.string.catalog_page,row.page,row.pages,row.total),13f).apply{gravity=Gravity.CENTER},LinearLayout.LayoutParams(0,c.dp(46),1f))
                    bar.addView(next,LinearLayout.LayoutParams(-2,c.dp(46)));root.addView(bar)
                    if(row.pages==500)root.addView(c.label(c.getString(R.string.catalog_window),12f).apply{setPadding(0,c.dp(12),0,0)})
                    target=if(next.isEnabled)next else if(prev.isEnabled)prev else null
                    listOf(prev,next).forEach{button->button.setOnKeyListener{_,key,event->if(event.action==KeyEvent.ACTION_DOWN&&key==KeyEvent.KEYCODE_DPAD_UP){move(bindingAdapterPosition,-1);true}else false}}
                }
                else->Unit
            }
            if(row !is CatalogFeedRow.Filters)target?.onFocusChangeListener=View.OnFocusChangeListener{v,has->if(has)actions.focused(v,row.key)}
            if(hadFocus)target?.requestFocus()
        }
        override fun focus()=(filterBar?.let{it.getChildAt((railSelection["filters"]?:0).coerceIn(0,(it.childCount-1).coerceAtLeast(0)))}?:target)?.requestFocus()?:false
    }
    private inner class RailHolder(c:Context):Holder(LinearLayout(c).apply{
        orientation=LinearLayout.VERTICAL;clipChildren=false;clipToPadding=false
        layoutParams=RecyclerView.LayoutParams(-1,-2).apply{topMargin=c.dp(6);bottomMargin=c.dp(14)}
    }) {
        private val root=itemView as LinearLayout
        private val header=LinearLayout(c).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
        private val title=c.label("",18f,true)
        private val all=c.control(c.getString(R.string.catalog_see_all)){}
        private val subtitle=c.label("",12f).apply{setTextColor(c.color(R.color.text_secondary))}
        private val rail=RecyclerView(c).apply {
            layoutManager=LinearLayoutManager(c,RecyclerView.HORIZONTAL,false);setHasFixedSize(true)
            clipToPadding=false;clipChildren=false;itemAnimator=null;isFocusable=false
            setPadding(0,c.dp(6),c.dp(4),c.dp(8))
            descendantFocusability=ViewGroup.FOCUS_AFTER_DESCENDANTS
        }
        private val empty=c.label("",14f).apply{setTextColor(c.color(R.color.text_secondary));setPadding(0,c.dp(12),0,c.dp(20))}
        private val tiles=RailTiles(rail)
        private var boundKey:String?=null
        private var current:CatalogFeedRow?=null
        init {
            header.addView(title.apply{gravity=Gravity.CENTER_VERTICAL},LinearLayout.LayoutParams(0,c.dp(36),1f))
            all.textSize=13f;all.setPadding(c.dp(12),0,c.dp(12),0)
            all.background=c.focusBackground(8,android.R.color.transparent)
            all.setTextColor(androidx.core.content.ContextCompat.getColorStateList(c,R.color.nav_text))
            header.addView(all,LinearLayout.LayoutParams(-2,c.dp(32)))
            root.addView(header);root.addView(subtitle);root.addView(rail);root.addView(empty);rail.adapter=tiles
            all.setOnKeyListener{_,key,event->if(event.action!=KeyEvent.ACTION_DOWN)false else when(key){
                KeyEvent.KEYCODE_DPAD_DOWN->{focusCard();true}
                KeyEvent.KEYCODE_DPAD_UP->{
                    if(railSelection[boundKey]==-1)boundKey?.let{railSelection.remove(it)}
                    move(bindingAdapterPosition,-1);true
                }
                else->false
            }}
            all.onFocusChangeListener = View.OnFocusChangeListener { v, has ->
                if (has) boundKey?.let { key ->
                    // Passing over the button does not make it the row's stop: only opening it
                    // does (see bind). Otherwise every row cost two presses on the way down.
                    actions.focused(v, key, -1)
                    revealHeading()
                }
            }
        }
        override fun bind(row:CatalogFeedRow){
            val changed=boundKey!=row.key
            if(changed)save()
            boundKey=row.key;current=row
            val providers=(row as? CatalogFeedRow.Providers)?.values.orEmpty()
            val section=(row as? CatalogFeedRow.Shelf)?.section
            val items=section?.items.orEmpty()
            val c=root.context
            title.text=section?.title?:c.getString(R.string.catalog_providers)
            subtitle.text=section?.subtitle.orEmpty();subtitle.visibility=if(subtitle.text.isNullOrBlank())View.GONE else View.VISIBLE
            all.text=if(row is CatalogFeedRow.Providers)c.getString(if(row.failed)R.string.catalog_retry else R.string.catalog_region,*if(row.failed)emptyArray()else arrayOf(row.region)) else c.getString(R.string.catalog_see_all)
            all.setOnClickListener {railSelection[row.key]=-1;if(row is CatalogFeedRow.Providers){if(row.failed)actions.filter("retryProviders")else actions.region()} else section?.let(actions::browse)}
            tiles.bind(row.key, items, providers, section?.landscape == true, section?.resumeProgress.orEmpty(),
                { all.requestFocus() }, { move(bindingAdapterPosition, 1) }, { move(bindingAdapterPosition, -1) }, ::revealHeading)
            root.minimumHeight=c.dp(if(row is CatalogFeedRow.Providers)160 else if(section?.landscape==true)226 else 268)
            val populated=items.isNotEmpty()||providers.isNotEmpty()
            rail.visibility=if(populated)View.VISIBLE else View.GONE
            rail.layoutParams=LinearLayout.LayoutParams(-1,c.dp(when{providers.isNotEmpty()->124;section?.landscape==true->210;else->240}))
            empty.visibility=if(populated)View.GONE else View.VISIBLE
            empty.text=section?.error?:when {
                row is CatalogFeedRow.Providers&&row.failed->c.getString(R.string.catalog_error)
                row is CatalogFeedRow.Providers&&row.loaded->c.getString(R.string.catalog_no_providers)
                section?.loaded==true->c.getString(R.string.catalog_empty)
                else->c.getString(R.string.catalog_loading)
            }
            if(changed)railStates[row.key]?.let{rail.layoutManager?.onRestoreInstanceState(it)}
            if(section!=null&&!section.loaded&&!section.loading&&section.error==null)outer.post{actions.load(section)}
        }
        private fun revealHeading() {
            val key = boundKey
            outer.post {
                if (boundKey == key && root.isShown && root.hasFocus() && root.top != outer.paddingTop) {
                    outer.stopScroll()
                    outer.scrollBy(0, root.top - outer.paddingTop)
                }
            }
        }
        private fun save(){boundKey?.let{railStates[it]=rail.layoutManager?.onSaveInstanceState()}}
        private fun focusCard():Boolean {
            val index=railSelection[boundKey]?.coerceIn(0,(tiles.itemCount-1).coerceAtLeast(0))?:0
            if(tiles.itemCount==0)return all.requestFocus()
            val key = boundKey
            rail.scrollToPosition(index)
            rail.post {
                if (boundKey == key && rail.isShown) rail.findViewHolderForAdapterPosition(index)?.itemView?.requestFocus()
            }
            return true
        }
        override fun focus():Boolean=if(railSelection[boundKey]==-1)all.requestFocus()else focusCard()
        override fun recycle(){save();tiles.recycleVisible()}
    }
    private inner class RailTiles(private val rail:RecyclerView):RecyclerView.Adapter<RailTiles.TileHolder>() {
        private var key="";private var items:List<Channel> = emptyList();private var providers:List<CatalogProvider> = emptyList()
        private var landscape=false;private var up:()->Unit={};private var down:()->Unit={}
        private var previous:()->Unit={}
        private var progress: Map<String, ResumeProgress> = emptyMap()
        private var artworkCleared = false
        private var revealHeading: () -> Unit = {}
        fun bind(key:String,items:List<Channel>,providers:List<CatalogProvider>,landscape:Boolean,progress:Map<String,ResumeProgress>,up:()->Unit,down:()->Unit,previous:()->Unit,revealHeading:()->Unit){
            this.key=key;this.previous=previous;this.up=up;this.down=down;this.revealHeading=revealHeading
            if(!artworkCleared&&this.items==items&&this.providers==providers&&this.landscape==landscape&&this.progress==progress)return
            artworkCleared = false
            this.items=items;this.providers=providers;this.landscape=landscape;this.progress=progress;notifyDataSetChanged()
        }
        override fun getItemCount()=if(providers.isNotEmpty())providers.size else items.size
        override fun onCreateViewHolder(parent:ViewGroup,type:Int)=TileHolder(CatalogTileView(parent.context))
        override fun onBindViewHolder(holder:TileHolder,position:Int){
            val item=items.getOrNull(position);val provider=providers.getOrNull(position)
            holder.tile.bind(item, provider, landscape, images, item?.id?.let(progress::get))
            val c=holder.tile.context
            holder.tile.layoutParams=RecyclerView.LayoutParams(c.dp(when{provider!=null->82;landscape->224;else->112}),-1).apply{rightMargin=c.dp(if(provider!=null)12 else 14)}
            holder.tile.setOnClickListener{if(provider!=null)actions.provider(provider)else item?.let { actions.open(it, resume = key == "shelf:continue") }}
            holder.tile.setOnLongClickListener{item?.let(actions::favorite);item!=null}
            holder.tile.onFocusChangeListener = View.OnFocusChangeListener { view, has ->
                if (has) {
                    val index = holder.bindingAdapterPosition
                    railSelection[key] = index
                    actions.focused(view, key, index)
                    revealHeading()
                }
            }
            holder.tile.setOnKeyListener{_,code,event->
                if(event.action!=KeyEvent.ACTION_DOWN)return@setOnKeyListener false
                when(code){
                    // One press reaches the row's own "see all"; holding UP travels row by row.
                    KeyEvent.KEYCODE_DPAD_UP->{if(event.repeatCount>0)previous()else up();true}
                    KeyEvent.KEYCODE_DPAD_DOWN->{down();true}
                    KeyEvent.KEYCODE_DPAD_LEFT->holder.bindingAdapterPosition==0
                    KeyEvent.KEYCODE_DPAD_RIGHT->if(holder.bindingAdapterPosition==itemCount-1){if(event.repeatCount==0)up();true}else false
                    else->false
                }
            }
        }
        override fun onViewRecycled(holder:TileHolder){holder.tile.clear(images)}
        fun recycleVisible(){
            artworkCleared = true
            for(i in 0 until rail.childCount)(rail.getChildViewHolder(rail.getChildAt(i)) as? TileHolder)?.tile?.clear(images)
        }
        inner class TileHolder(val tile:CatalogTileView):RecyclerView.ViewHolder(tile)
    }
}

internal class CatalogTileView(c:Context):LinearLayout(c) {
    private var landscapeArtwork=false
    internal val hasArtwork get() = art.drawable != null
    private val art=ImageView(c).apply{scaleType=ImageView.ScaleType.CENTER_CROP;importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO}
    /** A title without artwork stays recognisable instead of becoming a blank slab. */
    private val fallback=c.label("",13f,true).apply{
        gravity=Gravity.CENTER;maxLines=4;ellipsize=android.text.TextUtils.TruncateAt.END
        setPadding(c.dp(10),c.dp(8),c.dp(10),c.dp(8));setTextColor(c.color(R.color.text_secondary))
        importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO;visibility=View.GONE
    }
    private val frame=FrameLayout(c).apply{
        background=c.surface(8);clipToOutline=true;isDuplicateParentStateEnabled=true
        foreground=c.artworkRing(8)
        addView(art,FrameLayout.LayoutParams(-1,-1));addView(fallback,FrameLayout.LayoutParams(-1,-1))
    }
    private val progressBar = ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal).apply {
        max = 1000
        progressTintList = android.content.res.ColorStateList.valueOf(c.color(R.color.primary))
        progressBackgroundTintList = android.content.res.ColorStateList.valueOf(c.color(R.color.surface_elevated))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        visibility = View.GONE
    }
    private val title = c.label("", 12f, true).apply {
        maxLines = 2
        ellipsize = android.text.TextUtils.TruncateAt.END
        if (android.os.Build.VERSION.SDK_INT >= 28) isFallbackLineSpacing = true
        isDuplicateParentStateEnabled = true
        setTextColor(androidx.core.content.ContextCompat.getColorStateList(c, R.color.card_title_text))
    }
    internal var catalogItem:Channel?=null
        private set
    internal var catalogProvider:CatalogProvider?=null
        private set
    private val meta=c.label("",11f).apply{setTextColor(c.color(R.color.text_secondary));maxLines=1}
    init {
        orientation=VERTICAL;gravity=Gravity.TOP;clipChildren=false;clipToPadding=false
        id=View.generateViewId();isFocusable=true;isFocusableInTouchMode=true;isClickable=true
        stateListAnimator=android.animation.AnimatorInflater.loadStateListAnimator(c,R.animator.focus_scale)
        addView(frame,LayoutParams(-1,c.dp(156)));addView(progressBar,LayoutParams(-1,c.dp(3)));addView(title,LayoutParams(-1,c.dp(38)).apply{topMargin=c.dp(6)});addView(meta,LayoutParams(-1,c.dp(17)))
        layoutParams=RecyclerView.LayoutParams(-1,-2).apply{leftMargin=c.dp(3);rightMargin=c.dp(3);bottomMargin=c.dp(10)}
    }
    fun bind(item:Channel?,provider:CatalogProvider?,landscape:Boolean,images:CatalogImages,resume:ResumeProgress?=null){
        val c=context
        catalogItem=item;catalogProvider=provider;landscapeArtwork=landscape
        tag=item?.playbackSourceIdentity()
        title.text=provider?.name?:item?.name.orEmpty();contentDescription=listOfNotNull(title.text,item?.year,item?.rating).joinToString(", ")
        val service=provider!=null
        gravity=if(service)Gravity.TOP or Gravity.CENTER_HORIZONTAL else Gravity.TOP
        title.gravity=if(service)Gravity.CENTER else Gravity.START
        title.textSize=if(service)12f else 13f
        val height=when{service->56;landscape->121;else->156}
        frame.layoutParams=LayoutParams(if(service)c.dp(56)else -1,c.dp(height)).apply{gravity=if(service)Gravity.CENTER_HORIZONTAL else Gravity.START}
        art.scaleType=if(service)ImageView.ScaleType.FIT_CENTER else ImageView.ScaleType.CENTER_CROP
        fallback.text=title.text;fallback.visibility=View.GONE
        val bound=item?.id?:provider?.name
        images.load(art,provider?.logoUrl?:if(landscape)item?.backdropUrl?:item?.posterUrl else item?.posterUrl){loaded->
            if((catalogItem?.id?:catalogProvider?.name)==bound)fallback.visibility=if(loaded)View.GONE else View.VISIBLE
        }
        meta.visibility=if(service)View.GONE else View.VISIBLE
        progressBar.visibility = if (resume == null) View.GONE else View.VISIBLE
        progressBar.progress = ((resume?.fraction ?: 0f) * 1000).toInt()
        meta.text = if (resume != null) c.getString(R.string.catalog_minutes_left, resume.minutesLeft)
            else listOfNotNull(item?.year, item?.rating?.let { "★ $it" }).joinToString("  ·  ")
        if (resume != null) contentDescription = "${title.text}, ${meta.text}"
    }
    override fun onMeasure(widthMeasureSpec:Int,heightMeasureSpec:Int){
        if(catalogProvider==null){val available=(MeasureSpec.getSize(widthMeasureSpec)-paddingLeft-paddingRight).coerceAtLeast(1)
            frame.layoutParams.height=if(landscapeArtwork)(available*9/16)else(available*3/2)}
        super.onMeasure(widthMeasureSpec,heightMeasureSpec)
    }
    fun clear(images:CatalogImages){images.clear(art)}
}
