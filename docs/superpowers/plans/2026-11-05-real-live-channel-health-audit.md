# Real Live Channel Health Audit Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Prove which individual user-configured Live streams play within 10 seconds on the Windows Android TV emulator, permanently hide only confirmed failures and allow restoration.

**Architecture:** Separate immutable provider-scoped Live stream identities, a persistent local hide store, a catalog visibility filter, and a debug-only sequential Media3 instrumentation runner. The runner observes the exact selected stream's first rendered frame, saves private checkpoints and never credits a different version's failover. No third-party provider resource is mutated.

**Tech Stack:** Kotlin, Android Views, Media3/ExoPlayer, SharedPreferences, Android instrumentation, PowerShell/ADB, JUnit and the existing Gradle build.

**Spec:** [Approved audit design](../specs/2026-11-05-real-live-channel-health-audit-design.md)

## Global Constraints

- Package identity `com.lumora` and user data format unchanged; test on `com.lumora.debug`, emulator `emulator-5554`, API 28 `ranchu` only.
- PASS immediately on first rendered video frame; a 10,000ms hard limit per attempt. Retry failures one time with a new 10,000ms budget.
- Never hide a sibling provider/source; preserve every working quality version; do not affect Movies/Series, Favorites data or provider credentials.
- Use only locally configured, authorized HTTP(S)/media-server streams; no magnet/torrent execution.
- Keep raw URLs, accounts, tokens, provider captures, and full backup outside Git. Do not run GitHub Actions or touch the physical TV.
- The existing Windows full JVM suite has fourteen unresolved QuickJS/JNI failures; mention them even if targeted suites pass.
- Before any import, archive `com.lumora.debug` state privately and confirm the source backup's checksum; import only into isolated debug.

## Review Focus

1. Two providers have the same channel id/name: hiding one must never hide the other's stream (Task 1 unit test).
2. A provider rotates auth tokens or changes channel order: stable channel identity must survive refresh without hiding an unrelated stream (Task 1 unit test).
3. The player auto-fails over from stream A to B: B's frame may not count as A's PASS (Task 3 instrumentation).
4. DRM/decoder unsupported, explicit auth/rate-limit error or audio-only channel: classify REVIEW, not permanently hide (Task 3 instrumentation).
5. Process dies mid-run or provider refreshes: resume without retesting completed entries or losing hide/restoration state (Task 3 instrumentation + Task 4 host check).

---

### Task 1: Provider-scoped persistent hidden Live store

**Files:**
- Create: `app/src/main/java/com/lumora/data/LiveChannelHideStore.kt`
- Test: `app/src/test/java/com/lumora/data/LiveChannelHideStoreTest.kt`

**Interfaces:**
- Produces: `LiveChannelHideStore.key(channel: Channel): String?`; `getHidden(prefs: SharedPreferences): Set<String>`; `hide(prefs, channel)`; `restoreAll(prefs)`; `filterVisible(channels, hidden): List<Channel>`.
- Identity uses `sourceProviderId` (or explicit plugin origin) + a stable stream identity, never title alone, and only accepts `MediaType.LIVE`.

- [ ] Write JUnit RED tests: same stream/provider hides exactly once; different provider with same ID unaffected; MOVIE/SERIES unchanged; stream reorder/token rotation; missing identity safe/unhidden; restart/restore roundtrip.
- [ ] Run `:app:testDebugUnitTest --tests com.lumora.data.LiveChannelHideStoreTest --offline --no-daemon`; confirm expected RED caused by missing API.
- [ ] Implement minimal store in `iptv_prefs` (included in backup) without storing raw streaming credentials or URLs.
- [ ] Run GREEN targeted tests and nearby catalog/provider tests; commit scoped changes.

### Task 2: Apply exclusion throughout Live catalog and search

**Files:**
- Modify: `app/src/main/java/com/lumora/MainActivityCatalog.kt`
- Modify if needed: `app/src/main/java/com/lumora/MainActivityCategories.kt`, `app/src/main/java/com/lumora/MainActivitySearch.kt`
- Test: `app/src/test/java/com/lumora/data/LiveChannelHideStoreTest.kt` plus catalog tests in existing suites.

**Interfaces:**
- Consumes Task 1 `filterVisible` before `groupLiveQualityVersions`; `liveChannels`, `liveVersions` and Search Live all derive from the filtered list.

- [ ] RED regression: one failed version disappears, same composite channel with a healthy alternative stays, all hidden versions remove only that Live card, VOD unaffected.
- [ ] Apply one central filter to both cached and fresh derived Live data; include hidden-set fingerprint or invalidate cached derived snapshots when exclusions change.
- [ ] GREEN: targeted catalog/classification tests and `:app:assembleDebug --offline --no-daemon`; verify D-pad Live/Search on emulator; commit.

### Task 3: Single-stream real-playback audit runner, checkpoint and report

**Files:**
- Create: `app/src/androidTest/java/com/lumora/qa/RealLiveChannelAuditInstrumentation.kt`
- Create: `tools/qa_real_live_channels.ps1`
- Test: `app/src/androidTest/java/com/lumora/qa/RealLiveChannelAuditTest.kt` (tiny synthetic media fixture for timeout/first-frame semantics).

**Interfaces:**
- Consumes Task 1's identity and hide APIs.
- Instrumentation accepts `dryRun=true`, `maxChannels=20`, `resume=true`; reports `PASS/HIDDEN/REVIEW/UNTESTED` with opaque IDs. Host script validates exact emulator ID, package and private report directory.

- [ ] RED instrumentation first: verify early first-frame success, exactly 10s timeout, independent second trial, no automatic fallback credit, no auto-hide on DRM/auth/codec errors, checkpoint resume after interruption.
- [ ] Implement sequential actual app player invocations, forced exact source attribution, single decoder and reliable pause/stop between channels. Save progress after each attempt and sanitize all output.
- [ ] GREEN instrumentation on synthetic local media plus `assembleDebug`/`assembleDebugAndroidTest`; commit.
- [ ] Validate 0/1/20 item and crash/resume cases with private reports; no provider tests yet.

### Task 4: Private backup import and bounded real-provider pilot

**Files:**
- Private artifacts only, outside Git: `I:\codex\cinefiretv-audit-private\2026-11-05\`
- Modify runner only if real-source instrumentation finds a reproducible bug; TDD first.

- [ ] Snapshot existing debug app data; checksum-verify the 61,738-byte November 4 backup with eight IPTV providers without printing any secrets.
- [ ] Restore a local copy of that backup into `com.lumora.debug` only; check provider/plugin counts, full catalog load and no fake `QA` test streams mixed into the real inventory.
- [ ] Dry-run first 20 real Live streams (no hiding), measure first video frame or timeout, capture sanitized counts, identify resolver/DRM/provider-specific failures.
- [ ] Review dry-run outcomes, then permit reversible hides in small chunks with per-provider progress; validate remaining live catalog and Search after reload.
- [ ] Resume full one-by-one scan with exact 10-second trial budget and early PASS. Recheck only failures once; user can stop/resume at any time.
- [ ] Keep originals and report private ledger plus aggregate GitHub issue update. Never commit user data.

### Task 5: Restoration UI and final regression gate

**Files:**
- Modify: `app/src/main/java/com/lumora/MainActivitySettings.kt` and existing settings layout/resources
- Test: add a focused Android instrumentation test to the existing Settings/navigation QA suite.
- Documentation: `docs/qa/REAL_LIVE_CHANNEL_AUDIT.md` (counts/logic only).

- [ ] RED UI test: Settings clearly shows hidden count; Restore hidden Live channels clears only hide entries, not provider settings/favorites/history.
- [ ] Implement minimal D-pad-accessible restore action and confirmation; rederive Live/Search immediately.
- [ ] GREEN targeted unit/instrumentation; run complete Windows JVM suite and report known native failures; run local APK build and emulator navigation.
- [ ] `git diff --check`, inspect secret leaks, commit/push PR with `[skip ci]`. Merge only after local verification and keep any incomplete acceptance issue open.
