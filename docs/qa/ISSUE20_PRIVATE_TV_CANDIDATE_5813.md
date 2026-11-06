# CINEFIRETV 5.8-cinefire.2 (5813): private Hisense test candidate

Date: 2026-11-04 (America/Phoenix). Source branch: `codex/issue20-quality-20261104`. This is a **private, locally built, signed test candidate**, not an approved public release.

## Exact artifact and checks

- Build: Windows, isolated Temurin 17, Gradle 8.12, AGP 8.10.1; `:app:verifyCinefiretvIdentity :app:assembleRelease --offline --no-daemon` **PASS**, 5m26s, host exit 0.
- Gradle release R8 optimization, signing validation and `lintVitalRelease` executed and completed successfully. This does not mean full `:app:lintRelease` is clean.
- Android identity: package `com.lumora`, displayed label `CINEFIRETV`, versionCode **5813**, versionName `5.8-cinefire.2`, minSdk 25, targetSdk 36.
- APK Signature Scheme v2 verified by Android SDK `apksigner` (exit 0). Signing certificate SHA-256: `fbf069e50804dcfb593d30bea13ded523edf0581f1fe3db2353f390fd58b78e3`.
- That certificate matches the signed **5811 APK pulled from the physical Hisense before upgrade** and the historical locally signed release APKs. The TV's installed signer/version were checked before the upgrade.
- Private APK: `I:\codex\CINEFIRETV\private\release-history\CINEFIRETV-5.8-cinefire.2-5813-private-TV-test.apk`, 12,929,229 bytes.
- APK SHA-256: `18E35AE0A1F8C7F3EBE33229B1B63A2E6325F6D6F535D66A1E1423E0EE7E7476`. The staged copy matched the build output exactly.
- Signing configuration and local API properties were supplied temporarily from the user's existing ignored Windows configuration. Neither the APK nor private keys/backups are committed or uploaded to GitHub.

## Scope and data preservation

This one APK includes the current integrated app code: full-width browsing, genre/catalog fixes, CINEFIRETV branding, native TV navigation, Portuguese caption rules, playback recovery and persistent player controls during D-pad/track/version selection. The exact implementation and prior emulator QA are documented in [the acceptance matrix](CINEFIRETV_TEST_MATRIX.md) and [the player report](ISSUE20_PLAYER_REMOTE_QA.md).

**Personal providers, IPTV login information, plugins, favorites, EPG and watch history are not embedded in the APK.** Android retains the existing `com.lumora` data directory during a verified same-certificate, higher-version `install -r` update. Because private app exports can be incomplete, the actual TV export was validated before installing and compared with a second export after upgrading. Local build-time service keys are compiled into the binary and therefore extractable: keep this signed APK private.

The same-signer 5811 → 5813 update was installed successfully on the physical Hisense with `adb install -r`, and release 5813 was also installed in place on the Android 9 emulator. Neither device was uninstalled or cleared. No production user data was manually reimported or overwritten.

## Physical Hisense installation and data-parity evidence (executed)

1. Authorized ADB identified a Hisense Fire TV device (`AFTHA001`, Fire OS 7 / Android 9 / API 28). Its existing `com.lumora` release was **5811**, package version `5.8-personal.11`.
2. The original 5811 APK was copied privately to the PC before upgrade; `apksigner verify` passed, and its certificate SHA-256 exactly matched the 5813 candidate.
3. Before installation, the app's own backup export saved a 61,738-byte JSON backup privately. Its embedded checksum was independently recalculated from the raw UTF-8 payload and matched. The backup includes 8 IPTV providers and 2 favorite series; passwords/tokens are deliberately not reproduced here.
4. `adb install -r` on the **explicit physical target** returned `Success`. `dumpsys package` confirmed `com.lumora` **5813** / `5.8-cinefire.2`. There was no uninstall, package-ID switch, `pm clear`, restore or credential injection.
5. The upgraded app launched (`MainActivity` resumed, process running), showed CINEFIRETV branding and populated LIVE shelves (including Sports and News). The live-channel player Activity/View opened, but reliable real-stream playback, 4K, tracks and performance on physical hardware are **not yet proven**.
6. A **second** 61,738-byte post-upgrade backup was exported and independently checksum-verified. All **12 compared sections** were structurally identical after JSON parsing: IPTV providers, media servers, favorite series/channels, EPG sources, custom groups, watch history, recording schedules, all preferences, user files, main settings and scraper settings. Provider count 8 → 8; favorite series 2 → 2. Both copies remain outside Git.
7. On the Android 9 emulator, in-place installation of signed 5813 returned `Success`. Seven real 1920 × 1080 emulator captures document Home, Live, Movies, Series, Sports, Settings and the D-pad player-controls overlay in `docs/screenshots/`; screenshots alone do not prove stream availability.

**Status:** private TV installation and user-data retention **PASS** for this exact 5811 → 5813 migration. Keep the release **NO-GO for public distribution** and continue the functional/4K/DRM acceptance gates.

## Gates still open

- The full Windows JVM suite was rerun against version 5813 locally: **450 tests, 436 PASS, 14 FAIL**, `:app:testDebugUnitTest` exit 1 (2m29s). Failures are QuickJS desktop-native initializer errors, matching the prior Windows blocker; an earlier Linux JNI-enabled CI suite passed. Do not call Windows tests all green.
- Full Android lint historically reports 854 errors and 600 warnings. Release `lintVital` passing is not a full lint pass.
- Signed-update identity, installation and user-data continuity **PASS** on the physical Hisense. Real provider playback/failover, 4K/HDR/DRM, physical-TV performance and full player track/version navigation are **NOT YET PROVEN**.
- Original source licensing/provenance and third-party notices require resolution before public distribution.
- This local artifact must **not** be attached to PRs, releases or CI artifacts, even if the repository is private.
