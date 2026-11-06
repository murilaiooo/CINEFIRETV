# Issue #20: Player remote-control interaction QA (Windows-local)

Date: 2026-11-04 (America/Phoenix). Worktree: `I:\codex\cinefiretv-integration-20261104`.
Device: `emulator-5554`, Android 9/API 28 (`ranchu`); package: `com.lumora.debug`.
All APK builds, installation, instrumentation, and evidence collection ran on the user's Windows PC. No physical TV, `com.lumora` release data, cloud runner, signing or GitHub workflow was changed.

## Reproduced defect and behavioral contract

The custom controls overlay used an unconditional **4-second** hide timer. A viewer who paused playback to read the language buttons or held a D-pad focus while deciding could lose the entire bar. Some track, quality, and version dialogs did not suspend that timer, so the bar could also disappear behind a modal.

A new bounded `playercontrols` instrumentation case reproduced the defect before any production change:

- **RED:** `INSTRUMENTATION_RESULT: summary=FAIL`, `INSTRUMENTATION_CODE: 0`; "Player controls disappeared after 5 seconds while paused".
- Private failure evidence: `I:\codex\CINEFIRETV\private\debug-history\issue20-player-controls-red`.
- The runner deliberately sends real D-pad/media-key events, rather than calling button click handlers to claim navigation.

Current interaction contract:

1. A passive reveal during playback auto-hides after **12 seconds**.
2. When playback is paused, controls remain visible. Once the user starts navigating inside the controls with directional keys, they remain visible until explicitly dismissed.
3. Track, subtitle, video-quality, and version pickers cancel the hide callback while their modal owns focus; dismissal returns to the controls, retaining the current button.
4. The first Back with a visible controls bar hides only the bar; the next Back exits the player. The side menu, Up Next, and multiview remain higher-priority Back destinations.
5. Starting a new title begins fullscreen, with the prior controls state cleared.
6. The existing caption viewport avoidance for visible controls is preserved; passive hide restores the full-height viewport.

Changes are localized to `MainActivity.kt`, `MainActivityEpg.kt`, `MainActivityPlayer.kt`, `MainActivityLists.kt`, and bounded AndroidTest/QA tooling. No new UI framework, player engine, production provider or background service was added.

## Green local results

| Mode | Result | Verified contract |
| --- | --- | --- |
| `playercontrols` | **PASS, 28 real keys** | Paused controls survive 5.3 seconds; subtitle focus survives another 5.3 seconds; picker survives 5.3 seconds; manual PT subtitles switched ON and back OFF, video-quality picker/Back and two-stage player Back. |
| `playertracks` | **PASS, 18 real keys** | Generated MP4 has two AAC tracks (English/Portuguese); D-pad switched track 0→1→0; VOD version picker switched to a separate Portuguese-backed MP4 with **42 ms** position delta in the latest run (3 ms in the prior four-mode regression). |
| `captionlayout` | **PASS, 15 real keys** | Visible Portuguese caption stays above transport controls; after the new 12-second passive hide, full caption viewport returns. |
| `playback` | **PASS, 42 real keys** | English audio selects PT captions; PT dub does not force them; manual PT caption opt-in gives one cue; remote Pause and Details/Back work; invalid-LIVE terminal error Back recovers. |
| `playerstress` | **PASS, 187 real keys** | 160 D-pad LEFT/RIGHT moves between Subtitle and Audio, then 10 picker-open/Back cycles. Overlay and button focus survived every assertion; PSS 143279→139662 KiB; playback stayed paused. |

Prior four-mode regression: **PASS**, 137.57 seconds, `I:\codex\CINEFIRETV\private\debug-history\issue20-player-regression-final`. Latest three-mode rerun with extended ON/OFF subtitle and bidirectional audio checks, plus stress: **PASS**, 53.20 seconds, `I:\codex\CINEFIRETV\private\debug-history\issue20-player-stress-final`. All seven mode executions returned `INSTRUMENTATION_CODE: -1`; both host runners confirmed PASS summaries and exit 0. Android debug and AndroidTest builds PASS with isolated Temurin 17, Gradle 8.12, AGP 8.10.1, offline dependencies and Kotlin compiler in-process. Existing Kotlin warnings are not classified as gate success.

The separate additional synthetic file `qa_dual_audio.mp4` was remuxed from two original copyright-free 12-second QA videos without re-encoding. `ffprobe` confirmed H.264 video, two AAC language tags (`eng`, `por`) and one `por` mov_text subtitle. It was copied only into the `com.lumora.debug` emulator sandbox. The fixture-generator source can reproduce it; the original two-item M3U was deliberately unchanged, preserving the 10,002-item catalog count. The three Python fixture-contract unit tests PASS. A clean Windows-local regeneration into a separate private folder also completed with exit 0 and generated all three media files.

A private emulator screenshot `player-dual-audio-selected.png` was inspected: the Audio chip had a distinct focus contour, captions were visible above the controls, and the player bar remained legible. Captures are deliberately excluded from Git.

## Reproduction

From the Windows worktree with the isolated Temurin 17 `JAVA_HOME`:

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest --offline --console=plain --no-daemon --max-workers=2 --no-parallel "-Pkotlin.compiler.execution.strategy=in-process"
.\tools\qa_issue20_navigation.ps1 -Modes playercontrols,playertracks,captionlayout,playback,playerstress
```

The scripts enforce `emulator-5554`, API 28, `ranchu`, separate debug/test packages and a single active instrumentation owner. Running tests requires the previously provisioned private synthetic media and catalog in the debug app. They do not install a release package or clear app data.

## Open acceptance

- Real provider failover, real LIVE version groups and HLS/DASH multi-rendition switching remain **NOT RUN**; local MP4 source switching is not proof of these cases.
- Physical Hisense Fire OS 7/4K, DRM, codecs, audio passthrough and remote latency under constrained hardware remain **NOT RUN**.
- The broader release remains **NO-GO** because of independent unresolved issues: source/license provenance, full Windows QuickJS native tests, lint findings, historical Android ART startup root cause, signing/backup continuity and approved physical-device acceptance.
- The 160-arrow / 10-dialog stress route passed on the emulator, but extended real-provider switching, active-video throughput and hours-long playback stress remain **NOT RUN**.
