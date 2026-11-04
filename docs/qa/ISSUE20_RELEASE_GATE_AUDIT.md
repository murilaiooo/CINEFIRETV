# Issue #20: release-gate audit (no release authorized)

Date: 2026-11-04. Branch: `codex/issue20-quality-20261104`.
This is a **source and debug-emulator audit**, not approval to ship.

| Gate | Status | Evidence / required action |
| --- | --- | --- |
| Debug / release separation | PASS (source + emulator) | `applicationId="com.lumora"` remains stable; debug adds `.debug`. The Android 9 synthetic tests installed only `com.lumora.debug`, not the existing release. No Fire TV installation. |
| JVM integration | NOT RUN (current Windows full suite) | Earlier Linux workflow run 41861528658 passed QuickJS tests, but cloud results are historical context, not acceptance for the current local-only task. Windows desktop JNI remains unconfigured; run the complete local JVM suite without exclusions before approval. |
| Android 9 compile | PASS (Windows/JDK 17 debug and AndroidTest) | Current five-file correction batch compiled via `:app:assembleDebug`; local `:app:assembleDebugAndroidTest` also PASS (20s, 52 tasks) with isolated Temurin 17 and Kotlin in-process. No cloud tests used. |
| Android 9 navigation | PARTIAL (focused routes PASS) | Prior 45-minute in-process D-pad route **PASS**: 2,700s, 3,748 cycles, 16,497 keys. After current corrections and reinstallation, rebuilt 20s smoke **PASS**: 28 cycles, 129 keys, 136,868 KiB PSS, instrumentation exit 0. Other screens and real TV remain unverified. |
| Cold-start repeatability | **BLOCKED (root cause); current samples PASS** | Earlier seventh-launch hang and two Android ART/WorkManager `Intrinsics` class-resolution crashes remain unexplained, despite class present in `classes18.dex` and matching APK hash. An independent PowerShell `Start-Process` exit-code defect was reproduced and fixed in the bounded collector. Current installation **10/10 PASS**, p50 1,643 ms/p95 1,778 ms; rebuilt debug APK **10/10 PASS**, p50 1,655 ms/p95 1,714 ms. Installed hash matched; process survived and activity resumed. No proof of historical ART root cause or physical-device stability. [Full local triage](ISSUE20_WINDOWS_STARTUP_LINT_FOLLOWUP.md). |
| Catalog correctness | PARTIAL | Synthetic 10,000th movie and 1,600th LIVE channel reachable through Search; direct shelf end-page and series episode traversal remain pending. |
| Captions and terminal errors | PARTIAL | English audio selected one Portuguese caption; Portuguese-dubbed audio showed none by default. Network failure Retry/Back works on synthetic source. Manual caption selection, external-player handoff, real provider failover pending. |
| Android toolchain | **PARTIAL PASS (isolated AGP 8.10.1 trial)** | The original AGP 8.2.2 / API 36 pairing is unsupported. On Windows, AGP **8.10.1** + Gradle 8.12 + isolated Temurin 17.0.21 passed debug and QA builds, both AndroidTest APKs, D-pad instrumentation, QA restore and 10 cold starts. Lint remains FAIL (855 errors, 615 warnings); native Windows JVM suite and physical-device acceptance remain open. [Trial evidence](ISSUE20_AGP810_WINDOWS_TRIAL.md). |
| License / provenance | **BLOCKED** | Tracked root `LICENSE` is effectively empty (2-byte newline), while source headers claim PolyForm Noncommercial 1.0.0. Confirm ownership and distribution rights, populate authoritative licensing and third-party notices before public/signed distribution. Do not guess a replacement license. |
| Static lint (Windows local) | **FAIL (current AGP 8.10.1: 854 errors, 615 warnings)** | Temurin 21 previously had two native C2/GC crashes; isolated Temurin 17.0.21 completed three full local lint analyses without crashing. AGP 8.2.2 baseline 824/385; after scoped fixes 811/385; AGP 8.10.1 initial analysis 855/615 and current after API 25 corrections 854/615 with zero `NewApi` findings (errors/warnings). No baselines, skips or suppressions. Main errors: 563 translations, 215 experimental API usage sites, 68 AppCompat tint; insecure custom TLS trust managers remain warning-level findings. [Triage](ISSUE20_WINDOWS_STARTUP_LINT_FOLLOWUP.md) and [AGP trial](ISSUE20_AGP810_WINDOWS_TRIAL.md). |
| API 25 compatibility and isolated QA | **PARTIAL PASS** | Numbered checksum regex and API-26-gated PiP callback removed the final `NewApi` lint error; JUnit backup/subtitle selection 15/15 PASS locally, complete Windows native suite still NOT RUN. A deliberately recorded QA fixture failure (8 settings, instrument code 0) was traced to asynchronous `crash_reports_enabled` seeding, fixed atomically and retested 2/2 PASS in the isolated app. Final debug D-pad 20s PASS and 10/10 cold starts (p50 1,611ms/p95 1,661ms). Full lint remains FAIL **854 errors/615 warnings**; API 25 device, other screens and physical TV still NOT RUN. [Follow-up](ISSUE20_API25_COMPATIBILITY_FOLLOWUP.md). |
| Third-party notices | NOT VERIFIED | Packaging excludes `META-INF/LICENSE*` and `META-INF/NOTICE*`. Review required attributions/notice delivery for each dependency before shipping. |
| Build-time credentials | PARTIAL | `keystore.properties`, `local.properties`, JKS and ENV files are ignored; no exact credential file names appeared in tracked paths. The build intentionally writes configured API credentials into `BuildConfig`, so APK-distributed values are extractable. Classify clients/secrets and review rotation before release. Do not log actual keys. |
| Safe restore and signed continuity | PARTIAL / **SIGNED BLOCKED** | Separate `com.lumora.qa` sandbox completed production backup export/import, 10 settings + 1 fake provider, duplicate-import confirmation and tampered-checksum rejection (exit 0). Original user checkout, installed release and real providers remained untouched. Actual signed update/rollback and production-data recovery are still blocked. |
| Physical Hisense Fire OS 7 | **BLOCKED** | Only API 28 emulator tested; no representative 4K/player/performance acceptance on actual Hisense 58U6HF. Obtain explicit user approval before physical installation and final release. |

### Toolchain correction plan (JDK 17 validated; isolated AGP 8.10.1 trial executed)

The existing Gradle wrapper is **8.12** and Java target is **17**. Android's [AGP 8.10 release notes](https://developer.android.com/build/releases/agp-8-10-0-release-notes) document API **36** support and a minimum Gradle **8.11.1**, making **AGP 8.10.1** a conservative version to trial without a simultaneous wrapper or Kotlin/KSP jump. The isolated trial completed `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, QA builds, debug lint, backup restore, bounded startup samples and real API-28 D-pad instrumentation. The full Windows-local native-JNI JVM suite is still NOT RUN, lint remains FAIL and device acceptance is missing. Do not claim the historical startup incident was fixed by changing a version string. [Recorded evidence](ISSUE20_AGP810_WINDOWS_TRIAL.md). Keep release signing and third-party licensing separate gates.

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
