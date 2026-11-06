// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora.model

/** A provider-scoped row identity, distinct from playback URL and display position. */
data class CatalogIdentityKey(
    val type: MediaType,
    val providerId: String?,
    val pluginId: String?,
    val season: Int?,
    val episode: Int?,
    val discriminator: String
)

/**
 * IDs are scoped to providers. Empty URLs are normal for series and unresolved
 * plugin catalogs; they must never make unrelated titles equal.
 *
 * An ID survives signed URL refreshes. Without one, require a real URL or plugin
 * token plus the displayed name to avoid conflating two different titles.
 */
fun Channel.catalogIdentityKey(): CatalogIdentityKey? {
    val discriminator = when {
        id.isNotBlank() -> "id:$id"
        url.isNotBlank() -> "url:$url|name:$name"
        !pluginToken.isNullOrBlank() -> "plugin:$pluginToken|name:$name"
        else -> return null
    }
    return CatalogIdentityKey(
        type = mediaType,
        providerId = sourceProviderId,
        pluginId = pluginId,
        season = season,
        episode = episodeNum,
        discriminator = discriminator
    )
}

/** DiffUtil identity must not confuse provider collisions or blank stream URLs. */
fun Channel.sameCatalogIdentity(other: Channel): Boolean =
    catalogIdentityKey()?.let { it == other.catalogIdentityKey() } == true
