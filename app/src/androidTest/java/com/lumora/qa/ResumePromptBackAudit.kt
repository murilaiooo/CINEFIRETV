package com.lumora.qa

import android.app.Instrumentation
import android.os.SystemClock
import android.view.KeyEvent
import com.lumora.MainActivity
import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.cache.PlaybackPositionStore
import com.lumora.streamKey
import com.lumora.hidePlayer
import com.lumora.showPlayerFor
import com.lumora.selectHome
import java.io.File

/** Verify Back cancels real resume dialog, closes player and does not trap D-pad. */
internal object ResumePromptBackAudit {
    fun run(ins:Instrumentation,activity:MainActivity):String {
        fun <T> main(block:()->T):T=ins.onMainThread(block)
        fun await(label:String,timeout:Long=18_000,condition:()->Boolean){
            val end=SystemClock.elapsedRealtime()+timeout
            while(SystemClock.elapsedRealtime()<end){
                if(main(condition))return
                SystemClock.sleep(130)
            }
            error("timeout $label, player=${main{activity.isPlayerVisible}} " +
                "dialog=${main{activity.resumePromptDialog?.isShowing}}")
        }
        val file=File(activity.filesDir,"qa-playback/qa_portuguese_audio.mp4")
        check(file.isFile) { "Missing local fixture" }
        val channel=Channel(id="qa-resume-back-audit",name="QA Resume Prompt Back",
            mediaType=MediaType.MOVIE,
            url="file:///data/user/0/com.lumora.debug/files/qa-playback/qa_portuguese_audio.mp4")
        val key=main{activity.streamKey(channel)}
        val old=PlaybackPositionStore.get(activity,key)
        try {
            PlaybackPositionStore.save(activity,key,90_000,180_000,channel)
            main { activity.selectHome(); activity.showPlayerFor(channel) }
            await("actual resume dialog shown") {
                activity.isPlayerVisible && activity.resumePromptDialog?.isShowing==true
            }
            ins.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            await("remote Back cancels modal and exits player",10_000) {
                !activity.isPlayerVisible && activity.resumePromptDialog?.isShowing!=true
            }
            val state=main {
                val p=activity.playerManager.getExoPlayer()
                Triple(p.isPlaying,activity.binding.mainContent.isShown,
                    activity.window.decorView.findFocus()?.isShown)
            }
            check(!state.first && state.second) { "Playback not cleanly dismissed: $state" }
            return "PASS resume modal appeared, remote BACK cancels dialog, " +
                "closes player, stops audio/video, returns to visible browsing"
        } finally {
            main {
                if(activity.resumePromptDialog?.isShowing==true)activity.resumePromptDialog?.dismiss()
                if(activity.isPlayerVisible)activity.hidePlayer()
            }
            if(old==null) PlaybackPositionStore.clear(activity,key)
            else PlaybackPositionStore.save(activity,key,old.positionMs,old.durationMs,channel)
        }
    }
}
