package com.lumora.player

import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks

/** Shared eligibility check for embedded captions, late tracks and automatic selection. */
internal fun Tracks.bestSupportedPortugueseText(): TrackSelectionOverride? {
    var best: TrackSelectionOverride? = null
    var bestScore = Int.MAX_VALUE
    for (group in groups) {
        if (group.type != C.TRACK_TYPE_TEXT) continue
        for (i in 0 until group.length) {
            val format = group.getTrackFormat(i)
            val score = PortugueseSubtitleLanguage.trackScore(
                format.language, format.label, group.isTrackSupported(i),
                (format.selectionFlags and C.SELECTION_FLAG_FORCED) != 0,
                (format.roleFlags and C.ROLE_FLAG_DESCRIBES_MUSIC_AND_SOUND) != 0
            )
            if (score < bestScore) {
                bestScore = score
                best = TrackSelectionOverride(group.mediaTrackGroup, listOf(i))
            }
        }
    }
    return best
}

/** Remap a manual language choice using only supported text tracks of the current source. */
internal fun Tracks.bestManualText(preference: SubtitleSessionPreference): TrackSelectionOverride? {
    var best: TrackSelectionOverride? = null
    var bestScore = Int.MAX_VALUE
    for (group in groups) {
        if (group.type != C.TRACK_TYPE_TEXT) continue
        for (i in 0 until group.length) {
            if (!group.isTrackSupported(i)) continue
            val format = group.getTrackFormat(i)
            val match = preference.matchScore(format.language, format.label)
            if (match == Int.MAX_VALUE) continue
            val score = match * 100 + (if (preference.labelMatches(format.label)) 0 else 20) +
                (if ((format.selectionFlags and C.SELECTION_FLAG_FORCED) != 0) 10 else 0) +
                (if ((format.roleFlags and C.ROLE_FLAG_DESCRIBES_MUSIC_AND_SOUND) != 0) 5 else 0)
            if (score < bestScore) {
                bestScore = score
                best = TrackSelectionOverride(group.mediaTrackGroup, listOf(i))
            }
        }
    }
    return best
}
