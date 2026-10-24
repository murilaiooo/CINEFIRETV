# Baseline validation — 2026-10-24

This report documents the actual imported baseline validation on an authorized local Windows computer. It does not certify a release or completion of the new UI.

## Environment and evidence

- Repository: murilaiooo/cinefiretvv2, main imported commit f580367.
- Source version: 5.8-personal.11.
- Gradle executed locally with --offline and --no-daemon.
- No Fire TV was connected in the initial ADB enumeration; no device installation was performed.
- Private signing keys, APK backups, personal playlists, app user databases, and credentials excluded from repository.

| Check | Result | Evidence |
| --- | --- | --- |
| GitHub source import | PASS | Remote main verified at commit f580367 |
| Sensitive path exclusions | PASS for screened file classes | No APK, signing keys, local.properties or private backup in GitHub tree |
| Debug Kotlin compilation | PASS | :app:compileDebugKotlin completed |
| Debug APK assembly | PASS | :app:assembleDebug BUILD SUCCESSFUL in 45s |
| JVM unit tests | FAIL / needs triage | 378 tests completed, 16 failed |
| Fire TV installed package parity | NOT VERIFIED | No active ADB device at initial check |
| New cinema UI implementation | NOT STARTED | Full specification included, design not yet coded |
| Release signing and TV install | NOT ATTEMPTED | Debug APK only |

## Test failures: 16 total

- JsPluginEngineTest: 13.
- HostExceptionPropagationTest: 1.
- LocalFilesTest: 1.
- M3uLocalFileTest: 1.

First observed JavaScript-engine error: java.lang.UnsatisfiedLinkError: Expecting an absolute path of the library. Subsequent JavaScript tests show NoClassDefFoundError / ExceptionInInitializerError related to native QuickJS initialization. Diagnose Windows JVM native library loading and fixture test assumptions before changing production behavior. Do not suppress failing tests to claim a green suite.

Local test report: app/build/reports/tests/testDebugUnitTest/index.html

## APK

A debug APK was created locally at:
I:\codex\firetv-hisense\cinefiretvv2\app\build\outputs\apk\debug\app-debug.apk

It is deliberately Git-ignored and MUST NOT replace the separately signed production APK installed on the Fire TV. Any later release must use the original permitted signing credentials and verify package identity, keeping user data untouched.

## Next acceptance gates

1. Triage the 16 JVM test failures; rerun complete test suite.
2. Connect Fire TV and verify package version, then compare source with actual installed release.
3. Capture sanitized screenshots/navigation baselines with no provider secrets.
4. Implement native TV design through small reviewed branches, first focus/navigation, then Home, Live TV, content screens, Settings and Subtitles.
5. Test real controller DPAD focus, EPG, PT-BR subtitles, 4K playback and Multiview before declaring a final release.
