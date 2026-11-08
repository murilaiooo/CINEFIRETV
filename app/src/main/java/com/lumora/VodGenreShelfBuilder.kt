package com.lumora

import com.lumora.model.Channel
import com.lumora.model.ContentShelf
import java.util.Locale

/**
 * Merge all installed catalogs and libraries under genres, not the addon/provider names.
 * A title may belong to several genre shelves; unknown metadata stays reachable in Other.
 */
internal fun buildVodGenreShelves(items: List<Channel>): List<ContentShelf> {
    val genres = VOD_DYNAMIC_BUCKETS.filter { it.first != ADULT_BUCKET_LABEL } + listOf(
        "History" to listOf("history", "historical"),
        "Music" to listOf("music", "musical"),
        "Western" to listOf("western"),
        "Biography" to listOf("biography", "biographical"),
        "War" to listOf("war", "military"),
        "Reality" to listOf("reality"),
        "Talk" to listOf("talk show"),
        ADULT_BUCKET_LABEL to listOf("adult", "erotic")
    )
    val grouped = LinkedHashMap<String, LinkedHashMap<String, Channel>>()
    for (item in items) {
        // Lower-case each description once per title, not once per genre (issue #30): with
        // tens of thousands of addon cards the per-genre lowercase() calls were a large
        // share of the allocation churn on every catalog page.
        val descriptions = (item.genres?.takeIf { it.isNotEmpty() }
            ?: listOfNotNull(item.categoryName, item.group))
            .map { it.lowercase(Locale.ROOT) }
        var matched = false
        for ((name, words) in genres) {
            if (descriptions.any { lower -> words.any(lower::contains) }) {
                grouped.getOrPut(name) { LinkedHashMap() }.putIfAbsent(item.id, item)
                matched = true
            }
        }
        if (!matched) grouped.getOrPut("Other") { LinkedHashMap() }.putIfAbsent(item.id, item)
    }
    return (genres.map { it.first } + "Other").mapNotNull { name ->
        grouped[name]?.takeIf { it.isNotEmpty() }?.let { channels ->
            ContentShelf(title = name, items = channels.values.toList(), categoryId = "genre:$name")
        }
    }
}
