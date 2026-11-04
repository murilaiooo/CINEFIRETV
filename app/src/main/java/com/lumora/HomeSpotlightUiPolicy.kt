package com.lumora

import com.lumora.model.MediaType

/** Presentation-only choices for artwork and provider labels in the Home spotlight. */
internal object HomeSpotlightUiPolicy {
    fun artworkCandidates(backdrop: String?, poster: String?, logo: String?): List<String> =
        listOfNotNull(backdrop, poster, logo)
            .map(String::trim)
            .filter(String::isNotBlank)
            .distinct()

    /** Only an actual movie/series backdrop earns full bleed. A live channel logo, even
     *  when mislabelled as a backdrop, must not become a giant billboard behind the nav. */
    fun shouldContainArtwork(mediaType: MediaType, selectedUrl: String, backdropUrl: String?): Boolean =
        mediaType == MediaType.LIVE || backdropUrl.isNullOrBlank() || selectedUrl != backdropUrl

    /** Providers often send "Education;Outdoor" or pipe-separated categories verbatim. */
    fun categoryLabel(raw: String): String = raw.split(';', '|')
        .map(String::trim)
        .filter(String::isNotBlank)
        .distinct()
        .joinToString(" · ")
}
