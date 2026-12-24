package com.lumora.qa

import android.app.Instrumentation
import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.graphics.Rect
import android.graphics.Color
import android.graphics.Bitmap
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.MimeTypes
import com.lumora.MainActivity
import com.lumora.PREF_AUTO_NEXT_EPISODE
import com.lumora.R
import com.lumora.advanceToNextEpisode
import com.lumora.checkUpNextTrigger
import com.lumora.cancelUpNext
import com.lumora.showContentDetail
import com.lumora.showVideoQualityPicker
import com.lumora.StreamSourceHealth
import com.lumora.VersionHealthEntry
import com.lumora.showHealthVersionDialog
import com.lumora.adapter.EpisodeAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lumora.util.collapseM3uEpisodeRows
import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.player.PlayerManager
import com.lumora.showPlayerFor
import com.lumora.showPlaybackFailureChoices
import com.lumora.showTrackPicker
import com.lumora.suppressAutomaticSubtitleSelection
import java.io.File

/** Controlled local files only. Does not install, import or clear production data. */
internal object Issue49SubtitlePlaybackAudit {
    fun run(ins: Instrumentation, activity: MainActivity): String {
        fun <T> main(action: () -> T): T = ins.onMainThread(action)
        fun waitFor(label: String, test: () -> Boolean) {
            val until = SystemClock.elapsedRealtime() + 18_000
            while (SystemClock.elapsedRealtime() < until) {
                if (main(test)) {
                    android.util.Log.i("Issue49Audit", "PASS $label")
                    return
                }
                SystemClock.sleep(150)
            }
            error("Timed out: $label")
        }
        val runId = System.currentTimeMillis().toString(36)
        val dir = File(activity.getExternalFilesDir(null), "issue49")
        fun uri(name: String): String {
            val file = File(dir, name)
            check(file.isFile) { "Missing synthetic $name" }
            return Uri.fromFile(file).toString()
        }
        val player = main { activity.playerManager.getExoPlayer() }
        fun selected(type: Int): List<String?> = player.currentTracks.groups
            .filter { it.type == type }.flatMap { g ->
                (0 until g.length).filter { g.isTrackSelected(it) }
                    .map { g.getTrackFormat(it).language }
            }
        fun ready() = player.playbackState == Player.STATE_READY &&
            player.currentPosition > 500 && activity.binding.playerShutter.visibility == View.GONE
        val film = Channel(id = "qa49-$runId-english", name = "QA49 English", url = uri("english.mkv"),
            mediaType = MediaType.MOVIE)
        val dub = Channel(id = "qa49-$runId-dub", name = "QA49 Dub", url = uri("dub.mkv"),
            mediaType = MediaType.MOVIE)
        main {
            activity.showPlayerFor(film, externalSubtitles = listOf(
                PlayerManager.ExternalSubtitle(uri("en.vtt"), MimeTypes.TEXT_VTT, "en", "QA external VTT")))
        }
        waitFor("decoded English video and automatic Portuguese captions") {
            ready() && selected(C.TRACK_TYPE_AUDIO).any { it == "en" || it == "eng" } &&
                selected(C.TRACK_TYPE_TEXT).size == 1 &&
                selected(C.TRACK_TYPE_TEXT).any { it == "pt" || it == "por" }
        }
        main {
            val ptAudio = activity.trackController.audioTracks(player).first { it.language == "pt" || it.language == "por" }
            activity.trackController.selectAudioTrack(player, ptAudio.id)
        }
        waitFor("audio swap to Portuguese suppresses automatic captions") {
            selected(C.TRACK_TYPE_AUDIO).any { it == "pt" || it == "por" } && selected(C.TRACK_TYPE_TEXT).isEmpty()
        }
        main {
            val enAudio = activity.trackController.audioTracks(player).first { it.language == "en" || it.language == "eng" }
            activity.trackController.selectAudioTrack(player, enAudio.id)
        }
        waitFor("audio swap back to English restores automatic captions") {
            selected(C.TRACK_TYPE_AUDIO).any { it == "en" || it == "eng" } &&
                selected(C.TRACK_TYPE_TEXT).any { it == "pt" || it == "por" }
        }
        main {
            val english = activity.trackController.subtitleTracks(player).first {
                it.label == "QA external VTT"
            }
            activity.suppressAutomaticSubtitleSelection()
            check(activity.trackController.selectSubtitleTrack(player, english.id))
            activity.playerManager.subtitleSessionPreference.chooseTrack(english.language, english.label)
        }
        waitFor("manual English selected") {
            selected(C.TRACK_TYPE_TEXT).size == 1 &&
                selected(C.TRACK_TYPE_TEXT).any { it == "en" || it == "eng" }
        }
        main { check(activity.playerManager.replayLast(player.currentPosition)) }
        waitFor("exact external WebVTT choice retained on replay") {
            ready() && player.currentTracks.groups.any { g ->
                g.type == C.TRACK_TYPE_TEXT && (0 until g.length).any { i ->
                    g.isTrackSelected(i) && g.getTrackFormat(i).label == "QA external VTT"
                }
            }
        }
        main { activity.showPlayerFor(film.copy(id = "qa49-$runId-copy"), sameContentSubtitleRetry = true) }
        waitFor("language restored on alternate copy") {
            ready() && selected(C.TRACK_TYPE_TEXT).size == 1 &&
                selected(C.TRACK_TYPE_TEXT).any { it == "en" || it == "eng" }
        }
        main { activity.showPlayerFor(film.copy(id = "qa49-$runId-missing", url = uri("noenglish.mkv")), sameContentSubtitleRetry = true) }
        waitFor("missing requested language does not select unrelated track") {
            ready() && selected(C.TRACK_TYPE_TEXT).isEmpty()
        }
        main {
            activity.suppressAutomaticSubtitleSelection()
            activity.playerManager.subtitleSessionPreference.chooseOff()
            check(activity.trackController.selectSubtitleTrack(player, null))
            check(activity.playerManager.replayLast(player.currentPosition))
        }
        waitFor("explicit off retained across retry") { ready() && selected(C.TRACK_TYPE_TEXT).isEmpty() }
        main { activity.showPlayerFor(dub) }
        waitFor("Portuguese dub without captions") {
            ready() && selected(C.TRACK_TYPE_AUDIO).any { it == "pt" || it == "por" } &&
                selected(C.TRACK_TYPE_TEXT).isEmpty()
        }
        ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
        waitFor("remote opens controls") { activity.binding.controlsOverlay.isShown }
        ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
        waitFor("remote focus remains inside controls") { activity.binding.controlsOverlay.hasFocus() }
        main { check(activity.binding.btnSubtitleTrack.requestFocus()) }
        repeat(12) {
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
            SystemClock.sleep(60)
        }
        main {
            check(activity.binding.controlsOverlay.hasFocus())
            val transport = Rect()
            val tracks = Rect()
            check(activity.binding.btnPlayPause.getGlobalVisibleRect(transport))
            check((activity.binding.playerTrackButtons.parent as View).getGlobalVisibleRect(tracks))
            check(!Rect.intersects(transport, tracks)) { "Track viewport covers transport" }
        }
        SystemClock.sleep(6500)
        ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_LEFT)
        SystemClock.sleep(6500)
        main { check(activity.binding.controlsOverlay.isShown) { "D-pad activity did not extend idle timeout" } }
        waitFor("controls hide only after inactivity") { !activity.binding.controlsOverlay.isShown }
        ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
        waitFor("controls reopen") { activity.binding.controlsOverlay.isShown }
        main { activity.showTrackPicker(isAudio = false) }
        SystemClock.sleep(350)
        ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        waitFor("picker back restores controls") { activity.binding.controlsOverlay.isShown && activity.hasWindowFocus() }
        main { activity.showPlaybackFailureChoices("Synthetic QA error dialog") }
        SystemClock.sleep(350)
        ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        waitFor("error Back exits playback") { !activity.isPlayerVisible }
        val adaptive = Channel(id = "qa49-$runId-hls", name = "QA49 HLS", url = uri("hls/master.m3u8"), mediaType = MediaType.LIVE)
        main { activity.showPlayerFor(adaptive) }
        waitFor("adaptive HLS two supported video tracks") {
            ready() && activity.trackController.videoTracks(player).size >= 2
        }
        main {
            val track = activity.trackController.videoTracks(player).last()
            activity.trackController.selectVideoTrack(player, track.id)
        }
        waitFor("fixed quality selection") { !activity.trackController.isVideoAuto(player) }
        main { activity.trackController.selectVideoTrack(player, null) }
        waitFor("automatic quality restored") { activity.trackController.isVideoAuto(player) }
        waitFor("health evidence after decoded playback") { StreamSourceHealth(activity).channelStatus(adaptive) == "\uD83D\uDFE2" }
        main {
            val unknown = adaptive.copy(id = "qa49-$runId-unchecked")
            val failed = adaptive.copy(id = "qa49-$runId-failed-dot")
            val health = StreamSourceHealth(activity)
            health.channelFailed(failed)
            check(health.channelStatus(unknown) == "\uD83D\uDFE1")
            check(health.channelStatus(failed) == "\uD83D\uDD34")
            activity.showHealthVersionDialog("QA source status", listOf(
                VersionHealthEntry("QA HLS", channel = adaptive),
                VersionHealthEntry("QA unchecked", channel = unknown),
                VersionHealthEntry("QA failed", channel = failed)
            ), 0) {}
        }
        SystemClock.sleep(500)
        val shot = ins.uiAutomation.takeScreenshot() ?: error("No version dialog screenshot")
        val counts = IntArray(3)
        val colors = intArrayOf(Color.rgb(53,204,108), Color.rgb(244,192,55), Color.rgb(225,66,75))
        for (y in (shot.height * 0.2).toInt() until (shot.height * 0.8).toInt()) {
            for (x in (shot.width * 0.15).toInt() until (shot.width * 0.85).toInt()) {
                val pixel = shot.getPixel(x,y)
                colors.forEachIndexed { i, color -> if (pixel == color) counts[i]++ }
            }
        }
        File(dir, "qa49-version-status.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        shot.recycle()
        check(counts.all { it >= 12 }) { "Status dot colors not rendered: " + counts.toList() }
        ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        waitFor("version dialog Back") { activity.hasWindowFocus() && activity.isPlayerVisible }
        main { activity.showPlaybackFailureChoices("Synthetic QA error dialog") }
        SystemClock.sleep(300)
        ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        waitFor("leave HLS player") { !activity.isPlayerVisible }

        // In-memory synthetic M3U catalog. No provider configuration or user catalog import.
        val ep1 = Channel(id = "qa49-$runId-ep1", name = "QA49 Series $runId S01E01", url = uri("english.mkv"),
            mediaType = MediaType.SERIES, season = 1, episodeNum = 1, sourceProviderId = "qa49-fixture")
        val ep2 = ep1.copy(id = "qa49-$runId-ep2", name = "QA49 Series $runId S01E02", episodeNum = 2, url = uri("dub.mkv"))
        val ep3 = ep1.copy(id = "qa49-$runId-ep3", name = "QA49 Series $runId S01E03", episodeNum = 3)
        val ep4 = ep1.copy(id = "qa49-$runId-ep4", name = "QA49 Series $runId S01E04", episodeNum = 4, url = uri("broken.mkv"))
        val episodes = listOf(ep1, ep2, ep3, ep4)
        val series = collapseM3uEpisodeRows(episodes).single()
        val original = main { activity.allChannels }
        val previous = main { activity.prefs.getBoolean(PREF_AUTO_NEXT_EPISODE, true) }
        val existed = main { activity.prefs.contains(PREF_AUTO_NEXT_EPISODE) }
        try {
            main {
                activity.allChannels = original + episodes
                activity.prefs.edit().putBoolean(PREF_AUTO_NEXT_EPISODE, false).commit()
                activity.showContentDetail(series)
            }
            waitFor("synthetic episode list") {
                (activity.binding.detailItemsList.adapter as? EpisodeAdapter)?.currentList?.size == 4
            }
            main {
                val row = activity.binding.detailItemsList.findViewHolderForAdapterPosition(0)?.itemView
                    ?: error("First episode row not attached")
                check(row.requestFocus())
            }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
            waitFor("episode 1 decoded") { ready() && activity.nowPlayingChannel?.episodeNum == 1 }
            main { player.seekTo(player.duration - 5000) }
            waitFor("episode near end") { player.currentPosition >= player.duration - 6000 }
            main { activity.checkUpNextTrigger(); check(!activity.upNextActive) }
            main { check(activity.advanceToNextEpisode()) }
            waitFor("manual next with autoplay off") { ready() && activity.nowPlayingChannel?.episodeNum == 2 }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            fun focusRow(index: Int) = !activity.isPlayerVisible && activity.binding.detailItemsList.isShown &&
                activity.currentFocus?.let { activity.binding.detailItemsList.findContainingViewHolder(it) }
                    ?.bindingAdapterPosition == index
            waitFor("normal Back returns exact episode 2 row") { focusRow(1) }
            main { activity.prefs.edit().putBoolean(PREF_AUTO_NEXT_EPISODE, true).commit() }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
            waitFor("episode 2 reopens") { ready() && activity.nowPlayingChannel?.episodeNum == 2 }
            main { player.seekTo(player.duration - 100L) }
            waitFor("autoplay countdown at episode end") { activity.upNextActive }
            main { activity.upNextCountdown = 1 }
            waitFor("autoplay advances to episode 3") { ready() && activity.nowPlayingChannel?.episodeNum == 3 }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            waitFor("normal Back returns exact episode 3 row") { focusRow(2) }
            main {
                activity.prefs.edit().putBoolean(PREF_AUTO_NEXT_EPISODE, false).commit()

            }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
            waitFor("remote focus moves to episode 4") { focusRow(3) }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
            waitFor("broken episode opens an actual error dialog") {
                activity.nowPlayingChannel?.episodeNum == 4 &&
                    (activity.playbackFailureDialog?.isShowing == true || activity.externalPlayerDialog?.isShowing == true)
            }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            SystemClock.sleep(400)
            if (main { activity.playbackFailureDialog?.isShowing == true }) ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            waitFor("real playback error Back restores episode 4 row") { focusRow(3) }
        } finally {
            main {
                activity.allChannels = original
                val editor = activity.prefs.edit()
                if (existed) editor.putBoolean(PREF_AUTO_NEXT_EPISODE, previous)
                else editor.remove(PREF_AUTO_NEXT_EPISODE)
                editor.commit()
            }
        }
        return "PASS syntheticDecoded=true autoPortuguese=true audioSwap=true externalVtt=true alternateLanguage=true missingLanguage=true retryOff=true dubOff=true remoteControls=true scrollNoOverlap=true idleHide=true pickerBack=true errorDialogBack=true qualitySwap=true healthGreen=true healthDots3=true episodeNextToggle=true autoplayAdvance=true exactEpisodeBack=true actualErrorBack=true"
    }
}
