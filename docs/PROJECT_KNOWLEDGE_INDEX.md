# CINEFIRETV engineering knowledge index

Updated 2026-11-07: the only Windows checkout is `I:\codex\CINEFIRETV`, with **local `main` synchronized to GitHub `main`**. All 13 Cinejoy/catalog/movie/series/search/source-health commits through `2d9ac2e` were fast-forwarded into `main` after 539 successful JVM tests. Obsolete local feature branches and duplicate QA/build artifacts were removed. Keep `private/current/` (last TV backup and installed-5813 rollback APK), `private/signing/` and `private/build-toolchain/` (JDK17, native QuickJS and Zig). The newer source has **not** been installed on the physical TV. See `docs/OPERATIONS_AND_RECOVERY.md` and the November 7 `docs/qa/` reports for current evidence and safe deployment rules. Historical test descriptions below are not present-state claims.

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
| CINEFIRETV_DESIGN_AUDIT.md | Current batch-by-batch emulator audit and verified limitations |
| CINEFIRETV_NAVIGATION_STRESS.md | D-pad route evidence, regressions, fixes and pending repeat tests |
| GITHUB_WORKBOARD_2026-11-04.md | Current issue/PR decisions, integrated source status, release blockers and execution order |
| LIVE_EDIT_FEASIBILITY_AUDIT.md | Measured debug iteration and Android Studio Apply Changes feasibility |
| ../tools/EMULATOR_LAB.md | Emulator-only QA commands and safe evidence routing |
| qa/CINEFIRETV_TEST_MATRIX.md | Issue #20 executable gate status, exact PASS/PARTIAL/FAIL evidence and remaining checks |
| qa/ISSUE20_WINDOWS_STARTUP_LINT_FOLLOWUP.md | Windows-only follow-up: cold-start collector regression, JDK 17 setup, 20/20 bounded starts, valid lint findings, focused fixes and local AndroidTest smoke |
| qa/ISSUE20_SYNTHETIC_EMULATOR_ACCEPTANCE.md | 10,000 VOD / 1,600 LIVE debug-emulator coverage and known UIAutomator limits |
| qa/ISSUE20_SYNTHETIC_PLAYBACK_QA.md | Reproducible offline EN/PT media, one Portuguese subtitle layer, dubbing and network failure evidence |
| qa/ISSUE20_INPROCESS_NAVIGATION_STRESS.md | No-dependency Android 9 in-process View-focus stress runner and real D-pad acceptance procedure |
| qa/ISSUE20_RELEASE_GATE_AUDIT.md | No-go release audit: toolchain, license, secrets, backup and physical TV gates |
| qa/ISSUE20_PRIVATE_TV_CANDIDATE_5813.md | Locally signed private test APK 5813, certificate/hash and pre-install safety checks; TV not yet touched |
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
- Native Android Kotlin/Views and Media3 player; Android application ID remains `com.lumora` while the visible product name is CINEFIRETV. The current `LICENSE` file is empty and provenance/distribution must be reconciled before release. See the GitHub Workboard.
- Existing Nightfall-based personal.9 UI and personal.10 Fire OS 4K buffering work were imported before the proposed full new visual design.
- The November 4 emulator audit observed CINEFIRETV `5.8-cinefire.1` (5812) installed in place on the emulator. This does not establish the physical Fire TV package/version.
- The current development branch implements key horizontal browsing, branding, subtitles and D-pad changes; the complete catalog, stress, caption and device-level acceptance gates are still open.
- Personal source user data, API keys, private playlists, backups, signed production APKs and TV network/router configuration were intentionally excluded.
- Earlier backups counted eight IPTV providers and fifteen EPG sources in an October 22 snapshot, but changes afterward mean these counts are not current facts.
- The user's IPTV/provider sources and subtitles are configured on the TV, not checked into Git.
- The third-party dumbtv launcher supplies HOME and HDMI behavior outside the Lumora application. Never alter system navigation as a consequence of UI redesign.
- The October 24 baseline had 16 failures in 378 JVM tests. November 4 began with 14 QuickJS/JNI native-load failures on Windows; on the isolated PR #22 branch, the pinned Linux desktop JNI was built and the **entire 449-test JVM task passed** in [CI run 41861528658](https://github.com/murilaiooo/CINEFIRETV/actions/runs/41861528658). Windows desktop JNI remains unconfigured locally, so this does not assert local Windows JVM success.

## How to continue work

Start with the [GitHub Workboard](GITHUB_WORKBOARD_2026-11-04.md), then `PROJECT_DECISIONS.md`, the quality runbook and the current design/navigation audits. Check exact device/package/signature before installed-state claims. Test on the explicitly targeted emulator first, preserve the separate physical TV, and run one screen or test contract at a time. Keep provider credentials and private captures outside Git.

## November 3 research and November 4 integration overlay

The Engineering Reference Atlas, Final Quality Activation Runbook and test-first plan are **research and acceptance references**. Execution began in the November 4 emulator design/navigation audit. Specific fixes and screenshots are documented in `CINEFIRETV_DESIGN_AUDIT.md`, `CINEFIRETV_NAVIGATION_STRESS.md` and the `docs/qa/` acceptance files. Synthetic EN/PT playback and terminal network-recovery paths are now verified on Android 9. They do **not** prove arbitrary provider reliability, full 45–60-minute stress, 4K decoding, end-of-catalog browsing or physical-TV release gates.

The newer requirements in [#15](https://github.com/murilaiooo/CINEFIRETV/issues/15), [#16](https://github.com/murilaiooo/CINEFIRETV/issues/16), [#17](https://github.com/murilaiooo/CINEFIRETV/issues/17) and [#18](https://github.com/murilaiooo/CINEFIRETV/issues/18) supersede sidebar/EPG-grid VOD layouts. Live, Movies and Series now use full-width category shelves in development source. The complete reachable catalogs and strict LIVE/VOD classification need continued validation.

The current task tracker is [issue #20](https://github.com/murilaiooo/CINEFIRETV/issues/20); see [the November 4 GitHub Workboard](GITHUB_WORKBOARD_2026-11-04.md) for issue triage, PR dispositions, launch blockers and sequential next steps. No private provider captures, credentials, signed APKs or emulator data should enter Git.

## November 4 Windows-local quality continuation

Issue #20 now has [AGP 8.10.1 toolchain trial evidence](qa/ISSUE20_AGP810_WINDOWS_TRIAL.md),
[API 25/backup regression evidence](qa/ISSUE20_API25_COMPATIBILITY_FOLLOWUP.md)
and the updated [release-gate matrix](qa/CINEFIRETV_TEST_MATRIX.md).
Local JDK 17 builds, selected JUnit tests, isolated QA restore, short D-pad smoke
and bounded cold starts passed on the Android 9 emulator. Android lint, full
Windows native-JNI JVM suite, complete screen navigation, original ART incident,
third-party license provenance and physical Fire OS 7 acceptance remain open.
No commits were pushed or CI workflows invoked for this continuation.
