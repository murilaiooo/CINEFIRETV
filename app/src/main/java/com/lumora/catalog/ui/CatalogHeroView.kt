package com.lumora.catalog.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.*
import com.lumora.R
import com.lumora.catalog.CatalogHeroDailyPolicy
import com.lumora.model.Channel
import kotlinx.coroutines.*

internal class CatalogHeroView(context:Context,private val images:CatalogImages,
    private val scope:CoroutineScope,private val open:(Channel)->Unit,private val play:(Channel)->Unit,
    private val focused:(View)->Unit,private val down:()->Unit,private val up:()->Unit):FrameLayout(context) {
    private val art=ImageView(context).apply{scaleType=ImageView.ScaleType.CENTER_CROP;importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO}
    private val title=context.label("",36f,true).apply{maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END}
    private val logo=ImageView(context).apply{scaleType=ImageView.ScaleType.FIT_START;importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO}
    private val meta=context.label("",14f,true)
    private val plot=context.label("",14f).apply{maxLines=3;ellipsize=android.text.TextUtils.TruncateAt.END;setLineSpacing(context.dp(3).toFloat(),1f)}
    private val actions=LinearLayout(context).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
    private val dots=LinearLayout(context).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
    private var row=CatalogFeedRow.Hero(emptyList())
    private var selected=0
    private var timer:Job?=null
    private val primary=context.control(context.getString(R.string.catalog_play)){row.items.getOrNull(selected)?.let(play)}
    private val info=context.control(context.getString(R.string.catalog_info)){row.items.getOrNull(selected)?.let(open)}
    init {
        addView(art,LayoutParams(-1,-1))
        addView(View(context).apply{background=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(context.color(R.color.canvas),0xC0080D18.toInt(),0x30080D18,Color.TRANSPARENT))},LayoutParams(-1,-1))
        addView(View(context).apply{background=GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,intArrayOf(Color.TRANSPARENT,0x28080D18,context.color(R.color.canvas)))},LayoutParams(-1,context.dp(210),Gravity.BOTTOM))
        addView(title,LayoutParams(context.dp(355),context.dp(105)).apply{leftMargin=context.dp(32);topMargin=context.dp(40)})
        addView(logo,LayoutParams(context.dp(300),context.dp(105)).apply{leftMargin=context.dp(32);topMargin=context.dp(34)})
        addView(meta,LayoutParams(context.dp(440),context.dp(24)).apply{leftMargin=context.dp(32);topMargin=context.dp(154)})
        addView(plot,LayoutParams(context.dp(350),context.dp(76)).apply{leftMargin=context.dp(32);topMargin=context.dp(186)})
        primary.background=context.focusBackground(22,R.color.primary)
        primary.setTextColor(context.color(R.color.text_on_primary))
        actions.addView(primary,LinearLayout.LayoutParams(context.dp(110),context.dp(46)))
        actions.addView(info,LinearLayout.LayoutParams(-2,context.dp(46)).apply{leftMargin=context.dp(8)})
        addView(actions,LayoutParams(-2,context.dp(46)).apply{leftMargin=context.dp(32);topMargin=context.dp(272)})
        addView(dots,LayoutParams(-2,context.dp(46),Gravity.END or Gravity.BOTTOM).apply{rightMargin=context.dp(32);bottomMargin=context.dp(18)})
        listOf(primary,info).forEach{button->
            button.onFocusChangeListener=OnFocusChangeListener{v,has->if(has)focused(v)}
            button.setOnKeyListener{_,key,event->if(event.action!=KeyEvent.ACTION_DOWN)false else when(key){
                KeyEvent.KEYCODE_DPAD_DOWN->{down();true}
                KeyEvent.KEYCODE_DPAD_UP->{up();true}
                else->false
            }}
        }
        layoutParams=androidx.recyclerview.widget.RecyclerView.LayoutParams(-1,context.dp(342))
    }
    fun bind(value:CatalogFeedRow.Hero) {
        actions.visibility=if(value.items.isEmpty())View.GONE else View.VISIBLE
        title.text=if(value.items.isEmpty())context.getString(R.string.catalog_loading)else title.text
        title.visibility=View.VISIBLE
        val previousId=row.items.getOrNull(selected)?.id
        // Keep focus on the same dot if a daily update reorders the seven films.
        val focusedDotId=(0 until dots.childCount).firstOrNull { dots.getChildAt(it).hasFocus() }
            ?.let { row.items.getOrNull(it)?.id }
        val changed=row.items.map{it.id}!=value.items.map{it.id}
        selected=CatalogHeroDailyPolicy.preservedIndex(previousId,value.items.map{it.id},selected)
        row=value
        if(changed||dots.childCount!=row.items.size){
            dots.removeAllViews()
            row.items.forEachIndexed {index,item->
                val button=FrameLayout(context).apply{
                    isFocusable=true;isFocusableInTouchMode=true;id=View.generateViewId();background=android.graphics.drawable.StateListDrawable().apply {
                        addState(intArrayOf(android.R.attr.state_focused),context.surface(14,R.color.surface_elevated,true))
                        addState(intArrayOf(),android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                    }
                    contentDescription=context.getString(R.string.catalog_next_featured,index+1,row.items.size)+": "+item.name
                    setOnClickListener{select(index)}
                    onFocusChangeListener=OnFocusChangeListener{v,has->if(has)focused(v)}
                    setOnKeyListener{_,key,event->if(event.action!=KeyEvent.ACTION_DOWN)false else when(key){
                        KeyEvent.KEYCODE_DPAD_DOWN->{down();true}
                        KeyEvent.KEYCODE_DPAD_UP->{up();true}
                        else->false
                    }}
                }
                button.addView(View(context).apply{background=context.surface(4,R.color.text_primary)},LayoutParams(context.dp(6),context.dp(6),Gravity.CENTER))
                dots.addView(button,LinearLayout.LayoutParams(context.dp(26),context.dp(40)))
            }
        }
        if(changed && focusedDotId!=null){
            val restored=CatalogHeroDailyPolicy.preservedIndex(
                focusedDotId,row.items.map{it.id},selected
            )
            dots.getChildAt(restored)?.requestFocus()
        }
        select(selected)
        timer?.cancel();timer=scope.launch{while(isActive){delay(12_000);if(isShown&&!hasFocus()&&row.items.size>1)select((selected+1)%row.items.size)}}
    }
    private fun select(index:Int){
        val item=row.items.getOrNull(index)?:return
        selected=index;title.text=item.name;title.visibility=View.VISIBLE
        images.load(art,item.backdropUrl?:item.posterUrl,hero=true)
        val logoUrl=row.logoUrls[item.id]
        logo.visibility=if(logoUrl==null)View.GONE else View.VISIBLE
        images.load(logo,logoUrl){loaded->title.visibility=if(loaded)View.INVISIBLE else View.VISIBLE}
        meta.text=listOfNotNull(item.rating?.let{"★ $it / 10"},item.year,item.genres?.take(2)?.joinToString(" · ")).joinToString("  ·  ")
        plot.text=item.description.orEmpty()
        primary.contentDescription=context.getString(R.string.catalog_play)+": "+item.name
        info.contentDescription=context.getString(R.string.catalog_info)+": "+item.name
        for(i in 0 until dots.childCount){
            val dot=(dots.getChildAt(i) as FrameLayout).getChildAt(0)
            dot.layoutParams=(dot.layoutParams as LayoutParams).apply{width=context.dp(if(i==index)18 else 6)}
            dot.alpha=if(i==index)1f else 0.45f
        }
    }
    fun primaryFocus():View=primary
    fun recycle(){timer?.cancel();images.clear(art);images.clear(logo)}
}
