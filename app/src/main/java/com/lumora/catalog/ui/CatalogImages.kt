package com.lumora.catalog.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import android.widget.ImageView
import com.lumora.util.trimForMemoryLevel
import com.lumora.BaseApplication
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.*
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Catalog art has its own bounded cache: hero backdrops must not be poster-downsampled. */
internal class CatalogImages(private val scope:CoroutineScope) {
    private val jobs=java.util.WeakHashMap<ImageView,Job>()
    fun clear(view:ImageView){jobs.remove(view)?.cancel();view.animate().cancel();view.setImageDrawable(null);view.tag=null}
    fun load(view:ImageView,url:String?,hero:Boolean=false,alpha:Boolean=false,onResult:((Boolean)->Unit)?=null) {
        if(view.tag==url&&view.drawable!=null){onResult?.invoke(true);return}
        if(view.tag==url&&onResult==null&&jobs[view]?.isActive==true)return
        clear(view);if(url.isNullOrBlank()){onResult?.invoke(false);return};view.tag=url
        jobs[view]=scope.launch {
            try {
                val bitmap=fetch(url,hero,alpha)
                ensureActive();if(view.tag!=url)return@launch
                view.setImageBitmap(bitmap);onResult?.invoke(bitmap!=null)
            } catch(e:CancellationException){throw e} catch(_:Exception){if(view.tag==url)onResult?.invoke(false)}
        }
    }
    companion object {
        private val limit=Semaphore(4)
        /** Artwork already decoded, whichever size of screen element asked for it first. */
        fun cached(url:String,hero:Boolean=false,alpha:Boolean=false):Bitmap?=cache.get("$hero:$alpha:$url")
        /** Memory, then disk, then network; decoded no larger than the place it is shown in. */
        suspend fun fetch(url:String,hero:Boolean=false,alpha:Boolean=false):Bitmap?=cached(url,hero,alpha)?:withContext(Dispatchers.IO) {limit.withPermit {
            val bytes=download(url)
            val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
            var sample=1;val width=if(hero)1280 else if(alpha)192 else 342
            while(bounds.outWidth/(sample*2)>=width)sample*=2
            val options=BitmapFactory.Options().apply{inSampleSize=sample;inPreferredConfig=if(alpha)Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565}
            BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)?.also{cache.put("$hero:$alpha:$url",it)}
        }}
        private suspend fun download(url:String):ByteArray=suspendCancellableCoroutine {continuation->
            val call=com.lumora.util.ImageHttp.http().newCall(Request.Builder().url(url).build())
            continuation.invokeOnCancellation{call.cancel()}
            call.enqueue(object:Callback {
                override fun onFailure(call:Call,e:IOException){if(continuation.isActive)continuation.resumeWithException(e)}
                override fun onResponse(call:Call,response:Response){response.use{r->try {
                    if(!r.isSuccessful)throw IOException("Artwork unavailable")
                    val body=r.body?:throw IOException("Empty artwork")
                    val source=body.source()
                    val maxBytes=8L*1024*1024
                    if(body.contentLength()>maxBytes||source.request(maxBytes+1))throw IOException("Artwork too large")
                    val bytes=source.readByteArray();if(continuation.isActive)continuation.resume(bytes)
                }catch(e:Exception){if(continuation.isActive)continuation.resumeWithException(e)}}}
            })
        }
        /** Memory-pressure response (issue #35); see [com.lumora.util.imageCacheKeepFraction]. */
        fun trimMemory(level:Int){ cache.trimForMemoryLevel(level) }
        private val cache=object:LruCache<String,Bitmap>((Runtime.getRuntime().maxMemory()/10).coerceAtMost(24L*1024*1024).toInt()) {
            override fun sizeOf(key:String,value:Bitmap)=value.byteCount
        }
    }
}
