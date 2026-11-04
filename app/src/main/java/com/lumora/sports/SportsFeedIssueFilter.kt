package com.lumora.sports

/** Keep guide playback usable when an optional feed fails or returns partial results.
 * Healthy feeds need no warnings; a selected chip only describes its own feed issues
 * (plus failures that affect every sport).
 */
object SportsFeedIssueFilter {
    fun relevantIssues(statuses: List<SportsProviderStatus>, filter: Sport?): List<SportsProviderStatus> =
        statuses.asSequence()
            .filter { !it.ok || !it.detail.isNullOrBlank() }
            .filter { filter == null || it.sport == null || it.sport == filter }
            .distinctBy { it.name to it.sport }
            .toList()
}
