# CINEFIRETV engineering knowledge index

Updated 2026-11-04: CINEFIRETV is the new visible product identity. The internal package `com.lumora` stays unchanged for backup and installed-data compatibility. See `docs/CINEFIRETV_DESIGN_AUDIT.md` for current emulator evidence, visual changes and pending verification.

Compiled 2026-10-24. This is curated technical history and design decisions, not a dump of personal data. Consult the code and actual installed Fire TV state before declaring an old observation current.

## Evidence priority

1. Current repository source and reproducible build/tests.
2. Current on-device installed package and directly observed control/playback state.
3. Dated local engineering reports and confirmed historical builds.
4. User requirements (what should happen, not necessarily implemented).
5. Design screenshots (visual goals, not runnable dependencies).

## Documentation map

| File | Why to read |
| --- | --- |
| README.md (repository root) | Current CINEFIRETV identity, scope, compatibility and getting started |
| CINEFIRETV_DESIGN_AUDIT.md | Current batch-by-batch screenshots, findings, implementation and test evidence |
| CURRENT_TV_BASELINE.md | Imported source baseline, remaining TV parity checks |
| PROJECT_DECISIONS.md | Important nonnegotiable requirements |
| HISTORICAL_RELEASES.md | 5.8 personal version chronology and migration history |
| FEATURE_AND_CODE_MAP.md | Actual app features and source locations |
| PLAYBACK_AND_DEVICE_FINDINGS.md | 4K player/decoder/network experiments and limitations |
| OPERATIONS_AND_RECOVERY.md | Safe install, backup, rollback and ADB process |
| OPEN_ENGINEERING_ISSUES.md | P0/P1 items still to verify or fix |
| LUMORA_CINEJOY_TV_REDESIGN_MASTER_SPEC.md | Complete proposed UI with 29 sections |
| design-review-2026-10.md | Older detailed focus/UX audit |
| DEVELOPMENT_ROADMAP.md | Staged development plan |
| VALIDATION_2026-10-24.md | Debug APK build success; 16 failing JVM tests |
| CI_AND_RELEASE_POLICY.md | Upstream release automation safely disabled; CI checks only |
| SECURITY_AND_PROVENANCE.md | License, source lineage, private-data exclusions |
| UPSTREAM_README.md | Original Lumora documentation |
| research/CINEFIRETV_ENGINEERING_REFERENCE_ATLAS.md | Ranked upstream Android/TV repositories, technical adoption guidance, compatibility/license warnings and evidence status (2026-11-03) |
| research/CINEFIRETV_FINAL_QUALITY_ACTIVATION_RUNBOOK.md | Detailed next-session test matrix, D-pad stress, synthetic catalogs, visual quality, player/subtitles, performance, privacy, release gates (2026-11-03) |
| superpowers/plans/2026-11-03-cinefiretv-quality-activation.md | Test-first, task-by-task implementation handoff and observed source ownership map; do not execute before user activation |

## High-value historical facts

- Primary target: Hisense 58U6HF, Fire OS 7, Android 9 API 28, AFTHA001.
- Native Android Kotlin and Media3 player; application ID com.lumora, original Lumora brand and PolyForm Noncommercial 1.0.0 license retained.
- Existing Nightfall-based personal.9 UI and personal.10 Fire OS 4K buffering work were imported before the proposed full new visual design.
- Local source calls itself personal.11; no fresh proof that personal.11 is actually installed on the TV.
- The complete CineJoy-inspired new design is NOT IMPLEMENTED merely because it is documented.
- Personal source user data, API keys, private playlists, backups, signed production APKs and TV network/router configuration were intentionally excluded.
- Earlier backups counted eight IPTV providers and fifteen EPG sources in an October 22 snapshot, but changes afterward mean these counts are not current facts.
- The user's IPTV/provider sources and subtitles are configured on the TV, not checked into Git.
- The third-party dumbtv launcher supplies HOME and HDMI behavior outside the Lumora application. Never alter system navigation as a consequence of UI redesign.
- Debug build passed on October 24; 16 of 378 JVM tests failed, requiring independent repair.

## How to continue work

Start with git status, read this index, roadmap and design spec. Check exact app package/version/cert on the TV using read-only ADB before making installed-state claims. Reproduce target screen on the physical remote, implement one screen per branch, keep API/codec/provider handling intact, avoid uploading private captures, run tests, and provide visual/performance evidence. No all-at-once replacement.

## November 3, 2026 research and execution overlay

The research atlas, quality activation runbook, and task-by-task implementation plan are saved for a future session; **their tasks have not been executed or verified**. They do not change the application, dependencies, emulator, APK, or physical Fire TV. Read them and the umbrella [issue #20](https://github.com/murilaiooo/lumorav2/issues/20) before starting a new quality/release batch.

The earlier documentation map and historical facts remain useful for provenance, but **the latest user direction and issues [#15](https://github.com/murilaiooo/lumorav2/issues/15), [#16](https://github.com/murilaiooo/lumorav2/issues/16), [#17](https://github.com/murilaiooo/lumorav2/issues/17), and [#18](https://github.com/murilaiooo/lumorav2/issues/18) supersede older proposed layout choices**. In particular, Live TV must use full-width horizontal shelves rather than an exposed sidebar/EPG grid; Movies and Series must show complete VOD catalogs via horizontal genre shelves without artificial item caps. The old 16/378 JVM failure observation is historical and needs retesting. CINEFIRETV is the current intended product name; verify the exact branding/package of the local checkout and APK rather than relying on the old Lumora IDs or this dated index.

For tomorrow: verify the Windows dirty worktree, current device/build and backups first; audit and stress D-pad focus; then implement and verify screen-by-screen. Never upload real provider secrets, personal playlist data or unsanitized screen recordings.
