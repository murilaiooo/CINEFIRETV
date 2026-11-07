package com.lumora.catalog

import com.lumora.model.Channel
import com.lumora.model.MediaType

/** Known season/episode counts form an index; the selected season loads its metadata lazily. */
internal fun catalogEpisodeIndex(show:Channel,season:Int,count:Int):List<Channel> = (1..count).map {number->
    Channel(id="${show.id}:s${season}e$number",name="E%02d".format(number),url="",
        mediaType=MediaType.SERIES,episodeNum=number,season=season,
        tmdbId=show.tmdbId,categoryId=show.id,categoryName=show.name,group=show.group,backdropUrl=show.backdropUrl)
}

/** A metadata index row has an episode number but cannot be queued before its air date is known. */
internal fun isUnverifiedCatalogEpisode(episode: Channel): Boolean {
    val parent = episode.categoryId ?: return false
    val season = episode.season ?: return false
    val number = episode.episodeNum ?: return false
    return episode.id == "$parent:s${season}e$number" &&
        episode.url.isBlank() && episode.stalkerCmd.isNullOrBlank() &&
        com.lumora.util.daysUntilAirDate(episode.releaseDate) == null
}
