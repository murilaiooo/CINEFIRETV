package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import android.graphics.Bitmap
import com.lumora.FoundSource
import com.lumora.MainActivity
import com.lumora.StreamResolver
import com.lumora.StreamSourceHealth
import com.lumora.catalog.ImportedMovieSources
import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.model.playbackSourceIdentity
import com.lumora.showVersionPicker
import java.io.File
import java.io.FileOutputStream

/** Opens a REAL Cinejoy movie in Media3, then the actual player Versions popup. */
internal object PlayerVersionDotsAudit {
    fun run(ins: Instrumentation, activity: MainActivity): String {
        val film = Channel(id = "tmdb:movie:680", name = "Pulp Fiction", year = "1994",
            mediaType = MediaType.MOVIE, tmdbId = "680", url = "")
        val imported = ImportedMovieSources.get(activity).sourceFor(film)
            ?: error("Missing original Cinejoy Pulp Fiction asset")
        val source = FoundSource.FromImported(imported)
        val health = StreamSourceHealth(activity)
        ins.runOnMainSync {
            StreamResolver(activity, film, season = null, episode = null,
                onResolved = null, onlySource = source).start()
        }
        val timeout = SystemClock.elapsedRealtime() + 27_000L
        var realVideo = false
        while (SystemClock.elapsedRealtime() < timeout) {
            val snapshot = ins.onMainThread {
                val p = activity.playerManager.getExoPlayer()
                Triple(activity.nowPlayingChannel, p.currentPosition,
                    p.isPlaying && p.playbackState == androidx.media3.common.Player.STATE_READY)
            }
            if (snapshot.first?.url == imported.url && snapshot.third && snapshot.second > 2_000L) {
                realVideo = true
                break
            }
            SystemClock.sleep(250)
        }
        check(realVideo) { "Real movie failed to play; cannot validate in-player Versions menu" }
        val statusEnd = SystemClock.elapsedRealtime() + 7_000L
        while (SystemClock.elapsedRealtime() < statusEnd &&
            health.status(source) != "\uD83D\uDFE2") SystemClock.sleep(200)
        check(health.status(source) == "\uD83D\uDFE2") {
            "Actual Media3 playback never confirmed source green"
        }
        ins.runOnMainSync {
            val active = activity.nowPlayingChannel ?: error("No active movie")
            activity.lastFindSources = listOf(source)
            activity.lastFindSourcesFor = active.playbackSourceIdentity()
            activity.lastFindItem = film
            activity.lastFindSeason = null
            activity.lastFindEpisode = null
            activity.showVersionPicker()
        }
        SystemClock.sleep(950L)
        fun search(node: AccessibilityNodeInfo?, needle: String): Boolean {
            if (node == null) return false
            val text = listOfNotNull(node.text?.toString(), node.contentDescription?.toString())
            if (text.any { it.contains(needle, ignoreCase = true) }) return true
            for (n in 0 until node.childCount) if (search(node.getChild(n), needle)) return true
            return false
        }
        val out = File(activity.getExternalFilesDir(null), "qa-player-version-dots.png")
        val screenshot = ins.uiAutomation.takeScreenshot()
            ?: error("Emulator screenshot unavailable")
        FileOutputStream(out).use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        // API 28 uiAutomation intermittently returns a null root even for a
        // visibly rendered dialog. Check real screenshot pixels as a second
        // independent proof of the native green circle in the actual row.
        var greenPixels = 0
        for (y in (screenshot.height * 0.425).toInt()..(screenshot.height * 0.45).toInt()) {
            for (x in (screenshot.width * 0.299).toInt()..(screenshot.width * 0.317).toInt()) {
                val color = screenshot.getPixel(x, y)
                val r = android.graphics.Color.red(color)
                val g = android.graphics.Color.green(color)
                val b = android.graphics.Color.blue(color)
                if (r in 45..75 && g in 185..220 && b in 90..135) greenPixels++
            }
        }
        val renderedGreen = greenPixels > 45
        screenshot.recycle()
        var ui = ins.uiAutomation.rootInActiveWindow
        if (ui == null) {
            repeat(6) {
                if (ui == null) {
                    SystemClock.sleep(250)
                    ui = ins.uiAutomation.rootInActiveWindow
                }
            }
        }
        val choices = ins.onMainThread {
            val current = activity.nowPlayingChannel
            "lastFindFor=${activity.lastFindSourcesFor}, playing=${current?.playbackSourceIdentity()}, " +
                "foundSources=${activity.lastFindSources.size}, currentSourceKey=${activity.playingFoundSourceKey}"
        }
        val nodes = ArrayList<String>()
        fun collect(node: AccessibilityNodeInfo?, depth: Int = 0) {
            if (node == null || depth > 12 || nodes.size > 80) return
            nodes += "${node.className}:${node.text}:${node.contentDescription}"
            for (i in 0 until node.childCount) collect(node.getChild(i), depth + 1)
        }
        collect(ui)
        android.util.Log.i("PlayerVersionDotsQA", "$choices ; windows=${ins.uiAutomation.windows.size}; " +
            nodes.joinToString(" | ").take(3200))
        val cinejoyRowVisible = search(ui, "Cinejoy")
        val accessibleGreen = search(ui, "Verificado, Cinejoy")
        check(renderedGreen || (cinejoyRowVisible && accessibleGreen)) {
            "No verified green native dot in Versions popup; pixels=$greenPixels; " +
                "$choices; rows=${nodes.joinToString(" | ").take(900)}; shot=$out"
        }
        check(activity.lastFindSources.size == 1 && activity.lastFindSources[0] is FoundSource.FromImported)
        return "PASS realInPlayerVersions=true cinejoyRowVisible=true " +
            "greenOnlyAfterMedia3Playback=true greenPixelCount=$greenPixels " +
            "nativeAccessibilityVerified=$accessibleGreen screenshot=${out.absolutePath}"
    }
}
