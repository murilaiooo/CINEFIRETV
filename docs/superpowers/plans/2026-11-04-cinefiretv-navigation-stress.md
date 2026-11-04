# CINEFIRETV D-pad Navigation and Stress Regression Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Verify and repair Android TV remote navigation, focus visibility, Back behavior, and performance resilience throughout the existing CINEFIRETV interface.

**Architecture:** Operate exclusively on the verified API 28 emulator with ADB D-pad input and hierarchy/screenshot checkpoints. Fix proven focus-graph and scrolling causes in the existing Kotlin/XML UI; preserve settings and media-provider state.

**Tech Stack:** Kotlin, Android Views, RecyclerView, Gradle JVM tests, ADB/UI Automator.

**Spec:** `docs/CINEFIRETV_DESIGN_AUDIT.md` plus the user's request for an app-wide remote-control stress pass.

## Global Constraints

- ADB always targets `emulator-5554`, verified as `Lumora_FireTV7_API28`; never target the attached physical Fire TV.
- Preserve `com.lumora`, installed signing key, imported providers/addons, app settings and backups.
- Keep screenshots, raw hierarchy, device logs and personal data outside Git.
- Keep all repository documentation in English and preserve unrelated existing worktree changes.
- Do not treat unavailable IPTV channels or software-emulator graphics statistics as proof of app playback or real-device performance defects.

## Review Focus

1. Focus movement after switching tabs during asynchronous catalog updates must land on visible content, never on a detached view.
2. A RecyclerView card becoming focused after vertical scrolling must show its time/title and full focus border.
3. Search-field DOWN should enter the first logical filter; LEFT/RIGHT must traverse filters predictably.
4. Once the last Settings content control is focused, DOWN must not jump sideways to the Settings category rail; LEFT must still return there.
5. A working Live stream must show controllable playback and Back must return to the precise channel card; a failed source must not be called a general player regression.

---

### Task 1: Record real D-pad routes and baseline stress

**Files:** Update `docs/CINEFIRETV_DESIGN_AUDIT.md` and create `docs/CINEFIRETV_NAVIGATION_STRESS.md`.

- [x] Verify emulator identity, connected devices, package, and current release install.
- [x] Exercise Home, Live TV, Movies, Series, Sports, Discover, Search, Settings, detail/Back and working Live player using remote key input.
- [x] Capture original screenshots/focus hierarchy under the private emulator-lab directory.
- [x] Run a 120-key navigation stress segment and capture `gfxinfo` and `meminfo` without touching personal data.
- [ ] Record exact before-fix defects, reproduction steps, performance statistics and external-source limitations.

### Task 2: Fix Sports card visibility at the scroll boundary

**Files:** Create `app/src/main/java/com/lumora/adapter/SportsFocusScrollPolicy.kt`; create `app/src/test/java/com/lumora/adapter/SportsFocusScrollPolicyTest.kt`; modify `app/src/main/java/com/lumora/adapter/SportsAdapter.kt`.

**Interface:** `SportsFocusScrollPolicy.deltaPx(itemTopPx: Int, itemBottomPx: Int, viewportHeightPx: Int, paddingTopPx: Int, paddingBottomPx: Int): Int`.

- [ ] Write tests: fully visible card returns 0; top underflow returns negative scroll delta; bottom overflow returns positive delta; exact edge returns 0.
- [ ] Run targeted JVM tests, verify RED (missing policy).
- [ ] Implement viewport-relative offset; remove comparisons between child-local and parent-global coordinates.
- [ ] Verify GREEN, rebuild/install on emulator, repeat Sports card DOWN/UP and compare screenshots.

### Task 3: Stabilize Discover and Settings focus destinations

**Files:** Modify `app/src/main/res/layout/activity_main.xml`; use existing Settings dialog wiring in `MainActivitySettings.kt` only if the focus-leak reproduction supports a narrow, reversible guard. Add testable navigation policy and tests if code logic is introduced.

- [ ] Preserve the failing Discover search-field DOWN focus trace (`Séries` instead of first `Tudo`).
- [ ] Assign explicit `discoverSearchField.nextFocusDown` to the first filter.
- [ ] Verify via emulator D-pad that DOWN selects Tudo; RIGHT selects Filmes, then Séries; UP returns Search.
- [ ] Reproduce Settings last-field DOWN crossing into the left rail; if consistently reproducible, add a dialog-local focus boundary for DOWN only, preserving intentional LEFT navigation, and verify.
- [ ] Recheck Back and focus restoration after opening and leaving Settings.

### Task 4: Consolidate, stress, and verify

**Files:** Update `docs/CINEFIRETV_NAVIGATION_STRESS.md`, `docs/CINEFIRETV_DESIGN_AUDIT.md` and applicable README/technical notes.

- [ ] Run targeted and broad JVM test suites; report QuickJS native-loader limitations explicitly.
- [ ] Assemble signed release, verify certificate, update only emulator in-place, preserve app data.
- [ ] Re-run Home/Live/Movies/Series/Sports/Discover/Search/Settings/player key matrix and the 120-key stress sequence; compare before/after focus and metrics.
- [ ] Check crashes/ANRs, focus visibility and Back; document remaining limitations rather than claiming a complete hardware stress pass.
- [ ] Review diff, stage only task-owned files, commit verified work, and push to the existing CINEFIRETV branch.
