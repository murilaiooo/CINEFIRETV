package com.lumora.catalog

import java.io.File
import java.security.MessageDigest

data class CatalogCachedBody(val body:String,val stale:Boolean,val ageMs:Long)

/** Bounded metadata only. Filenames hash a credential-free request; no API key is persisted. */
class CatalogDiskCache(private val directory:File,private val maxBytes:Long=32L*1024*1024,
                       private val maxEntries:Int=2000,private val now:()->Long=System::currentTimeMillis) {
    /** Running totals, so a write does not list the whole directory; -1 until first counted. */
    private var bytes=-1L
    private var count=0
    private fun file(key:String)=File(directory,MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).joinToString(""){"%02x".format(it)}+".json")
    @Synchronized fun get(key:String,maxAge:Long,allowStale:Boolean=false):CatalogCachedBody? = runCatching {
        val f=file(key);if(!f.isFile) return null
        val age=(now()-f.lastModified()).coerceAtLeast(0)
        if(age>maxAge&&!allowStale) return null
        CatalogCachedBody(f.readText(),age>maxAge,age)
    }.getOrNull()
    @Synchronized fun put(key:String,body:String) {
        if(body.toByteArray().size>maxBytes)return
        runCatching {
            directory.mkdirs()
            if(bytes<0) {
                val all=directory.listFiles().orEmpty()
                all.filter{it.extension=="tmp"}.forEach{it.delete()}
                val kept=all.filter{it.extension=="json"};bytes=kept.sumOf{it.length()};count=kept.size
            }
            val target=file(key);if(target.isFile){bytes-=target.length();count--}
            val temp=File(directory,target.name+".tmp")
            temp.writeText(body);if(!temp.renameTo(target)){target.writeText(body);temp.delete()};target.setLastModified(now())
            bytes+=target.length();count++;if(bytes<=maxBytes&&count<=maxEntries)return
            val files=directory.listFiles()?.filter{it.extension=="json"}?.sortedBy{it.lastModified()}.orEmpty()
            bytes=files.sumOf{it.length()};count=files.size
            // Trim a little below the ceiling, so the next writes do not each trigger a sweep.
            val keep=maxEntries-maxEntries/10
            for(f in files){if(bytes<=maxBytes&&count<=keep)break;val size=f.length();if(f.delete()){bytes-=size;count--}}
        }
    }
}
