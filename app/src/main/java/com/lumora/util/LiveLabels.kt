package com.lumora.util

import java.util.Locale

/**
 * How live channels and their categories read on screen. Playlists write for machines:
 * "ESPN 4 (1080p) [Geo-blocked]" under "Sports". Only the display changes; names keep their
 * original form everywhere they identify, group or match a channel.
 */
object LiveLabels {
    private val TRAILING_TAG = Regex("""\s*(?:\((?:\d{3,4}[pi]|[48]K|HD|FHD|UHD|SD)\)|\[[^\]]*])\s*$""", RegexOption.IGNORE_CASE)

    /** The channel's name without the resolution and status notes at its end. */
    fun channel(name: String): String {
        var text = name.trim()
        while (true) {
            val shorter = text.replace(TRAILING_TAG, "").trim()
            if (shorter == text || shorter.isEmpty()) return text
            text = shorter
        }
    }

    /** Common playlist categories in Portuguese; anything else stays as the playlist wrote it. */
    fun category(title: String, locale: Locale = Locale.getDefault()): String =
        if (locale.language != "pt") title else PORTUGUESE[title.trim().lowercase(Locale.ROOT)] ?: title

    private val PORTUGUESE = mapOf(
        "sports" to "Esportes", "sport" to "Esportes", "news" to "Notícias", "music" to "Música",
        "movies" to "Filmes", "movie" to "Filmes", "series" to "Séries", "kids" to "Infantil",
        "children" to "Infantil", "general" to "Variedades", "entertainment" to "Entretenimento",
        "documentary" to "Documentários", "documentaries" to "Documentários", "religious" to "Religiosos",
        "culture" to "Cultura", "education" to "Educação", "business" to "Negócios", "comedy" to "Comédia",
        "animation" to "Animação", "lifestyle" to "Estilo de vida", "family" to "Família",
        "cooking" to "Culinária", "travel" to "Viagem", "weather" to "Tempo", "legislative" to "Legislativo",
        "outdoor" to "Natureza", "science" to "Ciência", "classic" to "Clássicos", "shop" to "Compras",
        "auto" to "Automóveis", "relax" to "Relaxamento", "public" to "Públicos",
        "undefined" to "Outros", "uncategorized" to "Outros", "other" to "Outros",
    )
}
