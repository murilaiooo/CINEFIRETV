// Copyright (c) 2026 Lumora (LumoraPlayer) - original work, noncommercial licence.
package com.lumora.sports

import com.lumora.data.local.dao.EpgProgramRow
import com.lumora.model.Channel
import com.lumora.model.MediaType
import java.util.Locale

/** Resolves an ESPN linear-TV listing against identities already present in the live catalog. */
internal object SportsBroadcastMatcher {
    private data class Identity(val region: String, val name: String)

    private val regions = mapOf("usa" to "us", "uk" to "gb", "bra" to "br", "can" to "ca")
    private const val REGION = "us|usa|gb|uk|br|bra|ca|can|au|nz|mx|es|pt|fr|de|it|ar|co"
    private val idRegion = Regex("\\.([a-z]{2})$")
    private val prefix = Regex("^(?:\\[($REGION)\\]\\s*|($REGION)\\s*[:|–-]\\s*)")
    private val suffix = Regex("\\s+(?:\\(($REGION)\\)|\\[($REGION)\\]|($REGION))$")
    private val quality = Regex("\\s+(?:sd|hd|fhd|uhd|4k|720p|1080p|2160p)$")
    private val separators = Regex("[^a-z0-9+]")
    private val aliases = mapOf(
        Identity("us", "espn1") to "espn",
        Identity("us", "nbcsportsnetwork") to "nbcsn",
        Identity("us", "nbcsportsba") to "nbcsportsbayarea",
        Identity("us", "nbcsportsphil") to "nbcsportsphiladelphia",
        Identity("gb", "tnt1") to "tntsports1",
        Identity("gb", "tnt2") to "tntsports2",
        Identity("gb", "tnt3") to "tntsports3",
        Identity("gb", "tnt4") to "tntsports4"
    )
    private val genericGameTitles = mapOf(
        Sport.AMERICAN_FOOTBALL to setOf("nflfootball", "collegefootball"),
        Sport.BASKETBALL to setOf("nbabasketball", "wnbabasketball", "collegebasketball"),
        Sport.HOCKEY to setOf("nhlhockey"),
        Sport.BASEBALL to setOf("mlbbaseball")
    )

    /**
     * A streaming service can carry several fixtures at once. A bare broadcaster name does not
     * identify a regional feed. Neither is eligible for automatic playback matching.
     */
    fun candidates(
        fixtures: List<SportsFixture>,
        channels: Collection<Channel>
    ): Map<String, Map<String, SportsBroadcast>> {
        val listings = fixtures.filter { it.status.isLive }.associateWith { fixture ->
            fixture.broadcasts.mapNotNull { broadcast ->
                val region = broadcast.region?.let(::region)
                if (!broadcast.linearTv || region == null) return@mapNotNull null
                val identity = identity(region, broadcast.name)
                if (identity.name.isEmpty() || "+" in identity.name) return@mapNotNull null
                identity to broadcast
            }.distinctBy { it.first }
        }
        val conflicts = listings.values.flatten().groupingBy { it.first }.eachCount()
        val catalog = channels.filter { it.mediaType == MediaType.LIVE && it.url.isNotBlank() }
            .flatMap { channel -> identities(channel).map { it to channel } }
            .groupBy({ it.first }, { it.second })
        return listings.entries.associate { (fixture, broadcasts) ->
            fixture.id to buildMap {
                for ((identity, broadcast) in broadcasts) {
                    if (conflicts[identity] != 1) continue
                    for (channel in catalog[identity].orEmpty()) {
                        put(channel.id, broadcast)
                    }
                }
            }
        }
    }

    /** An active listing for different programming overrides the network-level listing. */
    fun acceptsGuide(fixture: SportsFixture, airing: List<EpgProgramRow>): Boolean =
        airing.all { row ->
            row.startTimestamp <= fixture.kickoff / 1000 &&
                compact(row.title) in genericGameTitles[fixture.sport].orEmpty()
        }

    private fun identities(channel: Channel): Set<Identity> {
        val id = channel.tvgId.orEmpty().trim().lowercase(Locale.ROOT)
        val idSuffix = idRegion.find(id)
        val names = listOfNotNull(channel.name, channel.tvgName).map(::parseName)
        val declared = (names.flatMap { it.second } + listOfNotNull(idSuffix?.groupValues?.get(1)))
            .map(::region).distinct()
        val market = declared.singleOrNull() ?: return emptySet()
        // An explicit TV guide identity takes precedence over a provider's display label.
        val keys = if (idSuffix != null) listOf(id.substring(0, idSuffix.range.first))
            else names.map { it.first }
        return keys.mapTo(mutableSetOf()) { identity(market, it) }
    }

    private fun parseName(raw: String): Pair<String, List<String>> {
        var name = raw.trim().lowercase(Locale.ROOT).replace(quality, "")
        val regions = mutableListOf<String>()
        for (pattern in listOf(prefix, suffix)) {
            val tag = pattern.find(name) ?: continue
            regions += tag.groupValues.drop(1).first { it.isNotEmpty() }
            name = name.removeRange(tag.range).trim()
        }
        return name.replace(quality, "") to regions
    }

    private fun region(raw: String): String = raw.lowercase(Locale.ROOT).let { regions[it] ?: it }
    private fun compact(raw: String): String = raw.lowercase(Locale.ROOT).replace(separators, "")
    private fun identity(region: String, name: String): Identity {
        val key = Identity(region, compact(name.replace(quality, "")))
        return key.copy(name = aliases[key] ?: key.name)
    }
}
