# Issue #20: screenshot regression tooling decision

Date: 2026-11-04. Status: **EVALUATED, PROOF OF CONCEPT NOT RUN**.

## Actual project constraints

- Primary UI uses Android Views/XML, RecyclerView and ViewBinding, not a Compose-only screen tree.
- API 28 (Fire OS 7) is the minimum representative runtime for current remote/focus acceptance.
- The app still uses AGP 8.2.2, Kotlin 1.9.22 and target/compile SDK 36, a separately documented unsupported combination. A visual-test plugin should not be bolted onto that build before toolchain compatibility is resolved.
- Large full-screen activities depend on Android framework, asynchronous repositories, media and user configuration. Start with a deterministic, isolated View and a fake model; prove rendering before broadening integration.

## Candidate selection

| Candidate | Fit | Trade-off | Decision |
| --- | --- | --- | --- |
| [Roborazzi](https://github.com/takahirom/roborazzi) | Robolectric-backed screenshots of real Android Views, native-graphics mode, custom hierarchy and focus inspection | Needs Robolectric, compatible plugin/dependency pins and stable JVM graphics in CI | **Preferred for the first PoC** |
| [Paparazzi](https://github.com/cashapp/paparazzi) | Excellent LayoutLib snapshots of isolated XML Views; no emulator required | Its LayoutLib environment is not interchangeable with Robolectric Activity/state tests; another Gradle plugin must match the project's AGP | Defer; do not install both |

These are evaluations of upstream documented capabilities, not claims of local execution. Both projects publish source and setup guidance. Import no code or golden image from either project without reviewing the actual release/license.

## Minimal controlled PoC after toolchain correction

1. On a separate short-lived branch, pin one Roborazzi version, matching Robolectric and Gradle prerequisites. Keep it in local test scope only, not the release APK.
2. Render one existing TV poster/card XML View with a synthetic 16:9 1920x1080 / 320 dpi profile, fixed locale/font scale and frozen image/clock inputs. Exercise both unfocused and D-pad-focused states.
3. Generate, inspect and explicitly approve baseline PNGs; verify that a deliberately changed margin fails the comparison and that restoring it passes. Keep screenshots free of user/private provider data.
4. Run the same test locally and on Linux CI with identical SDK/renderer/tool versions and compare outputs. Document any pixel instability.
5. Only then add Home, Live, Movies, Series, Search, Details, Player and error/empty/loading baselines, one screen at a time.

This does not substitute for real remote navigation or physical Fire TV acceptance. Until an actual snapshot record/verify run succeeds, matrix **VIS-01 remains PARTIAL**, not PASS.
