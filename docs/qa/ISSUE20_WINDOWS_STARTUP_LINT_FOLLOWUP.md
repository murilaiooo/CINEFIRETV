# Issue #20: Windows startup and lint follow-up

> **2026-11-06 follow-up:** The historical 14 QuickJS test-initialization failures in this report are resolved: **500/500 local Windows JVM tests pass, 0 skipped**. See [QuickJS verification](WINDOWS_QUICKJS_JVM_TEST_FIX_2026-11-06.md). The historical ART startup incident and broader lint findings are not resolved by this change.

Date: 2026-11-04 (America/Phoenix). Worktree: `I:\codex\cinefiretv-integration-20261104`.
Target: `DESKTOP-OEAGULM`, `Lumora_FireTV7_API28`, `emulator-5554`, API 28, `com.lumora.debug`.
All commands and tests in this report ran on the user's Windows PC. No GitHub Actions or external test runner was used.

## Startup incident: not yet root-caused

The prior installation crashed twice during `androidx.startup.InitializationProvider` / WorkManager initialization with
`NoClassDefFoundError: kotlin.jvm.internal.Intrinsics`. The class was present in `classes18.dex`, and the old
installed APK hash matched its build. A byte-identical `adb install -r` moved the package to a new
`/data/app/com.lumora.debug-.../` path and restored launch. Those facts do **not** prove an APK, ART,
dexopt, WorkManager or emulator root cause. The old installation state is no longer available for comparison.
The merged manifest confirms WorkManager initialization occurs before `BaseApplication.onCreate()`.
The current app's package dexopt status is `run-from-apk`. Emulated `/data` had 9.1 GiB free.

The cold-start harness itself had an independent, reproducible Windows PowerShell defect:
`Start-Process -PassThru` exposed a null `ExitCode` even for `cmd /c exit 0`. A direct .NET
`System.Diagnostics.Process` returned exit code 0. The harness now uses the .NET process API,
retains a 15-second bound per sample, aborts on nonzero exit/timeouts and records only complete runs.
This correction does **not** claim to fix Android startup.

| Local process-cold-start run | Result | p50 | p95 | Range | Mean |
| --- | --- | ---: | ---: | ---: | ---: |
| Previously installed debug APK after harness fix | PASS, 10/10 | 1,643 ms | 1,778 ms | 1,599–1,778 ms | 1,679.8 ms |
| Rebuilt debug APK after focused lint corrections, installed with `adb install -r` | PASS, 10/10 | 1,655 ms | 1,714 ms | 1,595–1,714 ms | 1,649.1 ms |

The rebuilt debug APK SHA-256 was `010f35647f99e60862d0ff51be06dd31e65c39f76d2a151943f2638c9fd52c9e`;
`sha256sum` of the installed `base.apk` matched. After sample 10, `pidof` returned a live
`com.lumora.debug` process and ActivityManager showed its `MainActivity` resumed.
These tests cover process relaunch, not emulator power-on cold boot or all startup device states.
The original crash has **not** been reproduced on either current installation. Startup root-cause
status remains **BLOCKED**, not fixed.

Reproduce locally after verifying device/package:
```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\tools\qa_issue20_cold_start.ps1 -Iterations 10
```

## Local Java toolchain

System `JAVA_HOME` originally pointed at Temurin 21.0.12.1, associated with two prior native JVM
`EXCEPTION_ACCESS_VIOLATION` lint crashes. A verified Eclipse Adoptium Temurin 17.0.21 JDK MSI was
downloaded through WinGet and extracted under `I:\codex\toolchains\temurin17\jdk17`, without
replacing the global JDK. A stale JDK 21 Kotlin compiler daemon was identified and stopped after
the preceding Gradle run completed. New Gradle runs use the explicit JDK 17 directory and
`kotlin.compiler.execution.strategy=in-process` to avoid cross-JDK compiler reuse.

The first full `:app:lintDebug` on JDK 17 reached report generation without a JVM crash:
**FAIL, 824 errors and 385 warnings** (4m 02s). This is the first valid local lint inventory, not a PASS.
The largest error groups were MissingTranslation (563), Media3 experimental opt-in use (171) and
AppCompat tint usage (68). Other findings include minSdk API guards, formatting/index checks,
accessibility, and insecure custom TLS trust managers in legacy scraper providers.

## Focused lint correction batch

The first correction batch changes only:
- Android manifest: optional Leanback feature declaration and both coarse/fine location permissions.
- `CarForegroundService`: SDK-guarded notification channels, notification builder,
  foreground-service type, and service startup for API 25/26/29 boundaries.
- `AppUpdateInstaller`: handle absent cursor columns without invalid negative indexes.
- Sports settings: remove an unused format argument from an unformatted translated string.

`:app:assembleDebug` **PASS** under the isolated JDK 17. The subsequent complete lint run
finished without a JVM crash but remains **FAIL, 811 errors and 385 warnings** (4m 26s).
Confirmed error changes: NewApi 8→1; Range 3→0; MissingLeanbackSupport 1→0;
CoarseFineLocation 1→0; StringFormatInvalid 1→0. There were no new warning counts.
No baseline was created and no warning or lint category was suppressed.

The unresolved lint inventory is real release work, especially missing translations,
Media3 opt-in declarations, AppCompat styling, a remaining minSdk API issue, and
untrusted TLS certificate validation in scraper implementations. These require scoped reviews
and their own behavior/regression tests, not bulk suppressions.

## Post-build Android 9 emulator regression

The updated debug APK was installed with `adb -s emulator-5554 install -r` (no data clear,
no release-package installation). The AndroidTest APK was rebuilt locally with JDK 17
(`:app:assembleDebugAndroidTest` **PASS**, 20s). A fresh 20-second in-process D-pad smoke
returned `INSTRUMENTATION_RESULT: summary=PASS durationSeconds=20 cycles=28 keys=129
minPssKb=136868 maxPssKb=136868`, `INSTRUMENTATION_CODE: -1`, host process exit 0
(24.15s wall). This validates only the synthetic poster → Details → Back route and
focus restoration, not the remaining tabs or 45-minute stress again.

## Remaining gates

- **BLOCKED:** root-cause proof for the historical ART/Kotlin class-resolution incident.
- **FAIL:** Android lint (811 errors, 385 warnings); security review and corrected localization.
- **PARTIAL PASS:** isolated AGP 8.10.1/API 36 Windows build, AndroidTest, QA restore and cold-start trial; its lint remains FAIL (855 errors/615 warnings). [Detailed trial](ISSUE20_AGP810_WINDOWS_TRIAL.md).
- **NOT RUN:** physical Fire OS 7 acceptance and complete local Windows native JVM tests.
- **NO-GO:** signed release, PR merge and issue closure. Preserve production app and all real data.

No repository push was performed because pushing can trigger GitHub Actions.


## Later experience-stabilization continuation

The [current experience report](ISSUE20_EXPERIENCE_STABILIZATION.md) records three separate UI loading races. Neither explains the historical ART/WorkManager Intrinsics failure. A discarded overlapping instrumentation attempt reported process termination and must not be classified as a new startup crash; the crash buffer retained the older incident. Preserve failing installation state before any reinstall if ART resolution fails again. Latest local JVM/lint results are appended to the experience report; historical counts above are not current acceptance.

Final corrected debug snapshot: five local starts PASS (p50 1,579 ms / p95 1,621 ms), installed APK hash matched; full lint FAIL 854 errors / 600 warnings. NewApi and unsafe hostname/trust-all findings are zero. Full JVM suite executed: 436 passed, 14 QuickJS initializer failures. These results do not establish the historical ART root cause.
