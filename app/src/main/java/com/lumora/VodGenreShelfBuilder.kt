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
        val descriptions = item.genres?.takeIf { it.isNotEmpty() }
            ?: listOfNotNull(item.categoryName, item.group)
        val matches = genres.asSequence().filter { (_, words) ->
            descriptions.any { description ->
                val lower = description.lowercase(Locale.ROOT)
                words.any(lower::contains)
            }
        }.map { it.first }.toList()
        for (name in matches.ifEmpty { listOf("Other") }) {
            grouped.getOrPut(name) { LinkedHashMap() }.putIfAbsent(item.id, item)
        }
    }
    return (genres.map { it.first } + "Other").mapNotNull { name ->
        grouped[name]?.takeIf { it.isNotEmpty() }?.let { channels ->
            ContentShelf(title = name, items = channels.values.toList(), categoryId = "genre:$name")
        }
    }
}
