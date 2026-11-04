# CINEFIRETV Production-Quality Activation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (- [ ]) syntax for tracking.

**Goal:** Establish a verified, reproducible quality baseline and then improve CINEFIRETV remote navigation, content shelves, playback/captions and release reliability through independent test-backed batches.

**Architecture:** Keep the existing Kotlin/Android Views application, Media3 player and current data model until profiling/testing justifies changes. Start with non-destructive observation and isolated pure-Kotlin test fixtures; implement screen-specific fixes behind repeatable tests, then instrument real-device acceptance and release controls. This plan covers the first implementation batches, not an authorization to execute them tonight.

**Tech Stack:** Android Kotlin, XML Views/RecyclerView, Media3/ExoPlayer, Gradle Kotlin DSL, JUnit, ADB/emulator, optional one screenshot-testing library after proof of compatibility.

**Spec:** [CINEFIRETV Final Quality Activation Runbook](../../research/CINEFIRETV_FINAL_QUALITY_ACTIVATION_RUNBOOK.md) and [Engineering Reference Atlas](../../research/CINEFIRETV_ENGINEERING_REFERENCE_ATLAS.md); active GitHub issues #15, #16, #17, #18, #2, #6 and #7.

## Global Constraints

- Target hardware is Hisense 58U6HF / Fire OS 7 / Android 9 API 28 per historical records; verify actual installed build and OS. The GitHub snapshot currently lists minSdk 25, namespace/applicationId com.lumora and versionCode 5811; **current local and device values must be checked**.
- Latest desired product name is CINEFIRETV, but branding, signing and package changes are **not** part of these QA batches.
- Issues #16–#18 override outdated sidebar/EPG-grid/VOD-limit designs. Full-width horizontal Live shelves and VOD-only progressively complete Movies/Series shelves are mandatory.
- Do not expose private sources, credentials, app data, provider URLs, screenshots containing personal data, or signing materials.
- No physical-device installation, app reset, source synchronization over dirty worktree, dependency migration, or release without explicit authorization.
- Stage work in small commits; write a failing test where technically feasible, verify failure, implement minimum fix, run a green test, then commit.
- User activates execution in a later session. This document is a plan only.

## File/ownership map based on current GitHub default branch

These paths have been observed in the repository, but local Windows versions may differ.

| Location | Ownership / proposed use |
|---|---|
| app/src/main/java/com/lumora/MainActivityCatalog.kt | Catalog classification, shelf assembly and asynchronous catalog updates |
| app/src/main/java/com/lumora/MainActivityCategories.kt | Tab/category navigation, category rail and focus behavior |
| app/src/main/java/com/lumora/MainActivityPlayer.kt | Playback controls, stream resolution, failover and overlays |
| app/src/main/java/com/lumora/MainActivitySubs.kt | Subtitle-related activity logic |
| app/src/main/java/com/lumora/player/PlayerTrackController.kt | Audio/subtitle track selection |
| app/src/main/java/com/lumora/model/Channel.kt | Data class Channel and enum MediaType |
| app/src/main/java/com/lumora/ui/AnchoredFocusLayout.kt | Custom focus-navigation layout |
| app/src/test/java/com/lumora/parser/M3uParserClassificationTest.kt | Existing classification regression examples |
| app/src/test/java/com/lumora/player/PortugueseSubtitleLanguageTest.kt | Existing Portuguese-language regression examples |
| app/build.gradle.kts | Actual build configuration and test dependencies |
| docs/research/CINEFIRETV_FINAL_QUALITY_ACTIVATION_RUNBOOK.md | Master acceptance criteria and evidence matrix |
| docs/qa/CINEFIRETV_BASELINE.md | **Proposed** sanitized observation and baseline log, create when execution starts |
| docs/qa/CINEFIRETV_TEST_MATRIX.md | **Proposed** result ledger, create when execution starts |
| app/src/test/java/com/lumora/quality/SyntheticCatalogFixtures.kt | **Proposed** deterministic local test fixtures; add only if test architecture supports them |

Do not create extra abstractions for the sake of mirroring a reference app. Locate relevant existing code before making production modifications.

## Review Focus: five high-risk inputs

1. A 21st or 31st movie/series item appears after pagination; expected accessible via remote instead of silently truncated. Pin with CAT-01.
2. An in-flight page response returns after the user switches tabs; expected focus/content of the active tab remains unchanged. Pin with NAV-04.
3. A live channel whose name includes “movie” arrives; expected LIVE classification based on authoritative metadata, not category words. Pin with CAT-03 and existing parser tests.
4. Audio metadata is unknown or mismatched; expected one caption layer, safe user override and no forced incorrect language selection. Pin with PLY-01/02.
5. Player source fails or TV decoder is exhausted during Back/Play; expected finite retries, visible error and remote escape without crash. Pin with PLY-03.

---

### Task 1: Confirm exact baseline and rollback before code changes

**Files:**
- Read: docs/PROJECT_KNOWLEDGE_INDEX.md, docs/OPERATIONS_AND_RECOVERY.md, app/build.gradle.kts, local AGENTS.md.
- Create on activation: docs/qa/CINEFIRETV_BASELINE.md.
- No production source file modifications.

**Interfaces:** Consumes current local worktree and ADB device/build inventory. Produces a dated, sanitized baseline specifying branch/commit, app ID, versionCode, test counts, recovery path, hardware and test environment. All downstream tasks consume this document.

- [ ] **Step 1:** Run read-only git status/log and inspect current Gradle/AGENTS guidance; record differences from the GitHub default branch.
- [ ] **Step 2:** Identify emulator and TV with ADB devices and read-only package queries; compare package IDs/signatures/build versions.
- [ ] **Step 3:** Confirm protected backup and test a restore only on an authorized nonproduction target; do not access or upload secret content.
- [ ] **Step 4:** Run actual available compile/JVM tests and capture exact success/failure/skip results. If execution unavailable, mark BLOCKED, never PASS.
- [ ] **Step 5:** Create baseline report with dated environment, redacted screenshots, high-severity defects, metrics and command outputs.
- [ ] **Step 6:** Review the baseline for private data, commit report if safe, and stop if recovery or worktree safety remains unresolved.

**Independent acceptance:** Baseline enables another developer to reproduce the build and know whether it is safe to continue.

### Task 2: Add deterministic catalog classification and scale fixtures

**Files:**
- Read: app/src/main/java/com/lumora/model/Channel.kt, app/src/main/java/com/lumora/MainActivityCatalog.kt.
- Create when activated: app/src/test/java/com/lumora/quality/SyntheticCatalogFixtures.kt and a new focused test in the same test package.
- Modify production implementation only when a test demonstrates a specific issue; likely MainActivityCatalog.kt or related category code, to be confirmed in local source.

**Interfaces:**
- Fixture factory proposal: SyntheticCatalogFixtures.channels(mediaType: MediaType, count: Int): List<Channel>. The observed Channel model has id, name, url and mediaType fields; generate stable unique IDs and placeholder example.invalid URLs. No network or real provider data.
- Output: deterministic item sets and expectations for 0, 1, 19, 20, 21, 30, 31, 100, 1,000, 10,000 VOD entries and 1,600 synthetic live channels.

- [ ] **Step 1:** Write fixture unit tests asserting exact count, type and unique IDs for 21 movies, 31 series and 1,600 live entries.
- [ ] **Step 2:** Run the new JUnit test and observe the expected failure because the factory does not yet exist.
- [ ] **Step 3:** Implement the minimal pure-Kotlin fixture factory with stable IDs and example.invalid URLs.
- [ ] **Step 4:** Rerun fixture tests to green, then add CAT-01/CAT-03 classification tests against an extracted pure function **if a suitable existing pure function is identified**. Do not invoke an Activity as a unit test without appropriate instrumentation.
- [ ] **Step 5:** Record stress memory and shelf navigation separately in an instrumented/emulator test; fixture construction alone does not prove UI pagination.
- [ ] **Step 6:** Commit fixture/test-only changes and the sanitized count/memory evidence.

**Independent acceptance:** All fixture units are deterministic, contain no secrets and cover boundary sizes; known catalog behavior is reproducible without a user account.

### Task 3: Reproduce and repair D-pad focus regressions

**Files:**
- Read: app/src/main/java/com/lumora/MainActivityCategories.kt, app/src/main/java/com/lumora/ui/AnchoredFocusLayout.kt and current screen layouts.
- Tests: instrumentation/UI Automator test path chosen according to the current Android test module; do not add a second automation framework by default.
- Modify only the screen or focus helper proven faulty.

**Interfaces:** Consumes Task 1 baseline and Task 2 synthetic media when useful. Produces NAV-01 through NAV-05 test traces and per-screen focus fixes.

- [ ] **Step 1:** Reproduce first failing focus path with exact key sequence, initial screen and expected/actual focused item.
- [ ] **Step 2:** Encode the smallest failing regression assertion in existing test stack and confirm it fails for the identified defect.
- [ ] **Step 3:** Modify only the relevant focus policy, RecyclerView restoration or Back handler.
- [ ] **Step 4:** Rerun focused tests plus neighboring navigation paths, and capture sanitized before/after visuals.
- [ ] **Step 5:** Conduct the 45–60-minute remote stress scenario, keeping NOT AUTOMATED distinct from PASS.
- [ ] **Step 6:** Commit each independently verified screen fix and document unresolved high-severity cases before taking on other UI.

**Independent acceptance:** No P0 focus trap in the tested primary screen, Back restores expected focus, and every change has a reproduction trace.

### Task 4: Verify latest Live/Movies/Series contracts without hidden item caps

**Files:**
- Read: MainActivityCatalog.kt, MainActivityCategories.kt, current adapters and the issue #15–#18 descriptions.
- Tests: reuse Task 2 fixtures; add screen-instrumented traversal for CAT-01/CAT-02/CAT-03.
- Modify: exact shelf and pagination code identified by those tests, not adjacent playback code.

**Interfaces:** Consumes stable synthetic fixtures and D-pad navigation tools. Produces measured reachable-entry counts, classification assertions, memory data and screenshots.

- [ ] **Step 1:** Write failing traversal/adapter assertions for the 21st, 31st and last page item and wrong LIVE/VOD routing.
- [ ] **Step 2:** Run tests to establish the actual gap and identify any existing provider limit versus view limit.
- [ ] **Step 3:** Correct the smallest confirmed bottleneck, keeping lazy rendering, cancellation and stable keys.
- [ ] **Step 4:** Rerun all boundary fixtures and repeated tab/back navigation; inspect peak PSS.
- [ ] **Step 5:** Verify full-width Live shelves and genre-based VOD-only Movies/Series visually and via remote.
- [ ] **Step 6:** Commit per screen with screenshots, counts and memory evidence.

**Independent acceptance:** All items reachable in test fixtures, stable focus through async refresh and no cross-type contamination.

### Task 5: Verify separated actions, subtitles and failover

**Files:**
- Read: app/src/main/java/com/lumora/MainActivityPlayer.kt, app/src/main/java/com/lumora/MainActivitySubs.kt, app/src/main/java/com/lumora/player/PlayerTrackController.kt.
- Extend: app/src/test/java/com/lumora/player/PortugueseSubtitleLanguageTest.kt if its current contracts support new cases.
- Choose exact instrumentation scope from actual local player architecture before editing.

**Interfaces:** Consumes lawful synthetic media with known audio/caption languages and controlled error sources. Produces ACT-01/02, PLY-01/02/03 outcomes and sanitized Media3 state transitions.

- [ ] **Step 1:** Reproduce independent Search providers and Play automatically actions and capture failing behavior before touching playback.
- [ ] **Step 2:** Add failing track-selection tests for non-PTBR audio with PTBR caption, PTBR dubbing, unknown audio tags, and duplicate renderer prevention.
- [ ] **Step 3:** Run tests and confirm failure corresponds to a genuine regression, not assumptions about test media.
- [ ] **Step 4:** Make minimal changes to selection/rendering or bounded failover as proven necessary.
- [ ] **Step 5:** Verify first frame, seeking, retry, error overlay, Back, one active caption layer and Portuguese preference on emulator and available physical hardware.
- [ ] **Step 6:** Commit focused changes and record impact on startup/buffering and navigation.

**Independent acceptance:** Source-choice actions remain separate, subtitle language logic is test-backed, player errors do not trap remote navigation.

### Task 6: Introduce optional visual/performance tooling only after measuring need

**Files:** app/build.gradle.kts, current test/source directories, docs/qa/CINEFIRETV_TEST_MATRIX.md (proposed).

**Interfaces:** Consumes previous screen baselines. Produces measurable p50/p95 and reviewed screenshot diffs; optional dependency selection is an explicit documented decision, not automatic adoption.

- [ ] **Step 1:** Measure unchanged startup, navigation response, scrolling jank, memory and first playback frame on fixed emulator and, where available, Fire TV.
- [ ] **Step 2:** Run a small screenshot proof of concept with one viable tool (Roborazzi or Paparazzi) using synthetic state and fixed rendering environment.
- [ ] **Step 3:** Approve dependency/version/license/API compatibility or defer the tooling with written rationale.
- [ ] **Step 4:** Add deterministic screenshot baselines for one priority screen; review intentional differences.
- [ ] **Step 5:** Use profiler/Perfetto and debug-only leak tooling only to localize a measured defect; do not bundle diagnostics in release.
- [ ] **Step 6:** Commit each measurement or tooling change with its tests, build impact and rollback.

**Independent acceptance:** New tooling demonstrably helps find regressions, does not leak secrets or change release build behavior, and provides comparable metrics.

### Task 7: Perform release gate review without deploying

**Files:** docs/qa/CINEFIRETV_BASELINE.md, docs/qa/CINEFIRETV_TEST_MATRIX.md, docs/CI_AND_RELEASE_POLICY.md, and only proven relevant build config.

**Interfaces:** Consumes all previous test IDs, commit IDs, screenshots and metrics. Produces explicit GO/NO-GO decision and remaining work.

- [ ] **Step 1:** Mark every runbook test PASS/FAIL/BLOCKED/NOT RUN with device/commit and evidence.
- [ ] **Step 2:** Verify tests, licensing, release dependencies, secrets, update signature/version continuity and nonproduction backup recovery.
- [ ] **Step 3:** Produce a sanitized release-candidate comparison with unresolved P0/P1 risks.
- [ ] **Step 4:** Record a NO-GO if any P0 unresolved, if evidence is missing or physical device conditions cannot be verified.
- [ ] **Step 5:** Request user approval for any later physical-device installation separately; do not infer authorization from this plan.
- [ ] **Step 6:** Commit final quality report and keep open issues linked to incomplete gates.

**Independent acceptance:** Anyone can tell which quality claims are demonstrated, which remain untested, and why the next action is safe.

## Self-review / execution boundary

- Coverage: baseline, privacy, D-pad, complete catalogs, correct classification, Search/Play split, caption logic, playback recovery, screenshots, profiling and release gates are represented.
- Exact code locations above reflect current GitHub main, **not a verified Windows worktree**. Tomorrow's first task is to reconcile them before implementing any later task. Never use a stale line number or fabricate a missing interface.
- Each task has independent evidence and a stop/commit boundary; source changes are limited to demonstrated failures.
- No claims here imply any test was run or app changed on November 3.

**Handoff:** When the user activates the work, review this plan against the current source and device, start with Task 1 and request confirmation before any physical TV deployment.
