package com.lumora.catalog

import com.lumora.model.Channel
import com.lumora.model.MediaType
import org.json.JSONObject
import java.util.Locale

/** Discovery IDs are typed and never identify a playback source. LIVE is deliberately absent. */
enum class CatalogKind(val path: String, val mediaType: MediaType) {
    MOVIE("movie", MediaType.MOVIE), SERIES("tv", MediaType.SERIES)
}
enum class CatalogSort { POPULAR, TRENDING, TOP_RATED, NEWEST, UPCOMING, ON_AIR }
data class CatalogRequest(val path: String, val params: Map<String,String>)
data class CatalogPage(val items: List<Channel>, val number: Int, val totalPages: Int, val totalResults: Int,
                       val fromCache: Boolean=false, val stale: Boolean=false)
data class CatalogProvider(val id: Int, val name: String, val logoUrl: String?, val priority: Int)
data class CatalogGenre(val id: Int, val name: String)
data class CatalogRegion(val code: String, val name: String)
class CatalogFailure(val httpCode: Int, message: String, cause: Throwable?=null): Exception(message,cause)

object CatalogJson {
    fun text(o: JSONObject,key:String):String? = if(o.isNull(key)) null else o.optString(key).trim().takeIf{it.isNotEmpty() && it!="null"}
    fun title(o:JSONObject, kind:CatalogKind):Channel? {
        val id=o.optInt("id");if(id<=0 || o.optBoolean("adult",false)) return null
        val name=text(o,if(kind==CatalogKind.MOVIE) "title" else "name") ?: return null
        val date=text(o,if(kind==CatalogKind.MOVIE) "release_date" else "first_air_date")
        return Channel(id="tmdb:${kind.path}:$id", name=name, url="", mediaType=kind.mediaType,
            tmdbId=id.toString(),posterUrl=text(o,"poster_path")?.let{"https://image.tmdb.org/t/p/w342$it"},
            backdropUrl=text(o,"backdrop_path")?.let{"https://image.tmdb.org/t/p/w1280$it"},
            genres=o.optJSONArray("genres")?.let{a->(0 until a.length()).mapNotNull{a.optJSONObject(it)?.let{genre->text(genre,"name")}}},
            description=text(o,"overview"),year=date?.take(4),releaseDate=date,
            rating=o.optDouble("vote_average",0.0).takeIf{it>0.0}?.let{String.format(Locale.US,"%.1f",it)})
    }
    fun page(body:String,kind:CatalogKind):CatalogPage {
        val o=JSONObject(body);val a=o.optJSONArray("results") ?: throw CatalogFailure(0,"Invalid catalog response")
        val items=(0 until a.length()).mapNotNull {a.optJSONObject(it)?.let{v->title(v,kind)}}.distinctBy{it.id}
        return CatalogPage(items,o.optInt("page",1).coerceAtLeast(1),o.optInt("total_pages",1).coerceIn(1,500),o.optInt("total_results",items.size))
    }
}
