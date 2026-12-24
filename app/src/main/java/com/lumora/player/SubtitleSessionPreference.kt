package com.lumora.player

import java.util.Locale

/** Session-scoped intent. Never carry provider-specific track IDs to a new manifest. */
internal class SubtitleSessionPreference {
    var isExplicitlyOff: Boolean = false
        private set
    var manualLanguage: String? = null
        private set
    var manualLabel: String? = null
        private set
    var hasManualTrack: Boolean = false
        private set

    fun chooseOff() {
        isExplicitlyOff = true
        manualLanguage = null
        manualLabel = null
        hasManualTrack = false
    }
    fun chooseTrack(language: String? = null, label: String? = null) {
        isExplicitlyOff = false
        manualLanguage = languageKey(language, label)
        manualLabel = label?.trim()?.takeIf { it.isNotEmpty() }
        hasManualTrack = true
    }

    fun startContent(sameContent: Boolean) {
        if (!sameContent) {
            isExplicitlyOff = false
            manualLanguage = null
            manualLabel = null
            hasManualTrack = false
        }
    }

    fun captionsEnabled(defaultEnabled: Boolean): Boolean = !isExplicitlyOff &&
        (defaultEnabled || hasManualTrack)

    /** Exact language/region first; Portuguese generic is a fallback only within Portuguese. */
    fun matchScore(language: String?, label: String?): Int {
        val wanted = manualLanguage ?: return if (labelMatches(label)) 0 else Int.MAX_VALUE
        val offered = languageKey(language, label) ?: return Int.MAX_VALUE
        if (wanted == offered) return 0
        if (wanted.startsWith("pt") && offered.startsWith("pt")) return 1
        return Int.MAX_VALUE
    }

    fun labelMatches(label: String?): Boolean =
        manualLabel != null && manualLabel.equals(label?.trim(), ignoreCase = true)

    private fun languageKey(language: String?, label: String?): String? {
        val pt = PortugueseSubtitleLanguage.rank(language, label)
        if (pt == 0) return "pt-br"
        if (pt == 1) return "pt"
        val code = language.orEmpty().trim().lowercase(Locale.ROOT).replace('_', '-')
        if (code.isBlank() || code == "und") return null
        val locale = Locale.forLanguageTag(code)
        return runCatching { locale.isO3Language }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: code
    }
}
