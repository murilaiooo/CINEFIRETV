package com.lumora.adapter

import com.lumora.model.playbackSourceIdentity

/** Media and individual programme cards must never share a return identity. */
internal data class SearchResultKey(val channel: Any, val programme: String? = null,
    val startsAt: Long? = null)

internal fun SearchResultItem.searchResultKey(): SearchResultKey = when (this) {
    is SearchResultItem.Media -> SearchResultKey(channel.playbackSourceIdentity())
    is SearchResultItem.Epg -> SearchResultKey(program.channel.playbackSourceIdentity(),
        program.programTitle, program.startTimestamp)
}

/** Preserve the order already offered to the remote user; append late provider results. */
internal fun stableSearchOrder(previous: List<SearchResultItem>, incoming: List<SearchResultItem>,
    complete: Boolean): List<SearchResultItem> {
    val byKey = incoming.associateBy { it.searchResultKey() }
    val output = ArrayList<SearchResultItem>(maxOf(previous.size, incoming.size))
    val seen = HashSet<SearchResultKey>()
    for (old in previous) {
        val key = old.searchResultKey()
        if (!seen.add(key)) continue
        val updated = byKey[key]
        if (updated != null) output += updated else if (!complete) output += old
    }
    for (item in incoming) if (seen.add(item.searchResultKey())) output += item
    return output
}

internal data class SearchReturnState(
    val query: String,
    val filter: String,
    val cursor: Int,
    val results: List<SearchResultItem>,
    val displayedCount: Int,
    val selected: SearchResultKey,
    val anchor: SearchResultKey?,
    val anchorOffset: Int,
    val complete: Boolean,
    val nextMetadataPage: Int? = null,
    val metadataUnavailable: Boolean = false
) {
    fun visibleCount(): Int {
        val selectedIndex = results.indexOfFirst { it.searchResultKey() == selected }
        return maxOf(displayedCount, selectedIndex + 1).coerceIn(0, results.size)
    }
}
