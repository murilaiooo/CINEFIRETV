# CINEFIRETV VOD navigation and reliability audit

**Status:** In progress. Do not treat this document as release approval.

## Test boundary

- Android 9 / API 28 emulator `Lumora_FireTV7_API28`, package `com.lumora.debug`.
- User's configured lists, providers, plugins and settings only. No synthetic videos or accounts.
- Real Fire TV, release package, GitHub Actions and private user exports are out of scope.
- Do not clear app data, reimport accounts or delete any saved preferences.
- Raw screenshots, UI hierarchies, provider details and logs are local-private, outside Git.

## Source reconciliation

The canonical `origin/main` at `209735c` did not yet contain the work in
`codex/live-channel-audit-20261105` (`ca4a27b`). Rebuilding only `main`
temporarily omitted the provider-scoped Live hide logic even though the user's
saved exclusion set remained intact. The audit worktree merges that branch
with the VOD fixes. Do not replace this integrated build with plain `main`
until the integration has landed.

The Windows worktree used for all current builds is
`I:\\codex\\cinefiretv-navigation-qa-20261105`. The older
`I:\\codex\\lumorav2` worktree contains unrelated local changes and is not
the release source.

## Root causes demonstrated

1. **RecyclerView identity:** blank URLs or identical numeric IDs from
   separate providers caused DiffUtil to consider different posters,
   episodes or search results the same item. Use provider-scoped
   `Channel.catalogIdentityKey()`, not a plain id/URL comparison.
2. **Search catalog mismatch:** the global search excluded plugin film
   and series shelves that the browse pages displayed. Search now includes
   those catalogs and deduplicates only exact provider-scoped matches.
3. **Source-title cleanup:** the title cleaner dropped meaningful one-digit
   title components. It now retains single digits.
4. **Duplicate source collisions:** the movie/series grouping map was keyed
   solely by representative numeric id. Different titles from different
   providers could overwrite one another's alternate sources. Preserve
   both groups and perform provider-scoped membership lookup in details,
   categories, lists, Discover and the playback watchdog.
5. **Unmerged Live audit branch:** source inconsistency, not preference
   deletion, caused hidden streams to reappear in an interim build.
6. **Delayed source resolver callbacks:** asynchronous find results and the
   20-second playback watchdog could act after the user opened another title.
   A generation number and provider-scoped active-playback identity now guard
   search results, retry progression, first-frame acknowledgements, and error
   callbacks. The in-player source picker also checks full playback identity.
7. **Cross-provider playback state:** dead-stream cooldowns, queued alternatives,
   subtitle downloads, player callbacks, watch progress, episode queues, and
   focus-return targets previously compared unscoped IDs. They now use
   source-specific identities; existing saved watch positions are migrated
   on first load without discarding entries that lack source snapshots.
8. **VOD colon stripping:** the Live tag regex stripped legitimate leading
   titles such as `Avatar: Seven Havens` and `Balaraw: Blood Island` in
   poster cards. VOD now removes only known provider/language/quality tags.
9. **Home and Film/Series spotlight:** reusing a provider's numeric ID could
   retain an unrelated title or backdrop. Spotlight memo and asynchronous
   artwork checks now use the full source identity.
10. **Up Next scoping:** completed-series tiles and episode queues were keyed
    solely by IDs and could resolve the wrong provider's series. Memory caches,
    matching and provider selection now distinguish source ownership.

## Verification already performed

- Failing-then-passing local JVM regressions for item identity, plugin
  catalog search, title cleaning, shelf deduplication, and numeric
  provider collisions in movie and series source groups.
- Targeted local JVM tests for Live hide storage, Live telemetry, source
  grouping, media title ordering and M3U episode grouping.
- Local `:app:assembleDebug` succeeded after source integration.
- On the emulator, real film and series titles previously missing from
  global Search returned results; the movie filter and matching title
  detail screen were verified with real configured content.
- Data-preserving APK replacement succeeded using
  `adb -s emulator-5554 install --no-streaming -r`. A streamed install
  triggered a DEX verification error on this Android 9 emulator; the
  non-streaming install started normally without uninstalling or clearing data.
- A short real-catalog navigation pilot confirmed detail-title matches and
  exercised playback/source-selection entry, back navigation and Search.

## Long-form emulator evidence (private logs retained locally)

- **Pre-fix baseline:** one uninterrupted 55.7-minute run, 1,254 verified
  navigation transitions, 231 detail-title comparisons, 32 real-catalog
  playback attempts, no application crash and no detected wrong-content
  opening. The initial comparator admitted *similar* titles: five matches
  were non-exact (`Seven Havens` versus `Avatar: Seven Havens`, and
  `Blood Island` versus `Balaraw: Blood Island`). This is why the
  corrected-title build uses a **strict normalized exact-title** assertion.
- **Coverage:** sampled films and series through the final catalog categories,
  `Todos os filmes (21322)` and `Todas as séries (17332)`. The test's
  `bottom_reached` field remains conservative because it did not verify
  the last poster of those very large categories. The single `blocked`
  event was a harness false positive, treating a `Continuar` action as a
  poster, and is excluded in the corrected harness.
- **Real Search UI:** captured `Dragon` displaying 50 of 153 total results
  across film/series and `Tunnel` displaying all 6 results, with the user's
  actual configured catalogs. Repeated search exit returned to browse.
- **In-place install/data protection:** saved 4 preferences files, session log
  and playback-position JSON in a local-private folder before installation;
  installed the integrated debug APK with non-streaming ADB, no uninstall.
  Exactly **2,374 hidden Live streams** remained saved. All **12 saved watch
  records** survived the provider-scoped progress migration (12 new keys).
- **Unit verification:** local red/green regressions passed for provider
  identity, stream-find ownership, source-group collisions, title cleanup,
  saved-progress migration, provider-scoped Up Next, and Back-focus ownership.
  A full JVM-suite attempt still hits the pre-existing **QuickJS JNI loader**
  environment failure (`UnsatisfiedLinkError` and downstream
  `NoClassDefFoundError`). This is not a claim that native plugins passed.
- **Impeccable D-pad:** the corrected build passed a 29-transition,
  2-focus-restore pilot and a later 11-cycle batch with about 206 verified
  remote-only transitions, 11 matching focus restores, and no detected title
  mismatch. The batch was stopped intentionally after 11 cycles, not 24.
- **Breadth-oriented pilot:** after the user redirected QA away from repetitive
  shelf loops, a new coverage-ledger script visited 7 distinct movie
  categories, opened 8 different real-catalog film details, attempted one
  playback, and crossed Home, Discover, Settings, Live TV, Sports, Films, and
  Series. Its 3.28-minute pilot recorded 78 transitions, 8/8 exact detail
  matches, 0 content mismatches and 0 test errors. The separate expanded-grid
  pilot opened 4 distinct Documentary titles from the user's real catalog,
  with 4/4 exact matches and 0 mismatches. Neither pilot is a 50-minute pass.
- **Interrupted second stress and critical native crash:** a breadth-focused
  50-minute run was started on the integrated emulator debug build, then
  stopped at the user's request to finalize work. Its last fully flushed
  checkpoint, 181.4 seconds in, recorded 71 transitions, 12 exact title-detail
  matches, 2 playback attempts and 9 distinct film category headings, with
  no content mismatch detected at that checkpoint. **The Android process
  subsequently died.** Emulator logcat at **2026-11-06 05:54:17 device time**
  confirms `SIGSEGV` in the `HeapTaskDaemon` thread, fault address `0x94`,
  while Android ART's `ConcurrentCopying` garbage collector was visiting
  references (`libart.so`). This is a real native process crash, not a
  provider stream failure, though the available stack does not establish
  whether an emulator runtime defect or app/JNI interaction triggered it.
  The test harness also encountered an ADB error during interruption, so
  the original long-run session did not produce a clean final assertion.
  Private `general-catalog-qa-run.json` and Android logcat evidence
  preserve the observations. **Do not treat this build as stability-approved.**
  No synthetic QA video was opened by the breadth-oriented scripts.

## Completion gates still open

- Reproduce and diagnose the Android 9 ART `HeapTaskDaemon` SIGSEGV
  before promoting the integrated build to release or calling it stable.
  Capture a native tombstone, compare emulator image/runtime, and isolate
  possible native/JNI interactions before choosing a fix.
- One or more uninterrupted 45–60-minute runs with at least 300 verified
  navigation transitions each.
- Traverse the full Film and Series category lists to the bottom, then
  bounce between tabs, details, source selectors, providers and player.
- Verify actual decoded playback where available; distinguish provider
  failures and missing sources from app defects.
- Capture memory/performance trends, crashes, focus and Back anomalies.
- Repeat failed cases after each correction, review code and run local tests.
- The incomplete QA branch and documentation may be published as a
  checkpoint with explicit blockers. Do not merge it into `main`, issue a
  release, or claim completion until the native crash and outstanding local
  verification gates have been resolved.

All user-specific results and screenshots remain in the local private QA
directory, not in the repository.
