# Issue #20: isolated backup / restore validation

Date: 2026-11-04. Android 9 / API 28 ranchu emulator only.

**Destructive backup testing is confined to the separate `com.lumora.qa` APK.**
It has its own Android package UID, preferences, databases, cache, files and install
identity. The existing `com.lumora` release, `com.lumora.debug` emulator
fixture (10,000 movies / 1,600 live channels), physical TV and real backups
are untouched.

## Why a separate QA build type is necessary

A first attempt using the instrumentation APK's `com.lumora.debug.test`
`Context` failed at the first `SharedPreferences.commit()`: Android executes
instrumentation under the target app's UID, which cannot write the test APK's
private directory. This was an **isolation error, not a backup-system failure**.
The run failed with `INSTRUMENTATION_CODE: 0`, and no restore was attempted.

`app/build.gradle.kts` now defines an opt-in `qa` build type with
`applicationIdSuffix = ".qa"`, inheriting debug resources and signing.
The default `testBuildType=debug` and normal CI remain unchanged.
Only `-Pissue20IsolatedQa=true` builds QA AndroidTest. The runner requires
exact `com.lumora.qa` for backup mode and exact `com.lumora.debug` for
navigation mode, refusing other targets and physical hardware.

## Procedure

`app/src/androidTest/java/com/lumora/qa/Issue20BackupRestoreProbe.kt`
uses a temporary file in the QA app's own cache, synthetic settings
(`ui_language=fr` and an integer subtitle size), and one fake
`example.invalid` M3U provider with no credentials:

1. Export via production `BackupManager.exportTo`, including checksum.
2. Change settings and remove the fake provider. Restore via production
   `BackupManager.importFrom` and verify settings, flags, connection limit.
3. Reimport without confirmation while a provider exists; verify the conflict
   gate blocks the operation.
4. Tamper a JSON setting value, preserving the old checksum; verify import is
   rejected before any preference changes.

After the navigation stress finishes:

```powershell
.\gradlew.bat :app:assembleQa :app:assembleQaAndroidTest -Pissue20IsolatedQa=true --offline --console=plain
adb -s emulator-5554 install -r app\build\outputs\apk\qa\app-qa.apk
adb -s emulator-5554 install -r app\build\outputs\apk\androidTest\qa\app-qa-androidTest.apk
adb -s emulator-5554 shell am force-stop com.lumora.qa
adb -s emulator-5554 shell am instrument -w -e testMode backup com.lumora.qa.test/com.lumora.qa.Issue20ViewStressInstrumentation
```

PASS requires `summary=PASS isolated=com.lumora.qa`, `INSTRUMENTATION_CODE: -1`
and process exit 0. Stop on failure, report the exact cause, and do not touch
actual user backups. Signed-release restore/update continuity remains separate.

## Result

**PASS, 2026-11-04.** QA and QA-AndroidTest APKs compiled with Gradle (72 tasks, 1m 58s), installed successfully to emulator-5554. The instrumentation returned `summary=PASS isolated=com.lumora.qa exportBytes=1926 settingsImported=10 providersImported=1 confirmationRequired=true checksumTamperRejected=true`, `INSTRUMENTATION_CODE: -1`, exit code 0. The initial test-package-UID failure above is retained for diagnosis; no original/debug app data was modified. This verifies a controlled synthetic backup, **not** signed-release recovery or real user data.

### Repeatability regression (RED → GREEN)

Running the probe again after launching the QA app yielded a different fixture:
2,452 bytes and 16 imported settings because `com.lumora.qa` accumulated
settings between runs. A new exact 10-setting assertion failed intentionally
(`restored=16`, instrumentation code 0). The probe now clears **only** the
separate disposable QA app's own `iptv_prefs` after verifying package ID,
Android 9 and emulator hardware, then seeds its fake provider and settings.
An intermediate run confirmed the original 10-setting baseline, and **two
consecutive runs** with the final 10-setting assertion returned identical
results: `exportBytes=1926 settingsImported=10 providersImported=1`,
`INSTRUMENTATION_CODE: -1`, process exit 0. No production or original-debug
preferences were cleared.
