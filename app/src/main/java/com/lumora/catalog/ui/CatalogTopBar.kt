package com.lumora.catalog.ui

import android.content.Context
import android.content.res.ColorStateList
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
        val more: () -> Unit,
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
            LinearLayout.LayoutParams(context.dp(30), context.dp(30)),
        )
        brand.addView(
            context.label("CINEFIRETV", 17f, true),
            LinearLayout.LayoutParams(-2, -2).apply { leftMargin = context.dp(10) },
        )
        addView(brand, LayoutParams(-2, context.dp(48), Gravity.TOP or Gravity.START).apply {
            leftMargin = context.dp(32)
            topMargin = context.dp(16)
        })

        val nav = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = context.surface(26, R.color.surface)
            setPadding(context.dp(4), context.dp(4), context.dp(4), context.dp(4))
        }

        fun attach(button: View, width: Int) {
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
            nav.addView(button, LinearLayout.LayoutParams(width, context.dp(42)))
            navButtons += button
        }

        fun tab(label: Int, action: () -> Unit) {
            val button = context.control(context.getString(label), action).apply {
                contentDescription = context.getString(label)
            }
            attach(button, -2)
        }

        fun icon(drawable: Int, label: Int, action: () -> Unit) {
            val button = ImageButton(context).apply {
                id = View.generateViewId()
                setImageResource(drawable)
                imageTintList = ColorStateList.valueOf(context.color(R.color.text_primary))
                contentDescription = context.getString(label)
                background = context.focusBackground(22)
                setPadding(context.dp(12), context.dp(12), context.dp(12), context.dp(12))
                isFocusable = true
                isFocusableInTouchMode = true
                setOnClickListener { action() }
            }
            attach(button, context.dp(44))
        }

        tab(R.string.catalog_home, actions.home)
        tab(R.string.catalog_live, actions.live)
        tab(R.string.nav_sports, actions.sports)
        tab(R.string.catalog_movies, actions.movies)
        tab(R.string.catalog_series, actions.series)
        icon(R.drawable.ic_search, R.string.catalog_search, actions.search)
        icon(R.drawable.ic_settings, R.string.catalog_settings, actions.settings)
        tab(R.string.catalog_more, actions.more)

        addView(nav, LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply {
            rightMargin = context.dp(32)
            topMargin = context.dp(16)
        })

        relinkFocus()
    }

    /** LEFT/RIGHT links over the visible buttons only: a link to a GONE view eats the press. */
    private fun relinkFocus() {
        val visible = navButtons.filter { it.visibility == View.VISIBLE }
        visible.forEachIndexed { i, view ->
            view.nextFocusLeftId = visible[(i - 1).coerceAtLeast(0)].id
            view.nextFocusRightId = visible[(i + 1).coerceAtMost(visible.lastIndex)].id
        }
    }

    /** Sports sits right after Live TV, but only when a live IPTV lineup backs it and the
     *  user has not hidden it in Settings (the same gate as the legacy tab). */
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
        (navButtons.getOrNull(LIVE) as? android.widget.TextView)?.apply {
            val title = context.getString(R.string.catalog_live)
            text = if (available) "$title ▾" else title
            contentDescription = if (available) "$title, ${context.getString(R.string.mv_multiview)}" else title
        }
    }

    fun select(index: Int) {
        navButtons.forEachIndexed { i, view -> view.isSelected = i == index }
    }

    fun focus(index: Int) {
        val target = navButtons[index.coerceIn(navButtons.indices)]
        if (target.visibility == View.VISIBLE) target.requestFocus() else navButtons[LIVE].requestFocus()
    }

    companion object {
        /** Positions in [navButtons]. Sports follows Live TV (see setSportsAvailable). */
        const val HOME = 0
        const val LIVE = 1
        const val SPORTS = 2
        const val MOVIES = 3
        const val SERIES = 4
        const val SEARCH = 5
        const val SETTINGS = 6
        const val MORE = 7
    }
}
