# Current baseline

## Latest release: CINEFIRETV 10.1.3 (10103), 2026-12-24

- Fixes the Live TV selection that disappeared after a fast run down the categories or after Back from a lower one. Seen on the television with 10.1.2. Repeated on the Android 9 emulator with the release APK: 0 losses in two runs of ten key sequences.
- **Installed on the television on 2026-12-24** by the in-app updater over 10.1.2 (`firstInstallTime` unchanged). Five fast key sequences in Live TV, including the ones that failed on 10.1.2: the selection stayed visible in all of them. No crash logged.

## Previous: CINEFIRETV 10.1.2 (10102), 2026-12-24

- Installed by the app's own updater over 10.1.1 (offer, download, system confirmation). `firstInstallTime` unchanged.
- Cold start on the television, `FIRST CONTENT`: 1.9 s right after the update, then 2.5, 1.2 and 1.2 s. `LIVE READY`: 10.3, 7.7, 5.3 and 5.9 s. 10.1.1 took 12 to 19 s in three starts and 4.4 s in a fourth.
- App export before and after: same 13 providers, 15 guide sources, 20 add-on files, 3 favourite series and settings. Three bookkeeping values differ (last refresh time, one failure notice, last good source).
- The owner's private film and series lists were copied straight to the app's `imports` folder on the television. They are not in this repository or in any APK. One film and one episode from them played in 4K with Portuguese subtitles.
- Sports opened with live scores. No crash logged.
- Not tested on the television: Sports playback, multiview, a long session.

## Previous: CINEFIRETV 10.1.1 (10101), 2026-12-24

- Published on this repository's releases. **Installed on the physical Hisense TV on 2026-12-24**, owner-authorized, with `adb install -r` of the private keyed build over 10.0.3 (`firstInstallTime` unchanged, no uninstall or data clearing).
- App export before and after the update: the same 13 providers, 15 guide sources, 20 add-on files, 3 favourite series and stored preferences. Continue Watching is still there. 0 crashes logged.
- Known problem on the TV: from process start to Home content took 12 to 19 s in three cold starts (`FIRST CONTENT` 19.2, 12.4 and 14.7 s). First paint waits for the live channel grouping (`deriveLiveHalf`, 8 to 15 s), whose disk cache is missed when the refreshed list differs from the cached one. 10.0.3 was not timed. The emulator's 1.5 s does not represent this device.
- Not tested on the TV: playback, Sports, the in-app update.
- Full verification ran on the Android 9 (API 28) television emulator. Results: [10.1.1 verification](qa/FINAL_RELEASE_10.1.1_2026-12-24.md).
- Same package `com.lumora` and same signing certificate as 10.0.3, so it installs over it and keeps the data.
- The published APK has no service keys. The television's 10.0.3 carried its keys inside the APK. For that first update, install the private 10.1.1 build with keys once: it stores them on the device, and every later public update keeps using them.

---

# Physical Fire TV baseline: CINEFIRETV 10.0.3

Verified on November 9, 2026, on the authorized physical Hisense Fire TV. Prior 10.0.2 and 10.0.1 release details remain below for historical reference.

## Installed release (10.0.3)

- CINEFIRETV **10.0.3**, Android `versionCode=10003`, package `com.lumora`.
- Owner-authorized in-place installation through `adb install -r` returned `Success`; version and foreground launch confirmed on the physical TV. No uninstall or data clearing.
- Signed artifact: `private/current/releases/CINEFIRETV-10.0.3-signed.apk`, SHA-256 `5852A6B622A410BE3B9E6B26C58BDA784C012112CD2D0B2F0304AE4E0C1A0F18`; certificate matches 10.0.2.
- 565 JVM tests passed; release build, R8 and lint passed. Live HLS window recovery added; CazeTV continued to buffer and return intermittent HTTP 404. This release is **not** a solution for missing source segments. See [Hisense live buffer QA](qa/LIVE_BUFFER_HISENSE_2026-11-09.md).

## Previous installed release (10.0.2, historical)

- Visible app: **CINEFIRETV 10.0.2**, Android `versionCode=10002`.
- Package `com.lumora`, updated in place using owner-authorized `adb -s <tv-address> install -r`; output: `Success`.
- The APK SHA-256 was verified against `D68571D3B9C0F5E7F5608E4F148D00685C8B4028CFCD3AEDE4BA0E2F2F1EC2E` before installation.
- On TV, `dumpsys package` confirmed `versionName=10.0.2` and `versionCode=10002`, and `com.lumora/.MainActivity` was launched and resumed in the foreground.
- No uninstall or data-clear operation occurred. This installation method preserves existing app data; individual personal settings were not re-audited after installation.
- Source release commit: `92907ce`. See [release verification](qa/FINAL_RELEASE_10.0.2_2026-11-09.md) for test coverage and known verification gaps.

## Previous installed release (10.0.1, historical)

- Visible app: **CINEFIRETV 10.0.1**, Android `versionCode=10001`.
- Package: `com.lumora` (unchanged so existing installation data remains compatible).
- Device: Hisense Fire TV 58U6HF, Fire OS 7 / Android 9.
- Source: latest Sports integration from `claude/project-thread-fuqj49`, starting at commit `14ee1d5`, plus the 10.0.1 version bump.
- Updated via explicit owner-authorized `adb install -r`; returned `Success`. No uninstall, `pm clear`, or provider reset.
- After installation, Android reported `versionName=10.0.1`, `versionCode=10001`, and `com.lumora/.MainActivity` resumed in the foreground.
- APK certificate SHA-256: `fbf069e50804dcfb593d30bea13ded523edf0581f1fe3db2353f390fd58b78e3`, matching the verified previous release.
- Release APK SHA-256: `BE323B533E05B031FD0E73C40EAAD135E715E89464DD19127ED0BB38E1BFBB67`.
- The `testDebugUnitTest` and `assembleRelease` tasks passed in the final build. The initial local Gradle JVM crash was worked around by closing the emulator and stale Java build daemons, without modifying either TV app installation or user data.

## Current private artifacts

All locations below are local and Git-ignored:

- Signed release: `private/current/releases/CINEFIRETV-10.0.1-signed.apk`.
- Pre-install backup of 12 accessible TV external files: `private/current/tv-pre10001-20261109/`.
- Release build log: `private/current/build-10001-retry.log`.
- Private confirmed TV Home screenshot: `private/current/qa/tv-10.0.1-verify3.png`; confirmed Sports screen: `private/current/qa/tv-10.0.1-sports-loaded.png`.
- Prior signed 5821 APK remains in `private/current/releases/` for recovery reference; Android version downgrade is not an in-place rollback.
- Latest emulator Sports screenshots and evidence: `private/qa/sports-finish-20261109/`.

## New functionality and limitations

- The 10.0.1 release adds the Sports top-navigation tab, ESPN and SportAPI.ai fixture feeds, local-time fixtures, deduplicated scoreboards, verified EPG/broadcast matching, and focus-preserving remote navigation.
- Existing TV, movies, series, settings, playlists, providers, hidden channels, favorites and watch progress were not intentionally changed. The existing package and signing key were retained.
- The new release was built from the last completed Sports QA branch; see `docs/qa/SPORTS_SCREEN_2026-11-09.md`.
- API-matched event playback on the physical Fire TV has **not** been verified end to end. Some streaming sources returned HTTP 403 in emulator QA, and a working ESPN alternative had a broadcast schedule mismatch.
- On-device UI smoke checks confirmed the Home with Continue Watching items and the Sports screen with real ESPN fixture data, category filters, live scores and an explicit unverified-broadcast state. This is not an end-to-end playback acceptance test on the Hisense.

## Future release safety

Keep `com.lumora`, preserve the signing identity and all data, verify a greater `versionCode` before any subsequent in-place update, and obtain fresh owner authorization before touching the physical TV again.

## Signed 10.0.2 artifact

- CINEFIRETV 10.0.2, code 10002, is installed on the Hisense and archived privately at `private/current/releases/CINEFIRETV-10.0.2-signed.apk`.
- APK SHA-256 is `D68571D3B9C0F5E7F5608E4F148D00685C8B4028CFCD3AEDE4BA0E2F2F1EC2E2`. The v2 signer matches the 10.0.1 release above.
- The signed build passed the full 562-test JVM suite and release build, was verified on the emulator, and was subsequently installed on the Hisense via `adb install -r`. See the [release verification](qa/FINAL_RELEASE_10.0.2_2026-11-09.md).
