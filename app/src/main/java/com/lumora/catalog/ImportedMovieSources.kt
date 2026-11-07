package com.lumora.catalog

import android.content.Context
import android.util.Log
import com.lumora.model.Channel
import com.lumora.model.MediaType
import java.io.Reader

/**
 * Read-only, exact TMDB-ID index of the movie links supplied by the user.
 *
 * The metadata catalog remains independent of playback. This index does not modify configured
 * IPTV providers, Stremio addons, plugin scripts, channel lists, or the Room database.
 */
internal class ImportedMovieSources private constructor(
    private val urlsByMovieId: Map<String, String>,
) {
    val size: Int get() = urlsByMovieId.size

    fun sourceFor(item: Channel): Channel? {
        if (item.mediaType != MediaType.MOVIE) return null
        val movieId = item.tmdbId?.takeIf { id -> id.isNotBlank() && id.all(Char::isDigit) }
            ?: return null
        val url = urlsByMovieId[movieId] ?: return null
        return item.copy(
            id = "importedvod:movie:$movieId",
            url = url,
            streamHeaders = mapOf(
                "Referer" to "https://cinejoy.pk/",
                // RFC 6454: Origin contains the scheme/host, never a trailing slash.
                // The old slash caused the upstream to answer HTTP 404 on valid HLS manifests.
                "Origin" to "https://cinejoy.pk",
            ),
        )
    }

    companion object {
        private const val ASSET_NAME = "cinejoy_movie_sources.txt"
        private const val TAG = "ImportedMovieSources"
        private val movieEntry = Regex("""^\s*\d+\.\s+.+\(\d{4}\)\s+[—–-]\s+TMDB\s+(\d+)\s*$""")
        private val allowedHlsUrl = Regex(
            """^https://lightspeed\.st/hls/[0-9a-fA-F-]{36}/\d+/master\.m3u8$"""
        )
        @Volatile private var cached: ImportedMovieSources? = null

        fun get(context: Context): ImportedMovieSources {
            cached?.let { return it }
            return synchronized(this) {
                cached ?: run {
                    val parsed = try {
                        context.applicationContext.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use(::parse)
                    } catch (e: Exception) {
                        Log.e(TAG, "Unable to load the supplied movie link index", e)
                        ImportedMovieSources(emptyMap())
                    }
                    cached = parsed
                    parsed
                }
            }
        }

        /** Imports only actual entries with an exact TMDB movie ID and supported HTTPS HLS URL. */
        fun parse(reader: Reader): ImportedMovieSources {
            val links = LinkedHashMap<String, String>()
            var pendingMovieId: String? = null
            reader.buffered().useLines { lines ->
                lines.forEach { line ->
                    val entry = movieEntry.matchEntire(line)
                    if (entry != null) {
                        pendingMovieId = entry.groupValues[1]
                    } else {
                        val url = line.trim()
                        if (url.startsWith("https://")) {
                            val movieId = pendingMovieId
                            if (movieId != null && allowedHlsUrl.matches(url)) {
                                val prior = links.putIfAbsent(movieId, url)
                                require(prior == null || prior == url) {
                                    "Conflicting streams for TMDB movie $movieId"
                                }
                            }
                            pendingMovieId = null
                        }
                    }
                }
            }
            return ImportedMovieSources(links)
        }
    }
}
