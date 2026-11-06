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
