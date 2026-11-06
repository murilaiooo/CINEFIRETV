# Windows QuickJS JVM test fix (2026-11-06)

## Outcome

The local Windows baseline had **500 JVM unit tests, 14 failures**:
- `JsPluginEngineTest`: 13 failures.
- `HostExceptionPropagationTest`: 1 failure.

The failure happened in the test class initializer, before any test logic:
`java.lang.UnsatisfiedLinkError: Expecting an absolute path of the library:`
Gradle forwarded an empty `test.quickjs.so` property to the test JVM, causing `System.load("")`.
The Android QuickJS artifact contains Android native binaries, not a Windows JVM DLL.

## Correction

- `app/build.gradle.kts` now passes the property only when nonblank. It also automatically finds the locally built Windows JNI library under `private/build-toolchain/` when present.
- `tools/test-quickjs-windows.ps1` builds real QuickJS JNI from the **same pinned upstream wrapper** used by the existing Linux CI instructions, and runs the entire local JVM test suite.
- No JS tests were disabled, skipped, mocked out, or changed to assert different results.
- No app runtime code, imported providers, playlists, plugins, user credentials, or physical Fire TV state changed.

## Reproduce on the Windows PC

Prerequisites: JDK 17, Visual Studio 2022 Build Tools with CMake/Ninja, Git, and network access for first-time source/toolchain setup.

```powershell
Set-Location I:\codex\CINEFIRETV
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\test-quickjs-windows.ps1
```

The script installs toolchain files only under this project's ignored `private/build-toolchain/` folder. It verifies the official Zig **0.14.1** ZIP SHA-256 `554f5378228923ffd558eac35e21af020c73789d87afeabf4bfd16f2e6feed2c`, compiles the `HarlonWang/quickjs-wrapper` source pinned to `c5f5027aafe754108fcb4af12e183a7633c39e85` with its recursive submodule, and loads the resulting `libquickjs-java-wrapper.dll` in the test JVM. For subsequent runs, `-SkipNativeBuild` reuses that DLL.

The existing Linux CI setup uses its own desktop `.so` with the same `-Dtest.quickjs.so` override. **All tests and builds for this correction were run locally on Windows, never in GitHub Actions.**

## Local verification

| Validation | Result |
| --- | --- |
| Original failure reproduction (before DLL) | 13 + 1 class initialization failures, `System.load("")` |
| `JsPluginEngineTest` with actual Windows QuickJS | 13 passed, 0 failed, 0 skipped |
| `HostExceptionPropagationTest` with actual Windows QuickJS | 1 passed, 0 failed, 0 skipped |
| `:app:testDebugUnitTest` with auto-detected JNI DLL | **500 passed, 0 failed, 0 skipped**, 70 suites |
| Native DLL compilation | Successful via Zig Clang, pinned upstream source |
| `:app:assembleRelease` (Microsoft JDK 17, Gradle offline) | **PASS**, 53 tasks, 1m 15s; physical TV untouched |

Unit-test XML results are available locally in `app/build/test-results/testDebugUnitTest/`; native compiler and downloaded assets are private and not committed.
