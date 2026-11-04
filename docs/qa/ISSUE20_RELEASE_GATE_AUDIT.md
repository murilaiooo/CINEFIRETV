# Issue #20: release-gate audit (no release authorized)

Date: 2026-11-04. Branch: `codex/issue20-quality-20261104`.
This is a **source and debug-emulator audit**, not approval to ship.

| Gate | Status | Evidence / required action |
| --- | --- | --- |
| Debug / release separation | PASS (source + emulator) | `applicationId="com.lumora"` remains stable; debug adds `.debug`. The Android 9 synthetic tests installed only `com.lumora.debug`, not the existing release. No Fire TV installation. |
| JVM integration | PASS (Linux CI) | Workflow run 41861528658 compiled the pinned QuickJS desktop JNI and passed the full `:app:testDebugUnitTest` task with no filters. |
| Android 9 compile | PASS (debug and AndroidTest only) | Updated `:app:assembleDebug` and `:app:assembleDebugAndroidTest` succeeded on Windows; the latter built a 13 KiB test APK without a third-party test dependency. |
| Android 9 navigation | PARTIAL (45-minute path PASS) | In-process D-pad stress **PASS**: 2,700 s, **3,748** poster/Details/Back cycles, **16,497** keys, 132,492–141,853 KiB PSS; process exit 0. Other sections and physical TV are still unverified. |
| Cold-start repeatability | **BLOCKED** | Six successful measured launches (1,562–1,594 ms) preceded a seventh hung `am start -W` and two `com.lumora.debug` startup crashes with `kotlin.jvm.internal.Intrinsics` missing to the runtime loader despite being present in APK `classes18.dex`. Installed APK hash matched the built file and the parallel QA APK launched; reinstalling the *same* debug APK with `adb install -r` restored one launch without wiping data. Root cause is still unknown; no valid cold-start p50/p95 or repeatability claim. See `PERF-03` in the [QA matrix](CINEFIRETV_TEST_MATRIX.md). |
| Catalog correctness | PARTIAL | Synthetic 10,000th movie and 1,600th LIVE channel reachable through Search; direct shelf end-page and series episode traversal remain pending. |
| Captions and terminal errors | PARTIAL | English audio selected one Portuguese caption; Portuguese-dubbed audio showed none by default. Network failure Retry/Back works on synthetic source. Manual caption selection, external-player handoff, real provider failover pending. |
| Android toolchain | **BLOCKED** | `compileSdk=36` and `targetSdk=36` use AGP **8.2.2**, which official Android docs support only through API **34**. Official guidance lists AGP **8.9.1** as the minimum for API 36. Current builds warn. Plan a separate compatibility upgrade and rerun all QA; do not hide the warning. |
| License / provenance | **BLOCKED** | Tracked root `LICENSE` is effectively empty (2-byte newline), while source headers claim PolyForm Noncommercial 1.0.0. Confirm ownership and distribution rights, populate authoritative licensing and third-party notices before public/signed distribution. Do not guess a replacement license. |
| Static lint (Windows local) | **BLOCKED (JVM crash)** | A normal `:app:lintDebug --offline` reached `lintAnalyzeDebug`, then the long-running Temurin 21.0.12.1 Gradle JVM crashed with native `EXCEPTION_ACCESS_VIOLATION` in `jvm.dll`, C2 compiler thread. A single isolated `--no-daemon` attempt with `-XX:TieredStopAtLevel=1` crashed again in a GC thread after 15 seconds. Neither is a report of code lint violations; **no lint PASS or findings can be claimed**. Both `hs_err_pid` files were retained privately outside Git. Retry with a validated JDK 17/CI toolchain before evaluating actual lint findings; do not conceal the crash. |
| Third-party notices | NOT VERIFIED | Packaging excludes `META-INF/LICENSE*` and `META-INF/NOTICE*`. Review required attributions/notice delivery for each dependency before shipping. |
| Build-time credentials | PARTIAL | `keystore.properties`, `local.properties`, JKS and ENV files are ignored; no exact credential file names appeared in tracked paths. The build intentionally writes configured API credentials into `BuildConfig`, so APK-distributed values are extractable. Classify clients/secrets and review rotation before release. Do not log actual keys. |
| Safe restore and signed continuity | PARTIAL / **SIGNED BLOCKED** | Separate `com.lumora.qa` sandbox completed production backup export/import, 10 settings + 1 fake provider, duplicate-import confirmation and tampered-checksum rejection (exit 0). Original user checkout, installed release and real providers remained untouched. Actual signed update/rollback and production-data recovery are still blocked. |
| Physical Hisense Fire OS 7 | **BLOCKED** | Only API 28 emulator tested; no representative 4K/player/performance acceptance on actual Hisense 58U6HF. Obtain explicit user approval before physical installation and final release. |

### Toolchain correction plan (not executed)

The existing Gradle wrapper is **8.12** and Java target is **17**. Android's [AGP 8.10 release notes](https://developer.android.com/build/releases/agp-8-10-0-release-notes) document API **36** support and a minimum Gradle **8.11.1**, making **AGP 8.10.1** a conservative version to trial without a simultaneous wrapper or Kotlin/KSP jump. The trial must be on an isolated branch, with `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, complete Linux native-JNI JVM tests, debug lint and real API-28 emulator regression. Do not claim the issue fixed by changing a version string without those checks. Keep release signing and third-party licensing separate gates.

Official compatibility references:

- [Android Gradle Plugin 8.2 release notes](https://developer.android.com/build/releases/agp-8-2-0-release-notes) (maximum supported API level 34).
- [About the Android Gradle Plugin](https://developer.android.com/build/releases/about-agp) (API 36 requires at least AGP 8.9.1; matching Gradle compatibility table).

## Go / no-go

**NO-GO for final release.** This is a quality-activation PR, not a distributable
signed candidate. Passing code and emulator tests do not override missing
license provenance, physical-device QA, safe restore or user sign-off.

Do not change user providers, clear production app data, extract credentials,
replace the physical TV APK, or republish bundled third-party content as part
of this audit.
