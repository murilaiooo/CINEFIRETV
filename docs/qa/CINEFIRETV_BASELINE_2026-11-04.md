# CINEFIRETV: Phase 0 QA baseline (2026-11-04)

Tracking: #20. QA branch: codex/issue20-quality-20261104, based on main fcc7543.
Original checkout I:/codex/lumorav2 remains at 099fb8b with existing uncommitted/untracked files preserved. QA checkout: I:/codex/cinefiretv-integration-20261104.

## Device and data
- Emulator Lumora_FireTV7_API28, serial emulator-5554, Android 9/API 28, 1920x1080 at 320dpi: PASS.
- Installed release com.lumora, version 5.8-cinefire.1 (5812), APK scheme v2. It was NOT reinstalled, cleared, uninstalled or modified in this batch.
- Prior signed APK exists privately: I:/codex/cinefiretv-audit-private/2026-11-04/installed_release_before.apk (12,926,000 bytes).
- Existing app data/imported providers retained; backup integrity and nonproduction restore NOT tested. Physical Fire TV NOT accessed.
- Screenshots, UI hierarchy, diagnostics and account/provider data remain private in I:/codex/lumorav2-debug-backups/emulator-lab.

## Build and tests
- :app:assembleDebug --offline --no-daemon: PASS, UP-TO-DATE (not clean compilation).
- :app:testDebugUnitTest --offline --no-daemon: FAIL. 443 executed, 429 passed, 14 QuickJS/JNI native-loader failures (#12); no failures hidden.
- Android Gradle Plugin 8.2.2 / compileSdk 36 emits an unsupported-compileSdk warning. No dependency upgrade performed.

## UI and performance observations
- Remote UP LEFT OK moved from a Live focused card to Home and focused homeHeroPlay: NAV-01 PARTIAL.
- Short smoke: 120 directional key commands in 15.4 seconds with zero command errors; Home focus remained present. This is NOT the required 45-60-minute stress.
- Emulator gfxinfo after reset: 873 frames, 787 janky (90.15%), p50 18 ms, p90 19 ms, p95 20 ms, p99 21 ms. Emulator figures cannot establish Fire TV hardware performance.
- Logcat startup crashes were in Android's com.android.tv AsyncDvrDbTask/SQLite code, not com.lumora.
- Private evidence capture IDs: issue20_p0_home_baseline, issue20_p0_after_home_navigation, issue20_p0_after_120keys.

## Unresolved source correctness
- Baseline StremioCatalogClient.parseItems had MAX_ITEMS_PER_PAGE=100, hiding item 101 on addons without skip. The first QA code batch below fixes this; device-level verification is still pending.
- StremioCatalogClient also caps catalogs at 16/addon. Audit throughput and request concurrency before lifting.
- Apparent take(20/30) matches elsewhere often limit subtitles, cast credits or candidate lists, not catalog shelves.
- Full provider classification, UI pagination, captions, long stress, restore, native tests and final release remain open.

## First verified QA code batch
- A new Stremio 0/1/19/20/21/30/31/100/101/1000/10000-item regression test failed RED at item 101 with the old per-response cap.
- Removed only the artificial 100-item Stremio parser cap; existing 2 MiB response bound, dedupe and optional skip paging are preserved.
- The targeted Stremio suite is GREEN. Two synthetic M3U tests for 10,000 VOD entries and 1,600 mixed LIVE channels are GREEN. These are ingestion/parser assertions, NOT proof of UI reachability.
- Uncached :app:assembleDebug with --rerun-tasks PASSED: 48/48 tasks executed in 2m33s.
- Full JVM suite after changes: 446 executed, 432 passed, 14 pre-existing QuickJS/JNI failures (#12); no new failures.
- Updated APK was NOT installed over either com.lumora or com.lumora.debug; device acceptance of changed code remains open.

## Second verified QA batch, catalog enumeration and first navigation routes
- A 40-catalog manifest test failed RED against the old 16-catalog-per-addon ceiling. Removing the artificial slice preserved 20 movie and 20 series catalog declarations; targeted Stremio tests GREEN.
- Initial catalog HTTP fetches now use a tested max-3 concurrent scheduler instead of launching an unbounded number of active network calls. The concurrency test exercises 24 requests, checks a peak of 2-3 and preserves result ordering. Subsequent skip paging already had a separate max-3 semaphore. Network end-to-end latency, progressive rendering and rate limits remain NOT MEASURED.
- Fresh local :app:assembleDebug PASS; full JVM suite: 448 executed, 434 passed, 14 unchanged QuickJS/JNI failures (#12). Combined Gradle command exits 1 because of those 14 failures, not build packaging.
- The first private visual tour captured Home, Live, Movies, Series, Sports and Discover; its Search UIAutomator hierarchy failed to reach an idle state. The later full 8-screen run is recorded below.
- Exact D-pad Movies route: focused tabFilms -> DOWN focused the first poster -> OK opened the Wildwood detail screen with detailPlayButton focused -> BACK restored focus to the same first poster at bounds [67,560][281,944]. The detail screenshot shows two distinct actions (Reproduzir / Procurar fontes), but neither source selection nor auto play was executed.
- These UI checks used the preserved installed release com.lumora (5812), not the updated code. No APK installation or private data export to GitHub.
- The emulator lab was regression-tested against the Search accessibility failure. It now captures an image privately even if UIAutomator is unavailable, reports unknown focused nodes explicitly and retains the platform error. A second 8-screen private gallery flow completed with Home/Live/Movies/Series/Sports/Discover/Settings hierarchy captured; Search screenshot captured with `hierarchy_status=UNAVAILABLE` (platform returned `null root node`). This validates evidence collection only, NOT Search D-pad focus. Python safety/QA tests: 9/9 PASS.

## Third verified QA batch, debug candidate and first-run D-pad
- Verified an existing `com.lumora.debug` 5812 installation on the same API 28 emulator. Backed up its previous APK privately to `I:/codex/cinefiretv-audit-private/2026-11-04/installed_debug_before_issue20.apk`. Previous and newly built APKs share the same debug signer SHA-256 fingerprint; `adb -s emulator-5554 install -r` succeeded. No uninstall/clear-data, and release `com.lumora` is unchanged.
- The upgraded debug app has no configured providers, a useful isolated first-run fixture. Do **not** select Public Streaming Content during QA: it installs remote scraper/stream plugins; no such action was taken.
- First-run focus defect reproduced on the debug APK: after process restart in touch mode and DPAD_DOWN, focus remained on the root FrameLayout (RED). On-screen TAB then DOWN could reach the setup actions, isolating the missing initial touch-mode focus handoff.
- Fixed `showEmptyState()` to allow the first setup action to receive focus in touch mode, matching existing overlay focus handling. Same emulator-only `tools/issue20_empty_focus_smoke.py`: RED `focus_on_empty_action=false`, GREEN `true` with focused ID `com.lumora.debug:id/emptyChooseBoth`. It does not press OK or add providers.
- Corrected the emulator lab's explicit debug package target and Activity component, and reject Android `am start` error output even when the shell returns exit code 0. Python emulator safety tests: 12/12 PASS.
- Fresh `:app:assembleDebug` plus targeted Stremio JVM suite: PASS (48 Gradle tasks, 11 executed). A subsequent full JVM run is pending; last full count remains 448 total / 14 known QuickJS/JNI failures. The full 45-60-minute D-pad stress is still NOT RUN.

## Fourth QA batch: end-to-end synthetic M3U and Stremio episode completeness
- Generated private 1,611,454-byte M3U fixture: 10,000 movies, 31 series episodes and 1,600 live channels. All playback URLs use the reserved `example.invalid` domain. Installed it in the isolated debug app through its provider UI. The Android TV emulator has no SAF file picker; read access succeeded when the fixture was placed in the debug app's own private files directory. Release and physical TV untouched.
- The debug Live UI displayed Sports (800), News (799), Cinema (1); an intentionally movie-named live channel stayed LIVE. The Movies UI displayed a curated Newest (30) with See All and a genre shelf Action (2500) with See All. This proves grouped UI counts, not last-item reachability.
- Real remote route: cold launch DOWN focused first live channel; UP RIGHT RIGHT LEFT OK DOWN focused the first movie poster; OK opened QA Movie 00001 detail on detailPlayButton; BACK restored the exact first poster at [67,560][281,944]. No stream/network playback was started.
- The 20-second finite debug remote smoke passed 4 detail/Back/right/left cycles and 16 keys; PSS sampled 88,943-96,175 KiB. A 2,700-second detail-navigation run is running concurrently; its final verdict remains pending. See docs/qa/ISSUE20_SYNTHETIC_EMULATOR_ACCEPTANCE.md.
- A newly added 0/1/19/20/21/30/31/100/1,000/2,000/2,001/10,000-series-episode regression failed RED at 2,001 against StremioCatalogClient's old 2,000-video slice. Removing only that slice passed the targeted 12-test suite, with its 2 MiB network-response guard preserved. :app:assembleDebug passed (48 tasks).
- Full JVM suite: 449 tests, 435 passed and 14 known QuickJS desktop JNI failures (#12); no new failure. Python QA/tool tests: 18/18 PASS.
- No user content or screenshot was committed. CI native failures and the absence of on-device 10,000th-item navigation continue to block release.

## Next
1. Verify catalog pagination and UI reachability with synthetic/public fixtures in the isolated debug candidate; an empty initial profile does not exercise the catalog network path.
2. Profile large catalog initial-load latency and skip-page fairness, stale/duplicate pages, absent skip support and UI focus on appended items.
3. Expand Live/Movies/Series/Details focus tests and conduct 45-60-minute stress on a candidate build.
4. Continue subtitle, source failover, performance, backup and signing/license gates before any TV deployment.
