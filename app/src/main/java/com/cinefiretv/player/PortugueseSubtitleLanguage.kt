package com.cinefiretv.player

import java.util.Locale

/** Resolves real-world IPTV language tags and informal Portuguese subtitle labels. */
internal object PortugueseSubtitleLanguage {
    fun rank(language: String?, label: String?): Int {
        val code = language.orEmpty().trim().lowercase(Locale.ROOT).replace('_', '-')
        val name = java.text.Normalizer.normalize(label.orEmpty(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT).replace('_', '-')
        val brazilian = code in setOf("pob", "pb", "pt-br", "pt-bra") ||
            code.startsWith("pt-br-") || name.contains("pt-br") ||
            name.contains("portugues br") || name.contains("portuguese br") ||
            name.contains("brasileir") || name.contains("brazilian")
        if (brazilian) return 0
        val portuguese = code in setOf("pt", "por", "pt-pt") ||
            code.startsWith("pt-") || name.contains("portugu")
        return if (portuguese) 1 else Int.MAX_VALUE
    }
}
