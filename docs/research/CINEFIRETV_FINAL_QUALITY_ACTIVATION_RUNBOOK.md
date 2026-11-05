# CINEFIRETV Final Quality Activation Runbook

> **Status: ACTIVATED on 2026-11-04.** This is the original quality-activation plan, not a results report. See [the current issue #20 test matrix](../qa/CINEFIRETV_TEST_MATRIX.md) and [release-gate audit](../qa/ISSUE20_RELEASE_GATE_AUDIT.md) for verified progress and blockers. Activation does not authorize releasing, overwriting user data or modifying the physical Fire TV.
>
> Prepared 2026-11-03 (America/Phoenix). Product: CINEFIRETV, formerly Lumora V2. Verify actual package, signature and current branding before executing.

**Companion:** [Engineering Reference Atlas](CINEFIRETV_ENGINEERING_REFERENCE_ATLAS.md) | [Project Index](../PROJECT_KNOWLEDGE_INDEX.md) | [Open Issues](https://github.com/murilaiooo/CINEFIRETV/issues)

## 1. Goal and operating rules

Deliver a native Android TV app that is polished, fast, predictable with a D-pad remote, and robust during playback and provider errors. Benchmark the experience against commercial streaming UX without claiming an unmeasured victory over Netflix. Change and validate one screen at a time.

- Read the newest GitHub issues and inspect the actual Windows worktree first. The default GitHub branch may lag behind local changes and the currently installed APK.
- Protect user settings, plugins, imported URLs, watch history, favorites and signing materials. Do not publish private endpoints, credentials, playlists, screenshots containing user data or unredacted logs.
- Test repeatable behavior using synthetic catalogs and lawful public/test media. No proprietary sources, streams or accounts are distributed.
- Do not uninstall, clear app storage, force-push, overwrite backups or alter the physical TV without an approved recovery path and explicit user authorization for deployment.
- Adopt reference code and dependencies selectively. Do not migrate to Compose, replace Media3/ExoPlayer, or add a library without demonstrated need, Android 9/API 28 compatibility, runtime evaluation and license review.
- Capture before/after behavior, tests and measurements for every independently reviewable batch. Commit after each verified unit of work. Keep code and repository documentation in English.

## 2. Priority requirements and conflict resolution

When requirements conflict, defer to the latest explicit user instruction and active GitHub issue over older screenshots, README copy and October design drafts. Physical device behavior and current local source must be inspected; do not guess.

| Issue | Required contract | Prohibited regression |
|---|---|---|
| [#15](https://github.com/murilaiooo/CINEFIRETV/issues/15) | Correct Live versus VOD classification | Live entries inside VOD shelves |
| [#16](https://github.com/murilaiooo/CINEFIRETV/issues/16) | Live TV with full-width horizontal category/channel shelves | Visible sidebar, EPG grid, docked preview; underlying EPG/catchup/DVR data may remain |
| [#17](https://github.com/murilaiooo/CINEFIRETV/issues/17) | Movies: VOD only, genre shelves, complete progressively loaded catalog | Artificial 20/30 item cap; primary grouping by provider |
| [#18](https://github.com/murilaiooo/CINEFIRETV/issues/18) | Series: VOD only, seasons/episodes complete, horizontally navigable shelves | Live channels mixed with series; truncated episodes |
| [#2](https://github.com/murilaiooo/CINEFIRETV/issues/2) | D-pad focus and reliable Back/OK semantics | Lost, clipped or trapped focus |
| [#6](https://github.com/murilaiooo/CINEFIRETV/issues/6) | One subtitle rendering layer | Double captions / mixed languages |
| [#7](https://github.com/murilaiooo/CINEFIRETV/issues/7) | Measurable performance and production-readiness checks | Assuming success based on visual impression |
| [#1](https://github.com/murilaiooo/CINEFIRETV/issues/1) | Safe backups and state preservation | Destructive migration without recovery |

Additional user-facing rules: separate **Search providers** from **Play automatically** in movie/episode details; Play chooses the strongest verified candidate or shows a recoverable failure. If actual selected audio is non-Portuguese, search for and prefer suitable Portuguese subtitles automatically. Portuguese-dubbed audio should not force subtitles by default. Do not display two subtitle layers.

## 3. Ordered phases and stop gates

### Phase 0, preflight and baseline (P0)

- [ ] Read local project guidance (including AGENTS.md), Gradle scripts, dependencies, current tests, source structure, and all open issues. Record Git status and uncommitted changes before any synchronization.
- [ ] Check emulator and installed Fire TV APK package name, build variant, versionCode, signature fingerprint, Android/Fire OS version, and device serial. Historical references to com.lumora and Lumora_FireTV7_API28 need fresh verification.
- [ ] Identify a recoverable backup path for settings, plugins, watch history, favorites and user data. Verify backup integrity safely. Store secrets outside the Git repository.
- [ ] Record baseline screenshots and D-pad paths for Home, Live TV, Movies, Series, Search, Details, Playback, Settings and secondary screens. Sanitize all captures.
- [ ] Run a clean compile and existing unit/instrumented tests appropriate to the real project; write actual PASS/FAIL/SKIPPED counts. The old observation of 16 failures among 378 tests is historical, not the current baseline.
- [ ] Measure cold/warm startup, action responsiveness, PSS/heap, shelf jank and playback first frame in a consistent debug environment.
- [ ] Define rollback steps and permissions required for each change that affects user data or installation.

**Gate:** no code edits until baseline, recovery assumptions, source-of-truth differences and test state are documented.

### Phase 1, D-pad navigation and UI polish (P0)

Test a complete traversal using remote Left/Right/Up/Down/OK/Back, starting at Home and covering Live, Movies, Series, Search, Details, Player overlays, Settings, Plugins/Add-ons, Favorites, dialogs, loading, empty and error states.

For each focusable widget, verify initial focus, visible highlight, directional reachability, bounded navigation, single OK action, correct Back stack, restoration to prior card/shelf, smooth scrolling, no clipping after focus animation and no stale asynchronous update stealing focus. Repeat after network failure, app background/foreground and rapid category changes.

- [ ] Record emulator screenshots of every focus state and a compact navigation-path inventory.
- [ ] Capture failures with precise steps, input sequence, logcat and sanitized screenshot.
- [ ] Run a deterministic **45–60-minute** stress loop: repeat Back/OK, cross tabs rapidly, enter/exit details and player, cancel loaders, simulate activity resume. Mark NOT AUTOMATED if scripting is unavailable, not PASS.
- [ ] Fix the highest-severity reproducible navigation cluster, add failing regression test first, verify green result, and commit as an independently reviewable batch.
- [ ] Proceed screen-by-screen: Home first for visual polish, then Live, Movies, Series, Details and secondary screens. Keep interaction gating ahead of cosmetic polish.

**Gate:** primary paths navigable with a real D-pad, zero reproducible P0 focus traps or crashes/ANRs during the recorded suite, focus restoration confirmed.

### Phase 2, catalog separation, completeness and scalability (P0)

- [ ] Route items based on explicit LIVE/VOD classification before constructing shelves. Genre-first grouping for Movies and Series, full-width horizontal channel-category shelves for Live TV.
- [ ] Remove any application-side 20/30-item ceiling. Implement/review stable-key, cancellable, progressively paginated retrieval and rendering without eagerly allocating full UI views.
- [ ] Verify all seasons and episodes, source metadata, meaningful empty/loading/error states, and restored shelf position.
- [ ] Use local fake provider fixtures sized **0, 1, 19, 20, 21, 30, 31, 100, 1,000, 10,000 VOD items**, plus approximately **1,600 synthetic live channels**. These are proposed test loads, not claims about real users or providers.
- [ ] Test stale/out-of-order page responses, duplicate items/IDs, missing posters, unrecognized genre, slow network, partial page, server error, backpressure and cancellation.
- [ ] Test separate Search providers and Play automatically actions without leaking raw provider URLs to release logging.

**Gate:** each fixture is fully reachable, Live/VOD classification correct, memory bounded, no hardcoded display cap, stable D-pad focus through pagination.

### Phase 3, reproducible visual quality (P1)

- [ ] Proof of concept with **one** screenshot test tool, Roborazzi **or** Paparazzi, chosen after inspecting whether real UI uses XML Views, Compose or a hybrid stack. Do not blindly adopt both.
- [ ] Establish deterministic density, device profile, fonts, locale and sample data.
- [ ] Capture approved baseline variants for Home, Live, Movies, Series, Search, Details, Player, empty/loading/error and focus states.
- [ ] Inspect margins/overscan, spacing system, card sizes, text hierarchy, truncation, focus glow/scale, animation, shelf alignment, poster resolution and contrast at TV distance.
- [ ] Review each screenshot diff before updating baselines. A screenshot PASS alone cannot replace D-pad interaction testing.
- [ ] Polish one screen at a time; preserve and rerun navigation and catalog tests.

**Gate:** priority screen captures reviewed, intentional changes approved, no clipping/hidden focus/obvious visual inconsistency.

### Phase 4, playback, captions and source recovery (P1)

- [ ] Treat current Media3/ExoPlayer as the baseline. Compare official Media3 demos and existing native TV players before editing track-selection or buffer/recovery behavior.
- [ ] Record debug player state transitions (prepare, first frame, buffering, error, seek, background/resume, completion) with URLs and tokens redacted.
- [ ] Exercise explicit Search versus automatic Play, canceled searches, retry/failover with bounded attempts, stale provider responses, invalid media and no-available-source recovery.
- [ ] Determine actual audio language (including uncertain/unknown metadata). Auto-enable verified Portuguese subtitle tracks only when needed, retaining user override; keep one renderer and one track choice active.
- [ ] Test caption off/on, Portuguese dubbing, non-Portuguese audio, missing language tags, mismatched timing, 1080p and available 4K/HDR, codec failures, long buffering, decoder limits, and 401/403/404/429/5xx/timeout conditions.
- [ ] Validate lifecycle cleanup, player screen Back handling and system audio focus.

**Gate:** playback can recover from simulated failures, no duplicated caption layer, automatic language preference demonstrated with trace and screenshots.

### Phase 5, performance and memory (P1)

Start with measurements. Candidate references are Android Performance Samples, Macrobenchmark, Perfetto/JankStats, LeakCanary debug only, and existing image-loader profiling. Study Glide but adopt it only if current image loading is a confirmed issue.

| Signal | Baseline | After | Required evaluation |
|---|---|---|---|
| Cold/warm launch p50/p95 | Measure | Measure | No unexplained regression |
| D-pad response p50/p95 | Measure | Measure | No missed/late interaction in tests |
| Scrolling jank / frame times | Measure | Measure | Improvements reproducible |
| Peak PSS at synthetic 1,600 channels | Measure | Measure | No OOM or unbounded growth |
| Repeated player/navigation heap trend | Measure | Measure | No leak-like residual growth |
| First playback frame p50/p95 | Measure | Measure | Stable on same test media/network |
| Crash/ANR across stress | Measure | Measure | Zero new reproducible P0 issue |

Record TV/emulator hardware, OS, app version, build variant, thermal/network assumptions, median and tail values. A stock emulator cannot reproduce every Fire OS rendering/codec/memory constraint.

### Phase 6, release engineering and privacy (P1/P2)

- [ ] Consider Chucker for **debug builds only**, with network headers, bodies, URLs and user data redacted.
- [ ] Incrementally run Android lint, JVM/instrumented tests and detekt if compatible; avoid a format-all refactor that obscures functional changes.
- [ ] Evaluate emulator CI through Android Emulator Runner and UI Automator/Appium when reliable and within budget. Keep real device acceptance mandatory for hardware-sensitive behavior.
- [ ] Review all dependencies, licenses, code copied from GitHub, attribution and artwork rights. GPL code is not automatically safe to paste into a differently licensed app.
- [ ] Audit APK size, release R8 rules, logging, exported components, network security, backup behavior, API 28 compatibility and update-signing continuity.
- [ ] Exercise safe backup restoration in a nonproduction environment.
- [ ] Require the user's separate go-ahead before deploying a candidate to the physical Fire TV.

## 4. Verification matrix (record PASS / FAIL / BLOCKED / NOT RUN)

| Test ID | Steps or setup | Expected result | Evidence |
|---|---|---|---|
| NAV-01 | Cold launch, traverse all Home items with D-pad | Every control reachable, visible focus | Screenshot, key trace |
| NAV-02 | Enter Details and Player, Back repeatedly | Correct return order and shelf-card focus | Video, focus trace |
| NAV-03 | Rapid OK/Back in dialog and category | No double activation or focus trap | Logcat, trace |
| NAV-04 | Switch three tabs while pages load | Stale responses do not hijack active focus | Test log |
| NAV-05 | Background and resume mid-list | Usable screen and sensible restored focus | Lifecycle log |
| CAT-01 | Browse fixtures 19/20/21/30/31 | All available entries visible, no cap | Count assertion |
| CAT-02 | Browse 1,000/10,000 VOD entries | Stable pagination, bounded memory | Item count, PSS |
| CAT-03 | Mix 1,600 LIVE and VOD entries | Correct routing and Live shelf layout | Type counts, captures |
| CAT-04 | Duplicates, malformed pages, missing art | No crash, navigable error states | Fixture/log |
| ACT-01 | Select Search providers | Source results before playback | Remote trace |
| ACT-02 | Select Play automatically | Best valid candidate or recoverable error | Selection trace |
| PLY-01 | Non-Portuguese audio with PTBR subtitles | One PTBR caption layer active | Tracks/capture |
| PLY-02 | Portuguese dubbed audio | No forced captions by default | Tracks/capture |
| PLY-03 | Timeout, codec/source/network failure | Bounded fallback; retry/Back still works | Event logs |
| VIS-01 | Compare main-screen snapshots | No unapproved layout or focus regression | Reviewed diff |
| PERF-01 | Repeat D-pad/playback stress 45–60m | No P0 focus trap, crash, ANR, memory runaway | Timed report |
| REL-01 | Restore sanitized representative backup | State preserved; artifacts private | Restore report |
| REL-02 | Inspect release variant | No debug tools/log leaks; signing compatible | Build audit |

## 5. Read-only and build commands for tomorrow

Run from the **verified** Windows source directory; actual Gradle module and package may differ. Inspect tasks first. When multiple devices appear, use adb -s with the correct serial. Treat logcat as private until redacted.

~~~powershell
git status --short --branch
git log -1 --oneline
.\gradlew.bat tasks
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
adb devices -l
adb shell dumpsys package <verified.application.id>
adb shell dumpsys meminfo <verified.application.id>
adb logcat -d -v time
~~~

**Placeholders are not executable values**. Do not assume the package ID or Gradle task names from historical docs.

## 6. Per-batch evidence template

~~~markdown
### Batch: [scope] | Date: [date] | Result: PASS / FAIL / BLOCKED
- Related requirement / issues:
- Local branch, commit, build variant, device and OS:
- Before: reproduction and baseline measurements:
- Change: exact scope, screens and files:
- Tests: IDs, results, commands, logs:
- After: measured outcome and reviewed screenshots:
- Dependencies/source references actually adopted:
- Fire OS 7/API 28 and license/security review:
- Residual risks, rollback method and open issues:
- Decision: continue / revise / stop:
~~~

Do not close issues merely because a code change exists; close only after acceptance evidence. Keep sanitized durable status reports in GitHub; avoid attaching real provider data.

## 7. Release acceptance gates

**NO GO** until all are satisfied:

- [ ] Home and the principal sections can be completed by remote without blocked focus/Back.
- [ ] Live TV, Movies and Series follow the latest shelf and classification requirements.
- [ ] Complete paginated VOD catalogs without hardcoded cap.
- [ ] Details has separate Search and Play; player retries/recovers without locking navigation.
- [ ] Portuguese captions work according to actual audio language; exactly one subtitle renderer.
- [ ] No untriaged new unit/instrumented regressions or P0 crash/ANR; historical failures are documented rather than hidden.
- [ ] Visual snapshots approved; measured performance/memory shows acceptable behavior on representative hardware.
- [ ] Backup and restore verified safely; no secrets/private data in GitHub or release APK.
- [ ] No unreviewed licenses/dependencies; release signature and version update continuity verified.
- [ ] Physical-TV deployment explicitly authorized, then real-device acceptance completed.
- [ ] User approves final experience after reviewing representative screen captures.

## 8. Suggested next-session sequence

1. Verify local Windows worktree, GitHub issues, device/build state, and backups.
2. Capture actual baseline and run existing tests; log all results.
3. Audit and stress D-pad navigation, starting at Home. Repair the first reproducible P0 cluster with regression tests and a small commit.
4. Move through Live, Movies and Series contracts, then fixture scale testing.
5. Validate player/caption/recovery. Add chosen screenshot regression test only after a narrow proof of concept.
6. Run measured performance, privacy and release checks.
7. Publish an English per-batch report with commits, test evidence, remaining issues and exact next actions.

**Reference repos:** [android/tv-samples](https://github.com/android/tv-samples), [android/testing-samples](https://github.com/android/testing-samples), [android/performance-samples](https://github.com/android/performance-samples), [android/nowinandroid](https://github.com/android/nowinandroid), [androidx/media](https://github.com/androidx/media), [jellyfin-androidtv](https://github.com/jellyfin/jellyfin-androidtv). Refer to the [atlas](CINEFIRETV_ENGINEERING_REFERENCE_ATLAS.md) for rankings, licensing, alternatives and reasons to defer.


## Current execution override: local Windows only

For this Issue #20 continuation, all builds, tests, lint and QA run on DESKTOP-OEAGULM. Earlier CI suggestions in this research runbook are not authorized: no GitHub Actions, cloud runner, push or workflow mutation. Use [the experience report](../qa/ISSUE20_EXPERIENCE_STABILIZATION.md) and tools/qa_issue20_navigation.ps1 for bounded screen probes; always target emulator-5554 and synthetic debug/QA packages. Preserve the existing 45-minute result rather than repeating it without a relevant change. Signed release and physical-TV work require separate explicit authorization.
