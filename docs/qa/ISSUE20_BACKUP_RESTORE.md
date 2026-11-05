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
.\tools\qa_issue20_backup_restore.ps1 -Iterations 2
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

### API 25 checksum and asynchronous-preference fixture regression (RED -> GREEN)

After replacing an Android-26-only named regex capture in the production
checksum range finder with a numbered group, the rebuilt QA app failed twice:
`settingsImported=8`, `INSTRUMENTATION_CODE: 0`. Crucially, the ADB host
command itself returned exit 0; the instrument result, not host exit alone,
determines PASS/FAIL. The failed fixture exports were **1,748 bytes** versus
the previous **1,926 bytes**.

Read-only inspection of the synthetic JSON in the disposable QA app cache
identified the exact difference: `crash_reports_enabled` was absent from both
`settings` and `allPreferences.iptv_prefs`. This key is normally initialized
by `CrashReporter.install()` via asynchronous `SharedPreferences.apply()`.
The test had cleared the QA preferences but seeded only two explicit settings,
leaving a race with that incidental startup default. This was a **test-fixture
nondeterminism**, not a checksum import failure.

The probe now performs a single atomic QA-only `clear()`/seed/`commit()`
including `CrashReporter.PREF_CRASH_REPORTS=false`. It flips that value
before restore and asserts the restored value is false, so the fixture exercises
this field instead of merely counting it. A Windows-only bounded runner,
`tools/qa_issue20_backup_restore.ps1`, now checks the ranchu/API-28 package
allowlist, imposes 45s per run, verifies both the PASS summary and
`INSTRUMENTATION_CODE: -1`, and requires identical results across runs.

**Final local result: PASS, two consecutive runs**, both `exportBytes=1928
settingsImported=10 providersImported=1 confirmationRequired=true
checksumTamperRejected=true`. The runner printed `SUMMARY PASS
isolated=com.lumora.qa runs=2 deterministic=true`. No real or debug
preferences were cleared; all mutations stayed in `com.lumora.qa`.


## Experience continuation scope

The [experience stabilization batch](ISSUE20_EXPERIENCE_STABILIZATION.md) preserves the backup implementation, signing and production data. Empty/first-run tests are restricted to disposable com.lumora.qa; debug remains populated with the existing synthetic catalog. No release-package restore, signed upgrade or real-user recovery is claimed.


During the experience continuation, isolated QA was cleared only for an authorized first-run probe, then the existing backup runner passed **2/2** again: 1,928-byte export, 10 settings, one synthetic provider, duplicate confirmation and tamper rejection. Debug/production data were untouched.
