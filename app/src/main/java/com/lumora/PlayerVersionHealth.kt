package com.lumora

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckedTextView
import androidx.appcompat.app.AlertDialog
import com.lumora.model.Channel
import com.lumora.model.playbackSourceIdentity
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * The in-player Versions menus use exactly the same evidence as Find Sources:
 * green = recent real playback, red = confirmed failure, yellow =
 * unverified. Never infer green from the mere presence of a URL or source title.
 */
internal data class VersionHealthEntry(
    val label: String,
    val source: FoundSource? = null,
    val channel: Channel? = null,
)

/** Add-ons write a small poster of emoji and line breaks; a list row needs one readable line. */
internal fun versionRowLabel(raw: String): String = raw.lines()
    .map { line ->
        line.filterNot { Character.isSurrogate(it) || it == '\uFE0F' || it == '\u200D' ||
            Character.getType(it) == Character.OTHER_SYMBOL.toInt() }
            .replace(Regex("\\s+"), " ").trim(' ', '|', '·')
    }
    .filter { it.isNotBlank() }
    .joinToString("  ·  ")

internal fun MainActivity.showHealthVersionDialog(
    title: String,
    entries: List<VersionHealthEntry>,
    checkedIndex: Int,
    onPick: (Int) -> Unit,
) {
    val health = StreamSourceHealth(this)
    val density = resources.displayMetrics.density
    val dotSize = (12 * density).toInt().coerceAtLeast(12)
    val dotGap = (13 * density).toInt().coerceAtLeast(12)
    val labels = entries.map { versionRowLabel(it.label) }
    fun status(entry: VersionHealthEntry): String? = when {
        entry.source != null -> health.status(entry.source)
        entry.channel != null -> health.channelStatus(entry.channel)
        else -> null // "Find and Play" and grouped torrent menu are actions, not streams.
    }
    val adapter = object : ArrayAdapter<String>(
        this, R.layout.lumora_dialog_single_choice, labels,
    ) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val row = super.getView(position, convertView, parent) as CheckedTextView
            row.maxLines = 2
            row.ellipsize = android.text.TextUtils.TruncateAt.END
            val state = status(entries[position])
            val circle = state?.let {
                val fill = when (it) {
                    "\uD83D\uDD34" -> Color.rgb(225, 66, 75)
                    "\uD83D\uDFE2" -> Color.rgb(53, 204, 108)
                    else -> Color.rgb(244, 192, 55)
                }
                GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(fill)
                    setSize(dotSize, dotSize)
                    setBounds(0, 0, dotSize, dotSize)
                }
            }
            row.setCompoundDrawables(circle, null, null, null)
            row.compoundDrawablePadding = if (circle == null) 0 else dotGap
            row.contentDescription = when (state) {
                "\uD83D\uDD34" -> "Offline, " + entries[position].label
                "\uD83D\uDFE2" -> "Verificado, " + entries[position].label
                "\uD83D\uDFE1" -> "Não verificado, " + entries[position].label
                else -> entries[position].label
            }
            return row
        }
    }
    val dialog = AlertDialog.Builder(this)
        .setTitle(title)
        .setSingleChoiceItems(adapter, checkedIndex) { whichDialog, which ->
            versionPickerFailureReason = null
            whichDialog.dismiss()
            onPick(which)
        }
        .setNegativeButton(getString(R.string.cancel), null)
        .create()
    mainHandler.removeCallbacks(hideControlsRunnable)
    val probeJobs = mutableListOf<kotlinx.coroutines.Job>()
    dialog.setOnDismissListener { probeJobs.forEach { it.cancel() }; if (isPlayerVisible) {
        // Leaving the list without choosing must not strand the viewer on a dead black player.
        val failure = versionPickerFailureReason
        versionPickerFailureReason = null
        if (failure != null) showPlaybackFailureChoices(failure) else showControls()
    } }
    dialog.show()

    // Small bounded asynchronous checks: the menu is always immediately usable.
    // A verified player error stays red even if a later HTTP probe returns data.
    val session = nowPlayingChannel?.playbackSourceIdentity()
    val slots = Semaphore(3)
    val seen = HashSet<String>()
    entries.forEach { entry ->
        val source = entry.source
        val channel = entry.channel
        val unique = when {
            source != null -> "source:" + source.key()
            channel != null -> "channel:" + health.channelKey(channel)
            else -> return@forEach
        }
        if (!seen.add(unique) || seen.size > 8) return@forEach
        val needs = if (source != null) {
            !source.isTorrent && health.needsProbe(source)
        } else {
            channel != null && health.channelNeedsProbe(channel)
        }
        if (!needs) return@forEach
        probeJobs += scope.launch {
            slots.withPermit {
                if (!dialog.isShowing) return@withPermit
                val result = if (source != null) StreamSourceProbe.check(source)
                    else StreamSourceProbe.checkChannel(channel!!)
                if (!dialog.isShowing || nowPlayingChannel?.playbackSourceIdentity() != session) {
                    return@withPermit
                }
                when (result) {
                    StreamSourceProbe.Result.AVAILABLE -> if (source != null)
                        health.preflightPassed(source) else health.channelPreflightPassed(channel!!)
                    StreamSourceProbe.Result.UNAVAILABLE -> if (source != null)
                        health.preflightFailed(source) else health.channelPreflightFailed(channel!!)
                    StreamSourceProbe.Result.UNKNOWN -> Unit
                }
                adapter.notifyDataSetChanged()
            }
        }
    }
    mainHandler.postDelayed({
        if (dialog.isShowing && nowPlayingChannel?.playbackSourceIdentity() == session) {
            adapter.notifyDataSetChanged()
        }
    }, 2_800L)
}
