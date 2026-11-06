# CINEFIRETV: UI Iteration and Hot Reload Feasibility Audit

Audit date: 2026-11-04 UTC (Windows PC local date 2026-11-03). Target: `I:\codex\lumorav2`, AVD `Lumora_FireTV7_API28` only. This document distinguishes measured behavior from untested IDE features.

## Findings from the repository and emulator

- UI: native Android Views/XML with ViewBinding and RecyclerView, not Jetpack Compose. There are 38 tracked layout XML files in `res/layout` plus portrait-specific layouts. `MainActivity.kt` calls `setContentView(binding.root)`. Some plugin/scraper flows use WebView, but the primary TV interface does not.
- Build: AGP 8.2.2, Kotlin 1.9.22, Gradle wrapper 8.12, Java source/target 17, `compileSdk/targetSdk=36`, `minSdk=25`, AndroidX/Media3/Room/KSP.
- Build warning: AGP 8.2.2 was validated only up to compileSdk 34, whereas this project compiles against 36. The debug build succeeded despite the warning. Test toolchain changes separately before upgrading AGP.
- The named AVD reports API 28, 1920x1080, 320 dpi. A separate physical Fire TV is also connected to ADB; never invoke an unqualified ADB command.
- Main installed app: `com.lumora`, version `5.8-cinefire.1` (5812), with imported personal data. Debug: `com.lumora.debug` (applicationIdSuffix), separately installed during this audit. The debug app has independent app data and does not inherit the main app's providers/plugins.
- Android Studio was not detected in standard Windows installation paths, running processes, or uninstall registry keys. Its Apply Changes integration could not be tested on this PC.

## Measured, reversible experiment

1. `gradlew.bat --offline :app:assembleDebug` succeeded in **31.1 s** (existing project/cache, not a clean build).
2. Installed `app/build/outputs/apk/debug/app-debug.apk` to `emulator-5554` with `adb -s emulator-5554 install -r` in **1.1 s**; launched `com.lumora.debug/com.lumora.MainActivity`.
3. Took a private initial PNG of the debug app's empty-provider screen.
4. Created a temporary **debug-only** resource overlay, `app/src/debug/res/values/colors.xml`, changing `canvas` from Midnight Sapphire to purple. Incremental debug build completed in **6.1 s**; debug APK installation in **1.3 s**. Screenshot of the settled activity visibly confirmed the purple canvas.
5. Deleted only the temporary overlay created for the test. Rebuilt in **1.9 s** and reinstalled in **1.3 s**. The restored screenshot was **byte-identical** to the initial screenshot (matching SHA-256).
6. The `com.lumora` release package was never uninstalled, updated, launched by these steps, or cleared. Existing unrelated untracked files were left alone. No production app code or resources remain changed by the experiment.

Private evidence: `I:\codex\CINEFIRETV\private\audit\live-edit-2026-11-04\`. Do not commit these screenshots.

## Recommended iteration loop

### A. Immediately usable CLI loop (verified)

Use the new `tools/dev-ui-loop.ps1` from PowerShell:

```powershell
cd I:\codex\CINEFIRETV
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\dev-ui-loop.ps1 -Capture
```

The script verifies that serial `emulator-5554` is the **named AVD** before building or installing, uses Gradle's incremental/offline debug build, installs **only** the `com.lumora.debug` APK, launches the debug activity, and optionally writes a private PNG outside the repository. Its `-SkipBuild` option reuses the existing debug APK; `-Online` permits dependency resolution if offline Gradle fails. `-Capture` adds a screenshot with a brief settle delay. This is fast *build/install/relaunch*, not true hot reload or app-state-preserving Apply Changes.

For source edits, prioritize existing color/dimen/layout resources and small Kotlin method-body edits so Gradle's incremental cache can do less work. No emulator restart is required. ADB reinstall does restart the debug app and loses transient UI state, but its persisted debug data remains.

### B. Android Studio Apply Changes (officially compatible, not yet tested locally)

1. Install the current stable Android Studio from the official Android Developers site. Open `I:\codex\CINEFIRETV`; let Gradle sync, selecting a compatible JDK (17 or newer) and required SDK platforms. Keep AGP/Kotlin versions unchanged until baseline sync works.
2. Select the `app` configuration and **debug** build variant. Select the existing `Lumora_FireTV7_API28` AVD by name; do not select the network-connected Fire TV.
3. Click **Run** once to install/launch `com.lumora.debug` and attach the IDE. Stay in this running session.
4. For edits inside existing Kotlin method bodies, press **Ctrl+F10** (Apply Code Changes, no activity restart when supported).
5. For edits to existing XML layouts, color values or dimension resources, press **Ctrl+Alt+F10** (Apply Changes and Restart Activity). The activity relaunches, but the app process/device need not be fully restarted.
6. Use the XML Layout Editor in Split/Design mode for fast **static** preview, and Layout Inspector for runtime view hierarchy, bounds, properties and screenshot comparison. A static XML preview cannot reproduce all dynamic content/focus states.
7. If Apply Changes fails, read the IDE error and use **Run** for the unsupported edit. Under Settings > Build, Execution, Deployment > Deployment, control the automatic Run fallback deliberately; automatic reinstall can unexpectedly reset transient navigation state.
8. Let Codex edit the project files, then use IDE shortcuts to apply changes and the existing emulator-safe ADB/Python tooling to navigate, capture screenshots and inspect focus. Apply Changes is IDE-driven; the CLI helper does **not** claim to invoke it.

Apply Changes is supported on debug apps running API 26+; this API 28 AVD qualifies. Whether it works reliably with this exact complex project, Gradle configuration and installed IDE is **not yet measured**.

## Change-type matrix

| Change | Fastest likely option | Caveat |
| --- | --- | --- |
| Existing Kotlin function/method body | Apply Code Changes | Cannot change declarations/signatures; API 28 has additional JVMTI limits |
| Existing XML padding, colors, dimensions, drawables | Apply Changes and Restart Activity | Resource changes need activity recreation; not literally instantaneous |
| Static XML composition/spacing inspection | XML Layout Editor | No installed APK needed, but dynamic state may differ |
| Runtime bounds, focus and hierarchy inspection | Layout Inspector + ADB/UI Automator | Inspector may restart activity once to enable attribute inspection |
| New/removed resource, new view ID/ViewBinding structural changes, manifest, fields/signatures, dependencies, native libraries | Full Run/build/install | Some changes require process restart or reinstall |
| Multiple runtime states using imported private providers | Controlled debug fixture/explicit backup import | Debug package does not share release data; never copy private data automatically |

Jetpack Compose Live Edit requires a Compose-based interface and API 30+ (plus compatible Compose runtime/AGP). **This codebase has no Compose UI**. Adding a second Android 11+ AVD solely for hot reload has no current benefit; keep API 28 as the primary Fire OS 7 compatibility target. Add an API 30+ AVD only for independent platform compatibility checks or a separately justified Compose experiment. Do not migrate the UI framework for this task.

## Expected trade-offs

- Measured visual resource change: **6.1 s build + 1.3 s install**, excluding launch/settle time. Relative to the observed 31.1 s first debug build, this incremental build phase was approximately 80% shorter; this is **one sample**, not a guaranteed average.
- Code-body Apply Changes may avoid an app/activity restart, preserving more navigation state than an ADB install, but it still performs build/instrumentation work. It has not been benchmarked here.
- The separate debug package protects the imported release data; its limitation is that it starts without those providers and plugins. Populate it only with safe test fixtures or explicitly authorized backup data.
- Preserve package name, signing, player and backup formats; avoid an AGP upgrade or Compose migration merely to chase live preview.

Official references:
- https://developer.android.com/studio/run
- https://developer.android.com/develop/ui/compose/tooling/iterative-development
- https://developer.android.com/studio/views/layout-editor
- https://developer.android.com/studio/debug/layout-inspector
