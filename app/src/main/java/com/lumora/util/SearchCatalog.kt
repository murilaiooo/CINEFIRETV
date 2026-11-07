// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora.util

import com.lumora.model.Channel
import com.lumora.model.ContentShelf
import com.lumora.model.MediaType

/**
 * Search must cover everything a viewer can open in Films/Series, including plugin
 * shelves that are not part of the base IPTV/media-server filmList/seriesList.
 * Lazy sequences avoid copying a large catalog before filtering a short query.
 */
/**
 * Search combines TMDB metadata and the configured providers without duplicate
 * posters for the same movie/year. A local copy wins so its playback metadata stays.
 */
fun mergeTmdbSearchTitles(
    local: List<Channel>,
    remote: List<Channel>,
    filter: MediaType?,
): List<Channel> {
    if (filter == MediaType.LIVE || remote.isEmpty()) return local
    val result = ArrayList<Channel>(local.size + remote.size)
    result.addAll(local)
    val ids = HashSet<String>()
    val names = HashSet<String>()
    fun titleKey(channel: Channel): String {
        val normalized = channel.name.lowercase(java.util.Locale.ROOT)
            .map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("")
            .replace(Regex("\\s+"), " ").trim()
        return "${channel.mediaType}:$normalized:${channel.year.orEmpty()}"
    }
    fun remember(channel: Channel) {
        channel.tmdbId?.takeIf { it.isNotBlank() }
            ?.let { ids.add("${channel.mediaType}:$it") }
        names.add(titleKey(channel))
    }
    local.forEach(::remember)
    for (channel in remote) {
        if (channel.mediaType == MediaType.LIVE ||
            (filter != null && channel.mediaType != filter)) continue
        val id = channel.tmdbId?.takeIf { it.isNotBlank() }
            ?.let { "${channel.mediaType}:$it" }
        val nameKey = titleKey(channel)
        if ((id != null && id in ids) || nameKey in names) continue
        result.add(channel)
        remember(channel)
    }
    return result
}

fun searchableCatalogEntries(
    live: List<Channel>,
    films: List<Channel>,
    series: List<Channel>,
    pluginFilmShelves: List<ContentShelf>,
    pluginSeriesShelves: List<ContentShelf>,
    filter: MediaType?
): Sequence<Channel> {
    val pluginFilms = pluginFilmShelves.asSequence().flatMap { it.items.asSequence() }
    val pluginSeries = pluginSeriesShelves.asSequence().flatMap { it.items.asSequence() }
    return when (filter) {
        null -> sequenceOf(live.asSequence(), films.asSequence(), series.asSequence(),
            pluginFilms, pluginSeries).flatten()
        MediaType.LIVE -> live.asSequence()
        MediaType.MOVIE -> sequenceOf(films.asSequence(), pluginFilms).flatten()
        MediaType.SERIES -> sequenceOf(series.asSequence(), pluginSeries).flatten()
    }
}
