package com.lumora.player

import java.util.Locale

/** Resolves real-world IPTV language tags and informal Portuguese subtitle labels. */
internal object PortugueseSubtitleLanguage {
    enum class PlaybackAction { NO_SUBTITLES, USE_EMBEDDED, SEARCH_ONLINE }

    /** The selected audio track, not another available dub, decides whether captions help. */
    fun playbackAction(
        selectedAudio: List<Pair<String?, String?>>,
        hasPortugueseText: Boolean
    ): PlaybackAction {
        val portugueseAudio = selectedAudio.any { (language, label) ->
            val code = language.orEmpty().trim()
            if (code.isBlank() || code.equals("und", ignoreCase = true)) {
                rank(null, label) < Int.MAX_VALUE
            } else {
                rank(code, null) < Int.MAX_VALUE
            }
        }
        return when {
            portugueseAudio -> PlaybackAction.NO_SUBTITLES
            hasPortugueseText -> PlaybackAction.USE_EMBEDDED
            else -> PlaybackAction.SEARCH_ONLINE
        }
    }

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
