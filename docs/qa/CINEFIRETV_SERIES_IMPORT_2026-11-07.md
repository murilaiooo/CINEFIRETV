# Cinejoy episodic source integration and Android TV emulator QA

Date: 2026-11-07
Branch: `codex/movie-link-import-20261107`
Target: Fire OS 7 compatible Android 9 (API 28) emulator `emulator-5554`.

## Data integrity and integration

- Imported the user's original `cinejoy-series-FINAL.txt` unchanged as
  `app/src/main/assets/cinejoy_series_sources.txt`, retaining the exact
  video URLs without synthetic placeholders.
- Parsed 110 series with 10,213 unique regular-season episode streams.
- Dropped 830 mirror entries under season 0 that duplicate ordinary episodes
  and must not be treated as authentic TMDB specials. 81 regular episodes
  explicitly marked without working links stay unassigned.
- Episode playback lookup requires **TMDB TV show ID, season number, episode
  number**. A provider entry without a declared TMDB ID may match only an
  unambiguous exact normalized title and release year; a declared ID overrides
  any title match.
- Never promote a show-level HLS URL to all episodes, never fill absent
  links from the previous episode, and never assign one stream URL to two
  different episode coordinates.
- A matched HLS episode is offered as Cinejoy alongside existing site,
  Stremio and plugin sources in **Procurar fontes**. Cinejoy remains the
  preferred source unless it fails recently. The provider-specific HLS
  Referer/Origin headers and season/episode metadata propagate to Media3.
- Live TV, the user's configured providers, and IPTV hidden-channel settings
  are not altered.

## Emulator test evidence

### JVM checks
- 539 passing unit tests, 0 failures (including 8 new exact-ID and
  episode-boundary cases).
- Includes tests for missing E2, nonexistent S9, specials S0, cross-season
  episode number collision, cross-show IDs, title/year fallback when ID is
  missing, and correct headers carried into the playback candidate.

### Real TMDB season UI navigation
`SeriesSeasonsUiAudit`: **PASS, 3 shows, 9 seasons**, season chips clicked
in the running Android TV UI and each resulting RecyclerView episode row
checked for exact TMDB TV ID, media type, season, episode number and count.

| Show | Season | Expected episode count | Result |
| --- | ---: | ---: | --- |
| The Mentalist (TMDB 5920) | 1 | 23 | PASS |
| The Mentalist | 2 | 23 | PASS |
| The Mentalist | 7 | 13 | PASS |
| The 100 (TMDB 48866) | 1 | 13 | PASS |
| The 100 | 2 | 16 | PASS |
| The 100 | 7 | 16 | PASS |
| Sherlock (TMDB 19885) | 1 | 3 | PASS |
| Sherlock | 2 | 3 | PASS |
| Sherlock | 4 | 3 | PASS |

No episode from a different season or show was displayed in the checked lists.

### Actual playback of representative episodes
`SeriesEpisodePlaybackAudit`: **PASS 3/3**, real HLS streams through the
CINEFIRETV StreamResolver and Media3 player, successful playback status and
exact matching metadata (TMDB ID, season, episode, URL) at the time of
verification.

| Series | Season / episode | Result |
| --- | --- | --- |
| The Mentalist | S2E1 | PASS |
| The 100 | S7E1 | PASS |
| Sherlock | S4E2 | PASS |

For all three, the TMDB season tree and episode selected were consistent
with the Cinejoy link associated with that exact coordinate. No other
provider or movie was substituted.

## Constraints and residual risks

- Only representative episodes were played. The 10,213 URLs were checked
  for parse/index consistency, not decoded end to end.
- Mirror-specials were intentionally excluded; genuine specials cannot be
  inferred from a mirror link.
- CDN availability, subtitles, codecs and quality options can vary by
  episode, and green status records recent evidence, not permanent uptime.
- **Only the emulator was modified. The physical Hisense TV and main
  branch were not changed.**
