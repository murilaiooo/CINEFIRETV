package com.lumora.model

import java.security.MessageDigest
import java.util.Locale

/** Derived-only keys. Never replace provider IDs or IDs used by legacy backups. */
fun Channel.liveSourceKey(): String {
    val identity = catalogIdentityKey()?.toString() ?: "$sourceProviderId|$pluginId|$name|$url"
    val bytes = MessageDigest.getInstance("SHA-256").digest(identity.toByteArray(Charsets.UTF_8))
    val alphabet = "0123456789abcdef"
    return buildString(72) {
        append("live:v2:")
        for (b in bytes) {
            val n = b.toInt() and 255
            append(alphabet[n ushr 4]); append(alphabet[n and 15])
        }
    }
}

private val EVENT_GROUP = Regex("(?i)(?:^|[^a-z0-9])(events?|eventos?|ppv|pay.per.view|live.events?|sporting.events?)(?:$|[^a-z0-9])")
private val ALWAYS_ON = Regex("(?i)(?:24\\s*[/x]\\s*7|24\\s*h(?:oras)?|24/24)")

/** Events remain playable LIVE rows for storage compatibility, but never join linear groups. */
fun Channel.isLiveEvent(): Boolean {
    if (mediaType != MediaType.LIVE) return false
    val category = listOfNotNull(group, categoryName).joinToString(" ")
    return !ALWAYS_ON.containsMatchIn("$category $name") && EVENT_GROUP.containsMatchIn(category)
}

/** Explicit guide IDs are evidence, never inferred from a display name alone. */
fun Channel.liveGuideIdentity(): String? = tvgId?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() }

/** Row membership and source-scoped category ID are derived, not persisted provider IDs. */
fun Channel.browseMemberKey(): String = if (mediaType == MediaType.LIVE) liveSourceKey() else id

fun Channel.scopedLiveCategoryKey(): String? {
    val category = categoryId?.takeIf { it.isNotBlank() } ?: return null
    val provider = sourceProviderId?.takeIf { it.isNotBlank() } ?: return category
    return if (mediaType == MediaType.LIVE) "live-cat:" + provider.length + ":" + provider + ":" + category else category
}

/** Legacy favorites remain readable; new selections carry source identity. */
fun Channel.matchesLiveFavourite(ids: Set<String>): Boolean =
    ids.isNotEmpty() && (liveSourceKey() in ids || (id in ids && "!" + liveSourceKey() !in ids))
