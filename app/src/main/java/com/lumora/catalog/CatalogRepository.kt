package com.lumora.catalog

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Metadata discovery never knows which IPTV/server/plugin accounts exist. */
class CatalogRepository(cacheDir:File, private val keys:()->List<String>,
    private val baseUrl:String="https://api.themoviedb.org/3/",
    private val http:OkHttpClient=OkHttpClient.Builder().connectTimeout(10,TimeUnit.SECONDS).readTimeout(15,TimeUnit.SECONDS).build(),
    /** When set, a page past its age is shown at once from disk and renewed in the background. */
    private val refreshScope:CoroutineScope?=null) {
    private val refreshing=java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val cache=CatalogDiskCache(File(cacheDir,"catalog-v1"))
    private val permits=Semaphore(4)
    var language:String="en-US"
    fun hasKey()=keys().any{it.isNotBlank()}
    private data class Reply(val body:String,val cached:Boolean,val stale:Boolean)
    private data class HttpReply(val code:Int,val body:String,val retryAfter:Long)

    suspend fun page(query:CatalogQuery,number:Int=1,forceRefresh:Boolean=false):CatalogPage=withContext(Dispatchers.IO) {
        val today=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date())
        val request=query.request(number,language,today)
        val body=load(request,if(query.sort==CatalogSort.TRENDING)30*60_000L else 6*60*60_000L,forceRefresh)
        CatalogJson.page(body.body,query.kind).copy(fromCache=body.cached,stale=body.stale)
    }
    suspend fun providers(kind:CatalogKind,region:String):List<CatalogProvider> =withContext(Dispatchers.IO) {
        val reply=load(CatalogRequest("/watch/providers/${kind.path}",mapOf("language" to language,"watch_region" to region)),24*60*60_000L)
        val a=JSONObject(reply.body).optJSONArray("results") ?: return@withContext emptyList()
        (0 until a.length()).mapNotNull {i->
            val o=a.optJSONObject(i)?:return@mapNotNull null
            val id=o.optInt("provider_id");val name=CatalogJson.text(o,"provider_name")?:return@mapNotNull null
            if(id<=0)return@mapNotNull null
            CatalogProvider(id,name,CatalogJson.text(o,"logo_path")?.let{"https://image.tmdb.org/t/p/w185$it"},
                o.optJSONObject("display_priorities")?.optInt(region,Int.MAX_VALUE) ?: o.optInt("display_priority",Int.MAX_VALUE))
        }.distinctBy{it.id}.sortedWith(compareBy<CatalogProvider>{it.priority}.thenBy{it.name})
    }
    suspend fun genres(kind:CatalogKind):List<CatalogGenre> =withContext(Dispatchers.IO) {
        val a=JSONObject(load(CatalogRequest("/genre/${kind.path}/list",mapOf("language" to language)),7*24*60*60_000L).body).optJSONArray("genres")
            ?:return@withContext emptyList()
        (0 until a.length()).mapNotNull{a.optJSONObject(it)?.let{o->CatalogJson.text(o,"name")?.let{n->CatalogGenre(o.optInt("id"),n)}}}
    }
    suspend fun regions():List<CatalogRegion> =withContext(Dispatchers.IO) {
        val a=JSONObject(load(CatalogRequest("/watch/providers/regions",mapOf("language" to language)),7*24*60*60_000L).body).optJSONArray("results")
            ?:return@withContext emptyList()
        (0 until a.length()).mapNotNull{a.optJSONObject(it)?.let{o->CatalogJson.text(o,"iso_3166_1")?.let{code->CatalogRegion(code,CatalogJson.text(o,"native_name")?:CatalogJson.text(o,"english_name")?:code)}}}.sortedBy{it.name}
    }
    suspend fun title(kind:CatalogKind,id:Int):com.lumora.model.Channel?=withContext(Dispatchers.IO) {
        CatalogJson.title(JSONObject(load(CatalogRequest("/${kind.path}/$id",mapOf("language" to language)),24*60*60_000L).body),kind)
    }
    suspend fun titleLogo(kind:CatalogKind,id:Int):String?=withContext(Dispatchers.IO) {
        val a=JSONObject(load(CatalogRequest("/${kind.path}/$id/images",mapOf("include_image_language" to "${language.take(2)},en,null")),7*24*60*60_000L).body).optJSONArray("logos")?:return@withContext null
        val logos=(0 until a.length()).mapNotNull{a.optJSONObject(it)}
        val logo=logos.firstOrNull{it.optString("iso_639_1")==language.take(2)}?:logos.firstOrNull{it.optString("iso_639_1")=="en"}?:logos.firstOrNull()
        logo?.let{CatalogJson.text(it,"file_path")}?.let{"https://image.tmdb.org/t/p/w500$it"}
    }
    private suspend fun load(request:CatalogRequest,ttl:Long,forceRefresh:Boolean=false):Reply=withContext(Dispatchers.IO) {
        val identity=baseUrl+request.path+request.params.toSortedMap().toString()
        if(!forceRefresh)cache.get(identity,ttl)?.let{entry->if(validBody(request,entry.body))return@withContext Reply(entry.body,true,false)}
        if(!forceRefresh&&refreshScope!=null)cache.get(identity,ttl,allowStale=true)
            ?.takeIf{it.ageMs<=ttl+SERVE_WHILE_REFRESHING_MS&&validBody(request,it.body)}?.let{entry->
                if(refreshing.add(identity))refreshScope.launch(Dispatchers.IO) {
                    try{load(request,ttl,true)}catch(e:CancellationException){throw e}catch(_:Exception){}finally{refreshing.remove(identity)}
                }
                return@withContext Reply(entry.body,true,false)
            }
        try {
            val configured=keys().filter{it.isNotBlank()}.distinct()
            if(configured.isEmpty())throw CatalogFailure(401,"Configure your TMDB API key in Settings")
            permits.withPermit {
                for(key in configured) {
                    val url=(baseUrl.trimEnd('/')+request.path).toHttpUrl().newBuilder().apply {
                        request.params.forEach{(k,v)->addQueryParameter(k,v)};addQueryParameter("api_key",key)
                    }.build()
                    var response=execute(Request.Builder().url(url).build())
                    if(response.code==429) {delay(response.retryAfter.coerceIn(1,10)*1000);response=execute(Request.Builder().url(url).build())}
                    if(response.code in 200..299) {
                        if(!validBody(request,response.body))throw CatalogFailure(0,"Invalid metadata response")
                        cache.put(identity,response.body);return@withContext Reply(response.body,false,false)
                    }
                    if(response.code!=401&&response.code!=403)throw CatalogFailure(response.code,"Metadata request failed (${response.code})")
                }
                throw CatalogFailure(401,"TMDB API key was rejected; check Settings")
            }
        }catch(e:CancellationException){throw e}
        catch(e:Exception) {
            cache.get(identity,ttl,allowStale=true)?.takeIf{it.ageMs<=7*24*60*60_000L&&validBody(request,it.body)}
                ?.let{return@withContext Reply(it.body,true,true)}
            throw (e as? CatalogFailure ?: CatalogFailure(0,"Metadata is unavailable. Check your connection and retry.",e))
        }
    }
    private companion object{const val SERVE_WHILE_REFRESHING_MS=2*24*60*60_000L}
    private fun validBody(request:CatalogRequest,body:String):Boolean=runCatching {
        val value=JSONObject(body)
        when {
            value.has("success")&&!value.optBoolean("success")->false
            request.path.endsWith("/images")->value.optJSONArray("logos")!=null
            request.path.startsWith("/genre/")->value.optJSONArray("genres")!=null
            request.path.matches(Regex("/(movie|tv)/[0-9]+"))->value.optInt("id")>0
            else->value.optJSONArray("results")!=null
        }
    }.getOrDefault(false)
    private suspend fun execute(request:Request):HttpReply=suspendCancellableCoroutine {continuation->
        val call=http.newCall(request);continuation.invokeOnCancellation{call.cancel()}
        call.enqueue(object:Callback {
            override fun onFailure(call:Call,e:IOException){if(continuation.isActive)continuation.resumeWithException(e)}
            override fun onResponse(call:Call,response:Response){response.use{r->
                try{val value=HttpReply(r.code,r.body?.string().orEmpty(),r.header("Retry-After")?.toLongOrNull()?:1)
                    if(continuation.isActive)continuation.resume(value)
                }catch(e:Exception){if(continuation.isActive)continuation.resumeWithException(e)}
            }}
        })
    }
}
