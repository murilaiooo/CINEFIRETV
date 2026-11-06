# CINEFIRETV Remaining TV Quality Pass Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to execute tasks in order. Every code change must follow a red-green test or a reproducible visual assertion.

**Goal:** Complete a measured native Android TV quality pass of all remaining CINEFIRETV screens while preserving imported data and delivering an emulator-verified release.

**Architecture:** Keep the existing Kotlin/Android Views and shared XML theme; fix local presentation defects at the owning screen or reusable token. Use ADB-specific emulator automation and private screenshot baselines as evidence, with unit tests for pure logic and manual D-pad checks for runtime focus. Do not change applicationId or import/migrate user data.

**Tech Stack:** Kotlin 1.9, Android Views/XML, RecyclerView, Media3, AGP 8.2.2, Gradle 8.12, Android TV API 28.

**Spec:** `DESIGN.md`, `PRODUCT.md`, `docs/CINEFIRETV_DESIGN_AUDIT.md`.

## Global Constraints

- Only ADB serial `emulator-5554`, AVD `Lumora_FireTV7_API28`; NEVER the connected physical Fire TV.
- Preserve `com.lumora`, installed certificate, plugins, providers, imported settings, backup compatibility, and private data.
- User-facing brand `CINEFIRETV`; English repository docs; existing localized UI strings.
- Preserve all unrelated dirty worktree files, including live-edit audit and emulator toolkit files.
- Use private screenshots in `I:\codex\CINEFIRETV\private\audit\2026-11-04\`; never stage them.
- A compile or successful screenshot never proves playback, focus, or subtitle behavior.

## Review Focus

1. Back from a dialog while a remote keyboard is open returns to the expected parent screen (Task 2).
2. D-pad focus remains visible and recoverable after async RecyclerView updates (Task 2).
3. Long localized labels and 1.3x font scale do not clip controls (Task 1).
4. A failed stream resolves to a recoverable state without an endless spinner or credential exposure (Task 3).
5. In-place signed APK installation keeps provider/plugin lists and settings unchanged (Task 4).

---

### Task 1: Screen inventory and visual hardening

**Files:** `app/src/main/res/layout/activity_main.xml`, `activity_settings.xml`, `app/src/main/res/values-sw540dp/dimens_tv.xml`, `app/src/main/res/values/colors.xml`, `docs/CINEFIRETV_DESIGN_AUDIT.md`.

- [ ] Navigate, inspect hierarchy and capture remaining Settings, Plugins, Trakt, Debrid, Simkl, Diagnostics, streaming-site, backup, EPG, overlay and error states in five-screen batches.
- [ ] Classify P0–P3 problems by reproducible source location. Compare focus/default/selected/disabled states.
- [ ] Read Impeccable craft-floor before any visual edit; fix the strongest measured issue using shared tokens or narrow XML.
- [ ] Rebuild and capture after screenshots; explicitly verify a 1.3x font setting on emulator, then restore its original value.
- [ ] Update audit with verified screen inventory and unverified limitations.

### Task 2: D-pad, Back and accessibility

**Files:** `app/src/main/java/com/lumora/MainActivity.kt`, `MainActivityBrowseShelves.kt`, `MainActivitySettings.kt`; focused component XML and a dedicated test if logic changes.

- [ ] Capture deterministic D-pad navigation sequences for top bar, shelves, dialogs, plugin list and Back.
- [ ] For any failed path, trace focus owner, relevant requestFocus/nextFocus handlers and hierarchy before touching production code.
- [ ] Write/reproduce a failing test or deterministic automated assertion; implement a minimal focus fix.
- [ ] Verify focus visibility, Back restoration, long scroll and accessibility labels on emulator.

### Task 3: Playback, subtitles and native test failures

**Files:** `app/src/main/java/com/lumora/MainActivityPlayer.kt`, `MainActivityPlugins.kt`, `app/src/test/java/com/lumora/.../PortugueseSubtitleLanguageTest.kt`, JS plugin test setup if root cause is confirmed.

- [ ] Reproduce stream loading with an explicitly authorized working source; collect player-state and logcat evidence without logging credentials.
- [ ] Trace player failure, source type, decoder/manifest and retry state to the originating component.
- [ ] Reproduce Portuguese-subtitle selection on a title with known available subtitles; test dubbed-PT exception.
- [ ] Isolate the existing 14 JS native-loader unit failures; correct test environment only if the precise cause is established.
- [ ] Add failing tests before code changes, then pass targeted tests and record the complete suite's actual result.

### Task 4: Regression, evidence and GitHub handoff

**Files:** `docs/CINEFIRETV_DESIGN_AUDIT.md`, `README.md` and any directly affected English docs.

- [ ] `gradlew.bat :app:assembleDebug :app:assembleRelease --offline --console=plain` completes successfully.
- [ ] Confirm APK signing digest matches the installed release, then `adb -s emulator-5554 install -r` without data clearing.
- [ ] Capture final paired screenshots, valid hierarchy/focus evidence, `dumpsys meminfo` and `gfxinfo`, plus versionCode.
- [ ] Run unit tests; distinguish pre-existing QuickJS failures from new regressions. Run `git diff --check` and inspect staged files for secrets.
- [ ] Commit only task-owned changes, push a dedicated branch, and accurately state every unmet acceptance criterion.

## Execution log: 2026-11-04

- Reviewed the Settings category screens (General, Playback, Filters, Privacy, Backup, EPG, Sports, Plugins, Trakt, Debrid, Simkl, Diagnostics, Streaming Sites, About), plus Search, Sports and one working Live TV player. Backup and credential editors were not changed.
- Changed the hybrid-TV input check: hardware touchscreen detection no longer overrules Leanback/television identity. Verified Search's app-native keyboard, initial focus, D-pad OK text entry and one-Back return on the API 28 emulator.
- Reordered Sports API status notices behind playable rows, limited them to the selected sport, summarized multiple failures and retained partial-day quota warnings. Unit-tested the filter and visible-first policy; a synthetic API failure-state screenshot remains outstanding.
- Replaced truncated Sports card end labels with arrow-plus-clock; verified all visible end clocks at Android font scale 1.3x in `sports_font130_arrow_final.png`, comparing to `sports_actual_font130.png`. Next-day accessibility semantics and compact day offset were unit-tested. Restored `font_scale` to 1.0.
- Verified one authorized imported Live TV source decoded video frames and Back returned to the channel shelves; long playback and automatic Portuguese subtitles remain unverified.
- Built release offline, verified the original signing SHA-256 `fbf069e50804dcfb593d30bea13ded523edf0581f1fe3db2353f390fd58b78e3`, installed in place on `emulator-5554` only and preserved the imported catalog.
- Final full JVM run: **434 tests, 14 failures**, all in the pre-existing QuickJS native-loader suite (`UnsatisfiedLinkError` and dependent initialization failures). The new targeted TV input, Sports notices and end-time tests passed. Full suite is not green.
- Private before/after evidence stays outside Git under `I:\codex\CINEFIRETV\private\audit\2026-11-04\`. See `docs/CINEFIRETV_DESIGN_AUDIT.md` for per-screen status and outstanding acceptance criteria.
