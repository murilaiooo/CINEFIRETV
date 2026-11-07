package com.lumora.catalog

import android.content.Context
import android.util.Log
import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.util.cleanVodTitle
import java.io.Reader
import java.text.Normalizer
import java.util.Locale

/**
 * The user-supplied Cinejoy TV index, scoped by TMDB television show + season + episode.
 * Rejects missing episode URLs, ID mismatches, ambiguous show aliases and mirrored specials.
 * Never manufactures links or assigns one show's stream to another.
 */
internal class ImportedSeriesSources private constructor(
    private val episodesByShow: Map<String, Map<Episode, String>>,
    private val showIdsByTitleYear: Map<String, String>,
    val skippedMirroredSpecials: Int,
    val missingEpisodeLinks: Int,
) {
    internal data class Episode(val season: Int, val number: Int)

    val seriesCount: Int get() = episodesByShow.size
    val episodeCount: Int get() = episodesByShow.values.sumOf { it.size }

    fun hasSeries(item: Channel): Boolean =
        item.mediaType == MediaType.SERIES && showIdFor(item)?.let(episodesByShow::containsKey) == true

    fun sourceFor(item: Channel, season: Int?, episode: Int?): Channel? {
        if (item.mediaType != MediaType.SERIES || season == null || episode == null ||
            season <= 0 || episode <= 0) return null
        val showId = showIdFor(item) ?: return null
        val url = episodesByShow[showId]?.get(Episode(season, episode)) ?: return null
        return item.copy(
            id = "importedvod:series:$showId:s${season}e$episode",
            tmdbId = showId,
            mediaType = MediaType.SERIES,
            season = season,
            episodeNum = episode,
            url = url,
            streamHeaders = mapOf(
                "Referer" to "https://cinejoy.pk/",
                "Origin" to "https://cinejoy.pk",
            ),
        )
    }

    private fun showIdFor(item: Channel): String? {
        val explicit = item.tmdbId?.takeIf { it.isNotBlank() && it.all(Char::isDigit) }
            ?: Regex("""^tmdb:tv:(\d+)$""").matchEntire(item.id)?.groupValues?.get(1)
        return explicit ?: titleYearKey(item.name, item.year)?.let(showIdsByTitleYear::get)
    }

    companion object {
        private const val ASSET_NAME = "cinejoy_series_sources.txt"
        private const val TAG = "ImportedSeriesSources"
        private val showRow = Regex("""^(.+?) \((\d{4})\)\s+[—-]\s+TMDB\s+(\d+)\s+[—-]\s+\d+ links /.*$""")
        private val seasonRow = Regex("""^\s*Temporada\s+(\d+)(?:\s+\(especiais\))?:\s*$""")
        private val episodeRow = Regex("""^\s+E(\d+):\s+(.+)$""")
        private val hlsUrl = Regex("""^https://lightspeed\.st/hls/[0-9a-fA-F-]{36}/\d+/master\.m3u8$""")
        private val yearAtEnd = Regex("""(?:\s*[-–—]\s*|\s*\()((?:19|20)\d{2})\)?\s*$""")
        private val marks = Regex("""\p{M}+""")
        private val nonWord = Regex("""[^\p{L}\p{N}]+""")
        @Volatile private var cached: ImportedSeriesSources? = null

        fun get(context: Context): ImportedSeriesSources {
            cached?.let { return it }
            return synchronized(this) {
                cached ?: run {
                    val result = try {
                        context.applicationContext.assets.open(ASSET_NAME)
                            .bufferedReader(Charsets.UTF_8).use(::parse)
                    } catch (e: Exception) {
                        Log.e(TAG, "Could not load supplied series index", e)
                        ImportedSeriesSources(emptyMap(), emptyMap(), 0, 0)
                    }
                    cached = result
                    result
                }
            }
        }

        private fun titleYearKey(name: String, declaredYear: String?): String? {
            val suffix = yearAtEnd.find(name)
            val year = declaredYear?.takeIf { it.matches(Regex("""(?:19|20)\d{2}""")) }
                ?: suffix?.groupValues?.get(1) ?: return null
            val withoutSuffix = suffix?.let { name.removeRange(it.range) } ?: name
            val normalized = Normalizer.normalize(
                cleanVodTitle(withoutSuffix), Normalizer.Form.NFKD,
            ).replace(marks, "").lowercase(Locale.ROOT).replace(nonWord, " ").trim()
            if (normalized.isBlank()) return null
            val words = normalized.split(" ")
            val short = if (words.size > 1 && words.first() in
                setOf("the", "a", "an", "o", "os", "as", "um", "uma")
            ) words.drop(1).joinToString(" ") else normalized
            return "$short|$year"
        }

        fun parse(reader: Reader): ImportedSeriesSources {
            val byShow = LinkedHashMap<String, MutableMap<Episode, String>>()
            val titleToId = LinkedHashMap<String, String>()
            val ambiguous = HashSet<String>()
            var activeShow: String? = null
            var activeSeason: Int? = null
            var skippedSpecials = 0
            var missing = 0
            val usedByUrl = HashMap<String, Pair<String, Episode>>()

            reader.buffered().useLines { lines ->
                lines.forEach { line ->
                    val show = showRow.matchEntire(line)
                    if (show != null) {
                        val (title, year, id) = show.destructured
                        activeShow = id
                        activeSeason = null
                        byShow.getOrPut(id) { LinkedHashMap() }
                        val alias = titleYearKey(title, year)
                        if (alias != null && alias !in ambiguous) {
                            val old = titleToId[alias]
                            if (old != null && old != id) {
                                titleToId.remove(alias)
                                ambiguous.add(alias)
                            } else titleToId[alias] = id
                        }
                        return@forEach
                    }
                    val season = seasonRow.matchEntire(line)
                    if (season != null) {
                        activeSeason = season.groupValues[1].toIntOrNull()
                        return@forEach
                    }
                    val episode = episodeRow.matchEntire(line) ?: return@forEach
                    val id = activeShow ?: return@forEach
                    val seasonNumber = activeSeason ?: return@forEach
                    val number = episode.groupValues[1].toIntOrNull() ?: return@forEach
                    val url = episode.groupValues[2].trim()
                    if (!hlsUrl.matches(url)) {
                        if (seasonNumber > 0) missing++
                        return@forEach
                    }
                    // The source file duplicates every nonempty Season 0 entry from
                    // Season 1. Treating those streams as TMDB specials mislabels scenes.
                    if (seasonNumber == 0) {
                        skippedSpecials++
                        return@forEach
                    }
                    val coordinate = Episode(seasonNumber, number)
                    val previous = byShow.getValue(id).putIfAbsent(coordinate, url)
                    require(previous == null || previous == url) {
                        "Conflicting HLS for series TMDB=$id S${seasonNumber}E$number"
                    }
                    val owner = usedByUrl.putIfAbsent(url, id to coordinate)
                    require(owner == null || owner == (id to coordinate)) {
                        "Same series HLS claimed by two different episodes: $owner vs $id $coordinate"
                    }
                }
            }
            return ImportedSeriesSources(
                byShow.filterValues { it.isNotEmpty() },
                titleToId.filterValues(byShow::containsKey),
                skippedSpecials, missing,
            )
        }
    }
}
