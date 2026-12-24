package com.lumora

import com.lumora.plugin.PluginSubtitle
import com.lumora.model.catalogIdentityKey
import kotlinx.coroutines.launch
import com.lumora.plugin.ResolveResult
import com.lumora.scraper.bridge.ScraperCatalog

internal class ResolvedDirectCandidate(
    val url: String, val headers: Map<String,String>, val subtitles: List<PluginSubtitle>,
    val audio: String?, val mimeType: String?, val tokenQuery: String? = null
) {
    override fun toString() = "ResolvedDirectCandidate(redacted)"
}

internal suspend fun resolveDirectCandidate(source: FoundSource, activity: MainActivity,
    season: Int?, episode: Int?): ResolvedDirectCandidate? {
    if (source.isTorrent) return null
    val result = when (source) {
        is FoundSource.FromImported -> ResolvedDirectCandidate(source.channel.url,
            source.channel.streamHeaders.orEmpty(), emptyList(), null, hlsMimeIfLooksLikeHls(source.channel.url))
        is FoundSource.FromPlugin -> {
            val resolved = activity.jsPluginEngine.resolve(activity.pluginScriptManager.readSource(source.plugin),
                source.result.token, season, episode) as? ResolveResult.Ready ?: return null
            ResolvedDirectCandidate(resolved.url,resolved.headers,resolved.subtitles,
                resolved.audio ?: source.result.audio,hlsMimeIfLooksLikeHls(resolved.url))
        }
        is FoundSource.FromSite -> {
            val video = ScraperCatalog.resolve(source.source) ?: return null
            ResolvedDirectCandidate(video.source, video.headers.orEmpty(),
                video.subtitles.map { PluginSubtitle(it.file,it.label,null,it.default) },null,
                video.type?.takeIf { it.isNotBlank() } ?: hlsMimeIfLooksLikeHls(video.source),
                video.source.takeIf { video.maintainToken }?.substringAfter('?', "")?.takeIf { it.isNotBlank() })
        }
        is FoundSource.FromStremio -> {
            val url = source.stream.url ?: return null
            ResolvedDirectCandidate(url,source.stream.headers,source.stream.subtitles,null,hlsMimeIfLooksLikeHls(url))
        }
    }
    return result.takeIf { isAllowedNonTorrentDirectUrl(it.url) }
}

/** Existing library paths still own authentication, DRM, file permissions and episode lookup. */
internal fun MainActivity.compatibleLibraryCandidates(item: com.lumora.model.Channel): List<com.lumora.model.Channel> {
    val list = when (item.mediaType) {
        com.lumora.model.MediaType.MOVIE -> com.lumora.util.versionGroupContaining(filmVersions,item).orEmpty() +
            filmList.filter { it.catalogIdentityKey() == item.catalogIdentityKey() }
        com.lumora.model.MediaType.SERIES -> com.lumora.util.versionGroupContaining(seriesVersions,item).orEmpty() +
            seriesList.filter { it.catalogIdentityKey() == item.catalogIdentityKey() }
        else -> emptyList()
    }
    return list.filter { ch ->
        ch.isOwnLibrary || !ch.stalkerCmd.isNullOrBlank() ||
            (ch.mediaType == com.lumora.model.MediaType.SERIES && ch.sourceProviderId != null) ||
            (ch.url.isNotBlank() && !isTorrentHandOff(ch.url))
    }.distinctBy { it.streamCandidate().id }
}

internal fun MainActivity.playLibraryCandidate(channel: com.lumora.model.Channel,
    item: com.lumora.model.Channel, season: Int?, episode: Int?, epoch: Long, resume: Long?) {
    if (findSearchEpoch != epoch) return
    if (channel.mediaType != com.lumora.model.MediaType.SERIES) {
        hideContentDetail()
        showPlayerFor(channel,resumeFromMs = resume)
        detailReturnItem = item
        return
    }
    if (season == null || episode == null) {
        showContentDetail(channel)
        return
    }
    scope.launch {
        val seasons = try { kotlinx.coroutines.withTimeoutOrNull(15_000) { loadSeriesContent(channel).second }.orEmpty() }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { emptyList() }
        if (findSearchEpoch != epoch) return@launch
        val match = seasons.firstNotNullOfOrNull { (label, episodes) ->
            val number = episodes.firstNotNullOfOrNull { seasonNumberOf(it) }
                ?: Regex("\\d+").find(label)?.value?.toIntOrNull()
            if (number != season) null else episodes.firstOrNull { it.episodeNum == episode }
        }
        if (match == null) { scraperToast(getString(R.string.play_source_failed)); return@launch }
        hideContentDetail()
        showPlayerFor(match,resumeFromMs = resume)
        detailReturnItem = item
        currentEpisodeQueue = seasons.firstOrNull { (_, eps) -> eps.any { it.catalogIdentityKey() == match.catalogIdentityKey() } }?.second ?: listOf(match)
        currentEpisodeQueueIndex = currentEpisodeQueue.indexOfFirst { it.catalogIdentityKey() == match.catalogIdentityKey() }
        currentSeriesVersionContext = channel to compatibleLibraryCandidates(item)
        updateVersionsButtonVisibility()
    }
}
