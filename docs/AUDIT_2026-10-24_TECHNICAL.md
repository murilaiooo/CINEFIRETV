# CINEFIRETV V2 | Technical audit (2026-10-24)

Status: **evidence-backed partial audit**, NOT release certification. Branch: `audit/20261024-cinefiretv-readiness`. Baseline `main` HEAD `79894d4`; worktree clean before audit. Kotlin/Android native source in `app/`: 403 Kotlin files, 265 Android resource files, 779 Git-tracked files. These are inventory counts, **not** a claim that every statement in every source file was manually reviewed.

## Read-only environment verification
- Local: `I:\codex\firetv-hisense\lumorav2`; Git `origin` points only to `murilaiooo/lumorav2`; `upstream` is original Lumora and must not be pushed to.
- Local version code/name in `app/build.gradle.kts`: **5811 / 5.8-personal.11**; package/application ID **com.lumora**. Not verified on television.
- ADB device count: **0** at audit time. No installed application, private playlists, router, VPN, launcher, data or signing keys touched.
- Installed tooling: Windows Git, JDK 21, Android SDK/Gradle wrapper, ADB and RTK 1.0.1 executable at an external development-tool location. RTK was invoked for compact Git diff; no RTK global hook installed.
- Superpowers plugin skills were read and applied for systematic debugging, test-first, review and verification. YAGNI/reuse/minimal-dependency principles used; no installed Ponytail executable or skill was found or executed, and no claim of upstream Ponytail instructions being loaded is made.
- Existing `README.md`, `AGENTS.md`, project index, product decisions, feature map, roadmap, master design specification and prior validation report reviewed.

## Reproducible test baseline
`./gradlew.bat :app:testDebugUnitTest --offline --no-daemon --console=plain --quiet` on Windows:
- Before changes: **378 executed; 16 failed**.
- Two tests failed because `java.io.File` resolves `/path` to a Windows drive-qualified absolute path, while tests hard-coded Unix strings:
  - `app/src/test/java/com/lumora/localfiles/LocalFilesTest.kt:92`
  - `app/src/test/java/com/lumora/parser/M3uLocalFileTest.kt:85`
- Isolated fix branch `fix/20261024-windows-path-tests`, commit `1603803`, draft PR #9: assert against platform-resolved `File.absolutePath`. Targeted suites PASS with exit 0. Complete rerun: **378 executed; 14 failed**. NO production source changed, and PR #9 remains unmerged.
- Remaining: 13 in `JsPluginEngineTest`, one in `HostExceptionPropagationTest`. Root of immediate `UnsatisfiedLinkError`: `app/build.gradle.kts:292` explicitly forwards `test.quickjs.so` as an empty string when absent, while the static companion initializers call `System.load("")`. Desktop QuickJS JNI binary is not supplied by the Android-only `wrapper-android:3.2.3`. The property/host-library prerequisites must be resolved **without skipping tests or falsely claiming green**.
- Gradle warns of SDK XML schema version mismatch. The test task runs, but build-tool versions should be reconciled in an isolated change, not by simultaneously upgrading Gradle, Kotlin and AGP.

## Findings and classification
| ID | Priority | Evidence and file(s) | State / safe next action |
| --- | --- | --- | --- |
| T01 | P0 release blocker | `app/build.gradle.kts:287-292`; `JsPluginEngineTest.kt:20-35`; `HostExceptionPropagationTest.kt:16-20` | **Confirmed** 14 host-native test failures. Provision a tested desktop QuickJS binding or appropriate host integration test setup; do not skip or mask assertions. |
| T02 | P0 verification | No ADB device visible; `CURRENT_TV_BASELINE.md` | **Unverified** whether installed APK equals imported personal.11. Read package version/signature with authorized ADB before any install. |
| T03 | P0 feature-policy risk | `MainActivityPlugins.kt:330-335`, `StreamResolver.kt:337,409`, `MainActivityPlayer.kt:1109`, `debrid/DebridManager.kt` | **Confirmed** no-op rejecting `resolveTorrentStream`, but **not proven** that every magnet/infoHash/debrid route is unreachable. Add denial tests for plugins and Stremio; audit all call sites before removal. |
| T04 | P0 TV focus acceptance | `MainActivityCategories.kt:413-440`, `adapter/CategoryAdapter.kt`, `ui/NavRail.kt` | **Code evidence**: on TV `isSidebarCollapsed()` returns false; hidden TV category toggle removed in imported baseline. Real DPAD/category/EPG navigation across lifecycle still **unverified on device**. |
| T05 | P0 subtitle acceptance | `MainActivitySubs.kt:61-83,86+`; `MainActivityPlayer.kt:625`; `player/PlayerManager.kt:500+` | **Code evidence**: yellow/black 13/18/28sp, PT language selection, cue forwarding. Duplicate cue/dual subtitle layers across external/embedded tracks not validated on TV. Build track-transition regression before modifying. |
| T06 | P0 4K protection | `player/PlayerManager.kt:72-110` | **Confirmed** AFTHA001 / API 28 specific buffer durations and 128/160 MiB caps. Preserve. No repeatable current 4K frame/drop/network measurements without device. |
| T07 | P1 privacy/security | `AndroidManifest.xml:86-98`; `SECURITY_AND_PROVENANCE.md` | `allowBackup=true`, `usesCleartextTraffic=true`, `largeHeap=true`; intended broad legacy IPTV compatibility may explain these. Audit backup exclusion rules, preference sensitivity, HTTP credential transport and network security before tightening. **Do not turn them off blindly**. |
| T08 | P1 settings/UX | `activity_settings.xml`, `MainActivitySettings.kt`, `ui/NavRail.kt`; historical `design-review-2026-10.md` | Prior focus-ring/row density concerns; check actual current selectors and D-pad before asserting recurrence. |
| T09 | P1 guide | `MainActivityEpg.kt`, `adapter/LiveGuideAdapter.kt` | Historical preview covering EPG cells; requires fresh video/coordinate reproduction before code fix. |
| T10 | P1 Multiview performance | `MainActivityMultiview.kt`, `player/PlayerManager.kt` | Two panes are historical use; no decoder admission data supports a 4-pane target. Preserve one audible pane and bounded per-pane buffers. |
| T11 | P1 license/identity | `AGENTS.md`, `README.md`, `PROJECT_DECISIONS.md`, `app/build.gradle.kts` | User now permits **CINEFIRETV** identity. Older docs and a Gradle identity check forbid renaming. Separate, reviewed migration decision required; do NOT casually change package/signature or remove attribution. |
| T12 | P2 search/discover truthfulness | `MainActivitySearch.kt`, `dialog_search.xml`, `MainActivityDiscover.kt` | Search categories backed by code; avoid screenshot-only people search, fictional providers or unverified trending results. |

## Known capabilities that must remain reachable
Live categories/EPG/reminders/recordings/Catch Up; movies/series/details/seasons/episodes; watch history/favorites; providers and EPG feeds; player source/failover, native/external player and Media3; PT-BR subtitles and timing; Sports; Multiview; Discover/TMDB and Find Stream when configured; Trakt/Simkl; JS plugins/Stremio where permitted; SMB/WebDAV, Jellyfin/Silo/Plex; privacy/backup/restore; Android Auto/phone-specific paths; personal update suppression. See `FEATURE_AND_CODE_MAP.md` for implementation ownership.

## What is NOT established
No current TV screenshots or real control focus traces; no current APK/signature parity, RAM/PSS/decoder/network metrics; no validated subtitle-renderer uniqueness; no proof of all torrent routes denied; no full security static analyzer; no corrected QuickJS host test setup. Do not interpret a successful debug build recorded in a prior report as a release certificate.

## Safe verification sequence
1. Run host native test setup to make 14 genuine tests executable, then run full suite.
2. Add denied torrent paths and subtitle track-transition automated tests.
3. Re-check all reachable settings/navigation actions and persistence.
4. Once ADB is available, read-only device package/version then capture sanitized focused-UI evidence and 4K/Multiview metrics.
5. Isolate all production fixes and new UI phases into separate PRs.

## Concurrent remote main changes discovered after baseline
- Remote `main` advanced from `79894d4` to `19a4193` during this audit. Commit `ebbaa2c` changed the `AGENTS.md` authorship wording to claim **CINEFIRE by CINELANDIA TM**, inconsistent with unchanged original Lumora Kotlin copyright and the user's requested **CINEFIRETV** brand; it also left the license statement malformed. **P0 attribution/provenance review** before publication.
- Commit `19a4193` replaced the 5,338-byte PolyForm Noncommercial 1.0.0 `LICENSE` and its `Required Notice` with one newline. **P0 license compliance blocker**. [Draft PR #11](https://github.com/murilaiooo/lumorav2/pull/11) proposes restoring the exact previous license. Do not assume it is merged.
- The Kotlin/test evidence in this report pertains to the unchanged Android source at baseline `79894d4`, while the repository's newer `main` must be reconciled before integration. Keep license restoration, branding and UI changes separately reviewed. Do not overwrite the owner's concurrent remote edits.
