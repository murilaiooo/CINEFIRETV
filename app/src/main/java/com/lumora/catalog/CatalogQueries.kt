package com.lumora.catalog

/** Immutable query forms both the request and persistent cache identity. No library/provider accounts. */
data class CatalogQuery(
    val kind: CatalogKind,
    val sort: CatalogSort = CatalogSort.POPULAR,
    val genreId: Int? = null,
    val providerId: Int? = null,
    val region: String = "US",
    val year: Int? = null,
    val search: String? = null,
    val recommendationId: Int? = null
) {
    init { require(region.matches(Regex("[A-Z]{2}")));require(providerId==null||providerId>0);require(genreId==null||genreId>0) }
    fun request(page:Int,language:String,today:String):CatalogRequest {
        require(page in 1..500)
        val params=linkedMapOf("language" to language,"page" to page.toString(),"include_adult" to "false","watch_region" to region)
        val filtered=genreId!=null||providerId!=null||year!=null
        val path=when {
            !search.isNullOrBlank()-> {params["query"]=search.trim();"/search/${kind.path}"}
            recommendationId!=null->"/${kind.path}/$recommendationId/recommendations"
            sort==CatalogSort.TRENDING&&!filtered->"/trending/${kind.path}/day"
            sort==CatalogSort.ON_AIR&&!filtered&&kind==CatalogKind.SERIES->"/tv/on_the_air"
            else->{
                params["sort_by"]=when(sort) {
                    CatalogSort.TOP_RATED->"vote_average.desc"
                    CatalogSort.NEWEST->if(kind==CatalogKind.MOVIE) "primary_release_date.desc" else "first_air_date.desc"
                    else->"popularity.desc"
                }
                if(sort==CatalogSort.TOP_RATED) params["vote_count.gte"]=if(kind==CatalogKind.MOVIE) "200" else "50"
                if(sort==CatalogSort.NEWEST) {
                    params[if(kind==CatalogKind.MOVIE) "primary_release_date.lte" else "first_air_date.lte"]=today
                    params["vote_count.gte"]="10"
                }
                if(sort==CatalogSort.UPCOMING) params[if(kind==CatalogKind.MOVIE) "primary_release_date.gte" else "first_air_date.gte"]=today
                if(sort==CatalogSort.ON_AIR&&kind==CatalogKind.SERIES) params["with_status"]="0"
                genreId?.let{params["with_genres"]=it.toString()}
                providerId?.let{params["with_watch_providers"]=it.toString()}
                year?.let{params[if(kind==CatalogKind.MOVIE) "primary_release_year" else "first_air_date_year"]=it.toString()}
                "/discover/${kind.path}"
            }
        }
        return CatalogRequest(path,params)
    }
}
