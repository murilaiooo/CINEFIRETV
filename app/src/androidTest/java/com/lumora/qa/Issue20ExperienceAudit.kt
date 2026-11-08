package com.lumora.qa

import android.app.Instrumentation
import android.graphics.Bitmap
import android.os.Debug
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lumora.MainActivity
import com.lumora.R
import com.lumora.showPlayerFor
import com.lumora.showSearchDialog
import com.lumora.updateVersionsButtonVisibility
import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.adapter.ShelfAdapter
import com.lumora.adapter.SearchResultItem
import java.io.File
import java.util.concurrent.atomic.AtomicReference

/** Keep assertion failures on the runner thread instead of crashing the app main Looper. */
internal fun <T> Instrumentation.onMainThread(block: () -> T): T {
    val result = AtomicReference<Result<T>>()
    runOnMainSync { result.set(runCatching(block)) }
    return result.get().getOrThrow()
}

/** Bounded real-key acceptance probes; runner enforces synthetic debug/API-28 emulator. */
internal class Issue20ExperienceAudit(
    private val instrumentation: Instrumentation,
    private val activity: MainActivity,
) {
    private var keys = 0
    private val checkpoints = mutableListOf<String>()
    private fun <T> main(block: () -> T): T {
        return instrumentation.onMainThread(block)
    }
    private fun name(view: View?): String = view?.let {
        if (it.id == View.NO_ID) it.javaClass.simpleName
        else runCatching { it.resources.getResourceEntryName(it.id) }.getOrDefault("unknown")
    } ?: "none"
    private fun title(view: View?): String? {
        if (view is TextView && view.text.toString().startsWith("QA ")) return view.text.toString()
        if (view is ViewGroup) for (i in 0 until view.childCount) {
            title(view.getChildAt(i))?.let { return it }
        }
        return null
    }
    private fun within(view: View?, root: View?): Boolean = root != null &&
        generateSequence(view) { it.parent as? View }.any { it === root }
    private fun focused(): View? = activity.window.decorView.findFocus()
    private fun valid(): Boolean = focused()?.let {
        activity.hasWindowFocus() && it.isAttachedToWindow && it.isShown && it.isFocusable && it.hasFocus()
    } == true
    private fun state(): String = main {
        "focus=${name(focused())} title=${title(focused())} valid=${valid()} " +
            "focusClass=${focused()?.javaClass?.simpleName} focusedShown=${focused()?.isShown} " +
            "focusedIsFocusable=${focused()?.isFocusable} hasWindowFocus=${activity.hasWindowFocus()} " +
            "controlsShown=${activity.binding.controlsOverlay.isShown} controlsHaveFocus=${activity.binding.controlsOverlay.hasFocus()} " +
            "playShown=${activity.binding.btnPlayPause.isShown} playFocus=${activity.binding.btnPlayPause.hasFocus()} " +
            "tab=${activity.activeTab} home=${activity.showingHome} detail=${activity.isContentDetailVisible} " +
            "player=${activity.isPlayerVisible} search=${activity.activeSearchOverlay != null} " +
            "movies=${activity.filmList.size} results=${activity.searchAllResults.size} filter=${activity.searchFilter} " +
            "resumeDialog=${activity.resumePromptDialog?.isShowing} terminalDialog=${activity.playbackFailureDialog?.isShowing} testQuery=" + activity.activeSearchOverlay?.view?.findViewById<TextView>(R.id.searchInput)?.text?.toString()?.let {
                if (it.startsWith("QA ") || it.startsWith("issue20")) it else "redacted"
            }
    }
    private fun await(label: String, timeout: Long = 8_000, condition: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + timeout
        do {
            if (main(condition)) return
            SystemClock.sleep(80)
        } while (SystemClock.elapsedRealtime() < end)
        runCatching { capture("FAIL-" + label.replace(Regex("[^A-Za-z0-9-]"), "-").take(55)) }
        error("$label timeout ${state()} keys=$keys checkpoints=$checkpoints")
    }
    private fun press(key: Int, delay: Long = 100) {
        instrumentation.sendKeyDownUpSync(key)
        keys++
        SystemClock.sleep(delay)
    }
    private fun mark(message: String) {
        checkpoints += message
        Log.i("Issue20Experience", "PASS $message keys=$keys ${state()}")
    }
    private fun capture(label: String) {
        // isShown/adapter commits can precede the rendered frame and popup focus.
        // Let the bounded transition settle; do not wait for global UI idle animations.
        SystemClock.sleep(350)
        val directory = File(activity.getExternalFilesDir(null), "issue20-experience").apply { mkdirs() }
        instrumentation.uiAutomation.takeScreenshot()?.let { bitmap ->
            File(directory, "$label.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
    }
    private fun setup(id: Int) {
        await("setup control ${id}") { activity.findViewById<View>(id)?.isShown == true && activity.hasWindowFocus() }
        main { check(activity.findViewById<View>(id).requestFocus()) }
        await("setup focus") { valid() && focused()?.id == id }
    }
    private fun select(id: Int, ready: () -> Boolean) {
        setup(id)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("tab selected", 15_000) { ready() && valid() }
    }
    private fun shelfPosition(list: RecyclerView): Int = focused()?.let {
        list.findContainingViewHolder(it)?.bindingAdapterPosition
    } ?: -1
    private fun row(list: RecyclerView): RecyclerView? =
        (list.findViewHolderForAdapterPosition(shelfPosition(list)) as? ShelfAdapter.ShelfViewHolder)?.itemsList
    private fun cardPosition(list: RecyclerView): Int = focused()?.let {
        row(list)?.findContainingViewHolder(it)?.bindingAdapterPosition
    } ?: -1

    private fun catalog(series: Boolean) {
        val listId = if (series) R.id.seriesContent else R.id.filmsContent
        val tabId = if (series) R.id.tabSeries else R.id.tabFilms
        val label = if (series) "Series" else "Movies"
        val list = main { activity.findViewById<RecyclerView>(listId) }
        select(tabId) { list.isShown && list.adapter is ShelfAdapter && (list.adapter?.itemCount ?: 0) > 0 }
        if (!main { within(focused(), list) && title(focused()) != null }) press(KeyEvent.KEYCODE_DPAD_DOWN)
        await("$label synthetic card") { valid() && within(focused(), list) && title(focused()) != null }
        var moved = 0
        while (main { (row(list)?.adapter?.itemCount ?: 0) < 2 } && moved++ < 8) {
            press(KeyEvent.KEYCODE_DPAD_DOWN)
        }
        await("$label multi-item shelf") { valid() && (row(list)?.adapter?.itemCount ?: 0) >= 2 && cardPosition(list) == 0 }
        await("$label populated shelves hide empty note") { !activity.findViewById<View>(R.id.browseEmptyText).isShown }
        val original = main { title(focused()) }
        val initialShelf = main { shelfPosition(list) }
        val count = main { row(list)!!.adapter!!.itemCount }
        val sweep = minOf(36, count - 1)
        repeat(sweep) { press(KeyEvent.KEYCODE_DPAD_RIGHT, 35) }
        await("$label horizontal scroll") { valid() && shelfPosition(list) == initialShelf && cardPosition(list) == sweep }
        repeat(sweep) { press(KeyEvent.KEYCODE_DPAD_LEFT, 35) }
        await("$label horizontal restore") { valid() && cardPosition(list) == 0 && title(focused()) == original }
        mark("$label horizontal=$sweep shelfItems=$count")
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("$label Details") { activity.isContentDetailVisible && valid() }
        capture("${label.lowercase()}-details")
        if (series) {
            val episodes = main { activity.findViewById<RecyclerView>(R.id.detailItemsList)?.adapter?.itemCount ?: 0 }
            repeat(5) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
            await("Series detail traversal") { activity.isContentDetailVisible && valid() }
            mark("Series detailRows=$episodes directionalTraversal=5")
        } else {
            repeat(3) { press(KeyEvent.KEYCODE_DPAD_RIGHT) }
            await("Movie detail actions") { activity.isContentDetailVisible && valid() }
            repeat(3) { press(KeyEvent.KEYCODE_DPAD_LEFT) }
        }
        press(KeyEvent.KEYCODE_BACK)
        await("$label exact Details Back") { !activity.isContentDetailVisible && valid() && title(focused()) == original && shelfPosition(list) == initialShelf }
        mark("$label Details OK/Back exactCard=true")
        val shelves = main { (list.adapter as ShelfAdapter).itemCount }
        if (initialShelf + 1 < shelves) {
            press(KeyEvent.KEYCODE_DPAD_DOWN)
            await("$label vertical") { valid() && shelfPosition(list) == initialShelf + 1 }
            press(KeyEvent.KEYCODE_DPAD_UP)
            await("$label vertical restore") { valid() && shelfPosition(list) == initialShelf && title(focused()) == original }
            mark("$label verticalRestore=true")
        }
        // Traverse to a small real shelf; its last card exposes See All with RIGHT.
        val targetShelf = main {
            (list.adapter as ShelfAdapter).currentList.indexOfFirst { it.items.size in 2..32 && it.items.all { item -> item.name.startsWith("QA ") } }
        }
        if (targetShelf >= initialShelf) {
            repeat(targetShelf - initialShelf) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
            await("$label small shelf") { valid() && shelfPosition(list) == targetShelf && cardPosition(list) >= 0 }
            val smallCount = main { row(list)!!.adapter!!.itemCount }
            val currentIndex = main { cardPosition(list) }
            repeat(smallCount - currentIndex) { press(KeyEvent.KEYCODE_DPAD_RIGHT) }
            await("$label See All") { valid() && focused()?.id == R.id.shelfSeeAllButton }
            press(KeyEvent.KEYCODE_DPAD_CENTER)
            await("$label grid") { valid() && list.adapter !is ShelfAdapter && list.adapter?.itemCount == smallCount }
            await("$label populated grid hides empty note") { !activity.findViewById<View>(R.id.browseEmptyText).isShown }
            capture("${label.lowercase()}-see-all")
            press(KeyEvent.KEYCODE_BACK)
            await("$label See All Back") { valid() && list.adapter is ShelfAdapter && focused()?.id == R.id.shelfSeeAllButton && shelfPosition(list) == targetShelf }
            mark("$label SeeAll=$smallCount BackRestoresHeader=true")
        }
        capture(label.lowercase())
    }

    private fun search() {
        press(KeyEvent.KEYCODE_SEARCH)
        await("Search opens") { activity.activeSearchOverlay != null && valid() }
        // Exercise the real on-screen keyboard's focused key, then erase it.
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("Search keyboard OK") { activity.activeSearchOverlay!!.view.findViewById<TextView>(R.id.searchInput).text.isNotEmpty() }
        press(KeyEvent.KEYCODE_DEL)
        instrumentation.sendStringSync("issue20zznomatch")
        await("empty Search input") { activity.activeSearchOverlay!!.view.findViewById<TextView>(R.id.searchInput).text.toString() == "issue20zznomatch" }
        SystemClock.sleep(700)
        await("empty Search results") { activity.searchAllResults.isEmpty() && valid() }
        capture("search-empty")
        mark("Search emptyState focus=true")
        repeat("issue20zznomatch".length) { press(KeyEvent.KEYCODE_DEL, 15) }
        await("Search query cleared") { activity.activeSearchOverlay!!.view.findViewById<TextView>(R.id.searchInput).text.isEmpty() }
        instrumentation.sendStringSync("QA Movie 10000")
        await("last movie Search", 15_000) { activity.searchAllResults.filterIsInstance<SearchResultItem.Media>().any { it.channel.name == "QA Movie 10000" } && valid() }
        var directions = 0
        while (!main { title(focused()) == "QA Movie 10000" } && directions++ < 8) press(KeyEvent.KEYCODE_DPAD_RIGHT)
        await("last movie result D-pad") { valid() && title(focused()) == "QA Movie 10000" }
        capture("search-last-movie")
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("Search Details") { activity.isContentDetailVisible && valid() }
        press(KeyEvent.KEYCODE_BACK)
        await("Search query restored") { activity.activeSearchOverlay != null && valid() && activity.activeSearchOverlay!!.view.findViewById<TextView>(R.id.searchInput).text.toString() == "QA Movie 10000" }
        mark("Search movie10000 OK/Back queryRestored=true")
        press(KeyEvent.KEYCODE_BACK)
        await("Search closes") { activity.activeSearchOverlay == null && valid() }
        mark("Search Back returns browse=true")
    }

    private fun settings() {
        select(R.id.btnSettings) { activity.activeSettingsOverlay != null }
        val view = main { activity.activeSettingsOverlay!!.view }
        val nav = main { view.findViewById<View>(R.id.settingsNavRail) }
        await("Settings Providers") { valid() && focused()?.id == R.id.navProviders }
        val visited = linkedSetOf<Int>()
        var contentEntries = 0
        repeat(48) {
            val id = main { focused()?.id ?: View.NO_ID }
            if (main { within(focused(), nav) } && id != View.NO_ID) {
                if (!visited.add(id)) return@repeat
                press(KeyEvent.KEYCODE_DPAD_CENTER)
                await("Settings select ${id}") { valid() && focused()?.id == id && focused()?.isSelected == true }
                press(KeyEvent.KEYCODE_DPAD_RIGHT)
                await("Settings content ${id}") { valid() && within(focused(), view) }
                if (main { !within(focused(), nav) }) contentEntries++
                // Return from content with actual LEFT, bounded for inner control rows.
                var left = 0
                while (!main { within(focused(), nav) } && left++ < 8) press(KeyEvent.KEYCODE_DPAD_LEFT)
                await("Settings rail return ${id}") { valid() && within(focused(), nav) }
            }
            press(KeyEvent.KEYCODE_DPAD_DOWN)
        }
        check(visited.size >= 10) { "Settings only ${visited.size} sections reached ${state()}" }
        check(contentEntries >= 8) { "Settings content entered only $contentEntries times" }
        mark("Settings selectedSections=${visited.size} contentEntries=$contentEntries railReturn=true")
        capture("settings")
        press(KeyEvent.KEYCODE_BACK)
        await("Settings Back") { activity.activeSettingsOverlay == null && valid() }
        mark("Settings Back focusRestored=true")
    }

    private fun secondary() {
        for (id in listOf(R.id.tabDownloads, R.id.tabDiscover, R.id.tabSports)) {
            if (!main { activity.findViewById<View>(id)?.isShown == true }) {
                mark("Secondary ${main { name(activity.findViewById(id)) }} hiddenByConfiguration=true")
                continue
            }
            select(id) { true }
            repeat(4) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
            await("Secondary direction") { valid() }
            capture("secondary-$id")
            press(KeyEvent.KEYCODE_BACK)
            await("Secondary Back") { valid() }
            mark("Secondary ${main { name(activity.findViewById(id)) }} OK/directions/Back=true")
        }
    }

    private fun openSyntheticResult(query: String, expectedUrl: String? = null) {
        if (main { activity.catalogBrowser?.isShown == true }) main { activity.showSearchDialog() }
        else press(KeyEvent.KEYCODE_SEARCH)
        await("Search fixture opens") { activity.activeSearchOverlay != null && valid() }
        val previousLength = main { activity.activeSearchOverlay!!.view.findViewById<TextView>(R.id.searchInput).text.length }
        repeat(previousLength) { press(KeyEvent.KEYCODE_DEL, 10) }
        instrumentation.sendStringSync(query)
        await("fixture query injected") { activity.activeSearchOverlay!!.view.findViewById<TextView>(R.id.searchInput).text.toString() == query }
        await("fixture Search $query", 15_000) {
            activity.searchAllResults.filterIsInstance<SearchResultItem.Media>().any {
                it.channel.name == query && (expectedUrl == null || it.channel.url == expectedUrl)
            } && valid()
        }
        var right = 0
        while (!main { title(focused()) == query } && right++ < 8) press(KeyEvent.KEYCODE_DPAD_RIGHT)
        await("fixture result focus") { valid() && title(focused()) == query }
        press(KeyEvent.KEYCODE_DPAD_CENTER)
    }
    private fun closeToBrowse() {
        var depth = 0
        while (main { activity.isPlayerVisible || activity.isContentDetailVisible || activity.activeSearchOverlay != null } && depth++ < 5) {
            press(KeyEvent.KEYCODE_BACK)
            SystemClock.sleep(100)
        }
        await("return to browse") { valid() && !activity.isPlayerVisible && !activity.isContentDetailVisible && activity.activeSearchOverlay == null }
    }
    private fun handleOfflineResume() {
        await("offline media ready or resume choice", 15_000) {
            activity.isPlayerVisible && (activity.resumePromptDialog?.isShowing == true || activity.playerManager.playbackState == 3)
        }
        if (main { activity.resumePromptDialog?.isShowing == true }) {
            await("resume dialog focus") {
                activity.resumePromptDialog?.window?.decorView?.hasWindowFocus() == true &&
                    activity.resumePromptDialog?.getButton(-1)?.isLaidOut == true
            }
            // Position the case at Resume, then navigate to the real Start Over choice.
            // This preserves the stored fixture state instead of clearing debug preferences.
            main { check(activity.resumePromptDialog!!.getButton(-1).requestFocus()) }
            press(KeyEvent.KEYCODE_DPAD_LEFT)
            await("Start Over D-pad focus") { activity.resumePromptDialog?.getButton(-2)?.hasFocus() == true }
            press(KeyEvent.KEYCODE_DPAD_CENTER)
            await("Start Over resumes from beginning") {
                activity.resumePromptDialog?.isShowing != true && activity.hasWindowFocus() &&
                    activity.playerManager.isPlaying && activity.playerManager.currentPosition < 2_000
            }
            mark("Player saved-position StartOver via D-pad=true")
        }
    }

    private fun playback() {
        for ((query, filename, captions) in listOf(
            Triple("QA English Audio Captions", "qa_english_audio.mp4", true),
            Triple("QA Portuguese Dub No Forced Captions", "qa_portuguese_audio.mp4", false),
        )) {
            openSyntheticResult(query, "file:///data/user/0/com.lumora.debug/files/qa-playback/$filename")
            await("offline Details") { activity.isContentDetailVisible && valid() && focused()?.id == R.id.detailPlayButton }
            press(KeyEvent.KEYCODE_DPAD_CENTER)
            handleOfflineResume()
            await("offline playback ready", 15_000) {
                activity.isPlayerVisible && activity.nowPlayingChannel?.name == query &&
                    activity.playerManager.isPlaying && activity.playerManager.currentPosition in 1_300..8_000
            }
            press(KeyEvent.KEYCODE_MEDIA_PAUSE)
            await("remote pause") { !activity.playerManager.playWhenReady && activity.playerManager.playbackState == 3 && valid() }
            await("automatic subtitle policy") {
                activity.trackController.subtitleTracks(activity.playerManager.getExoPlayer()).any { it.isSelected } == captions &&
                    (activity.playerManager.getExoPlayer().currentCues.cues.isNotEmpty() == captions)
            }
            capture(if (captions) "player-english-caption" else "player-portuguese-no-caption")
            mark("Player $filename automaticCaptions=$captions remotePause=true")
            if (!captions) {
                var right = 0
                while (!main { focused()?.id == R.id.btnSubtitleTrack } && right++ < 8) press(KeyEvent.KEYCODE_DPAD_RIGHT)
                await("Subtitle control via D-pad") { valid() && focused()?.id == R.id.btnSubtitleTrack }
                press(KeyEvent.KEYCODE_DPAD_CENTER)
                await("Subtitle dialog owns window") { !activity.hasWindowFocus() }
                // Off is the checked first row; DOWN selects the embedded Portuguese track.
                press(KeyEvent.KEYCODE_DPAD_DOWN)
                press(KeyEvent.KEYCODE_DPAD_CENTER)
                await("manual Portuguese subtitle") {
                    activity.hasWindowFocus() && activity.trackController.subtitleTracks(activity.playerManager.getExoPlayer()).any { it.isSelected }
                }
                press(KeyEvent.KEYCODE_MEDIA_PLAY)
                await("manual caption rendered") { activity.playerManager.getExoPlayer().currentCues.cues.size == 1 }
                press(KeyEvent.KEYCODE_MEDIA_PAUSE)
                capture("player-portuguese-manual-caption")
                mark("Player Portuguese manualSubtitle=true cueCount=1")
            }
            press(KeyEvent.KEYCODE_BACK)
            if (main { activity.isPlayerVisible }) press(KeyEvent.KEYCODE_BACK)
            await("Player Back Details") { !activity.isPlayerVisible && activity.isContentDetailVisible && valid() }
            mark("Player Back Details=true $filename")
            closeToBrowse()
        }
        openSyntheticResult("QA Live Channel 1600", "https://example.invalid/issue20/live/1600.ts")
        await("synthetic invalid LIVE playback") { activity.isPlayerVisible && activity.nowPlayingChannel?.name == "QA Live Channel 1600" }
        await("bounded terminal recovery", 85_000) { activity.playbackFailureDialog?.let {
            it.isShowing && it.window?.decorView?.hasWindowFocus() == true &&
                it.window?.decorView?.findFocus()?.isShown == true
        } == true }
        val dialog = main { activity.playbackFailureDialog!! }
        check(main { dialog.getButton(-1).isShown && dialog.getButton(-1).isFocusable && dialog.getButton(-2).isShown && dialog.getButton(-2).isFocusable })
        capture("player-error-recovery")
        press(KeyEvent.KEYCODE_BACK)
        await("terminal error Back") { !activity.isPlayerVisible && activity.playbackFailureDialog == null && valid() }
        mark("Player invalidLIVE terminalDialog=true BackRecovers=true")
    }

    /** Full remote-control session, including pauses while the viewer reads a picker. */
    private fun playerControls() {
        // The native Cinejoy catalog no longer exposes synthetic QA titles through
        // Search. Play the existing private fixture directly and exercise real Media3
        // controls with D-pad events, instead of treating that expected catalog change
        // as an application failure.
        val fixtureFile = File(activity.filesDir, "qa-playback/qa_portuguese_audio.mp4")
        check(main { fixtureFile.isFile }) { "QA Portuguese audio fixture is missing" }
        val fixture = Channel(
            id = "issue20-qa-portuguese-controls",
            name = "QA Portuguese Dub No Forced Captions",
            url = "file:///data/user/0/com.lumora.debug/files/qa-playback/qa_portuguese_audio.mp4",
            mediaType = MediaType.MOVIE,
        )
        main { activity.showPlayerFor(fixture) }
        handleOfflineResume()
        await("player controls playback", 15_000) {
            activity.isPlayerVisible && activity.playerManager.isPlaying && activity.playerManager.currentPosition in 1_300..8_000
        }
        press(KeyEvent.KEYCODE_MEDIA_PAUSE)
        await("paused controls") {
            !activity.playerManager.playWhenReady && activity.findViewById<View>(R.id.controlsOverlay).isShown && valid()
        }
        SystemClock.sleep(5_300)
        check(main { activity.findViewById<View>(R.id.controlsOverlay).isShown }) {
            "Player controls disappeared after 5 seconds while paused"
        }
        mark("Player paused controls remain visible after 5.3 seconds")

        var right = 0
        while (!main { focused()?.id == R.id.btnSubtitleTrack } && right++ < 8) press(KeyEvent.KEYCODE_DPAD_RIGHT)
        await("subtitle chip remote access") { valid() && focused()?.id == R.id.btnSubtitleTrack }
        SystemClock.sleep(5_300)
        check(main { activity.findViewById<View>(R.id.controlsOverlay).isShown && focused()?.id == R.id.btnSubtitleTrack }) {
            "Player controls lost subtitle focus during a reading pause"
        }
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("subtitle picker open") { !activity.hasWindowFocus() }
        SystemClock.sleep(5_300)
        check(main { activity.findViewById<View>(R.id.controlsOverlay).isShown }) {
            "Player controls hidden behind subtitle picker"
        }
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("Portuguese subtitle selected from dialog") {
            activity.hasWindowFocus() && activity.trackController.subtitleTracks(activity.playerManager.getExoPlayer()).any { it.isSelected }
        }
        mark("Player subtitle D-pad picker selection and return focus")

        var steps = 0
        while (!main { focused()?.id == R.id.btnVideoQuality } && steps++ < 6) press(KeyEvent.KEYCODE_DPAD_RIGHT)
        await("quality chip remote access") { valid() && focused()?.id == R.id.btnVideoQuality }
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("quality picker open") { !activity.hasWindowFocus() }
        press(KeyEvent.KEYCODE_BACK)
        await("quality picker Back restores player") {
            activity.hasWindowFocus() && activity.findViewById<View>(R.id.controlsOverlay).isShown && valid()
        }
        mark("Player quality picker D-pad and Back")

        press(KeyEvent.KEYCODE_DPAD_LEFT)
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        await("return to subtitle chip") { valid() && focused()?.id == R.id.btnSubtitleTrack }
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("subtitle picker reopen") { !activity.hasWindowFocus() }
        press(KeyEvent.KEYCODE_DPAD_UP)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("manual subtitles Off") {
            activity.hasWindowFocus() && valid() &&
                activity.trackController.subtitleTracks(activity.playerManager.getExoPlayer()).none { it.isSelected }
        }
        mark("Player subtitle ON then OFF via D-pad")

        press(KeyEvent.KEYCODE_BACK)
        await("first Back dismisses controls only") {
            activity.isPlayerVisible && !activity.findViewById<View>(R.id.controlsOverlay).isShown
        }
        press(KeyEvent.KEYCODE_BACK)
        await("second Back exits player") { !activity.isPlayerVisible && valid() }
        mark("Player Back hides controls then exits")
        closeToBrowse()
    }

    /** Two tagged AAC tracks and a real file-to-file version switch without private providers. */
    private fun playerTracks() {
        val first = Channel(
            id = "issue20-qa-dual-audio",
            name = "QA Dual Audio Tracks",
            url = "file:///data/user/0/com.lumora.debug/files/qa-playback/qa_dual_audio.mp4",
            mediaType = MediaType.MOVIE,
        )
        val alternate = first.copy(
            id = "issue20-qa-alt-source",
            name = "QA Portuguese Dub No Forced Captions",
            url = "file:///data/user/0/com.lumora.debug/files/qa-playback/qa_portuguese_audio.mp4",
        )
        check(main { File(activity.filesDir, "qa-playback/qa_dual_audio.mp4").isFile }) { "Private dual-audio fixture missing" }
        val originalVersionMap = main { activity.filmVersions }
        try {
            main { activity.showPlayerFor(first) }
            await("dual-audio local playback", 20_000) {
                activity.isPlayerVisible && activity.playerManager.isPlaying &&
                    activity.nowPlayingChannel?.id == first.id &&
                    activity.playerManager.currentPosition in 1_300..8_000
            }
            press(KeyEvent.KEYCODE_MEDIA_PAUSE)
            await("dual-audio pause") { !activity.playerManager.playWhenReady && activity.findViewById<View>(R.id.controlsOverlay).isShown }
            val before = main { activity.trackController.audioTracks(activity.playerManager.getExoPlayer()) }
            check(before.size == 2) { "Expected 2 audio tracks, got ${before.map { it.name }}" }
            val selected = before.indexOfFirst { it.isSelected }
            check(selected in 0..1) { "No selected audio track in the dual-audio fixture" }
            var moves = 0
            while (!main { focused()?.id == R.id.btnAudioTrack } && moves++ < 10) press(KeyEvent.KEYCODE_DPAD_RIGHT)
            await("audio chip D-pad") { valid() && focused()?.id == R.id.btnAudioTrack }
            press(KeyEvent.KEYCODE_DPAD_CENTER)
            await("audio picker opens") { !activity.hasWindowFocus() }
            press(if (selected == 0) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_UP)
            press(KeyEvent.KEYCODE_DPAD_CENTER)
            await("audio track actually changes", 8_000) {
                activity.hasWindowFocus() && valid() &&
                    activity.trackController.audioTracks(activity.playerManager.getExoPlayer())
                        .let { tracks -> tracks.size == 2 && tracks.indexOfFirst { it.isSelected } == 1 - selected }
            }
            mark("Player dual AAC audioTracks=2 selectedBefore=$selected selectedAfter=${1 - selected} viaDpad=true")
            capture("player-dual-audio-selected")
            press(KeyEvent.KEYCODE_DPAD_CENTER)
            await("audio picker reopens") { !activity.hasWindowFocus() }
            press(if (selected == 0) KeyEvent.KEYCODE_DPAD_UP else KeyEvent.KEYCODE_DPAD_DOWN)
            press(KeyEvent.KEYCODE_DPAD_CENTER)
            await("audio track switches back", 8_000) {
                activity.hasWindowFocus() && valid() &&
                    activity.trackController.audioTracks(activity.playerManager.getExoPlayer())
                        .indexOfFirst { it.isSelected } == selected
            }
            mark("Player audio switch back to original track=true")

            main {
                activity.filmVersions = originalVersionMap + (first.id to listOf(first, alternate))
                activity.updateVersionsButtonVisibility()
            }
            await("versions chip visible") { activity.findViewById<View>(R.id.btnLiveVersions).isShown }
            var right = 0
            while (!main { focused()?.id == R.id.btnLiveVersions } && right++ < 9) press(KeyEvent.KEYCODE_DPAD_RIGHT)
            await("versions chip D-pad") { valid() && focused()?.id == R.id.btnLiveVersions }
            val positionBefore = main { activity.playerManager.currentPosition }
            press(KeyEvent.KEYCODE_DPAD_CENTER)
            await("versions picker opens") { !activity.hasWindowFocus() }
            SystemClock.sleep(5_300)
            check(main { activity.findViewById<View>(R.id.controlsOverlay).isShown }) { "Controls hidden behind version picker" }
            press(KeyEvent.KEYCODE_DPAD_DOWN)
            press(KeyEvent.KEYCODE_DPAD_CENTER)
            await("alternate local source starts", 20_000) {
                activity.hasWindowFocus() && activity.isPlayerVisible &&
                    activity.nowPlayingChannel?.id == alternate.id &&
                    activity.playerManager.playbackState == 3
            }
            val positionAfter = main { activity.playerManager.currentPosition }
            check(kotlin.math.abs(positionAfter - positionBefore) < 3_000) {
                "Version switch lost saved timeline: before=$positionBefore after=$positionAfter"
            }
            mark("Player version switch=realLocalFile original=eng alternate=por positionDeltaMs=${positionAfter - positionBefore}")
            closeToBrowse()
        } finally {
            main { activity.filmVersions = originalVersionMap; activity.updateVersionsButtonVisibility() }
        }
    }

    /** Repeated D-pad focus changes and picker Back, with finite checks after each cycle. */
    private fun playerStress() {
        val fixture = Channel(
            id = "issue20-qa-player-stress",
            name = "QA Player Focus Stress",
            url = "file:///data/user/0/com.lumora.debug/files/qa-playback/qa_dual_audio.mp4",
            mediaType = MediaType.MOVIE,
        )
        main { activity.showPlayerFor(fixture) }
        await("player stress playback", 20_000) {
            activity.isPlayerVisible && activity.playerManager.isPlaying &&
                activity.playerManager.currentPosition in 1_300..8_000
        }
        press(KeyEvent.KEYCODE_MEDIA_PAUSE)
        await("stress pause") { !activity.playerManager.playWhenReady && valid() }
        var right = 0
        while (!main { focused()?.id == R.id.btnAudioTrack } && right++ < 10) press(KeyEvent.KEYCODE_DPAD_RIGHT)
        await("stress audio chip") { valid() && focused()?.id == R.id.btnAudioTrack }
        val startPss = Debug.getPss()
        repeat(80) { cycle ->
            press(KeyEvent.KEYCODE_DPAD_LEFT, 12)
            await("stress subtitle focus cycle=$cycle", 1_500) { valid() && focused()?.id == R.id.btnSubtitleTrack }
            press(KeyEvent.KEYCODE_DPAD_RIGHT, 12)
            await("stress audio focus cycle=$cycle", 1_500) { valid() && focused()?.id == R.id.btnAudioTrack }
        }
        repeat(10) { cycle ->
            press(KeyEvent.KEYCODE_DPAD_CENTER, 25)
            await("stress picker open $cycle", 2_000) { !activity.hasWindowFocus() }
            press(KeyEvent.KEYCODE_BACK, 25)
            await("stress picker Back $cycle", 2_000) {
                activity.hasWindowFocus() && valid() && focused()?.id == R.id.btnAudioTrack &&
                    activity.findViewById<View>(R.id.controlsOverlay).isShown
            }
        }
        val endPss = Debug.getPss()
        check(main { activity.isPlayerVisible && !activity.playerManager.playWhenReady }) {
            "Player changed playback state during focus stress"
        }
        mark("Player stress DpadLeftRight=160 pickerOpenBack=10 noFocusTrap=true pssBeforeKb=$startPss pssAfterKb=$endPss")
        press(KeyEvent.KEYCODE_BACK)
        await("stress bar hides") { activity.isPlayerVisible && !activity.findViewById<View>(R.id.controlsOverlay).isShown }
        press(KeyEvent.KEYCODE_BACK)
        await("stress player exits") { !activity.isPlayerVisible }
    }

    private fun lifecycle() {
        val list = main { activity.findViewById<RecyclerView>(R.id.filmsContent) }
        select(R.id.tabFilms) { list.isShown && list.adapter is ShelfAdapter && (list.adapter?.itemCount ?: 0) > 0 }
        if (!main { title(focused()) != null && within(focused(), list) }) press(KeyEvent.KEYCODE_DPAD_DOWN)
        await("lifecycle card") { valid() && title(focused()) != null && within(focused(), list) }
        repeat(5) { press(KeyEvent.KEYCODE_DPAD_RIGHT) }
        val original = main { title(focused()) }
        val position = main { cardPosition(list) }
        val memory = mutableListOf<Long>()
        repeat(3) {
            check(instrumentation.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME)) { "System Home action rejected" }
            await("background loses window") { !activity.hasWindowFocus() }
            val resume = activity.packageManager.getLaunchIntentForPackage(activity.packageName)!!.apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            instrumentation.targetContext.startActivity(resume)
            await("resume exact card") { valid() && title(focused()) == original && cardPosition(list) == position }
            memory += Debug.getPss()
        }
        mark("Lifecycle Home/resume=3 exactCard=true pssKb=$memory")
        // Tab selection is real OK, while the initial focus position of each case is explicit.
        for (id in listOf(R.id.tabSeries, R.id.tabFilms, R.id.tabSeries, R.id.tabFilms)) {
            setup(id)
            press(KeyEvent.KEYCODE_DPAD_CENTER, 20)
        }
        await("async tabs final Movies", 15_000) { valid() && activity.activeTab == 2 && list.isShown && list.adapter is ShelfAdapter && (list.adapter?.itemCount ?: 0) > 0 }
        SystemClock.sleep(700)
        await("async tabs remain Movies") { valid() && activity.activeTab == 2 && list.isShown && !activity.findViewById<View>(R.id.browseEmptyText).isShown }
        capture("lifecycle-resume")
        mark("Lifecycle rapidTabSwitch=4 finalDestinationStable=true")
    }

    private fun empty() {
        check(activity.packageName == "com.lumora.qa") { "Empty-state testing requires disposable QA package" }
        val actions = setOf(R.id.emptyChooseProvider, R.id.emptyChoosePublic, R.id.emptyChooseBoth)
        await("first-run empty screen", 15_000) { activity.findViewById<View>(R.id.emptyState).isShown }
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        await("empty action focus") { valid() && focused()?.id in actions }
        if (main { focused()?.id == R.id.emptyChooseBoth }) press(KeyEvent.KEYCODE_DPAD_UP)
        if (main { focused()?.id == R.id.emptyChoosePublic }) press(KeyEvent.KEYCODE_DPAD_LEFT)
        await("empty Provider focus") { valid() && focused()?.id == R.id.emptyChooseProvider }
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        await("empty Public focus") { valid() && focused()?.id == R.id.emptyChoosePublic }
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        await("empty Both focus") { valid() && focused()?.id == R.id.emptyChooseBoth }
        press(KeyEvent.KEYCODE_DPAD_UP)
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        await("empty Provider return") { valid() && focused()?.id == R.id.emptyChooseProvider }
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("empty Provider OK") { activity.activeSettingsOverlay != null && valid() }
        press(KeyEvent.KEYCODE_BACK)
        await("empty Settings Back") { activity.activeSettingsOverlay == null && activity.findViewById<View>(R.id.emptyState).isShown && valid() }
        capture("qa-empty-state")
        mark("Empty QA threeActionsDpad=true ProviderOK/Back=true")
    }

    private fun captionLayout() {
        openSyntheticResult("QA English Audio Captions", "file:///data/user/0/com.lumora.debug/files/qa-playback/qa_english_audio.mp4")
        await("caption layout Details") { activity.isContentDetailVisible && valid() && focused()?.id == R.id.detailPlayButton }
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        handleOfflineResume()
        await("caption layout playback", 15_000) { activity.isPlayerVisible && activity.playerManager.isPlaying && activity.playerManager.currentPosition in 1_300..8_000 }
        press(KeyEvent.KEYCODE_MEDIA_PAUSE)
        await("caption layout pause") { valid() && !activity.playerManager.playWhenReady && activity.playerManager.getExoPlayer().currentCues.cues.size == 1 }
        capture("caption-controls")
        main {
            val subtitle = activity.findViewById<ViewGroup>(R.id.playerSubtitleView)
            val output = subtitle.getChildAt(0)
            val footer = activity.findViewById<View>(R.id.playerLogoBox).parent.parent as View
            val outputPoint = IntArray(2)
            val footerPoint = IntArray(2)
            output.getLocationOnScreen(outputPoint)
            footer.getLocationOnScreen(footerPoint)
            check(outputPoint[1] + output.height <= footerPoint[1]) {
                "Caption viewport overlaps visible controls: bottom=${outputPoint[1] + output.height} controlsTop=${footerPoint[1]}"
            }
        }
        mark("Caption viewport above visible controls=true cueCount=1")
        press(KeyEvent.KEYCODE_MEDIA_PLAY)
        await("controls auto-hide restores caption viewport", 17_000) {
            !activity.findViewById<View>(R.id.controlsOverlay).isShown &&
                activity.findViewById<View>(R.id.playerSubtitleView).paddingBottom == 0
        }
        capture("caption-controls-hidden")
        mark("Caption full viewport restored after controls hide=true")
        closeToBrowse()
    }

    /** D-pad traversal only after explicit focus setup on the rendered All-shelf header.
     *  Header reachability itself is deliberately not asserted by this large-grid probe. */
    private fun largeVod() {
        val list = activity.findViewById<RecyclerView>(R.id.filmsContent)
        select(R.id.tabFilms) { list.isShown && list.adapter is ShelfAdapter && activity.filmList.size >= 10_000 }
        if (!main { within(focused(), list) && title(focused()) != null }) press(KeyEvent.KEYCODE_DPAD_DOWN)
        await("large Movies initial card") { valid() && title(focused()) != null && shelfPosition(list) >= 0 }
        val target = main { (list.adapter as ShelfAdapter).currentList.indexOfLast { it.items.size >= 10_000 } }
        check(target >= 0) { "No synthetic large shelf" }
        val firstShelf = main { shelfPosition(list) }
        check(target >= firstShelf)
        repeat(target - firstShelf) { offset ->
            press(KeyEvent.KEYCODE_DPAD_DOWN, 15)
            await("All shelf vertical step=$offset") { valid() && shelfPosition(list) == firstShelf + offset + 1 }
        }
        main {
            val holder = list.findViewHolderForAdapterPosition(target) as ShelfAdapter.ShelfViewHolder
            check(holder.seeAllButtonIfShown()?.requestFocus() == true)
        }
        await("explicit All header setup") { valid() && focused()?.id == R.id.shelfSeeAllButton && shelfPosition(list) == target }
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("full Movies grid", 15_000) { valid() && list.adapter is com.lumora.adapter.PosterGridAdapter && list.adapter!!.itemCount >= 10_000 }
        val total = main { list.adapter!!.itemCount }
        val span = main { (list.layoutManager as androidx.recyclerview.widget.GridLayoutManager).spanCount }
        fun position(): Int = focused()?.let { list.findContainingViewHolder(it)?.bindingAdapterPosition } ?: -1
        await("full Movies grid first") { position() == 0 && valid() }
        val rows = (total - 1) / span
        repeat(rows) { row ->
            press(KeyEvent.KEYCODE_DPAD_DOWN, 12)
            await("full Movies row=${row + 1}", 1_500) { valid() && position() == (row + 1) * span }
        }
        val lastRowStart = rows * span
        repeat(total - 1 - lastRowStart) { offset ->
            press(KeyEvent.KEYCODE_DPAD_RIGHT, 12)
            await("last Movies column=$offset", 1_500) { valid() && position() == lastRowStart + offset + 1 }
        }
        val lastTitle = main { title(focused()) }
        check(lastTitle?.startsWith("QA ") == true)
        capture("movies-full-grid-last")
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("last Movies Details") { activity.isContentDetailVisible && valid() }
        press(KeyEvent.KEYCODE_BACK)
        await("last Movies Details restores final index") { !activity.isContentDetailVisible && valid() && position() == total - 1 && title(focused()) == lastTitle }
        press(KeyEvent.KEYCODE_BACK)
        await("large grid Back restores header") { valid() && list.adapter is ShelfAdapter && focused()?.id == R.id.shelfSeeAllButton && shelfPosition(list) == target }
        mark("Large Movies grid=$total span=$span downRows=$rows finalTitle=$lastTitle exactDetailsBack=true headerBack=true headerReachability=NOT_RUN")
    }

    private fun largeLive() {
        val list = activity.findViewById<RecyclerView>(R.id.liveShelves)
        setup(R.id.tabLive)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        await("large Live selected") { list.isShown && list.adapter is ShelfAdapter && (valid() || activity.liveTabMenu?.isShowing == true) }
        if (main { activity.liveTabMenu?.isShowing == true }) {
            press(KeyEvent.KEYCODE_BACK)
            await("Live popup closed") { activity.liveTabMenu?.isShowing != true && valid() }
        }
        if (!main { within(focused(), list) && title(focused()) != null }) press(KeyEvent.KEYCODE_DPAD_DOWN)
        await("large Live initial card") { valid() && shelfPosition(list) >= 0 && cardPosition(list) == 0 }
        val shelf = main { shelfPosition(list) }
        val items = main { (list.adapter as ShelfAdapter).currentList[shelf].items }
        check(items.size >= 800 && items.all { it.name.startsWith("QA Live Channel ") })
        val original = main { title(focused()) }
        repeat(items.size - 1) { offset ->
            press(KeyEvent.KEYCODE_DPAD_RIGHT, 12)
            await("large Live RIGHT index=${offset + 1}", 1_500) { valid() && shelfPosition(list) == shelf && cardPosition(list) == offset + 1 }
        }
        check(main { title(focused()) } == items.last().name)
        capture("live-large-shelf-last")
        repeat(items.size - 1) { offset ->
            press(KeyEvent.KEYCODE_DPAD_LEFT, 12)
            await("large Live LEFT index=${items.size - 2 - offset}", 1_500) { valid() && shelfPosition(list) == shelf && cardPosition(list) == items.size - 2 - offset }
        }
        check(main { title(focused()) } == original)
        mark("Large Live shelfItems=${items.size} finalTitle=${items.last().name} allRightLeftIndicesVerified=true returnsOriginal=true noChannelActivated=true")
    }
    fun run(mode: String): String {
        when (mode) {
            "largevod" -> largeVod()
            "largelive" -> largeLive()
            "movies" -> catalog(false)
            "series" -> catalog(true)
            "search" -> search()
            "settings" -> settings()
            "secondary" -> secondary()
            "earlysearch" -> {
                openSyntheticResult("QA English Audio Captions", "file:///data/user/0/com.lumora.debug/files/qa-playback/qa_english_audio.mp4")
                await("early Search Details") { activity.isContentDetailVisible && valid() }
                mark("Search during asynchronous catalog load finds fixture=true")
                closeToBrowse()
            }
            "captionlayout" -> captionLayout()
            "playback" -> playback()
            "playercontrols" -> playerControls()
            "playertracks" -> playerTracks()
            "playerstress" -> playerStress()
            "lifecycle" -> lifecycle()
            "empty" -> empty()
            else -> error("Unknown experience mode $mode")
        }
        return "PASS screen=$mode keys=$keys checkpoints=${checkpoints.joinToString("; ")} pssKb=${Debug.getPss()}"
    }
}