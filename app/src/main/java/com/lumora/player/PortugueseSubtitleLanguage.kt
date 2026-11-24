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

    /** Reject unsupported tracks before language ranking; never overflow the sentinel. */
    fun trackScore(language: String?, label: String?, supported: Boolean, forced: Boolean, sdh: Boolean): Int {
        if (!supported) return Int.MAX_VALUE
        val score = rank(language, label)
        if (score == Int.MAX_VALUE) return score
        return score + (if (forced) 10 else 0) + (if (sdh) 5 else 0)
    }

    fun rank(language: String?, label: String?): Int {
        val code = language.orEmpty().trim().lowercase(Locale.ROOT).replace('_', '-')
        val parts = code.split('-')
        val primary = parts.first()
        // A declared language/region outranks a free-form display label. Providers can
        // label an English commentary track "Portuguese" or attach the wrong region.
        if (primary == "pob" || primary == "pb") return 0
        val portugueseCode = primary == "pt" || primary == "por"
        if (portugueseCode) {
            val region = parts.drop(1).firstOrNull {
                (it.length == 2 && it.all(Char::isLetter)) || it == "bra" ||
                    (it.length == 3 && it.all(Char::isDigit))
            }
            if (region != null) return if (region == "br" || region == "bra") 0 else 1
        } else if (primary != "und" && code.matches(Regex("[a-z]{2,3}(-[a-z0-9]{2,8})*"))) {
            return Int.MAX_VALUE
        }

        // Missing/undefined or generic Portuguese tags may be refined by the label.
        val name = java.text.Normalizer.normalize(label.orEmpty(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), " ").trim()
        val brazilian = name.contains("pt br") || name.contains("portugues br") ||
            name.contains("portuguese br") || name.contains("brasileir") ||
            name.contains("brazilian") ||
            (name.contains("portugu") && name.split(' ').contains("brazil"))
        if (brazilian) return 0
        return if (portugueseCode || name.contains("portugu")) 1 else Int.MAX_VALUE
    }
}
