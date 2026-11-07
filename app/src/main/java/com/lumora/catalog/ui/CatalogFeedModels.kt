package com.lumora.catalog.ui

import com.lumora.catalog.*
import com.lumora.model.Channel

internal sealed class CatalogFeedRow(val key:String) {
    data class Hero(val items:List<Channel>,val logoUrls:Map<String,String> = emptyMap()):CatalogFeedRow("hero")
    data class Heading(val text:String,val subtitle:String?=null,val logoUrl:String?=null):CatalogFeedRow("heading:$text")
    data class Message(val text:String,val action:String?=null,val retry:(()->Unit)?=null):CatalogFeedRow("message:$text")
    data class Providers(val values:List<CatalogProvider>,val region:String,val loaded:Boolean=false,val failed:Boolean=false):CatalogFeedRow("providers:$region")
    data class Shelf(val section:CatalogSection):CatalogFeedRow("shelf:${section.id}")
    data class Card(val channel:Channel):CatalogFeedRow("card:${channel.id}")
    data class Filters(val labels:List<Pair<String,String>>, val selectedKey:String?=null):CatalogFeedRow("filters")
    data class Footer(val page:Int,val pages:Int,val total:Int):CatalogFeedRow("footer")
}
internal data class CatalogSection(val id:String,val title:String,val query:CatalogQuery?=null,
    val ids:List<Int> = emptyList(),val kind:CatalogKind=CatalogKind.MOVIE,
    val items:List<Channel> = emptyList(),val loading:Boolean=false,val loaded:Boolean=false,
    val error:String?=null,val subtitle:String?=null,val landscape:Boolean=false,
    val resumeProgress: Map<String, ResumeProgress> = emptyMap())

internal data class ResumeProgress(val fraction: Float, val minutesLeft: Int)
