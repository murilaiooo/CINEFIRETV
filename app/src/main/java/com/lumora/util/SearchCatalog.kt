// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora.util

import com.lumora.model.Channel
import com.lumora.model.ContentShelf
import com.lumora.model.MediaType
import com.lumora.model.catalogIdentityKey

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
    // Add-on cards often state no year; the first (most popular) remote title of that name is
    // the same show, and lends the card its year instead of appearing beside it.
    val undated = HashMap<String, Int>()
    fun titleKey(channel: Channel): String {
        // One pass, one builder: the old map/joinToString/Regex chain allocated a String
        // per character of every local result on every keystroke (issue #33).
        val lower = channel.name.lowercase(java.util.Locale.ROOT)
        val sb = StringBuilder(lower.length)
        var space = false
        for (c in lower) {
            if (c.isLetterOrDigit()) {
                if (space && sb.isNotEmpty()) sb.append(' ')
                sb.append(c); space = false
            } else space = true
        }
        val normalized = sb.toString()
        return "${channel.mediaType}:$normalized:${channel.year.orEmpty()}"
    }
    fun remember(channel: Channel) {
        channel.tmdbId?.takeIf { it.isNotBlank() }
            ?.let { ids.add("${channel.mediaType}:$it") }
        names.add(titleKey(channel))
    }
    local.forEachIndexed { index, channel ->
        remember(channel)
        if (channel.mediaType != MediaType.LIVE && channel.year.isNullOrBlank()) undated.putIfAbsent(titleKey(channel), index)
    }
    for (channel in remote) {
        if (channel.mediaType == MediaType.LIVE ||
            (filter != null && channel.mediaType != filter)) continue
        val id = channel.tmdbId?.takeIf { it.isNotBlank() }
            ?.let { "${channel.mediaType}:$it" }
        val nameKey = titleKey(channel)
        if ((id != null && id in ids) || nameKey in names) continue
        val twin = channel.year?.takeIf { it.isNotBlank() }?.let { undated.remove(nameKey.removeSuffix(it)) }
        if (twin != null) {
            result[twin] = result[twin].copy(year = channel.year)
            remember(channel)
            continue
        }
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

/**
 * Case- and accent-folded form of a title for instant search (issue #33): "Pokémon" and
 * "POKEMON" both become "pokemon", Arabic diacritics are dropped the same way. Computed
 * once per catalog entry by [SearchKeyCache], never per keystroke.
 */
fun searchKey(text: String): String {
    var ascii = true
    for (c in text) if (c.code >= 0x80) { ascii = false; break }
    if (ascii) return text.lowercase(java.util.Locale.ROOT)
    val decomposed = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
    val out = StringBuilder(decomposed.length)
    for (c in decomposed) {
        if (Character.getType(c) != Character.NON_SPACING_MARK.toInt()) out.append(c)
    }
    return out.toString().lowercase(java.util.Locale.ROOT)
}

/** [key] without a trailing release year or bracketed tag: "breaking bad (2008)" -> "breaking bad". */
internal fun bareTitleKey(key: String): String {
    var current = key.trimEnd()
    while (true) {
        val match = TRAILING_TAG.find(current) ?: break
        if (match.range.first == 0) break
        current = current.substring(0, match.range.first).trimEnd()
    }
    return current.trimEnd(' ', '-', '|', ':', '.')
}

private val TRAILING_TAG = Regex("""\s*(?:\((?:19|20)\d{2}\)|\[[^\]]*]|[-|]\s*(?:19|20)\d{2}|(?:19|20)\d{2})$""")

/**
 * Lower is better: exact title (also ignoring a trailing year/tag), then prefix, then a
 * word-boundary hit, then any substring. Inputs are already [searchKey]-folded.
 */
internal fun searchRankKey(key: String, query: String): Int = when {
    key == query -> 0
    // Only a prefix hit can be "the exact title plus a year/tag", so the tag regex runs
    // for prefix hits alone, not for every substring hit of a short query.
    key.startsWith(query) -> if (bareTitleKey(key) == query) 0 else 1
    wordBoundaryHit(key, query) -> 2
    else -> 3
}

/**
 * True when [query] (letters and digits only) appears in [key] once its spaces and punctuation
 * are skipped: "homem aranha" finds "Homem-Aranha" and "cazetv" finds "Caze TV". Walks the key
 * in place, because this runs over the whole catalog on every keystroke.
 */
internal fun looselyContains(key: String, query: String): Boolean {
    if (query.length < 3) return false
    for (start in key.indices) {
        if (key[start] != query[0]) continue
        var i = start
        var matched = 0
        while (i < key.length) {
            val c = key[i++]
            if (!c.isLetterOrDigit()) continue
            if (c != query[matched]) break
            if (++matched == query.length) return true
        }
    }
    return false
}

private fun wordBoundaryHit(key: String, query: String): Boolean {
    var from = key.indexOf(query, 1)
    while (from > 0) {
        if (!key[from - 1].isLetterOrDigit()) return true
        from = key.indexOf(query, from + 1)
    }
    return false
}

/**
 * Folded search keys per catalog list instance. Catalog lists are immutable snapshots that
 * are replaced, never mutated, on provider refresh, so identity is a safe cache key; a small
 * bounded set of entries covers live/films/series and plugin shelves at once.
 */
class SearchKeyCache(private val maxLists: Int = 64) {
    private val entries = LinkedHashMap<Int, MutableList<Pair<List<Channel>, Array<String>>>>()
    private var count = 0

    @Synchronized
    fun keysFor(list: List<Channel>): Array<String> {
        val hash = System.identityHashCode(list)
        entries[hash]?.firstOrNull { it.first === list }?.let { return it.second }
        val keys = Array(list.size) { searchKey(list[it].name) }
        entries.getOrPut(hash) { ArrayList(1) }.add(list to keys)
        if (++count > maxLists) {
            val eldest = entries.keys.first()
            count -= entries.remove(eldest)?.size ?: 0
        }
        return keys
    }
}

/**
 * Local catalog search over every searchable list (issue #33): substring match on the
 * folded key, de-duplicated by catalog identity, ranked exact > prefix > word > substring,
 * then alphabetically. Nothing is truncated here; the UI pages the result.
 */
fun searchCatalog(
    live: List<Channel>,
    films: List<Channel>,
    series: List<Channel>,
    pluginFilmShelves: List<ContentShelf>,
    pluginSeriesShelves: List<ContentShelf>,
    filter: MediaType?,
    query: String,
    cache: SearchKeyCache,
): List<Channel> {
    val q = searchKey(query.trim())
    if (q.isEmpty()) return emptyList()
    val looseQuery = q.filter(Char::isLetterOrDigit)
    val lists = ArrayList<List<Channel>>()
    if (filter == null || filter == MediaType.LIVE) lists += live
    if (filter == null || filter == MediaType.MOVIE) { lists += films; pluginFilmShelves.forEach { lists += it.items } }
    if (filter == null || filter == MediaType.SERIES) { lists += series; pluginSeriesShelves.forEach { lists += it.items } }
    class Hit(val channel: Channel, val key: String, val rank: Int)
    val hits = ArrayList<Hit>()
    val seen = HashSet<Any>()
    for (list in lists) {
        val keys = cache.keysFor(list)
        for (i in keys.indices) {
            val key = keys[i]
            val direct = key.contains(q)
            if (!direct && !looselyContains(key, looseQuery)) continue
            val channel = list[i]
            if (seen.add(channel.catalogIdentityKey() ?: channel)) {
                hits += Hit(channel, key, if (direct) searchRankKey(key, q) else 4)
            }
        }
    }
    hits.sortWith(compareBy<Hit>({ it.rank }, { it.key }))
    return dropUndatedTwins(hits.map { it.channel })
}

/**
 * Ranks an already-merged result list (local + TMDB) without re-folding per comparison. Equal
 * ranks keep the order they arrived in: the viewer's own titles, then TMDB from the most to the
 * least known, so "Pulp Fiction" is not listed after an obscure "Pulp Fiction Art".
 */
fun rankSearchResults(items: List<Channel>, query: String): List<Channel> {
    val q = searchKey(query.trim())
    val ranked = items.map { channel -> channel to searchRankKey(searchKey(channel.name), q) }
    return dropUndatedTwins(ranked.sortedBy { it.second }.map { it.first })
}

/**
 * Two add-ons can list the same show, one with its year and one without. The undated card adds
 * nothing (neither carries a stream of its own), so only the dated one stays. Provider entries
 * are never touched: each is a real, separately playable copy.
 */
internal fun dropUndatedTwins(items: List<Channel>): List<Channel> {
    fun Channel.isCard() = id.startsWith("stremio-catalog:") && url.isBlank()
    val dated = items.filter { it.isCard() && !it.year.isNullOrBlank() }.mapTo(HashSet()) { it.mediaType to searchKey(it.name) }
    if (dated.isEmpty()) return items
    return items.filterNot { it.isCard() && it.year.isNullOrBlank() && (it.mediaType to searchKey(it.name)) in dated }
}
