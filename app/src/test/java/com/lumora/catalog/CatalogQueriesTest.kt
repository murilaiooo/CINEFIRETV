package com.lumora.catalog

import org.junit.Assert.*
import org.junit.Test

class CatalogQueriesTest {
    @Test fun providerFilteringIsRegionalAndIndependentOfPlayback() {
        val request = CatalogQuery(CatalogKind.MOVIE, providerId = 8, region = "BR").request(2, "pt-BR", "2026-11-06")
        assertEquals("/discover/movie", request.path)
        assertEquals("8", request.params["with_watch_providers"])
        assertEquals("BR", request.params["watch_region"])
        assertEquals("2", request.params["page"])
        assertFalse(request.params.containsKey("with_original_language"))
        assertEquals("false", request.params["include_adult"])
    }
    @Test fun typedTrendingAndSearchUseCorrectEndpoints() {
        assertEquals("/trending/tv/day", CatalogQuery(CatalogKind.SERIES, CatalogSort.TRENDING).request(1,"en-US","2026-11-06").path)
        val r = CatalogQuery(CatalogKind.MOVIE, search = "Amélie & friends").request(1,"fr-FR","2026-11-06")
        assertEquals("/search/movie",r.path)
        assertEquals("Amélie & friends",r.params["query"])
    }
    @Test fun filtersDoNotSilentlyDisappearOnRankedCollections() {
        val r=CatalogQuery(CatalogKind.SERIES,CatalogSort.TOP_RATED,genreId=18,providerId=8,year=2020).request(1,"en-US","2026-11-06")
        assertEquals("/discover/tv",r.path)
        assertEquals("18",r.params["with_genres"])
        assertEquals("2020",r.params["first_air_date_year"])
        assertEquals("vote_average.desc",r.params["sort_by"])
        assertNotNull(r.params["vote_count.gte"])
    }
    @Test fun upcomingAndNewestHaveHonestDateBounds() {
        val upcoming=CatalogQuery(CatalogKind.MOVIE,CatalogSort.UPCOMING).request(1,"en-US","2026-11-06")
        assertEquals("2026-11-06",upcoming.params["primary_release_date.gte"])
        val latest=CatalogQuery(CatalogKind.SERIES,CatalogSort.NEWEST).request(1,"en-US","2026-11-06")
        assertEquals("2026-11-06",latest.params["first_air_date.lte"])
    }
    @Test fun pageWindowIsExplicitAndValidated() {
        for(page in listOf(0,501)) {
            try { CatalogQuery(CatalogKind.MOVIE).request(page,"en-US","2026-11-06");fail("invalid page accepted") } catch(_:IllegalArgumentException) {}
        }
    }
}
