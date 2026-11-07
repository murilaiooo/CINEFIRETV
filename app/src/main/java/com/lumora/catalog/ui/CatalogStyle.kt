package com.lumora.catalog.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.lumora.R

internal fun Context.dp(value:Int)=(value*resources.displayMetrics.density).toInt()
internal fun Context.color(id:Int)=ContextCompat.getColor(this,id)
internal fun Context.surface(radius:Int=8,fill:Int=R.color.surface,focused:Boolean=false)=GradientDrawable().apply {
    cornerRadius=dp(radius).toFloat();setColor(color(fill));if(focused)setStroke(dp(2),color(R.color.focus))
}
internal fun Context.focusBackground(radius:Int=8,fill:Int=R.color.surface)=StateListDrawable().apply {
    addState(intArrayOf(android.R.attr.state_focused),surface(radius,if(fill==R.color.primary)R.color.primary else R.color.surface_elevated,true))
    addState(intArrayOf(android.R.attr.state_selected),surface(radius,if(fill==R.color.primary)R.color.primary else R.color.surface_elevated))
    addState(intArrayOf(),surface(radius,fill))
}
internal fun Context.label(text:String,size:Float=16f,bold:Boolean=false)=TextView(this).apply {
    this.text=text;textSize=size;setTextColor(color(R.color.text_primary))
    typeface=ResourcesCompat.getFont(context,if(bold) R.font.inter_semibold else R.font.inter_regular)?:Typeface.DEFAULT
    includeFontPadding=false
}
internal fun Context.control(text:String,action:()->Unit)=label(text,14f,true).apply {
    id=View.generateViewId();isFocusable=true;isFocusableInTouchMode=true;isClickable=true
    background=focusBackground(22);gravity=Gravity.CENTER;setPadding(dp(16),0,dp(16),0)
    setOnClickListener{action()}
}
