# Unified global search: provider + TMDB catalog
Date: 2026-11-07. Branch: `codex/movie-link-import-20261107`.

## Root cause
The native catalog and Discover used TMDB metadata independent from IPTV and plugin availability, but the top-bar global Search queried only `filmList`, `seriesList`, `liveChannels` and plugin shelves. TMDB-only movies and series displayed on the Home/Films/Series tabs were therefore missing in global Search. The Discover search pill launched a second, independent overlay with different filtering rules; it also hid TMDB-only items when providerless playback was unavailable.

## Implementation
- Global Search now merges local IPTV/Jellyfin/plugin results and TMDB multi-search, keeping local matches responsive while TMDB executes concurrently. Typed film/series TMDB endpoints are used for the corresponding filters; Live TV stays local/EPG-only.
- The metadata catalog remains searchable regardless of whether a provider can play a movie or series. Playback sourcing still happens later, from the existing resolver, imported Cinejoy streams, and the user's addons/providers.
- Merge deduplicates by exact type/TMDB ID, or exact normalized title+release-year where provider copies have no TMDB ID. Existing playable provider entries win over metadata-only duplicates; remakes in different years remain distinct.
- In Discover, the search field now opens the **same** global Search UI as the top bar, instead of a second visible search overlay. One UI, one set of filters and one search engine.
- Selecting a metadata-only TMDB result goes through `onDiscoverItemClick`, preserving its TMDB association, matching existing library copies and imported Cinejoy sources. Legacy provider entries still open their own detail paths.
- In-flight search jobs are cancelled when the query changes or the overlay closes, and generation guards prevent stale async results overwriting newer queries.

## Verification (Android 9 emulator ONLY)
- Gradle `:app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest`: PASS.
- JVM: **531 passed, 0 failures** in 75 suites. Added four cases covering TMDB-only catalog results, film/series/Live filters, provider-first deduplication, remake-year isolation, and title/year dedup where the provider lacks TMDB IDs.
- New in-process `UnifiedSearchAudit` instrumentation against the actual app, using its native search overlay, actual TMDB data and visible RecyclerView:
  - **Parasite**, Movies filter: found and visible.
  - **Breaking Bad**, Series filter: found and visible.
  - **Pulp Fiction**, All filter: found and visible, and tapping its actual first result opened **Pulp Fiction** details, not another film.
  - Opening the search pill in Discover produced the same `searchInput` global overlay; the old separate discover search field did not exist in the resulting view.
  - RESULT: `PASS unifiedSearch=true tmdbAndLocal=true filmSeriesAll=true visibleResults=true queries=3 discoverUsesSameOverlay=true`.
- Reinstalled debug app only on `emulator-5554`, without clearing its data.
- Physical Hisense TV, production main branch, and personal provider/plugin settings were left intact.
