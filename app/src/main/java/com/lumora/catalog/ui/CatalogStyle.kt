package com.lumora.catalog.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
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
/** Controls invert when focused: a solid light fill with dark text reads from the sofa without
 *  outlines, and leaves exactly one bright control on screen. */
internal fun Context.focusBackground(radius:Int=8,fill:Int=R.color.control_rest)=StateListDrawable().apply {
    addState(intArrayOf(android.R.attr.state_focused),surface(radius,R.color.focus))
    addState(intArrayOf(android.R.attr.state_selected),surface(radius,R.color.primary_surface))
    addState(intArrayOf(),surface(radius,fill))
}
internal fun Context.controlText():ColorStateList=ContextCompat.getColorStateList(this,R.color.control_text)!!
/** Artwork keeps its own colours; focus is a ring on its edge, never a box around the card. */
internal fun Context.artworkRing(radius:Int)=StateListDrawable().apply {
    addState(intArrayOf(android.R.attr.state_focused),GradientDrawable().apply{
        cornerRadius=dp(radius).toFloat();setColor(Color.TRANSPARENT);setStroke(dp(3),color(R.color.focus))})
    addState(intArrayOf(),android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
}
internal fun Context.label(text:String,size:Float=16f,bold:Boolean=false)=TextView(this).apply {
    this.text=text;textSize=size;setTextColor(color(R.color.text_primary))
    typeface=ResourcesCompat.getFont(context,if(bold) R.font.inter_semibold else R.font.inter_regular)?:Typeface.DEFAULT
    includeFontPadding=false
}
internal fun Context.control(text:String,action:()->Unit)=label(text,14f,true).apply {
    id=View.generateViewId();isFocusable=true;isFocusableInTouchMode=true;isClickable=true
    background=focusBackground(8);setTextColor(controlText());gravity=Gravity.CENTER;setPadding(dp(16),0,dp(16),0)
    setOnClickListener{action()}
}
