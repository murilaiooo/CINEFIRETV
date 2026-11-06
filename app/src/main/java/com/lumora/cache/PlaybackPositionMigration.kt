package com.lumora.cache

import com.lumora.model.Channel
import com.lumora.model.playbackProgressKey

/**
 * Migrate the old id-only watch-progress map without discarding any saved position.
 * Only rekey entries carrying a source snapshot whose legacy key matches that source.
 * Unattributed records stay untouched rather than guessing which provider they belong to.
 */
internal fun <T> rekeyLegacyPlaybackPositions(
    entries: MutableMap<String, T>,
    channelOf: (T) -> Channel?,
    updatedAtOf: (T) -> Long
): Boolean {
    var changed = false
    for ((oldKey, position) in entries.toList()) {
        val channel = channelOf(position) ?: continue
        val legacyKey = channel.id.ifBlank { channel.url }
        if (legacyKey.isBlank() || oldKey != legacyKey) continue
        val newKey = channel.playbackProgressKey()
        val existing = entries[newKey]
        if (existing == null || updatedAtOf(existing) < updatedAtOf(position)) {
            entries[newKey] = position
        }
        if (entries.remove(oldKey) != null) changed = true
    }
    return changed
}
