# Issue #20: in-process Android 9 navigation stress

Date: 2026-11-04. Device: `Lumora_FireTV7_API28` (API 28, ranchu),
`emulator-5554`. Target **only** `com.lumora.debug` with synthetic media.

## Why the collector changed

The original external `tools/issue20_dpad_stress.py` runs D-pad input
and reads the focused accessibility subtree via Android's external
`uiautomator dump` shell command. On Android 9, the shell collector
sporadically returns `null root node` or `could not get idle state`
during ordinary animated screen transitions. Its first 2,700-s trial stopped
at 1,103.7 s after 210 successfully validated cycles and 926 key events;
the debug app PID and foreground window survived. The second finite
five-attempt trial stopped after 109.7 s / 2 key events without an app crash.
Do not run this same shell-based method indefinitely or mask its exceptions.

All earlier evidence is retained privately. The first attempt's 22 files
were archived in `I:/codex/lumorav2-debug-backups/emulator-lab/issue20_stress_attempt1_failed_18m`.

## Replacement: Android framework instrumentation

`app/src/androidTest/java/com/lumora/qa/Issue20ViewStressInstrumentation.kt`
uses only Android platform test APIs. It starts the target Activity,
inspects its **actual focused View** on the main thread with
`runOnMainSync { decorView.findFocus() }`, sends real key down/up events,
and validates the same movie poster before and after Details / Back.
It additionally exercises LEFT / RIGHT and periodic UP / DOWN and
samples process PSS about every 45 seconds. No global UIAutomator idle
state or third-party test dependency is required.

The AndroidTest runner refuses to execute unless all are true:

1. Android API 28.
2. Ranchu emulator hardware, not a physical television.
3. Exact package `com.lumora.debug`.
4. Duration within 10–3,600 seconds.

It never presses OK on a Play control: it only presses OK when a clickable
synthetic **QA Movie** poster is focused, verifies the detail Play focus,
then presses Back without invoking Play. Unexpected focus aborts the test.

### Build, install and run

Ensure synthetic M3U QA provider is already configured in the debug app.
Do not change the existing `com.lumora` release or Fire TV.

```powershell
.\gradlew.bat :app:assembleDebugAndroidTest --offline --console=plain
adb -s emulator-5554 install -r app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
adb -s emulator-5554 shell am force-stop com.lumora.debug
adb -s emulator-5554 shell am instrument -w -e durationSeconds 20 com.lumora.debug.test/com.lumora.qa.Issue20ViewStressInstrumentation
```

Only after the smoke run passes, use `durationSeconds 2700` for
45 minutes. The command must print `INSTRUMENTATION_RESULT: summary=PASS`
and `INSTRUMENTATION_CODE: -1` to count as success; additionally capture
process exit status and filter `Issue20ViewStress` from logcat for
timestamps, cycles, keys, and memory. A failure prints an explicit summary.
Avoid foreground interaction, debugger attachment, APK reinstallation,
or CPU-heavy work on the emulator while the long run executes.

### Recorded results

| Run | Duration | Verified cycles | D-pad keys | Status |
| --- | ---: | ---: | ---: | --- |
| In-process smoke | 20 s | 28 | 129 | **PASS**, PSS sample 138,906 KiB |
| Long in-process | 2,700 s (45 min) | **3,748** | **16,497** | **PASS**, min PSS 132,492 KiB, max PSS 141,853 KiB; `INSTRUMENTATION_CODE: -1`, process exit 0 (2,704.40 s wall time) |

The same runner also accepts `-e testMode backup` **only when built against the opt-in `com.lumora.qa` application**, delegated to a [synthetic-only backup restore probe](ISSUE20_BACKUP_RESTORE.md). Normal navigation mode remains bound to `com.lumora.debug`; backup mode cannot run against the debug app, user's installed release or physical hardware.

These cycles cover Movies poster -> Details -> Back, focus restoration,
horizontal movement and periodic shelf movement. They do **not** prove
Home, Series episode screens, external provider search, Player controls,
Settings, full catalog pagination, visual quality or actual Fire TV
performance. Those are separate issue #20 release gates.
