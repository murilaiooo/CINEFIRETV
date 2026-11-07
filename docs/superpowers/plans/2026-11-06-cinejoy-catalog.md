# Cinejoy catalog redesign implementation plan

> Execute inline using the executing-plans and test-driven-development guidance. The user's detailed brief authorizes autonomous implementation; no additional design approval gate is introduced.

**Goal:** Native Home, Movies and TV Shows with Cinejoy's measured structure and metadata independent of playback.
**Architecture:** A typed paginated TMDB repository, bounded persistent metadata cache, and native RecyclerView discovery surface integrated into the existing MainActivity. Existing details and source resolution remain the playback boundary.
**Tech stack:** Kotlin, Android Views, RecyclerView, coroutines, OkHttp, existing artwork loader, local Gradle/JUnit and API28 emulator.
**Spec:** `docs/research/CINEJOY_REFERENCE_2026-11-06.md` and the user's complete mission, excluding My List per follow-up.

## Constraints

Preserve com.lumora identifiers, credentials, favorites/history/hidden preferences and physical TV installation. Keep Midnight Sapphire tokens. No remote CI, WebView, fabricated sources, third-party backend reuse or extra worktree. Use only emulator-5554 for ADB. Preserve pre-existing untracked debug files. Commit explicit files on codex/cinejoy-catalog-20261106.

## Tasks and evidence ledger

1. [x] Research actual Cinejoy in EGO Lite, record measurements, network sources, screenshots, confirmed findings vs hypotheses. Audit canonical Git/source and native architecture.
2. [x] Catalog foundation: `catalog/CatalogModels.kt`, `CatalogQueries.kt`, `CatalogRepository.kt`, `CatalogDiskCache.kt`; JUnit and MockWebServer tests for source-independent typed identity, region/provider filtering, pagination/dedup, null artwork, offline/stale data, failed requests, key rotation and bounded cache. Run targeted tests RED then GREEN before integration.
3. [x] Native feed: `catalog/ui/CatalogBrowserView.kt` and feed adapters. Cinematic hero, actual catalog artwork, indicators and actions; Continue Watching when present; API-driven provider logos; curated/ranking/genre shelves. Native filter/search/page navigation and stable focus restoration. No My List destination.
4. [x] Integrate Home/Movies/TV tab entry points, no-provider startup and existing detail/stream handling; preserve old Live TV and phone paths. Include source-less detail message and browsable series episodes. Preserve settings, plugins, source libraries and all data.
5. [x] Build locally, install isolated debug APK on verified emulator, capture before/after, navigate prolonged remote sequences, exercise provider switching, filters, paging, search, detail-return, rapid tabs, errors and Live regression. Fix observed defects. Run relevant full local suites and fresh review. Record actual limitations.
6. [x] Commit tested stages, synchronize configured canonical GitHub remote without force/CI, final report grounded in real results.

## Review focus

- Catalog queries must never accept LIVE or constrain metadata to installed playback sources.
- Stale asynchronous responses must not overwrite a newer query/tab/page; failed pages must not advance the cursor.
- Typed movie/TV identities prevent collisions; year/title matching remains strict at playback boundary.
- Returning from details must restore the exact originating card and both scroll axes.
- Missing key, empty data and offline failures must expose recovery controls while retaining cached titles.
- Home personalization is omitted without actual history; editorial awards must be source-attributed, not inferred from scores.

Ruling: retain the canonical renamed Git remote rather than recreating the retired lumorav2 repository, as instructed by current AGENTS.md and verified origin. No physical device update is authorized by this task.

Foundation verification: local Gradle targeted catalog tests RED (missing query types), then GREEN: 11 tests, no failures. Persistent cache, provider region, source-less typed titles, failed-request semantics, duplicate/adult filtering and page bounds verified. User clarification: Live TV remains in the top navigation; My List is excluded.

[Windows-local QA and comparison](../../qa/CINEJOY_CATALOG_2026-11-07.md) records emulator scenarios, screenshots, final build evidence and known limitations.
