# CINEFIRETV 10.0.2 release verification

The target was `Lumora_FireTV7_API28` at 1920 × 1080 and 320 dpi on `emulator-5554`. The starting APK was the signed `com.lumora` 10.0.1, code 10001, from `main` at `03e28e3`. All ADB calls specified the emulator serial. The Hisense baseline remains [10.0.1](../CURRENT_TV_BASELINE.md).

## Baseline walkthrough

| Surface | Emulator observation on 10.0.1 |
| --- | --- |
| Movies and player | Opened the exact focused film and saw decoded frames for O Cavaleiro das Trevas. Opened subtitle, audio, quality, and source menus with the D-pad. A single yellow Portuguese caption was visible. The subtitle delay dialog offered offsets and showed 0 ms selected. The audio sample exposed one English 5.1 track. The quality menu offered Auto and four HLS resolutions. |
| Source switching | The second movie source replaced the previous picture with a two-second provider restriction card. This source was unavailable. The overflow controls scrolled, but chips painted over the transport buttons. |
| Series | Selected season 2 and played O Escritório S02E02. Decoded video showed the matching episode label, and the overlay disappeared while playback continued. Back reopened the series with the S01E01 action focused. |
| Search | Opened the 1966 Batman series and 1989 Batman film from the same query. Back restored the result list in both cases. Replaced the query with Matrix, opened the 1999 film, and returned to the Matrix results. |
| Sports and Live | Filtered the live board to football. Opened an NCAA soccer fixture, saw the ESPN+ listing with no verified playable source, and returned to the same match row. Reactivated the Sports tab to request refresh, then switched Sports → Live → Sports. Live shelves populated. ABC and AE returned HTTP 403 during the initial handoff checks. |
| Home and Settings | Featured art, service tiles, and trending shelves loaded. The Settings hierarchy showed Providers and Filters with separate focus. The normal TV navigation excludes phone downloads. |

The date rollover, offline retention and focused-film preservation rules have JVM coverage. The release pass keeps the emulator clock intact. The live feed and catalog results can change during a run.

## First 10.0.2 candidate

This build preceded the episode-focus fix. Its APK SHA-256 was `C1764B109349F63C8C1CBAE20187439F2B587B5336E819BBBC1740E6C9708B35`. The package, code 10002, launcher label, and v2 signer matched the expected release identity. The in-place emulator installation preserved the saved episode position.

- Movies and Series show the localized `Populares` heading between their calendar shelf and the grid. Down from the first calendar tile reached the grid's first poster. Up restored the calendar tile in both sections. The heading is skipped as a D-pad target.
- The player's horizontally scrolling chips are clipped inside their own viewport. Moving focus to the A/V offset chip kept the full focus outline clear of the transport buttons. The S02E02 sample resumed from its saved position. The quality picker showed 720p selected while frames advanced, and the test restored Auto.
- Toggled the series favorite on and off and verified the star returned to its starting state. Hidden-channel filtering and persistence have JVM coverage. The exact-channel hide inputs used by the live audit are debug-only.
- One subtitle track displayed a numeric source label. The samples established one visible caption layer, with the sync dialog reachable by D-pad. They did not measure cue timing against speech or switch between distinct audio tracks.
- Posters, backdrop art, and service logos rendered on Home. Source review found a dedicated bounded HTTP artwork cache, a catalog bitmap LRU capped at 24 MiB, and memory-pressure trimming. Runtime hit counts and memory trends remain open.

## Remaining emulator verification

Two intermediate candidates selected season 2 after Back, but failed to show the episode focus outline. The final build waits for the episode list layout before requesting focus. On the emulator, S02E02 resumed and Back restored the highlighted S02E02 row when the resume dialog was operated by D-pad. A touch tap on the emulator before Back left the row visible without a focus outline. This touch-input case remains open.

On the final D685 candidate, ABC reached the error dialog within 14.6 seconds of selection. Earlier log inspection identified HTTP 403 for this source. It remains unavailable. Sports filtering, match details and Back to the same row were observed. Movies shelf, grid, details and Back worked, and Series page 2 opened and returned to the selected card. Search opened two different Matrix results and restored each selected result on Back. The player showed real S02E02 frames, and its quality, audio, subtitle and version menus opened. Audio selection was changed and restored. The focused A/V chip scrolled without covering transport buttons.

At handoff, the final candidate had remained in process 5888 since installation, around 14 minutes. A PID-filtered crash-buffer read and the ANR event buffer were empty. One memory sample reported 151,950 KiB total PSS. A full 45–60 minute uninterrupted stress session and memory trend remain pending. The signed TV build excludes the debug-only exact-channel hide action. Phone download execution was outside this emulator pass.

## Final build and signing

- `tools/build-verified-release-win.cmd` passed `:app:testDebugUnitTest` and `:app:assembleRelease`, including R8, release lintVital and signing, after the layout-timing change. The final run used Microsoft JDK 17 with `JDK_JAVA_OPTIONS=-XX:TieredStopAtLevel=1` after the first build crashed in HotSpot C2 while R8 was running.
- 562 tests across 85 suites passed with zero failures, errors or skips.
- APK badging reported `com.lumora`, version 10.0.2, code 10002, the CINEFIRETV label, and the Leanback launcher. The APK Signature Scheme v2 signer SHA-256 was `fbf069e50804dcfb593d30bea13ded523edf0581f1fe3db2353f390fd58b78e3`, matching the preserved 10.0.1 release and the APK pulled from the emulator before its upgrade.
- The final APK SHA-256 is `D68571D3B9C0F5E7F5608E4F148D00685C8B4028CFCD3AEDE4BA0E2F2F1EC2E2`. The hash-checked copy is `private/current/releases/CINEFIRETV-10.0.2-signed.apk`. The signed 10.0.1 APK remains in the same directory.
- The source and documentation changes remain uncommitted on local `main` at `03e28e3`. The final extended stress review, report update, commit and push remain pending.

Raw captures and logs are in the local, ignored `private/qa/final-release-20261109/` directory. Captures 86–90 show the earlier catalog heading and focus transitions. Captures 33 and 98 show the player overflow before and after clipping. Capture 81 records the original episode return. Captures 186–194 show the final episode path, with 194 showing D-pad focus restored. Captures 195–201 show Movies, Live and the final error dialog. Captures 206–239 cover Sports, Series, Home, the player and Search.

## Handoff

- Continue in `I:\codex\CINEFIRETV` on local `main`. Preserve the modified and untracked files listed by `git status`.
- The installed emulator APK is the archived D685 build. The last observed foreground state was Search with Matrix results. Read the actual foreground and PID before resuming. All ADB commands must specify `-s emulator-5554`.
- Finish an extended, varied remote-navigation session on this build. Check process continuity, the crash buffer, ANR events and memory samples. Do not substitute repetitive key loops for real navigation.
- The D-pad episode return passed. The touch-mode focus-outline case remains open and should be assessed separately if phone or pointer behavior is in scope.
- Review the final diff and this report, reconcile the final stress results, then commit the verified files and push `main` to `origin`. Do not include `private/`.
- The physical Hisense remains on 10.0.1. A future TV installation requires fresh explicit authorization.

## Final continuation and closure (2026-11-09)

- Reconnected to the existing release process on `emulator-5554` without reinstalling, clearing data, or restarting the app. The same `com.lumora` PID 5888 remained active across the continuation checks, with 20m52s elapsed at the final sample.
- PSS samples during this continuation were 146,270 KiB, 147,048 KiB and 146,956 KiB. These point samples do not show a monotonic increase, but cannot rule out longer-term memory leaks. The PID-filtered crash buffer had zero lines; the inspected event log showed no `am_anr` entries for `com.lumora`.
- Attempted an additional randomized D-pad stress pass using `tools/long_session_stress.py` on the installed release without app reset. Android 9 UI Automator repeatedly returned `ERROR: could not get idle state` on the animated Search view, preventing dependable hierarchy/focus assertions. The attempt was stopped instead of treating inaccessible UI as a pass. The uninterrupted **45–60-minute active navigation test remains unverified**, although earlier screen-by-screen manual checks and the 562 JVM tests passed. Do not report the automated attempt as a successful stress test.
- The D-pad return to S02E02 was validated in the final candidate as documented above. After a pointer/touch interaction, the episode remains visible but the focus outline is absent in touch mode; this is an open pointer-mode behavior, not a verified D-pad regression. The physical Fire TV release workflow remains D-pad-first.
- The verified signed 10.0.2 APK remains archived for a separately authorized TV install. No commands were sent to the physical Hisense, which still runs 10.0.1. The local, ignored `private/` QA captures remain excluded from Git.
