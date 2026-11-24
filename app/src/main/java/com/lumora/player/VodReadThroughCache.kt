package com.lumora.player

import android.content.Context
import android.net.Uri
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File
import java.security.MessageDigest

/**
 * Optional Stable-profile progressive VOD read-through cache. This is not a download
 * or live timeshift. Signed/query URLs, custom headers, DRM and live streams bypass it.
 * Cache startup occurs on the data-loading thread, not the activity thread.
 */
internal object VodReadThroughCache {
    private const val QUOTA = 256L * 1024 * 1024
    private const val FREE_FLOOR = 768L * 1024 * 1024
    private var cache: SimpleCache? = null

    fun eligible(url: String, mime: String?, hasHeaders: Boolean, protectedSource: Boolean): Boolean {
        if (hasHeaders || protectedSource) return false
        val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return false
        return uri.scheme?.lowercase() in setOf("http", "https") && uri.host != null &&
            uri.rawQuery == null && uri.rawUserInfo == null && uri.rawFragment == null &&
            mime !in setOf("application/x-mpegURL", "application/dash+xml", "application/vnd.apple.mpegurl") &&
            uri.path.orEmpty().substringAfterLast('.').lowercase() in setOf("mp4", "mkv", "webm", "mov")
    }

    @Synchronized
    private fun get(context: Context): SimpleCache? {
        val root = context.cacheDir
        if (root.usableSpace < FREE_FLOOR) return null
        return cache ?: runCatching {
            // Separate legacy on-disk index; do not share the offline download DB/cache.
            @Suppress("DEPRECATION")
            SimpleCache(File(root, "vod-readthrough-v1"), LeastRecentlyUsedCacheEvictor(QUOTA))
                .also { cache = it }
        }.getOrNull()
    }

    private fun key(uri: Uri): String = MessageDigest.getInstance("SHA-256")
        .digest(uri.toString().toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

    fun factory(context: Context, upstream: DataSource.Factory, mediaUri: Uri): DataSource.Factory {
        val app = context.applicationContext
        return DataSource.Factory {
            object : DataSource {
                private var delegate: DataSource? = null
                private val listeners = mutableListOf<TransferListener>()

                override fun addTransferListener(transferListener: TransferListener) {
                    listeners.add(transferListener)
                    delegate?.addTransferListener(transferListener)
                }
                override fun open(dataSpec: DataSpec): Long {
                    // Subtitles and other requested resources are not cached here.
                    val chosen = if (dataSpec.uri == mediaUri) get(app) else null
                    val source = if (chosen != null) CacheDataSource.Factory()
                        .setCache(chosen)
                        .setUpstreamDataSourceFactory(upstream)
                        .setCacheKeyFactory { spec -> key(spec.uri) }
                        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                        .createDataSource()
                    else upstream.createDataSource()
                    delegate = source
                    listeners.forEach(source::addTransferListener)
                    return source.open(dataSpec)
                }
                override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
                    checkNotNull(delegate).read(buffer, offset, length)
                override fun getUri(): Uri? = delegate?.uri
                override fun getResponseHeaders(): Map<String, List<String>> = delegate?.responseHeaders.orEmpty()
                override fun close() {
                    val source = delegate
                    delegate = null
                    source?.close()
                }
            }
        }
    }
}
