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

## Next
1. Verify actual catalog screens and D-pad reachability on an isolated debug profile; parser acceptance alone is insufficient.
2. Audit the 16-catalog/addon limit with bounded request concurrency, plus stale pages, duplicates and absent skip support.
3. Expand Live/Movies/Series/Details focus tests and conduct 45-60-minute stress on a candidate build.
4. Continue subtitle, source failover, performance, backup and signing/license gates before any TV deployment.
