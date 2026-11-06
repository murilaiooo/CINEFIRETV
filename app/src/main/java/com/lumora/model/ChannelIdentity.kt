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

/** The identity of an actual requested source, including the provider that owns its id. */
fun Channel.playbackSourceIdentity(): Any = catalogIdentityKey() ?: this

/** Reject callbacks that finished after another title with a reused id started playing. */
fun Channel?.matchesPlaybackRequest(expected: Channel): Boolean =
    this != null && playbackSourceIdentity() == expected.playbackSourceIdentity()

/** A delayed source-search event may act only while its picker or its own playback is current. */
fun streamFindSessionActive(
    currentEpoch: Long,
    searchEpoch: Long,
    nowPlaying: Channel?,
    ownedPlayback: Channel?,
    pickerVisible: Boolean
): Boolean = currentEpoch == searchEpoch && if (ownedPlayback == null) {
    pickerVisible
} else {
    nowPlaying.matchesPlaybackRequest(ownedPlayback)
}

/** Other copies of the same grouped title, without excluding a different provider's id twin. */
fun vodAlternativeCandidates(
    versions: List<Channel>,
    current: Channel,
    tried: Set<Any> = emptySet()
): List<Channel> {
    val currentKey = current.playbackSourceIdentity()
    return versions.filter { candidate ->
        val key = candidate.playbackSourceIdentity()
        key != currentKey && key !in tried
    }
}

/** Dead-source cooldowns must not poison unrelated content with the same Xtream id. */
fun Channel.deadStreamScopedKey(): String = "dead-v2:${playbackSourceIdentity()}"

/** Per-copy watch progress, stable across signed URL refreshes when an id exists. */
fun Channel.playbackProgressKey(): String =
    catalogIdentityKey()?.let { "progress-v2:$it" }.orEmpty()
