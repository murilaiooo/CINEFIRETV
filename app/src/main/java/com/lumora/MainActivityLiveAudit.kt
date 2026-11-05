package com.lumora

import android.util.Log
import com.lumora.data.LiveChannelHideStore
import com.lumora.model.Channel
import java.io.File

/**
 * Local emulator QA handoff, enabled only in debug builds.
 *
 * ADB can place audit-hide-exact-names.txt in this app's external files directory.
 * Each nonblank line is the exact display name of a channel that had no image after
 * 10 seconds in the emulator. Only a unique provider-scoped LIVE stream is hidden.
 * Ambiguous or unavailable entries stay pending for review, never blanket-hidden.
 */
internal fun MainActivity.applyLocalLiveAuditHides(channels: List<Channel>) {
    if (!BuildConfig.DEBUG) return
    val dir = getExternalFilesDir(null) ?: return
    val request = File(dir, "audit-hide-exact-names.txt")
    if (!request.isFile) return

    synchronized(LiveChannelHideStore) {
        val names = runCatching {
            request.readLines().map { it.trim() }.filter { it.isNotBlank() }.distinct()
        }.getOrElse { return }
        if (names.isEmpty()) return
        val matches = names.mapNotNull { name ->
            LiveChannelHideStore.uniqueMatchByName(channels, name)?.let { name to it }
        }
        if (matches.isEmpty()) return

        val applied = matches.map { it.first }.toSet()
        LiveChannelHideStore.hideMany(prefs, matches.map { it.second })
        File(dir, "audit-hide-applied-names.txt").appendText(matches.joinToString("") { it.first + "\n" })
        val unresolved = names.filterNot { it in applied }
        if (unresolved.isEmpty()) {
            request.delete()
        } else {
            request.writeText(unresolved.joinToString("\n", postfix = "\n"))
        }
        Log.i("CineFireLiveAudit", "Hidden ${matches.size} individual LIVE streams; pending ${unresolved.size}")
    }
}
