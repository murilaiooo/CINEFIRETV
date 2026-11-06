# CINEFIRETV GitHub Workboard and Integration Ledger

**Snapshot:** 2026-11-04 (America/Phoenix). **2026-11-06 addendum:** the installed private TV release is tracked in `codex/vod-navigation-reliability-20261105` (commit `3ca2fba`). Local builds and 24 targeted player tests passed; 14 Windows QuickJS/JNI host tests still fail. GitHub `main` has now integrated this QA branch by explicit user request (merge `74ca3b1`), while the regression and public-release gates remain open. Current open issues also include #27 (live-stream audit), #29 (channel imports) and #30 (Android 9 emulator native crash); do not interpret the older nine-issue count below as current. The sole Windows source checkout is now `I:\codex\CINEFIRETV`, and private backups/signing artifacts reside in its ignored `private/` directory.

**Repository:** `murilaiooo/CINEFIRETV`

**Integrated PR:** [#21](https://github.com/murilaiooo/CINEFIRETV/pull/21), merge commit `1eab60e`

**GitHub state after November 4 integration:** PRs #9, #14, #19, #21 and the quality checkpoint **#22 are merged**; historical #10/#11 remain closed without merge. **Nine acceptance issues remain open (#1, #7, #12, #13, #15–#18, #20)**. The signed private 5813 test candidate is installed on the physical Hisense with verified data continuity. Merging tested development source into `main` does **not** grant public release approval: full device playback/4K, Windows QuickJS, lint and provenance gates remain open.

## Authoritative order

1. The current user's product requirements and open issue acceptance criteria.
2. Current integrated source, explicit regression tests, and reproducible build evidence.
3. The actual installed emulator/TV state, identified by package, version, signature, and device.
4. Dated engineering audits and research references. These are not implementation proof.

The full-width Live/Movies/Series shelf requirements in #15–#18 override the old sidebar/EPG design. The current visible product identity is **CINEFIRETV**, while the `com.lumora` application ID, signing continuity and data formats stay intact. Do not switch the app to Compose merely to emulate another project.

**2026-11-06 branch cleanup:** Deleted only five remote branches whose PRs were already merged (#9, #23, #24, #25 and #26). Their merged PR history and mainline code remain accessible. Kept the QA/deployed-source branch and older audit references. After source merge `74ca3b1` and main documentation update `6c81050`, GitHub automatically marked PR #28 MERGED on 2026-11-06. No GitHub Actions were run. Current P0 release and QA issues remain open.

## GitHub reconciliation

| Pull request | Decision | Why |
| --- | --- | --- |
| #9 Windows path assertions | **MERGED** (squash, `a165cc0`) | Two portable assertions, targeted tests previously passed; full QuickJS failure remains separately tracked. |
| #10 2026-10-24 readiness docs | **CLOSED, not merged** | Its older `AGENTS.md`, README and design assumptions conflict with current identity and #15–#18. Preserve useful history in existing dated audits and the research atlas. |
| #14 TV visual redesign | **MERGED (historical)** | Its commits are ancestors of the November 4 integration branch. The earlier sidebar/EPG and palette are superseded by later commits. Do not reapply the old design. |
| #19 TV UI, subtitles, API-key handling | **MERGED (historical)** | Its commits are ancestors of the integration branch, followed by branding, visual polish, tests and navigation fixes. Do not reintroduce superseded UI assumptions. |
| #21 November 4 integration | **MERGED** (`1eab60e`) | Consolidated initial source and November 3 research commits. Original Windows worktree and private data preserved. |
| #22 Issue #20 QA and signed 5813 checkpoint | **MERGED (development, not release)** | Bounded local tests, private same-signer Hisense install, confirmed backup parity and README emulator gallery. The nine open issues retain unproven acceptance requirements. |

**Working-tree preservation (updated 2026-11-06):** the former `I:\codex\lumorav2` checkout contained 28 changed/untracked files (excluding a Python cache). Every file and the tracked binary diff were saved privately under `I:\codex\CINEFIRETV\private\legacy-wip-20261106` before the old checkout was sent to the Recycle Bin. The five extra linked worktrees had clean Git status, their commits were already present on the remote, and their directories were removed. Current source and seven published 5813 emulator screenshots are in the single CINEFIRETV checkout. Signing keys, provider screenshots, logs, imported backups, API credentials and local configs remain Git-ignored.

## Issue triage

| Issue | Current evidence | Disposition and next acceptance check |
| --- | --- | --- |
| #1 Baseline / recovery | Physical Hisense 5811 → signed 5813 in-place update verified; old APK archived privately; two complete checksummed backups show exact parity across 12 user-data sections. | **OPEN, partially met**: collect Fire TV CPU/RAM/navigation baseline and validate recovery/rollback procedure without erasing data. |
| #7 Performance / signed release | Signed physical update/data preservation **PASS**; app startup and populated LIVE shelves **PASS**; fresh seven-screen 5813 emulator gallery captured. | **OPEN**: quantify cold/warm launch, D-pad latency, frame times, first decoded frame, 4K buffering, HDR/DRM and PSS on hardware. |
| #8 QuickJS native failures | Historical umbrella for 16 failures; #9 removes the two Windows-path assertion failures. | **CLOSED as duplicate of #12**. Keep the precise root-cause task #12 open. |
| #12 QuickJS/JNI host tests | Integration test run: **443 JVM tests, 14 QuickJS native-loader failures** (429 successful). | **OPEN**: supply/resolve the native host runtime and achieve full green without exclusions. |
| #13 Torrent/magnet rejection | Stream policy checks and UI audit show guards; not every indirect plugin/Stremio/debrid path is yet covered end-to-end. | **OPEN**: comprehensive non-torrent source policy matrix, then retire dead code if proven safe. |
| #15 LIVE vs VOD | Parser precedence corrections and classification tests exist in current branch. | **OPEN, partially implemented**: validate Xtream, M3U ambiguous cases, mixed playlists, Search and full provider classification. |
| #16 Live shelves | Full-width category shelf code and emulator traversal evidence exist. | **OPEN, partially verified**: 1,600+ synthetic channels, favorites, context/Multiview, all focus boundaries and Back state. |
| #17 Movies | Film-only shelves, genre grouping and progressive browse changes exist. | **OPEN, partially verified**: prove no hard cap with 21/31/100/1,000/10,000 items and every real provider/pagination path. |
| #18 Series | Series shelves and Stremio catalog/episode fixes exist. | **OPEN, partially verified**: group seasons, empty metadata, long episode lists, every page and exact Back focus. |
| #20 Quality program | Research atlas, runbook and plan now exist; navigation and screenshot audits began on November 4. | **OPEN, execution started**: use this as the umbrella, not a substitute for feature acceptance. |

Issues #2–#6 were already closed historically. Their implementation is present in the integrated branch, but **closed does not mean every physical-TV navigation, track or caption test passed**. The remaining acceptance checks live in #7 and #20. The old #4 layout is superseded by #16.

## What is implemented vs. proved

- **In source:** CINEFIRETV visible identity and Midnight Sapphire palette, new horizontal TV shelves, M3U LIVE/VOD classification guards, genre browsing, Stremio catalog fixes, Portuguese subtitle preference, native D-pad search, single-caption UI, backup improvements and targeted focus fixes.
- **Previously observed on emulator:** a populated catalog, one working Live stream with decoded frames, core Home/Movies/Series/Player routes, Search keyboard, Settings and some Sports paths. Source screenshots are private.
- **Not proved:** complete provider inventories; 10,000-item pagination; comprehensive 45–60-minute remote stress; all TV D-pad states; external-subtitle language behavior; 4K/HDR/DRM reliability; full QuickJS JVM success; physical-TV release readiness.
- **Integration validation (2026-11-04):** `:app:assembleDebug --offline --no-daemon` PASSED. `:app:testDebugUnitTest --offline --no-daemon` ran **443 tests, 14 FAILED** in `JsPluginEngineTest` (13) and `HostExceptionPropagationTest` (1), consistent with the native QuickJS loader blocker (#12). The newly imported emulator-toolkit Python unit suite passed **7/7** after correcting its mocked ADB newline/tab fixtures. No physical device installation was made.

## Release blockers and controls

1. **LICENSE/provenance:** GitHub `main` and the development branch contain an empty `LICENSE` file, although the imported Lumora source and repository docs refer to upstream attribution and PolyForm Noncommercial. Closed PR #11 proposed restoring the original license but was not merged. Do not claim a verified license, original authorship or release clearance until the source notices and the owner's distribution rights are reconciled. Preserve upstream author credits.
2. **QuickJS native tests:** #12 is an actual red test suite, not a harmless skipped test; CI/full tests must not be described as green.
3. **Android build matrix:** AGP 8.2.2 with compileSdk 36 produces a compatibility warning in the dated audit. Evaluate an upgrade separately, with Fire OS/API 28 regression coverage.
4. **Personal/private data:** Do not publish real provider URLs, screenshots of accounts, API keys, signed APKs, backups, diagnostic logs or local environment files, even in a private repository.
5. **No implicit device update:** Building or merging development source is not permission to overwrite the physical Fire TV release app. Check package/signature and obtain explicit release approval.

## Next development order

1. **P0 baseline:** record Git SHA, branch, clean worktree, debug build/test outcomes, explicit emulator and physical-device identifiers, rollback readiness. A new screenshot or source change is not a PASS by itself.
2. **P0 data correctness (#15):** classify every input path consistently; add deterministic fixtures and test false-positive Live-to-VOD scenarios before finalizing catalogs.
3. **P0 browse/navigation (#16–#18, #20):** test 0, 1, 20, 21, 30, 31, 100, 1,000 and 10,000 VOD items, plus 1,600 Live channels. Validate pagination boundaries, dedupe, memory, poster focus, D-pad and Back, screen by screen.
4. **P0 full remote stress (#20):** rerun the four November 4 targeted navigation fixes on the newly built APK; then traverse every main/secondary screen and a controlled 45–60-minute stress path. Keep a focused PASS/FAIL/BLOCKED/NOT RUN ledger.
5. **P1 playback/language:** separate explicit provider search from automatic play; finite source failover, real codec/HTTP errors, one caption layer and Portuguese audio/subtitle rules.
6. **P1 screenshot/performance:** pilot one XML-Views screenshot framework, measure cold/warm start and p50/p95 interaction latency, inspect memory, jank and text scaling. Use the engineering atlas to select techniques, not copy unrelated dependencies.
7. **P0 release gate:** resolve source provenance, CI/native tests, backup/restore, secret scan, package/signature, device-specific acceptance and explicit user approval. Only then consider a signed physical-TV update.

**Evidence protocol:** Every completed checklist item must include commit/build, target device/package, method, expected/actual result and sanitized evidence. Mark unrun tests **NOT RUN**, never PASS.


## November 4: private signed TV-test candidate (Issue #20 / PR #22)

- Source: `codex/issue20-quality-20261104`, based on the earlier integrated `main` and containing bounded-tested catalog, navigation, caption, player-control and recovery changes. **PR #22 is merged as a development/QA checkpoint**, not as Issue #20 completion. No public GitHub Release or signed APK upload was performed.
- Version bump: `com.lumora`, `5.8-cinefire.2` / `5813`, retaining the TV's Android data identity and CINEFIRETV visible branding.
- Windows-only signed release build **PASS** with R8 and lintVital; APK Signature Scheme v2 fingerprint matches preserved locally signed APKs. The APK is stored privately on the authorized Windows PC and must not be uploaded to GitHub.
- **Physical installation verified:** Hisense `AFTHA001` / Fire OS 7 API 28 was 5811; signed 5813 was installed successfully via exact-target ADB `install -r`. The old signed APK and pre/post checksummed backups were archived privately. Twelve user-data sections matched exactly across both exports (8 IPTV providers and 2 favorite series), no data reset, no embedded personal playlist/credential APK.
- [Issue #20 private TV candidate and install proof](qa/ISSUE20_PRIVATE_TV_CANDIDATE_5813.md) records APK SHA-256, device and the data-parity test. The 5813 [README gallery](../README.md#screenshots-android-tv-emulator-release-5813) includes six UI surfaces plus a player-controls capture. The QA matrix and release-gate audit remain authoritative; the release is **NO-GO for broad distribution**.
- Fresh Windows 5813 JVM suite: 450 executed, 436 PASS / 14 FAIL, exactly the known QuickJS desktop-native initializer failure category; build exit 1. Full Android lint, source-license and physical Fire OS/4K checks remain tracked. Do not close #20/#7 or infer approval from a successful signed build.

## November 5: repository rename, parser fix and emulator-only follow-up

- **Canonical GitHub repository:** `murilaiooo/CINEFIRETV` (renamed from `murilaiooo/lumorav2`). The local `origin` was updated. Historical provenance records still refer to the repository's previous name when describing its creation.
- [PR #24](https://github.com/murilaiooo/CINEFIRETV/pull/24) was merged as a targeted source-policy guard for issue #13; exhaustive plugin/Stremio/debrid security acceptance is still open.
- [PR #25](https://github.com/murilaiooo/CINEFIRETV/pull/25) was merged into `main` (`4a22ac2`, `[skip ci]`): classify Xtream-style M3U streams by actual path, not `/movie/`, `/series/` or `/live/` occurrences in query, fragment, Kodi headers or unrelated URL segments. Three reproducible regressions failed before the fix. All 67 targeted parser/Xtream tests passed afterward; `:app:assembleDebug` passed locally on Windows.
- Installed the new debug APK **only** on the local Android 9/API 28 emulator `emulator-5554`. Automated Movies, Series and Search navigation passed 68 D-pad events. Live and long Live navigation passed another 1,606 events, traversing an 800-item shelf right and left, restoring exact initial focus without auto-play. Evidence remains in private local QA folders and issue #16's thread.
- **Still open:** #1, #7, #12, #13, #15, #16, #17, #18, #20. Partial evidence is not full acceptance. Do not use the physical TV for further test runs unless the user explicitly changes this instruction.
