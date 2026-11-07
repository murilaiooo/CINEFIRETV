# CINEFIRETV source priority and broad emulator QA
Date: 2026-11-07. Branch: `codex/movie-link-import-20261107`.

## Implementation

- Cinejoy HLS is integrated into the existing **Search Sources** list and automatic
  StreamResolver queue, alongside enabled plugin, Stremio and site results.
- Default choice: a valid imported Cinejoy movie HLS link goes first. A recent failure
  **for this movie** (one-hour penalty) moves it below other direct sources. Other
  providers are ranked by actual recent playback success/failure history, then the
  existing last-good/quality rules. Live TV and series are unaffected.
- Small source indicators, with no extra text clutter: green = direct URL discovered
  or playback confirmed; red = this source failed recently; yellow = unresolved
  candidate / needs first playback. **Green does not certify all segments or long-term
  playback stability.** No blocking network HEAD/GET sweep is added to Search Sources.
- A source is recorded as successful only when Media3 reaches READY or renders its first
  frame; startup errors and the 12-second startup watchdog record failures and try the
  next queued source. The history is stored locally in
  `cinefire_source_health` SharedPreferences and survives app restarts.
- Imported movie associations use authoritative TMDB IDs first. Provider movie copies
  without an ID may use strict normalized **title AND year**, including optional
  leading articles (`The Matrix Resurrections` / `Matrix Resurrections`).
  Titles with ambiguous same-year associations are excluded. Numeric explicit TMDB
  IDs are never overridden by title matching.
- Fresh-start Play from provider copies with a matching imported movie now uses the
  resolver (Cinejoy-first), while an explicit Resume preserves its saved progress.

## Real-data QA and evidence

- **524 JVM unit tests** in 74 suites: PASS, zero failures. New cases check Cinejoy
  coexistence with other providers, stable source keys, Cinejoy-first ranking, recent
  failure priority inversion, title/year matching from the actual user-supplied file,
  and protection against wrong year / wrong TMDB ID / television-series mismatches.
- **SourceHealthAudit**, API 28 Android TV emulator, real TMDB movie IDs 603 (The
  Matrix) and 496243 (Parasite): PASS. Confirmed red on failure, success-to-green,
  per-movie isolation and restoration of previous test prefs.
- **Native catalog integration**: PASS (29 remote keys), includes hardware Search,
  Settings, source search, Live TV separation and exact focus return. This run was
  initially flaky directly after a prior QA session; it passed after force-stop and
  clean activity launch, without data deletion.
- **Native catalog controls**: PASS (87 keys, 3 exact detail returns): collection,
  genre/year/region/sort, provider filtering, series switch, page navigation and
  virtual keyboard.
- **Native catalog playback**: PASS (8 keys): correct TMDB title, real local Media3
  fixture, player/detail/Back return.
- **Large native catalog traversal**: PASS. **891 real remote-control keys, 95 distinct
  catalog rounds, 27 exact detail returns**, 80-second workload / 98-second wall time.
  Validated provider rows, featured carousel, movies-vs-series, back focus and no
  accidental playback.
- **Real movie 1, Matrix Resurrections (2021)** (actual user-supplied HLS URL):
  Native catalog Search -> title detail -> Search Sources listed Cinejoy first,
  next to HdHub, NoTorrent and Veyra, all with green source indicators. Selected
  Cinejoy by clicking its actual row; Media3 played video and subtitles; no playback
  error in observed logs. Stored `ok:imported:importedvod:movie:624860` successfully.
- **Real movie 2, Pulp Fiction (1994)** (actual user-supplied HLS URL):
  Native catalog Search -> detail -> pressed **Reproduzir**, not Search Sources.
  Cinejoy was selected automatically, produced moving video frames (mean per-channel
  RGB differences between two 1920x1080 captures: 54.4 / 48.5 / 44.0) and stored
  `ok:imported:importedvod:movie:680`. No observed playback errors.
- Additional historical playback verification from this same work session: real
  source selection and subtitle, audio and rendition menus on The Dark Knight;
  six real movies reached Media3 READY and playing on the Android 9 emulator.

## Obsolete QA probes discovered

Five **pre-redesign, synthetic-view** modes (`home`, `live`, `movies`,
`series`, `search`) failed because they assert old layout IDs / `QA Movie`
fixtures, now replaced by the native TMDB catalog. They are not valid release
acceptance tests for this redesigned Home. Their raw logs remain under
`private/qa-20261107/` locally, not committed with personal data. The modern
catalog-specific suites above passed. The incomplete legacy batch was stopped
rather than repeating tests against obsolete widgets. Legacy probe migration
remains technical debt.

## Remaining limitations

- The green dot on a newly discovered direct stream signals a candidate returned
  by the source search; only a successful Media3 attempt verifies actual rendering.
  Availability may expire and is not rechecked in a slow per-source scan.
- A title/year fallback cannot safely associate translated names that do not
  match the user-supplied English title. No fuzzy matching is used because opening
  a different film is worse than an unavailable Cinejoy candidate.
- The startup fallback was verified by unit ranking tests and actual Cinejoy
  success on device. A full controlled network-fault injection of every provider
  was not performed.
- The current **Hisense TV installation was not changed** during this QA run.
  The debug APK was updated **only on the emulator**, without clearing its data.
  A newly signed release APK was also built for a separate TV acceptance step.

## Emulator-only visual follow-up: native status indicators (2026-11-07)

The original source picker prefixed result strings with Unicode colored-circle emoji, but
these were not reliably rendered on-screen on the Android TV emulator despite appearing
in the accessibility tree. Replaced emoji glyphs in the visible text rows with 12dp
native Android GradientDrawable oval markers (green, red, yellow), with consistent
spacing, retaining the existing source title/detail, native row selection and ordering.

Verified on the real emulator running `com.lumora.debug` (no TV interaction):
Search Pulp Fiction -> movie details -> Procurar fontes. A stable 1920x1080 screencap
`private/qa-20261107/dots-new-picker-stable.png` visibly shows bright green native
dots beside Cinejoy, HdHub, NoTorrent, FenixFlix and Veyra. Media sources remain
in the prior priority order; normal text and accessibility metadata are preserved.
`:app:assembleDebug :app:testDebugUnitTest` passed. The physical Hisense installation
was not altered.
