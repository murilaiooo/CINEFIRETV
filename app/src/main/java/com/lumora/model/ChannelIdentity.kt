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

/**
 * DiffUtil identity must not confuse provider collisions or blank stream URLs.
 *
 * Field-by-field and allocation-free on purpose (issue #30): this runs inside DiffUtil
 * over shelves of tens of thousands of cards and inside catalog scans on the main thread.
 * Building two [CatalogIdentityKey]s plus their discriminator strings per comparison
 * produced millions of short-lived objects per refresh and kept the concurrent GC
 * running back to back. The result is the same as comparing [catalogIdentityKey]s.
 */
fun Channel.sameCatalogIdentity(other: Channel): Boolean {
    val kind = identityKind()
    if (kind == IDENTITY_NONE || kind != other.identityKind()) return false
    if (mediaType != other.mediaType || sourceProviderId != other.sourceProviderId ||
        pluginId != other.pluginId || season != other.season || episodeNum != other.episodeNum
    ) return false
    return when (kind) {
        IDENTITY_ID -> id == other.id
        IDENTITY_URL -> url == other.url && name == other.name
        else -> pluginToken == other.pluginToken && name == other.name
    }
}

private const val IDENTITY_NONE = 0
private const val IDENTITY_ID = 1
private const val IDENTITY_URL = 2
private const val IDENTITY_PLUGIN = 3

/** Which field [catalogIdentityKey] would use as its discriminator, without allocating it. */
private fun Channel.identityKind(): Int = when {
    id.isNotBlank() -> IDENTITY_ID
    url.isNotBlank() -> IDENTITY_URL
    !pluginToken.isNullOrBlank() -> IDENTITY_PLUGIN
    else -> IDENTITY_NONE
}

/**
 * First-match lookup by catalog identity for a large, immutable channel list. Replaces
 * `list.firstOrNull { it.sameCatalogIdentity(item) }` linear scans that ran once per
 * Home/Continue Watching tile over every channel (issue #30). Order of [channels] is kept,
 * so the result is the same element the linear scan returned.
 */
class CatalogIdentityIndex(private val channels: List<Channel>) {
    private val byId = HashMap<String, Any>(channels.size * 2)
    private val withoutId = ArrayList<Channel>()

    init {
        for (channel in channels) {
            if (channel.id.isBlank()) {
                withoutId += channel
                continue
            }
            when (val existing = byId[channel.id]) {
                null -> byId[channel.id] = channel
                is Channel -> byId[channel.id] = arrayListOf(existing, channel)
                is MutableList<*> -> @Suppress("UNCHECKED_CAST") (existing as MutableList<Channel>).add(channel)
            }
        }
    }

    fun isFor(list: List<Channel>): Boolean = list === channels

    fun find(item: Channel): Channel? {
        if (item.id.isNotBlank()) {
            return when (val candidates = byId[item.id]) {
                null -> null
                is Channel -> candidates.takeIf { it.sameCatalogIdentity(item) }
                else -> (candidates as List<*>).firstOrNull { (it as Channel).sameCatalogIdentity(item) } as Channel?
            }
        }
        return withoutId.firstOrNull { it.sameCatalogIdentity(item) }
    }
}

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
