package com.lumora.player

import java.util.Locale

/**
 * What the audio and subtitle lists show for each track.
 *
 * Streams label tracks for machines: a file id, "Stereo" twice, or the same language several
 * times. Each row leads with the language, keeps a label only when it adds something, and rows
 * that would still read the same are numbered.
 */
object TrackNames {
    fun forPicker(tracks: List<PlayerTrack>, unnamed: String, locale: Locale = Locale.getDefault()): List<String> {
        val names = tracks.map { track ->
            val language = languageName(track.language, locale)
            val label = track.label?.trim()?.let { withoutEnglishName(it, track.language, language) }?.takeIf { isReadable(it) && !it.equals(language, true) && !it.equals(track.language, true) }
            val channels = when (track.channels) { 1 -> "Mono"; 2 -> "2.0"; 6 -> "5.1"; 8 -> "7.1"; else -> null }
            val detail = label?.takeUnless { channels != null && it.lowercase(Locale.ROOT) in LAYOUT_WORDS }
            // "Português (Brasil)" as a label already says the language.
            val lead = language?.takeUnless { detail != null && detail.startsWith(it.substringBefore(' '), true) }
            listOfNotNull(lead, detail, channels).takeIf { lead != null || detail != null }?.joinToString("  ·  ")
                ?: listOfNotNull(unnamed, channels).joinToString("  ·  ")
        }
        val total = names.groupingBy { it }.eachCount()
        val seen = HashMap<String, Int>()
        return names.map { name ->
            if (total.getValue(name) == 1) name
            else "$name  (${(seen[name] ?: 0).plus(1).also { seen[name] = it }})"
        }
    }

    private fun languageName(tag: String?, locale: Locale): String? {
        if (tag.isNullOrBlank() || tag == "und") return null
        val name = runCatching { Locale.forLanguageTag(tag).getDisplayName(locale) }.getOrNull()
        return name?.takeIf { it.isNotBlank() && !it.equals(tag, true) }?.replaceFirstChar { it.titlecase(locale) }
    }

    /** "Portuguese" beside "Português" says the same thing twice; "English SDH" only adds "SDH". */
    private fun withoutEnglishName(label: String, tag: String?, shown: String?): String {
        if (tag.isNullOrBlank() || shown == null) return label
        val english = Locale.forLanguageTag(tag).getDisplayLanguage(Locale.ENGLISH)
        if (english.isBlank() || !label.startsWith(english, true)) return label
        val rest = label.substring(english.length)
        if (rest.firstOrNull()?.isLetter() == true) return label
        return rest.trim(' ', '(', ')', '[', ']', '-', ':', '/')
    }

    /** File ids, hashes and the address of whoever uploaded the file are not names. */
    private fun isReadable(label: String) = label.count { it.isLetter() } >= 2 && !HASH.matches(label) && !SITE.containsMatchIn(label)

    private val SITE = Regex("""(?:^|[\s@\[(])(?:www\.)?[\w-]{3,}\.[A-Za-z]{2,6}(?:$|[\s\])/])""")
    private val HASH = Regex("[0-9a-fA-F-]{12,}")
    private val LAYOUT_WORDS = setOf("stereo", "mono", "surround", "5.1", "7.1", "2.0")
}
