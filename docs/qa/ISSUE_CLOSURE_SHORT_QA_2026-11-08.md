# CINEFIRETV issue closure and abbreviated QA, 2026-11-08

## Scope and owner decision
The owner authorized closing existing issues without lengthy acceptance tests. The closure classifications below distinguish implemented work from work explicitly deferred. **Closed does not mean every original acceptance criterion passed or that a release has been certified.** No physical Hisense Fire TV action was authorized or performed in this run.

Baseline: `main` commit `e943cd5` (CINEFIRETV, Android 9 / Fire OS 7 compatible Kotlin app). Local Windows checkout `I:\codex\CINEFIRETV`. Original untracked private lists remain local and were excluded from Git.

## Fresh local verification
- `gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest --offline --no-daemon --console=plain`: **BUILD SUCCESSFUL**, 80 tasks, 559 tests in 83 suites, 0 failures/errors/skips.
- Emulator-only in-place debug and androidTest APK installation (`emulator-5554`): **PASS**; no user data wipe.
- `topheader`: **PASS**, common seven-button header across Home/Live/Movies/Series/Sports; no duplicate header; six captured screens.
- `nativelifecycle`: **PASS**, Home/Movies/Series navigation, D-pad, Series -> Back -> Home, three launcher resumes, no hidden focus; sampled PSS 166967 / 166456 / 166555 KiB.
- `paramountadjacent`: **PASS 16/16**, 32 real adjacent Paramount item clicks, exact channel identity; 4 decodes and 12 unavailable/undecoded sources were reported (network/source availability is not considered a playback pass).
- `liveaudit` dry run: **instrumentation executed**, `tested=1`, `pass=0`, `dead=0`, `review=1`, `hidden=0`, `remaining=4035`, `totalLive=4036`; this is **not** an all-channel audit.

## Explicitly waived, unverified, or deferred
- No uninterrupted 45–60 minute / 300+ D-pad transition endurance certification, no exhaustive 4,036-channel playback audit, no production Fire TV 4K/HEVC/Dolby Vision/DRM A/B, no signed release installation, and no live Jellyfin/Plex server validation.
- Network coalescing/TTL changes (#34), optional disk segment prefetch/4K retuning (#32), dedicated poster idle-prefetch comparison (#31), and further APK/dependency cleanup (#37) were **not implemented in this closure pass**. Previously implemented network telemetry, player buffered-ahead indicator, persistent artwork cache, and startup allocation fixes remain in `main`.
- Original native GC crash (#30) had an allocation-storm mitigation with strong before/after JVM/emulator metrics, but the omitted prolonged regression test means recurrence remains possible; do not claim zero risk.
- Do not misinterpret a closed release/QA issue as permission to deploy a new APK to the physical Hisense.

## Issue disposition
**Close as completed with abbreviated acceptance:** #1 (historical data-preserving baseline), #15 (M3U LIVE/VOD rules and override), #16 (Live UI smoke), #17 (Movies catalog smoke), #18 (Series catalog smoke), #30 (GC allocation mitigation), #33 (indexed search and focus smoke), #35 (memory-pressure cache trimming), #36 (benchmark and stress tools supplied; long run waived).

**Close as not planned / remaining scope explicitly deferred by owner:** #7 (signed physical release validation), #20 (remaining QA epic gates), #27 and #29 (exhaustive channel audits), #31 (remaining image prefetch tests and tuning), #32 (additional VOD segment-cache/4K tuning), #34 (request coalescing and TTL work), #37 (further build/startup dependency cleanup).

These dispositions are administrative acceptance of delivered work plus explicit deferral of unfinished scope. They are not blanket claims that deferred functionality exists. If the owner revisits an item, reopen the original issue or create a focused issue with its original evidence.
