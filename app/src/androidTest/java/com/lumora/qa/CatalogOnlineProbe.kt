package com.lumora.qa

import com.lumora.MainActivity
import com.lumora.catalog.CatalogKind
import com.lumora.catalog.CatalogQuery
import com.lumora.catalog.CatalogRepository
import com.lumora.catalog.CatalogSort
import com.lumora.data.remote.tmdb.TmdbClient
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetAddress
import java.util.concurrent.TimeUnit

/** Emulator-only source diagnosis. Never emits configured TMDB API keys or private URLs. */
internal object CatalogOnlineProbe {
    fun run(activity: MainActivity): String {
        val keys = TmdbClient.KEYS
        val dns = runCatching {
            InetAddress.getAllByName("api.themoviedb.org").size.toString()
        }.getOrElse { "ERROR:" + it.javaClass.simpleName }
        if (keys.isEmpty()) return "FAIL: no TMDB keys in debug build, dns=$dns"
        val client = OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(16, TimeUnit.SECONDS)
            .build()
        var raw = "unknown"
        try {
            val url = okhttp3.HttpUrl.Builder()
                .scheme("https").host("api.themoviedb.org")
                .addPathSegments("3/movie/popular")
                .addQueryParameter("language", "en-US")
                .addQueryParameter("page", "1")
                .addQueryParameter("api_key", keys.first())
                .build()
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                val body = response.body?.string().orEmpty()
                val count = runCatching { JSONObject(body).optJSONArray("results")?.length() ?: -1 }
                    .getOrDefault(-1)
                raw = "http=${response.code} results=$count"
            }
        } catch (e: Exception) {
            raw = "exception=${e.javaClass.simpleName} cause=${e.cause?.javaClass?.simpleName}"
        }
        val repo = CatalogRepository(activity.cacheDir, { keys })
        val result = try {
            val page = runBlocking {
                withTimeout(25_000) {
                    repo.page(CatalogQuery(kind = CatalogKind.MOVIE, sort = CatalogSort.POPULAR))
                }
            }
            "pageItems=${page.items.size} cache=${page.fromCache}"
        } catch (e: Exception) {
            "exception=${e.javaClass.simpleName} cause=${e.cause?.javaClass?.simpleName}" +
                " code=${(e as? com.lumora.catalog.CatalogFailure)?.httpCode}"
        }
        return "CATALOG_ONLINE_REPORT sdk=${android.os.Build.VERSION.SDK_INT} keys=${keys.size} dns=$dns raw=[$raw] repository=[$result]"
    }
}
