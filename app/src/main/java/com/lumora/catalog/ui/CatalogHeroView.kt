package com.lumora.catalog.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import com.lumora.R
import com.lumora.catalog.CatalogHeroDailyPolicy
import com.lumora.model.Channel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Full-bleed feature above the shelves. It runs behind the top bar and ends early enough that
 * the first shelf's artwork is always on screen.
 *
 * LEFT on the first button and RIGHT on the last page through the featured titles; the marks on
 * the right only report position, so crossing the hero never costs one press per title.
 */
internal class CatalogHeroView(
    context: Context,
    private val images: CatalogImages,
    private val scope: CoroutineScope,
    private val open: (Channel) -> Unit,
    private val play: (Channel) -> Unit,
    private val focused: (View) -> Unit,
    private val down: () -> Unit,
    private val up: () -> Unit,
) : FrameLayout(context) {
    private fun artwork() = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    /** Two layers so the next backdrop replaces the current one only once it is decoded. */
    private var shown = artwork()
    private var incoming = artwork()
    private val title = context.label("", 34f, true).apply { maxLines = 2; ellipsize = TextUtils.TruncateAt.END }
    private val logo = ImageView(context).apply {
        scaleType = ImageView.ScaleType.FIT_START
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val identity = FrameLayout(context)
    private val meta = context.label("", 14f, true)
    private val plot = context.label("", 14f).apply {
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        setTextColor(context.color(R.color.text_secondary))
        setLineSpacing(context.dp(3).toFloat(), 1f)
    }
    private val marks = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    private var row = CatalogFeedRow.Hero(emptyList())
    private var selected = 0
    private var timer: Job? = null
    private val primary = context.control("") { row.items.getOrNull(selected)?.let(play) }
    private val info = context.control(context.getString(R.string.catalog_info)) { row.items.getOrNull(selected)?.let(open) }
    private val actions = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }

    init {
        addView(incoming, LayoutParams(-1, -1))
        addView(shown, LayoutParams(-1, -1))
        val canvas = context.color(R.color.canvas)
        fun canvas(alpha: Int) = (canvas and 0x00FFFFFF) or (alpha shl 24)
        fun scrim(orientation: GradientDrawable.Orientation, vararg colors: Int, params: LayoutParams) =
            addView(View(context).apply { background = GradientDrawable(orientation, colors) }, params)
        scrim(GradientDrawable.Orientation.LEFT_RIGHT, canvas(0xF0), canvas(0xB0), canvas(0x20), Color.TRANSPARENT,
            params = LayoutParams(context.dp(720), -1, Gravity.START))
        scrim(GradientDrawable.Orientation.TOP_BOTTOM, canvas(0xC8), Color.TRANSPARENT,
            params = LayoutParams(-1, context.dp(110), Gravity.TOP))
        scrim(GradientDrawable.Orientation.TOP_BOTTOM, Color.TRANSPARENT, canvas(0x90), canvas,
            params = LayoutParams(-1, context.dp(170), Gravity.BOTTOM))

        identity.addView(title, LayoutParams(-1, -2, Gravity.BOTTOM or Gravity.START))
        identity.addView(logo, LayoutParams(context.dp(300), context.dp(92), Gravity.BOTTOM or Gravity.START))
        val copy = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        copy.addView(identity, LinearLayout.LayoutParams(-1, context.dp(92)))
        copy.addView(meta, LinearLayout.LayoutParams(-1, -2).apply { topMargin = context.dp(14) })
        copy.addView(plot, LinearLayout.LayoutParams(-1, -2).apply { topMargin = context.dp(8) })
        actions.addView(primary, LinearLayout.LayoutParams(-2, context.dp(42)))
        actions.addView(info, LinearLayout.LayoutParams(-2, context.dp(42)).apply { leftMargin = context.dp(10) })
        copy.addView(actions, LinearLayout.LayoutParams(-2, -2).apply { topMargin = context.dp(18) })
        addView(copy, LayoutParams(context.dp(440), -2, Gravity.BOTTOM or Gravity.START).apply {
            leftMargin = context.dp(32)
            bottomMargin = context.dp(16)
        })
        addView(marks, LayoutParams(-2, context.dp(4), Gravity.END or Gravity.BOTTOM).apply {
            rightMargin = context.dp(32)
            bottomMargin = context.dp(35)
        })
        for (button in listOf(primary, info)) {
            button.onFocusChangeListener = OnFocusChangeListener { view, has -> if (has) focused(view) }
            button.setOnKeyListener { _, key, event ->
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                when (key) {
                    KeyEvent.KEYCODE_DPAD_DOWN -> { down(); true }
                    KeyEvent.KEYCODE_DPAD_UP -> { up(); true }
                    KeyEvent.KEYCODE_DPAD_LEFT -> button === primary && page(-1)
                    KeyEvent.KEYCODE_DPAD_RIGHT -> button === info && page(1)
                    else -> false
                }
            }
        }
        layoutParams = RecyclerView.LayoutParams(-1, context.dp(364))
    }

    fun bind(value: CatalogFeedRow.Hero) {
        val previousId = row.items.getOrNull(selected)?.id
        selected = CatalogHeroDailyPolicy.preservedIndex(previousId, value.items.map { it.id }, selected)
        row = value
        val ready = value.items.isNotEmpty()
        actions.visibility = if (ready) View.VISIBLE else View.INVISIBLE
        if (!ready) {
            title.text = context.getString(R.string.catalog_loading)
            title.textSize = 20f
            title.visibility = View.VISIBLE
            // This view may still hold the title of the section just left.
            for (picture in listOf(shown, incoming, logo)) images.clear(picture)
            logo.visibility = View.GONE
            meta.visibility = View.GONE
            plot.visibility = View.GONE
        }
        if (marks.childCount != value.items.size) {
            marks.removeAllViews()
            repeat(value.items.size) {
                marks.addView(View(context).apply { background = context.surface(2, R.color.text_primary) },
                    LinearLayout.LayoutParams(context.dp(14), context.dp(3)).apply { leftMargin = context.dp(5) })
            }
        }
        select(selected)
        timer?.cancel()
        timer = scope.launch {
            while (isActive) {
                delay(ROTATION_MS)
                if (isShown && !hasFocus() && row.items.size > 1) select((selected + 1) % row.items.size)
            }
        }
    }

    private fun page(direction: Int): Boolean {
        val size = row.items.size
        if (size > 1) select((selected + direction + size) % size)
        return true
    }

    private fun select(index: Int) {
        val item = row.items.getOrNull(index) ?: return
        selected = index
        title.text = item.name
        title.textSize = 34f
        showBackdrop(item.backdropUrl ?: item.posterUrl)
        val logoUrl = row.logoUrls[item.id]
        title.visibility = View.VISIBLE
        logo.visibility = if (logoUrl == null) View.GONE else View.VISIBLE
        images.load(logo, logoUrl) { loaded -> title.visibility = if (loaded) View.INVISIBLE else View.VISIBLE }
        meta.text = listOfNotNull(item.year, item.genres?.take(2)?.joinToString(", "), item.rating?.let { "★ $it" })
            .filter { it.isNotBlank() }.joinToString("   ")
        meta.visibility = if (meta.text.isBlank()) View.GONE else View.VISIBLE
        plot.text = item.description.orEmpty()
        plot.visibility = if (plot.text.isBlank()) View.GONE else View.VISIBLE
        // "Play" is a promise: it appears only when this title already has something to open.
        primary.text = context.getString(if (item.url.isNotBlank()) R.string.catalog_play else R.string.catalog_find_sources)
        primary.contentDescription = "${primary.text}: ${item.name}"
        info.contentDescription = context.getString(R.string.catalog_info) + ": " + item.name
        for (i in 0 until marks.childCount) marks.getChildAt(i).alpha = if (i == index) 1f else 0.3f
        marks.contentDescription = context.getString(R.string.catalog_next_featured, index + 1, row.items.size)
    }

    private fun showBackdrop(url: String?) {
        if (shown.tag == url && shown.drawable != null) {
            images.clear(incoming)
            return
        }
        val target = incoming
        images.load(target, url, hero = true) { loaded ->
            if (!loaded || target !== incoming) return@load
            val old = shown
            shown = target
            incoming = old
            // The decoded layer moves above the old one, under the scrims, and fades in.
            removeView(shown)
            addView(shown, 1, LayoutParams(-1, -1))
            shown.alpha = 0f
            shown.animate().alpha(1f).setDuration(FADE_MS).withEndAction {
                if (old === incoming && shown === target) images.clear(old)
            }.start()
        }
    }

    fun primaryFocus(): View = primary

    fun recycle() {
        timer?.cancel()
        images.clear(shown)
        images.clear(incoming)
        images.clear(logo)
    }

    private companion object {
        const val ROTATION_MS = 12_000L
        const val FADE_MS = 220L
    }
}
