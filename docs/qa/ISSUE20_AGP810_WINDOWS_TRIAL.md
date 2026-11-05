# Issue #20: AGP 8.10.1 Windows-local compatibility trial

Date: 2026-11-04 (America/Phoenix).
Machine: `DESKTOP-OEAGULM`; worktree: `I:\codex\cinefiretv-integration-20261104`.
Trial branch: `codex/issue20-agp810-trial-20261104`, forked from local quality checkpoint `f1fd7b9`.
**No GitHub Actions, cloud CI, external test servers, signed release, repository push or physical Fire TV use.**

## Exact change and toolchain

Only the root `build.gradle.kts` plugin declaration was changed for this experiment:
`com.android.application` **8.2.2 -> 8.10.1**.
The existing wrapper is Gradle **8.12**; `compileSdk` and `targetSdk` remain **36**;
Kotlin **1.9.22** and KSP were not changed. These versions are supported according to
[AGP 8.10 release notes](https://developer.android.com/build/releases/agp-8-10-0-release-notes).
All Gradle runs used isolated **Temurin JDK 17.0.21** from
`I:\codex\toolchains\temurin17\jdk17\PFiles64\Eclipse Adoptium\jdk-17.0.21.9-hotspot`,
with `--no-daemon --max-workers=2 --no-parallel -Pkotlin.compiler.execution.strategy=in-process`.
The global Temurin 21 installation was not changed.

## Local execution matrix

| Test | Exact local evidence | Result |
| --- | --- | --- |
| `:app:assembleDebug` | 4m 37s; 42 Gradle tasks executed | **PASS** |
| `:app:assembleDebugAndroidTest` | 22s; 56 Gradle tasks, 31 executed, 3 cache, 22 up-to-date | **PASS** |
| Debug APK and AndroidTest APK installation | `adb -s emulator-5554 install -r` for both APKs, exit 0; only `com.lumora.debug` | **PASS** |
| Android 9 native D-pad instrumentation | 20s, 28 poster/Details/Back cycles, 129 keys, 134,724 KiB PSS, `INSTRUMENTATION_CODE: -1`, host exit 0 | **PASS**, focused route only |
| `:app:assembleQa :app:assembleQaAndroidTest -Pissue20IsolatedQa=true` | 3m 19s; 74 tasks, 57 executed, 17 cache | **PASS** |
| QA APK and QA AndroidTest installation | `adb install -r` for `com.lumora.qa` and `com.lumora.qa.test`, both exit 0 | **PASS** |
| Two isolated backup/restore instrumented runs | Both: 1,926 bytes exported, 10 settings and 1 synthetic provider restored, duplicate confirmation required, checksum modification rejected, exit 0 | **PASS**, deterministic |
| Process cold-start | 10/10 bounded launches; p50 1,641ms; p95 1,712ms; mean 1,651.1ms; min 1,618ms; max 1,712ms | **PASS**, current installation |
| Installed debug APK hash | Build and emulator `base.apk` SHA-256 both `278c0ce12e2c485e4d7d63f8996b5bf5925caf31cb50fcfbb04a7c775dee0aea` | **PASS** |
| `:app:lintDebug` | 2m 01s, completed without native JVM crash; **855 errors and 615 warnings** | **FAIL**, real findings |
| Full Windows JVM/native QuickJS unit-test suite | Windows JNI compatibility remains unresolved; no cloud test result substituted | **NOT RUN** |
| All-screen TV navigation and physical Fire OS 7 acceptance | Existing short stress covers a single path, TV untouched | **NOT RUN** |

## Android lint analysis

AGP 8.2.2 on the same focused code corrections previously produced **811 errors and 385 warnings**.
AGP 8.10.1 reported **855 errors and 615 warnings**. Lint versions are not directly
count-comparable: the newer analyzer flags additional usage sites and recommendations.
Major AGP 8.10.1 error categories: MissingTranslation **563**,
AndroidX experimental opt-in / Media3 **215**, AppCompat UseAppTint **68**,
DiffUtilEquals **3**, MissingQuantity **2**, WrongConstant **2**, NewApi **1**,
AppCompatCustomView **1**. Warnings include UseKtx **223**, UnusedResources **87**,
ContentDescription **35**. Review underlying code; do **not** mask with a lint baseline,
disabled checks or blanket opt-in annotations.

The SDK XML v4 versus v3 command-line processing warning still appears, as does the
native `libquickjs-android-wrapper.so` symbol stripping warning. Neither was silently
suppressed; both warrant toolchain/package inspection.

## Interpretation and remaining release gates

**Toolchain compatibility: PASS for local build, instrumented QA and Gradle execution.**
The former unsupported AGP 8.2.2 / API 36 pairing can be replaced by 8.10.1
subject to further targeted checks. This change does **not** diagnose or eliminate
the historical Android ART / WorkManager `NoClassDefFoundError: kotlin.jvm.internal.Intrinsics`:
its original failing installed state was destroyed by the earlier same-APK reinstall.
Ten successful current relaunches are bounded observational evidence, not proof of root cause.

**Release NO-GO**: unresolved lint errors and insecure TLS trust-manager warnings,
missing and unverified translations, native Windows JVM tests, complete screen-level
D-pad QA, original startup failure explanation, license/provenance, and physical Fire OS 7 acceptance.
Never install the trial into `com.lumora`; preserve production media and backups.
The trial was executed without a push because a push could trigger disallowed GitHub Actions.


## Later local stabilization

The validated JDK 17.0.21 / Gradle 8.12 / AGP 8.10.1 configuration was retained for [experience stabilization](ISSUE20_EXPERIENCE_STABILIZATION.md). No global Java, workflow or dependency change was made. Current debug and AndroidTest builds compiled the two asynchronous-loading fixes locally. The startup-cause, lint, native-JVM and physical-TV gates remain independent.
