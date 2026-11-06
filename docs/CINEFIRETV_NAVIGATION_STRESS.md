# CINEFIRETV Remote Navigation Audit: 2026-11-04

## Scope and safety

- Device: **Android emulator only**, AVD `Lumora_FireTV7_API28`, Android 9/API 28, ADB `emulator-5554`, package `com.lumora`.
- A physical Fire TV was also visible to ADB; it was **not targeted or modified**.
- Imported providers, add-ons, settings, and backup were retained. No data reset was performed.
- Test methodology: actual `KEYCODE_DPAD_*`, CENTER, and BACK input; UI hierarchy, before/after screenshots, emulator diagnostics and Android graphics/memory dumps.
- Sensitive screenshots and raw hierarchy are stored in the private emulator laboratory, **outside the Git repository**.
- This document distinguishes verified baseline behavior, implemented code changes, and regression checks still to do.

## Remote-control route matrix: observed before fixes

| Area | Input and observed result | Result |
| --- | --- | --- |
| Home | From Live: UP, LEFT, CENTER enters Home; hero Play focused; DOWN enters first poster; RIGHT moves through cards and reaches the shelf action; UP returns hero then navigation rail; BACK exits to launcher. | Core route passed |
| Live TV | Initial channel focused; channel-card focus and navigation through groups worked. | Core route passed |
| Movies | Tab navigation then DOWN focuses a poster; CENTER opens details; BACK restores the same poster. | Passed |
| Series | Tab navigation then DOWN focuses a poster; CENTER opens series details; BACK restores the same poster. | Passed |
| Sports | First event card focused; DOWN scrolls next event too far, obscuring the top portion including its time beneath the fixed header. UP restores first card. | **P1: scroll/focus visibility defect** |
| Discover | DOWN focuses search field; next DOWN jumps to the last (Series) filter instead of the first (All) filter. Filter, poster, detail, BACK otherwise work. | **P2: wrong focus destination** |
| Search | Custom TV keyboard accepts CENTER and enters a character; BACK restores previous Discover context. UI Automator sometimes fails to reach idle during keyboard animation. | Basic route passed; automated hierarchy intermittent |
| Settings | Sidebar Playback opens; RIGHT enters content pane; repeated DOWN reaches last option and then unexpectedly jumps diagonally into the left navigation rail (Trakt). LEFT normally returns to rail. Settings About and BACK worked. | **P2: cross-column focus leak** |
| Live player | The tested working AgroMais channel displayed actual video frames. CENTER revealed transport controls; RIGHT moved focus across controls; BACK returned to the exact source channel tile. | Core route passed |
| Media sources | Some channels do not work as sources; a known working stream was used to distinguish source availability from player/navigation behavior. | External source variability, not a confirmed navigation bug |

## Diagnostic baseline

- **Rapid remote-input stress:** 120 D-pad inputs in **19.71 s**, **0 failed ADB injections**; app process remained running.
- **Emulator graphics after stress:** 552 frames sampled, 552 reported janky (100%); render-time median **40 ms**, p90 **48 ms**, p95 **53 ms**, p99 **73 ms**.
- **Emulator memory after stress:** total PSS **177,039 KB** (approximately 173 MiB).
- **Live-player sample:** 119 frames, 36 janky (30.25%); median **7 ms**, p90 **21 ms**, p99 **40 ms**. Total PSS **179,779 KB**.
- These statistics describe a **software emulator under synthetic input**, not a validated Fire TV frame-rate or latency assessment. They do not isolate the app's rendering cost from the emulator's graphics pipeline.
- No general player crash was observed during the described working-channel flow. This is not an exhaustive crash/ANR certification.

## Code fixes prepared

1. **Sports**: `SportsAdapter` no longer compares a card's RecyclerView-local `top` against the RecyclerView's parent-coordinate `top`. `SportsFocusScrollPolicy` computes the scroll offset against the actual viewport including padding; four isolated JVM cases cover fully-visible, above, below and exact-edge positions.
2. **Discover**: the search field now declares explicit `nextFocusUp` to the Discover tab and `nextFocusDown` to `discoverFilterAll` to avoid Android's geometric fallback to the final chip.
3. **Settings**: an Activity-level DOWN guard recognizes a focused descendant of the Settings content scroll region whose next focus target is a descendant of the navigation rail. It consumes **only** that cross-column DOWN; intentional LEFT and all other keys still follow existing handling. The overlay is a `FullScreenOverlay`, not an Android `Dialog`.
4. **Home**: spotlight presentation adjustments isolate hero/logo sizing and visibility in `HomeSpotlightUiPolicy`, with JVM tests; TV-safe right margin added for artwork.

## Verification status and next-session checklist

- Baseline reproduction and before screenshots: **done**.
- Sports scroll-policy tests: **4 passed** after an observed pre-implementation RED (2026-11-04).
- Home spotlight policy tests: **5 passed** (2026-11-04).
- **Release build successful:** `:app:assembleRelease` and the targeted JVM suites completed via Gradle, 77 actionable tasks, 0 build errors. Kotlin debug/release compilation completed with one existing deprecation warning.
- **Not yet performed on the updated release:** emulator reinstall and device-level re-navigation. The existing emulator install and its imported data were deliberately left intact at the end-of-day checkpoint. Changes must not be labelled device-verified until D-pad paths are repeated on the newly installed APK.
- Follow-up: Sports focus DOWN/UP and top border; Discover search DOWN to All and filter RIGHT; Settings last control DOWN and LEFT; Home art clipping; working Live player and BACK; repeat 120-input stress with fresh graphics/memory counters; check logs for crashes/ANRs; exercise remaining secondary overlays and empty/error states.
- Full JVM suite may contain unrelated native QuickJS/JNI loader failures in the local environment; report their exact count instead of interpreting them as UI navigation regressions.
- Do not push or publish raw emulator screenshots, provider URLs or credentials.

## Private evidence locator

On the authorized Windows machine: `I:\codex\CINEFIRETV\private\debug-history\emulator-lab\` (screenshots/hierarchies) and `I:\codex\CINEFIRETV\private\audit\2026-11-04\` (graphics/memory dumps). These are **not** public repository artifacts.
