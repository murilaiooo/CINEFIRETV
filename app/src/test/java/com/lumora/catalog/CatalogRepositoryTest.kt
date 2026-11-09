package com.lumora.catalog

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

class CatalogRepositoryTest {
    private fun body(id: Int=42, title: String="A film") = """{"page":1,"total_pages":3,"total_results":50,"results":[{"id":$id,"title":"$title","name":"$title","poster_path":null,"backdrop_path":null,"vote_average":8.2,"release_date":"2020-01-01","first_air_date":"2020-01-01"}]}"""

    @Test fun metadataWithoutAnyPlaybackSourceRemainsVisibleAndTyped()=runBlocking {
        val server=MockWebServer(); server.start()
        try {
            server.enqueue(MockResponse().setBody(body()))
            server.enqueue(MockResponse().setBody(body()))
            val repo=CatalogRepository(Files.createTempDirectory("catalog").toFile(),{"own-key".let(::listOf)},server.url("/").toString())
            val movie=repo.page(CatalogQuery(CatalogKind.MOVIE)).items.single()
            val series=repo.page(CatalogQuery(CatalogKind.SERIES)).items.single()
            assertEquals("tmdb:movie:42",movie.id);assertEquals("tmdb:tv:42",series.id)
            assertEquals("",movie.url);assertNull(movie.posterUrl);assertNull(movie.backdropUrl)
            assertNotEquals(movie.mediaType,series.mediaType)
        } finally { server.shutdown() }
    }
    @Test fun persistentCacheSurvivesRepositoryRecreation()=runBlocking {
        val server=MockWebServer();server.start()
        val dir=Files.createTempDirectory("catalog-cache").toFile()
        try {
            server.enqueue(MockResponse().setBody(body()))
            CatalogRepository(dir,{listOf("own-key")},server.url("/").toString()).page(CatalogQuery(CatalogKind.MOVIE))
            val cached=CatalogRepository(dir,{listOf("own-key")},server.url("/").toString()).page(CatalogQuery(CatalogKind.MOVIE))
            assertEquals(1,server.requestCount);assertTrue(cached.fromCache);assertEquals(3,cached.totalPages)
            assertFalse(dir.walk().filter{it.isFile}.any{it.readText().contains("own-key")})
        } finally {server.shutdown()}
    }
    @Test fun failuresAreNotSuccessfulEmptyPages()=runBlocking {
        val server=MockWebServer();server.start()
        try {
            server.enqueue(MockResponse().setResponseCode(503))
            val repo=CatalogRepository(Files.createTempDirectory("catalog-error").toFile(),{listOf("own-key")},server.url("/").toString())
            try {repo.page(CatalogQuery(CatalogKind.MOVIE));fail("error swallowed")}catch(e:CatalogFailure){assertEquals(503,e.httpCode)}
        } finally {server.shutdown()}
    }
    @Test fun dailyFeaturedRefreshBypassesAStillFreshTrendingCache()=runBlocking {
        val server=MockWebServer();server.start()
        try {
            val repo=CatalogRepository(Files.createTempDirectory("catalog-hero").toFile(),
                {listOf("own-key")},server.url("/").toString())
            val trending=CatalogQuery(CatalogKind.MOVIE,CatalogSort.TRENDING)
            server.enqueue(MockResponse().setBody(body(10,"Yesterday")))
            server.enqueue(MockResponse().setBody(body(11,"Today")))
            val first=repo.page(trending)
            assertEquals("tmdb:movie:10", first.items.single().id)
            // Today's check MUST hit TMDB even though the cache is under 30 minutes old.
            val second=repo.page(trending,forceRefresh=true)
            assertEquals("tmdb:movie:11", second.items.single().id)
            assertFalse(second.fromCache)
            assertFalse(second.stale)
            assertEquals(2,server.requestCount)
            val cached=repo.page(trending)
            assertEquals("tmdb:movie:11",cached.items.single().id)
            assertTrue(cached.fromCache)
            assertEquals(2,server.requestCount)
        } finally {server.shutdown()}
    }
    @Test fun offlineDailyRefreshKeepsPreviousHeroAndIsNotAFalseSuccess()=runBlocking {
        val server=MockWebServer();server.start()
        try {
            val repo=CatalogRepository(Files.createTempDirectory("catalog-hero-offline").toFile(),
                {listOf("own-key")},server.url("/").toString())
            val trending=CatalogQuery(CatalogKind.MOVIE,CatalogSort.TRENDING)
            server.enqueue(MockResponse().setBody(body(10,"Cached film")))
            assertFalse(repo.page(trending).stale)
            server.enqueue(MockResponse().setResponseCode(503))
            val fallback=repo.page(trending,forceRefresh=true)
            assertTrue(fallback.fromCache)
            assertTrue(fallback.stale)
            assertEquals("tmdb:movie:10",fallback.items.single().id)
            assertEquals(2,server.requestCount)
        } finally {server.shutdown()}
    }

    @Test fun providerDirectoryUsesRegionAndReturnedLogos()=runBlocking {
        val server=MockWebServer();server.start()
        try {
            server.enqueue(MockResponse().setBody("""{"results":[{"provider_id":8,"provider_name":"Netflix","logo_path":"/logo.png","display_priorities":{"BR":1}}]}"""))
            val repo=CatalogRepository(Files.createTempDirectory("catalog-providers").toFile(),{listOf("own-key")},server.url("/").toString())
            val providers=repo.providers(CatalogKind.MOVIE,"BR")
            assertEquals(8,providers.single().id);assertTrue(providers.single().logoUrl!!.endsWith("/logo.png"))
            assertEquals("BR",server.takeRequest().requestUrl!!.queryParameter("watch_region"))
        } finally {server.shutdown()}
    }
    @Test fun corruptCacheAndEvictionAreBounded() {
        val dir=Files.createTempDirectory("catalog-bounded").toFile()
        var time=100L
        val cache=CatalogDiskCache(dir, maxBytes=90, maxEntries=2, now={time})
        cache.put("a","x".repeat(40));time++;cache.put("b","y".repeat(40));time++;cache.put("c","z".repeat(40))
        assertNull(cache.get("a",1000));assertNotNull(cache.get("c",1000))
        assertTrue(dir.listFiles()!!.sumOf{it.length()}<=90)
        time+=5000
        assertNull(cache.get("c",1000));assertTrue(cache.get("c",1000,allowStale=true)!!.stale)
    }
    @Test fun duplicatePageIdsDoNotCreateDuplicateCardsAndAdultIsExcluded() {
        val data="""{"page":2,"total_pages":900,"total_results":18000,"results":[{"id":1,"title":"One"},{"id":1,"title":"One"},{"id":2,"title":"Adult","adult":true},{"id":3,"title":null}]}"""
        val page=CatalogJson.page(data,CatalogKind.MOVIE)
        assertEquals(1,page.items.size);assertEquals(500,page.totalPages);assertEquals(2,page.number)
    }
    @Test fun staleCatalogSurvivesAnOfflineRequest()=runBlocking {
        val server=MockWebServer();server.start()
        val dir=Files.createTempDirectory("catalog-stale").toFile()
        try {
            val repo=CatalogRepository(dir,{listOf("own-key")},server.url("/").toString())
            server.enqueue(MockResponse().setBody(body()))
            repo.page(CatalogQuery(CatalogKind.MOVIE))
            dir.walk().filter{it.extension=="json"}.forEach{it.setLastModified(System.currentTimeMillis()-7*60*60_000L)}
            server.enqueue(MockResponse().setResponseCode(503))
            val offline=repo.page(CatalogQuery(CatalogKind.MOVIE))
            assertTrue(offline.stale);assertTrue(offline.fromCache);assertEquals("tmdb:movie:42",offline.items.single().id)
        }finally{server.shutdown()}
    }
    @Test fun malformedSuccessfulResponseCannotPoisonThePersistentCache()=runBlocking {
        val server=MockWebServer();server.start()
        try {
            val repo=CatalogRepository(Files.createTempDirectory("catalog-invalid").toFile(),{listOf("own-key")},server.url("/").toString())
            server.enqueue(MockResponse().setBody("{}"))
            try{repo.page(CatalogQuery(CatalogKind.MOVIE));fail("invalid page accepted")}catch(_:CatalogFailure){}
            server.enqueue(MockResponse().setBody(body()))
            assertEquals(1,repo.page(CatalogQuery(CatalogKind.MOVIE)).items.size)
            assertEquals(2,server.requestCount)
        }finally{server.shutdown()}
    }
    @Test fun onlyRejectedCredentialsRotateKeys()=runBlocking {
        val server=MockWebServer();server.start()
        try {
            server.enqueue(MockResponse().setResponseCode(401));server.enqueue(MockResponse().setBody(body()))
            val repo=CatalogRepository(Files.createTempDirectory("catalog-keys").toFile(),{listOf("rejected","valid")},server.url("/").toString())
            assertEquals(1,repo.page(CatalogQuery(CatalogKind.MOVIE)).items.size)
            assertEquals("rejected",server.takeRequest().requestUrl!!.queryParameter("api_key"))
            assertEquals("valid",server.takeRequest().requestUrl!!.queryParameter("api_key"))
            server.enqueue(MockResponse().setResponseCode(503))
            try{repo.page(CatalogQuery(CatalogKind.SERIES));fail("503 accepted")}catch(_:CatalogFailure){}
            assertEquals(3,server.requestCount)
        }finally{server.shutdown()}
    }

}
