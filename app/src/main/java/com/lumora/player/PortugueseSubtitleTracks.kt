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
