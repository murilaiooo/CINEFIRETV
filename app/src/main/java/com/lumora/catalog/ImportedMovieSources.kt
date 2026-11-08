package com.lumora.catalog

import android.content.Context
import android.util.Log
import com.lumora.model.Channel
import com.lumora.model.MediaType
import com.lumora.util.cleanVodTitle
import java.io.File
import java.io.Reader
import java.text.Normalizer
import java.util.Locale

/**
 * Read-only index of the real movie links supplied by the user.
 * Primary association: authoritative TMDB movie ID.
 * Provider copies with no TMDB ID may use strict normalized title + release year, never
 * substring/fuzzy search. Ambiguous title/year combinations are discarded.
 *
 * Nothing here modifies configured IPTV, Stremio, plugin or personal data.
 */
internal class ImportedMovieSources private constructor(
    private val urlsByMovieId: Map<String, String>,
    private val movieIdsByTitleYear: Map<String, String>,
) {
    val size: Int get() = urlsByMovieId.size

    fun sourceFor(item: Channel): Channel? {
        if (item.mediaType != MediaType.MOVIE) return null

        val declaredId = item.tmdbId?.takeIf { it.isNotBlank() && it.all(Char::isDigit) }
        val movieId = if (declaredId != null) declaredId
            else titleYearKey(item.name, item.year)?.let(movieIdsByTitleYear::get)
        val url = movieId?.let(urlsByMovieId::get) ?: return null
        return item.copy(
            id = "importedvod:movie:$movieId",
            tmdbId = movieId, // Ensure the imported version always carries its verified movie ID.
            url = url,
            streamHeaders = mapOf(
                "Referer" to "https://cinejoy.pk/",
                // HTTP Origin is only scheme + authority, without the Referer's trailing slash.
                "Origin" to "https://cinejoy.pk",
            ),
        )
    }

    /** Merge a private, additive index without replacing an existing user's film source.
     * Ambiguous title/year keys are dropped; authoritative TMDB IDs remain distinct. */
    internal fun withAdditionalSources(extra: ImportedMovieSources): ImportedMovieSources {
        val combinedUrls = LinkedHashMap(urlsByMovieId)
        for ((id, url) in extra.urlsByMovieId) combinedUrls.putIfAbsent(id, url)
        val combinedTitles = LinkedHashMap(movieIdsByTitleYear)
        val collisions = HashSet<String>()
        for ((key, id) in extra.movieIdsByTitleYear) {
            if (key in collisions) continue
            val existing = combinedTitles[key]
            if (existing == null) combinedTitles[key] = id
            else if (existing != id) {
                combinedTitles.remove(key)
                collisions.add(key)
            }
        }
        return ImportedMovieSources(combinedUrls, combinedTitles)
    }

    companion object {
        private const val ASSET_NAME = "cinejoy_movie_sources.txt"
        private const val TAG = "ImportedMovieSources"
        // Only accept real file entries with an explicit year AND a numeric TMDB movie ID.
        private val movieEntry = Regex("""^\s*\d+\.\s+(.+)\s+\((\d{4})\)\s+[-–—]\s+TMDB\s+(\d+)\s*$""")
        private val allowedHlsUrl = Regex(
            """^https://lightspeed\.st/hls/[0-9a-fA-F-]{36}/\d+/master\.m3u8$"""
        )
        private val trailingYear = Regex("""(?:\s*[-–—]\s*|\s*\()((?:19|20)\d{2})\)?\s*$""")
        private val normalizeNonWord = Regex("""[^\p{L}\p{N}]+""")
        private val combiningMarks = Regex("""\p{M}+""")
        @Volatile private var cached: ImportedMovieSources? = null

        fun get(context: Context): ImportedMovieSources {
            cached?.let { return it }
            return synchronized(this) {
                cached ?: run {
                    val parsed = try {
                        val packaged = context.applicationContext.assets.open(ASSET_NAME)
                            .bufferedReader(Charsets.UTF_8).use(::parse)
                        // Additional user-supplied links stay in the app's private on-device files,
                        // never in the public repository or baked into a release APK.
                        val privateIndex = context.applicationContext.getExternalFilesDir(null)
                            ?.let { File(it, "imports/cinejoy_movie_sources.txt") }
                        if (privateIndex?.isFile == true) {
                            try {
                                val additional = privateIndex.bufferedReader(Charsets.UTF_8).use(::parse)
                                val merged = packaged.withAdditionalSources(additional)
                                Log.i(TAG, "Loaded ${additional.size} additional links; total ${merged.size}")
                                merged
                            } catch (e: Exception) {
                                Log.w(TAG, "Optional private index failed; keeping packaged sources", e)
                                packaged
                            }
                        } else packaged
                    } catch (e: Exception) {
                        Log.e(TAG, "Unable to load the supplied movie link index", e)
                        ImportedMovieSources(emptyMap(), emptyMap())
                    }
                    cached = parsed
                    parsed
                }
            }
        }

        private fun titleYearKey(name: String, declaredYear: String?): String? {
            // Read the year before cleaning: provider title sanitizers can erase the
            // separator in "Film - 2021", making the otherwise exact date unrecognizable.
            val rawYear = trailingYear.find(name)
            val year = declaredYear?.takeIf { it.matches(Regex("""(?:19|20)\d{2}""")) }
                ?: rawYear?.groupValues?.get(1)
                ?: return null
            val withoutRawYear = rawYear?.let { name.removeRange(it.range) } ?: name
            val withoutYear = trailingYear.replace(cleanVodTitle(withoutRawYear), "")
            val normalized = Normalizer.normalize(withoutYear, Normalizer.Form.NFKD)
                .replace(combiningMarks, "")
                .lowercase(Locale.ROOT)
                .replace(normalizeNonWord, " ")
                .trim()
            if (normalized.isEmpty()) return null
            // Providers often omit an English or Portuguese opening article:
            // "The Matrix Resurrections" becomes "Matrix Resurrections".
            // Only use this with an exact release-year match; collisions are excluded in parse().
            val words = normalized.split(' ')
            val title = if (words.size >= 2 && words.first() in
                setOf("the", "a", "an", "o", "os", "as", "um", "uma")) {
                words.drop(1).joinToString(" ")
            } else normalized
            return "$title|$year"
        }

        /** Only actual supplied entries are imported; a title with no verified URL is excluded. */
        fun parse(reader: Reader): ImportedMovieSources {
            val links = LinkedHashMap<String, String>()
            val byTitleYear = LinkedHashMap<String, String>()
            val ambiguous = HashSet<String>()
            var pending: Triple<String, String, String>? = null

            reader.buffered().useLines { lines ->
                lines.forEach { line ->
                    val entry = movieEntry.matchEntire(line)
                    if (entry != null) {
                        pending = Triple(entry.groupValues[1], entry.groupValues[2], entry.groupValues[3])
                    } else {
                        val url = line.trim()
                        if (url.startsWith("https://")) {
                            val (title, year, movieId) = pending ?: Triple("", "", "")
                            if (movieId.isNotEmpty() && allowedHlsUrl.matches(url)) {
                                val prior = links.putIfAbsent(movieId, url)
                                require(prior == null || prior == url) {
                                    "Conflicting streams for TMDB movie $movieId"
                                }
                                val key = titleYearKey(title, year)
                                if (key != null && key !in ambiguous) {
                                    val existing = byTitleYear[key]
                                    if (existing != null && existing != movieId) {
                                        byTitleYear.remove(key)
                                        ambiguous.add(key)
                                    } else if (existing == null) {
                                        byTitleYear[key] = movieId
                                    }
                                }
                            }
                            pending = null
                        }
                    }
                }
            }
            return ImportedMovieSources(links, byTitleYear)
        }
    }
}
