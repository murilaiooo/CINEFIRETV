package com.lumora.catalog.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import com.lumora.R

/**
 * Single shared top navigation for catalog Home/Movies/Series and Live TV.
 * The same construction, dimensions, selection indicator and D-pad rules
 * apply to every main TV browsing section.
 */
internal class CatalogTopBar(
    context: Context,
    private val actions: Actions,
    private val onDown: () -> Unit,
) : FrameLayout(context) {
    internal data class Actions(
        val home: () -> Unit,
        val live: () -> Unit,
        val sports: () -> Unit,
        val movies: () -> Unit,
        val series: () -> Unit,
        val search: () -> Unit,
        val settings: () -> Unit,
    )

    val navButtons = ArrayList<View>()

    init {
        isFocusable = false
        clipChildren = false
        clipToPadding = false

        val brand = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        brand.addView(
            ImageView(context).apply {
                setImageResource(R.drawable.ic_toolbar_brand)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            },
            LinearLayout.LayoutParams(context.dp(26), context.dp(26)),
        )
        brand.addView(
            context.label("CINEFIRETV", 15f, true).apply { letterSpacing = 0.04f },
            LinearLayout.LayoutParams(-2, -2).apply { leftMargin = context.dp(10) },
        )
        addView(brand, LayoutParams(-2, context.dp(40), Gravity.TOP or Gravity.START).apply {
            leftMargin = context.dp(32)
            topMargin = context.dp(18)
        })

        val nav = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val tools = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        fun attach(group: LinearLayout, button: View, width: Int) {
            button.tag = "catalog-navigation"
            button.setOnKeyListener { _, code, event ->
                if (event.action != KeyEvent.ACTION_DOWN) false else when (code) {
                    KeyEvent.KEYCODE_DPAD_DOWN -> { onDown(); true }
                    // There is no focusable content above the top navigation.
                    // Letting UP fall through can jump sideways to Home.
                    KeyEvent.KEYCODE_DPAD_UP -> true
                    else -> false
                }
            }
            group.addView(button, LinearLayout.LayoutParams(width, context.dp(40)).apply { rightMargin = context.dp(4) })
            navButtons += button
        }

        fun tab(label: Int, action: () -> Unit) {
            val button = context.control(context.getString(label), action).apply {
                contentDescription = context.getString(label)
                textSize = 15f
                setPadding(context.dp(14), 0, context.dp(14), 0)
                setTextColor(androidx.core.content.ContextCompat.getColorStateList(context, R.color.nav_text))
                background = tabBackground()
            }
            attach(nav, button, -2)
        }

        fun icon(drawable: Int, label: Int, action: () -> Unit) {
            val button = ImageButton(context).apply {
                id = View.generateViewId()
                setImageResource(drawable)
                imageTintList = androidx.core.content.ContextCompat.getColorStateList(context, R.color.nav_text)
                contentDescription = context.getString(label)
                background = tabBackground()
                scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(context.dp(10), context.dp(10), context.dp(10), context.dp(10))
                isFocusable = true
                isFocusableInTouchMode = true
                setOnClickListener { action() }
            }
            attach(tools, button, context.dp(44))
        }

        tab(R.string.catalog_home, actions.home)
        tab(R.string.catalog_live, actions.live)
        tab(R.string.catalog_movies, actions.movies)
        tab(R.string.catalog_series, actions.series)
        tab(R.string.tab_sports, actions.sports)
        icon(R.drawable.ic_search, R.string.catalog_search, actions.search)
        icon(R.drawable.ic_settings, R.string.catalog_settings, actions.settings)

        addView(nav, LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply {
            leftMargin = context.dp(196)
            topMargin = context.dp(18)
        })
        addView(tools, LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply {
            rightMargin = context.dp(28)
            topMargin = context.dp(18)
        })

        relinkFocus()
    }

    /** Resting tabs are plain text; the current section carries a short underline. */
    private fun tabBackground() = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_focused), context.surface(8, R.color.focus))
        val underline = GradientDrawable().apply {
            cornerRadius = context.dp(2).toFloat()
            setColor(context.color(R.color.primary))
        }
        addState(intArrayOf(android.R.attr.state_selected), LayerDrawable(arrayOf(underline)).apply {
            setLayerGravity(0, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
            setLayerSize(0, context.dp(20), context.dp(3))
        })
        addState(intArrayOf(), android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
    }

    /** Transparent over the hero, opaque once content scrolls beneath the destinations. */
    fun setBackdrop(opacity: Float) {
        val canvas = context.color(R.color.canvas)
        setBackgroundColor((canvas and 0x00FFFFFF) or ((opacity.coerceIn(0f, 1f) * 255).toInt() shl 24))
    }

    /** LEFT/RIGHT links over the visible buttons only: a link to a GONE view eats the press. */
    private fun relinkFocus() {
        val visible = navButtons.filter { it.visibility == View.VISIBLE }
        visible.forEachIndexed { i, view ->
            view.nextFocusLeftId = visible[(i - 1).coerceAtLeast(0)].id
            view.nextFocusRightId = visible[(i + 1).coerceAtMost(visible.lastIndex)].id
        }
    }

    /** Sports shares the visibility rule of the original navigation bar. */
    fun setSportsAvailable(available: Boolean) {
        val button = navButtons.getOrNull(SPORTS) ?: return
        val visibility = if (available) View.VISIBLE else View.GONE
        if (button.visibility == visibility) return
        button.visibility = visibility
        relinkFocus()
    }

    /** The original Live TV selector contains Live TV, Multiview and Catch Up.
     * Keep it one tab, with a visible chevron to advertise its D-pad menu. */
    fun setLiveMenuAvailable(available: Boolean) {
        liveMenuAvailable = available
        showLiveMenuHint()
    }

    private var liveMenuAvailable = false

    /** Only on the Live screen, where the menu opens: elsewhere the arrow made the whole bar
     *  shift sideways from one screen to the next. */
    private fun showLiveMenuHint() {
        val available = liveMenuAvailable && navButtons.getOrNull(LIVE)?.isSelected == true
        (navButtons.getOrNull(LIVE) as? android.widget.TextView)?.apply {
            val title = context.getString(R.string.catalog_live)
            text = title
            val hint = if (available) androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_chevron_down)?.mutate() else null
            hint?.setTintList(androidx.core.content.ContextCompat.getColorStateList(context, R.color.nav_text))
            compoundDrawablePadding = context.dp(2)
            setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, hint, null)
            contentDescription = if (available) "$title, ${context.getString(R.string.mv_multiview)}" else title
        }
    }

    fun select(index: Int) {
        navButtons.forEachIndexed { i, view -> view.isSelected = i == index }
        showLiveMenuHint()
    }

    fun focus(index: Int) {
        val target = navButtons[index.coerceIn(navButtons.indices)]
        if (target.visibility == View.VISIBLE) target.requestFocus() else navButtons[LIVE].requestFocus()
    }

    companion object {
        /** Positions in [navButtons], in the same order as the TV startup navigation. */
        const val HOME = 0
        const val LIVE = 1
        const val MOVIES = 2
        const val SERIES = 3
        const val SPORTS = 4
        const val SEARCH = 5
        const val SETTINGS = 6
    }
}
