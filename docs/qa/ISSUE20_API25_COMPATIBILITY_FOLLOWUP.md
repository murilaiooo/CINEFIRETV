# Issue #20: API 25 compatibility and QA fixture follow-up

Date: 2026-11-04 (America/Phoenix), Windows PC `DESKTOP-OEAGULM`,
worktree `I:\codex\cinefiretv-integration-20261104`,
branch `codex/issue20-quality-20261104`, emulator `emulator-5554` (API 28).
**All builds and tests were local. No GitHub Actions, remote test server, push, signed
release, physical Fire TV installation or production data mutation.**

## NewApi regression investigation and fix

The complete AGP 8.10.1 lint report initially had **855 errors / 615 warnings**.
One `NewApi` finding in `MainActivity.onPictureInPictureModeChanged(Boolean, Configuration)`
identified an unguarded Android API 26 callback while `minSdk=25`. The callback
is now annotated `@RequiresApi(Build.VERSION_CODES.O)`. After recompilation,
lint exposed the next `NewApi` site in `BackupManager.backupChecksumValueRange`:
Kotlin's `groups["value"]` calls `Matcher.start(String)`, which requires API 26.
Official Android `Pattern` documentation also states that the **named capture syntax
itself** is API 26+, so merely switching the accessor would not fix API 25.

The checksum regex now uses one **numbered capture**, accessed via
`groups[1]`, preserving the root-only match semantics without API-26-only regex
constructs. Added `BackupChecksumTest` cases for the exact root capture,
a nested decoy and an empty value.

Windows-local `testDebugUnitTest`, explicitly selecting
`BackupChecksumTest` and `PortugueseSubtitleLanguageTest`, **PASS in 2m 19s**:
**8 + 7 = 15 JUnit tests, 0 failures, 0 errors, 0 skips**.
This does not stand in for the full Windows JVM/native QuickJS suite.
After these fixes the complete local lint analysis **FAILS with 854 errors /
615 warnings**, down one error, and **0 `NewApi` findings**. No lint baseline,
disabled detector, blanket opt-in or warning suppression was used.
Runtime on an actual API 25 system is still NOT RUN; the emulator is API 28.

## QA fixture nondeterminism diagnosed

The first isolated `com.lumora.qa` backup tests following the code rebuild
returned **FAIL twice, `settingsImported=8`**, despite ADB host exit 0.
The instrumentation correctly reported `INSTRUMENTATION_CODE: 0`.
Private read-only inspection of the synthetic QA cache compared the preceding
1,926-byte fixture with the failed 1,748-byte fixture. Only
`crash_reports_enabled` was missing, once from the allowlisted `settings` and
again from `allPreferences.iptv_prefs`. `CrashReporter.install()` initializes
that preference via asynchronous `apply()`; the probe previously cleared
the QA prefs and seeded just two settings. Thus the original 10-setting
assertion depended on timing of an app startup default.

The isolated probe now seeds `CrashReporter.PREF_CRASH_REPORTS=false` together
with the two explicit settings in **one atomic `clear()` / `commit()`**, then
changes all three before import and verifies their restoration. This fixes
the test-fixture race; the production checksum change was not reverted.
`tools/qa_issue20_backup_restore.ps1` checks the emulator/package allowlist,
limits iterations to 2-5, bounds every instrumentation invocation to 45s,
requires **both** `summary=PASS` and `INSTRUMENTATION_CODE: -1`, and
rejects nondeterministic summaries. This prevents the observed host exit-0
false positive from being misreported as success.

The QA AndroidTest APK rebuilt locally **PASS in 16s**. New runner:
**PASS, 2 consecutive identical runs**, each 1,928 bytes exported,
10 settings restored, one synthetic M3U provider restored, duplicate import
confirmation enforced, checksum tampering rejected.
Only the disposable `com.lumora.qa` settings were reset.

## Final emulator regression with updated debug APK

`assembleDebug + assembleDebugAndroidTest` **PASS in 19s** (incremental).
Only the debug and debug-test APKs were reinstalled via `adb install -r`.
D-pad in-process smoke **PASS**, 20s, 28 movie poster / Details / Back
cycles, 129 keys, 129,487 KiB PSS, `INSTRUMENTATION_CODE: -1`.
The 10-sample bounded cold-start benchmark **PASS**, p50 **1,611ms**,
p95 **1,661ms**, mean **1,622ms**, min **1,588ms**, max **1,661ms**.
Local/installed APK SHA-256 both:
`34d8268517127745641d9b7492609fa39167d625ca9272598f2686e0e06d48ce`.

## Unresolved release gates

The historical ART/WorkManager `NoClassDefFoundError: kotlin.jvm.internal.Intrinsics`
is still **BLOCKED (root cause not proven)**; current startup passes do not
explain it. Full-screen D-pad navigation and physical Fire OS 7 tests are
NOT RUN. Android lint has 854 real errors and 615 warnings, including
localization, experimental Media3 APIs, AppCompat tint and TLS trust-manager
security work. Full local Windows JVM/native QuickJS suite and license/
distribution provenance remain open. **No signed release, PR merge or issue closure.**


## Experience continuation

[Experience stabilization](ISSUE20_EXPERIENCE_STABILIZATION.md) adds loading/focus regressions without changing minSdk, backup checksums, signing or package compatibility. API 25 runtime remains NOT RUN; API 28 emulator results are not an API 25 claim. Existing 15-test selection and deterministic QA backup evidence remain historical passing checkpoints.
