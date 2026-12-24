package com.lumora.adapter

import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lumora.R
import com.lumora.model.Channel
import com.lumora.model.playbackSourceIdentity
import com.lumora.util.PosterLoader
import com.lumora.util.resetFocusTransform
import com.lumora.util.stopRowAnimations
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** True only once the focused tile is already on the bottom row. */
internal fun isLastLiveGridRow(index: Int, columns: Int, count: Int): Boolean =
    count > 0 && index >= 0 && columns > 0 && index / columns >= (count - 1) / columns

/**
 * Full-width, vertically scrolling Live category grid. Header takes the first adapter
 * position and spans every column; channels keep their 16:9 logo cards from the shelves.
 * RecyclerView only binds visible cards, even for categories containing thousands.
 */
class LiveChannelGridAdapter(
    private val onPlay: (Channel) -> Unit,
    private val onActions: (Channel) -> Unit,
    private val isFavourite: (Channel) -> Boolean,
    private val onFocused: (Channel) -> Unit,
    private val onTop: () -> Unit,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object {
        const val HEADER = 1
        const val CHANNEL = 2
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    var spanCount: Int = 5
        private set
    private var categoryTitle = ""
    private var channels: List<Channel> = emptyList()

    val channelCount: Int get() = channels.size
    fun itemAt(position: Int): Channel? = channels.getOrNull(position - 1)

    fun show(title: String, items: List<Channel>, columns: Int) {
        categoryTitle = title
        channels = items
        spanCount = columns.coerceAtLeast(1)
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = channels.size + 1
    override fun getItemViewType(position: Int): Int = if (position == 0) HEADER else CHANNEL

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        super.onAttachedToRecyclerView(recyclerView)
        recyclerView.stopRowAnimations()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val context = parent.context
        val dp = context.resources.displayMetrics.density
        if (viewType == HEADER) {
            val heading = TextView(context).apply {
                isFocusable = false
                isClickable = false
                setTextColor(context.getColor(R.color.text_primary))
                textSize = 20f
                typeface = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.inter_semibold)
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding((7 * dp).toInt(), 0, 0, 0)
                layoutParams = RecyclerView.LayoutParams(-1, (48 * dp).toInt())
            }
            return HeaderHolder(heading)
        }
        val view = LayoutInflater.from(context).inflate(R.layout.item_shelf_channel, parent, false)
        val margin = (7 * dp).toInt()
        view.layoutParams = RecyclerView.LayoutParams(-1, -2).apply {
            setMargins(margin, margin, margin, (14 * dp).toInt())
        }
        return ChannelHolder(view)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is HeaderHolder -> holder.label.text = holder.label.context.getString(
                R.string.live_category_grid_count, categoryTitle, channels.size
            )
            is ChannelHolder -> itemAt(position)?.let(holder::bind)
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is ChannelHolder) holder.clear()
        super.onViewRecycled(holder)
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        scope.coroutineContext.cancelChildren()
    }

    private class HeaderHolder(val label: TextView) : RecyclerView.ViewHolder(label)

    private inner class ChannelHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val logo: ImageView = view.findViewById(R.id.itemPoster)
        private val label: TextView = view.findViewById(R.id.itemTitle)
        private val star: TextView = view.findViewById(R.id.itemFavourite)
        private val fallbackName: TextView? = view.findViewById(R.id.itemLogoFallback)
        private var bound: Channel? = null
        private var loadJob: Job? = null

        init {
            view.setOnClickListener { bound?.let(onPlay) }
            view.setOnLongClickListener { bound?.let(onActions); true }
            view.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) bound?.let(onFocused) }
            view.setOnKeyListener { _, key, event ->
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                val position = bindingAdapterPosition
                if (position <= 0) return@setOnKeyListener false
                val index = position - 1
                when (key) {
                    KeyEvent.KEYCODE_DPAD_UP -> if (index < spanCount) {
                        onTop()
                        true
                    } else false
                    // Only stop on the actual last row. A shorter final row may
                    // still contain cells to the left of the current column.
                    KeyEvent.KEYCODE_DPAD_DOWN -> isLastLiveGridRow(index, spanCount, channels.size)
                    KeyEvent.KEYCODE_DPAD_LEFT -> index % spanCount == 0
                    KeyEvent.KEYCODE_DPAD_RIGHT ->
                        index % spanCount == spanCount - 1 || index == channels.lastIndex
                    else -> false
                }
            }
        }

        fun bind(channel: Channel) {
            clear()
            bound = channel
            itemView.resetFocusTransform()
            itemView.tag = channel.playbackSourceIdentity()
            itemView.contentDescription = channel.name
            label.text = com.lumora.util.LiveLabels.channel(channel.name)
            star.visibility = if (isFavourite(channel)) View.VISIBLE else View.GONE
            val padding = (14 * itemView.resources.displayMetrics.density).toInt()
            logo.scaleType = ImageView.ScaleType.FIT_CENTER
            logo.setPadding(padding, padding, padding, padding)
            showChannelPlate(logo, fallbackName, channel, null)
            val url = channel.logoUrl ?: channel.posterUrl
            if (url.isNullOrBlank()) return
            PosterLoader.getCached(url)?.let { showChannelPlate(logo, fallbackName, channel, it); return }
            loadJob = scope.launch {
                delay(PosterLoader.LOAD_DEBOUNCE_MS)
                val image = PosterLoader.fetch(url)
                if (image != null && bound === channel) showChannelPlate(logo, fallbackName, channel, image)
            }
        }

        fun clear() {
            loadJob?.cancel()
            loadJob = null
            bound = null
        }
    }
}
