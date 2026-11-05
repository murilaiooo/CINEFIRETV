# CINEFIRETV 5.8-cinefire.2 (5813): private Hisense test candidate

Date: 2026-11-04 (America/Phoenix). Source branch: `codex/issue20-quality-20261104`. This is a **private, locally built, signed test candidate**, not an approved public release.

## Exact artifact and checks

- Build: Windows, isolated Temurin 17, Gradle 8.12, AGP 8.10.1; `:app:verifyCinefiretvIdentity :app:assembleRelease --offline --no-daemon` **PASS**, 5m26s, host exit 0.
- Gradle release R8 optimization, signing validation and `lintVitalRelease` executed and completed successfully. This does not mean full `:app:lintRelease` is clean.
- Android identity: package `com.lumora`, displayed label `CINEFIRETV`, versionCode **5813**, versionName `5.8-cinefire.2`, minSdk 25, targetSdk 36.
- APK Signature Scheme v2 verified by Android SDK `apksigner` (exit 0). Signing certificate SHA-256: `fbf069e50804dcfb593d30bea13ded523edf0581f1fe3db2353f390fd58b78e3`.
- That certificate matches the saved pre-upgrade APK and two historical locally signed release APKs. **The current physical TV certificate/version has not yet been checked.**
- Private APK: `I:\codex\lumorav2-release\CINEFIRETV-5.8-cinefire.2-5813-private-TV-test.apk`, 12,929,229 bytes.
- APK SHA-256: `18E35AE0A1F8C7F3EBE33229B1B63A2E6325F6D6F535D66A1E1423E0EE7E7476`. The staged copy matched the build output exactly.
- Signing configuration and local API properties were supplied temporarily from the user's existing ignored Windows configuration. Neither the APK nor private keys/backups are committed or uploaded to GitHub.

## Scope and data preservation

This one APK includes the current integrated app code: full-width browsing, genre/catalog fixes, CINEFIRETV branding, native TV navigation, Portuguese caption rules, playback recovery and persistent player controls during D-pad/track/version selection. The exact implementation and prior emulator QA are documented in [the acceptance matrix](CINEFIRETV_TEST_MATRIX.md) and [the player report](ISSUE20_PLAYER_REMOTE_QA.md).

**Personal providers, IPTV login information, plugins, favorites, EPG and watch history are not embedded in the APK.** Android retains the existing `com.lumora` data directory during a verified same-certificate, higher-version `install -r` update. Private app exports may be incomplete; make and verify an export on the physical TV before installing. Local build-time service keys are compiled into the binary and therefore extractable: keep this signed APK private.

No update was installed into the physical Hisense or the existing `com.lumora` emulator installation during this preparation. No production user data was reset, restored, reimported or overwritten.

## TV installation checklist (next session, not executed)

1. Connect the known Hisense 58U6HF/Fire OS 7 through authorized ADB; use the exact physical serial for each command, never the emulator serial.
2. Read installed `com.lumora` versionCode, versionName and actual certificate fingerprint. **Stop** if the signing certificate differs or the installed versionCode is 5813 or higher.
3. Export current user data into a private backup and confirm the backup can be read. Preserve the current signed APK privately.
4. After explicit user approval, install this *private* 5813 APK **in place**, without uninstalling or clearing app data.
5. Verify startup, providers/addons, LIVE/EPG, films/series, favorites/history, PT subtitle/audio/version pickers, player D-pad/Back and 4K behavior on the TV. Record private evidence without source URLs or account details.
6. If data or playback regresses, do not uninstall or blindly restore. Investigate and make a same-signer forward-fix with a larger versionCode.

## Gates still open

- The full Windows JVM suite was rerun against version 5813 locally: **450 tests, 436 PASS, 14 FAIL**, `:app:testDebugUnitTest` exit 1 (2m29s). Failures are QuickJS desktop-native initializer errors, matching the prior Windows blocker; an earlier Linux JNI-enabled CI suite passed. Do not call Windows tests all green.
- Full Android lint historically reports 854 errors and 600 warnings. Release `lintVital` passing is not a full lint pass.
- Real provider playback/failover, 4K/HDR/DRM, physical-TV performance and signed-update data continuity remain **NOT RUN**.
- Original source licensing/provenance and third-party notices require resolution before public distribution.
- This local artifact must **not** be attached to PRs, releases or CI artifacts, even if the repository is private.
