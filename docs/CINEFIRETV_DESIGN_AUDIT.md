# CINEFIRETV: Android TV Visual Audit and Progress

**Audit session:** 2026-11-04 (emulator only)
**Branch:** `codex/cinefiretv-design-20261104`
**Device:** Android TV 9/API 28, 1920 × 1080 at 320 dpi, ADB `emulator-5554`. The physical Fire TV is a separate ADB target and was not touched.
**Installation:** In-place release upgrade, `com.lumora` retained, signed with the installed certificate; version `5.8-cinefire.1` / code `5812`.

## Data and evidence

The emulator retained its imported providers and catalog after the in-place installation. Live TV still showed the populated Sports (785) and News (186) shelves. Movies and Series contained titles. Private PNG captures and the original installed APK reside at `I:\codex\cinefiretv-audit-private\2026-11-04\` outside Git. They may contain user's provider details and must not be committed.

## Screen inventory and applied fixes

| Screen / state | Original evidence | Finding and change | Updated evidence / status |
| --- | --- | --- | --- |
| Home | `home_original.png` | P1: clipped empty-state copy and oversized hero title. Shortened PT/EN copy, two-line TV hero, adjusted width and typography. | `home_after.png`, populated recent-watch state verified; empty-state after image not available without clearing data |
| Live TV | `live_original.png` | P2: accent and badges too saturated. Adopted restrained slate/navy surfaces, periwinkle focus and independent live-red status. | `live_after.png`; imported channels remained visible |
| Movies | `movies_original.png` | P1: reserved spotlight blank on tab entry; first shelf pushed down. Prime first available film and reduce reserved height. | `movies_after.png`; film headline, metadata and shelf visible |
| Series | `series_original.png` | P1: blank spotlight and one-line clipping. Prime first series and allow two-line headings. | `series_after.png`; two-line title and populated shelves verified |
| Player / controls | `player_original.png`, `player_controls_original.png` | Playback remained black/loading for the tested live stream. Controls existed but successful network playback and subtitles were not proven. Only shared palette updated. | Further source/network-specific playback test required |
| Sports | `sports_original.png` | P1: raw API-Sports JSON, including account failure message, displayed on TV. Replace JSON/overlong account errors with localized concise recovery guidance. | `sports_after.png` and `sports_final.png`; patch compiled and installed, account-error state not reproduced |
| Discover | `nav_after_back.png` | Common navigation and component palette reviewed. | New capture not conclusive, follow-up required |
| Search | `search_original.png` | Input and standard Android TV IME fit the display; Back must dismiss keyboard before moving elsewhere. | `search_after.png` |
| Settings: Providers | `home_before.png` (legacy misnomer) | Long provider URLs truncated inside cards; selections/focus and red destructive buttons remain differentiated. | `settings_verified.png`; imported provider list still present |
| Film details | `detail_original.png` was not valid | P1: text contrast weak over bright hero art. Added detail-only stronger scrim, leaving poster artwork exposed. Playback/search buttons remained separate. | `detail_verified.png` before, `detail_final2.png` after; increased contrast visually verified |
| Back from film details | n/a | Navigation correctness check. | `back_verified.png`: returned to Movies shelf |

## Branding and design system

Three directions considered: Midnight Sapphire, Graphite/Bronze and Blackberry/Coral. **Midnight Sapphire** selected: canvas `#080D18`, raised surfaces `#161E2E`, accent `#98AFFF`, focus `#D4E0FF`, live `#F06472`. Design rationale and component rules live in `DESIGN.md`.

Original C/play vector logo, adaptive icon foreground/background, raster icons for five densities, Leanback banners, splash drawable, app name and localized visible strings updated. Existing Android `applicationId`, namespaces, backup format and installed signing certificate preserved. Source history and upstream attribution retained.

## Build and regression results

- Debug APK built successfully with offline Gradle.
- Final release APK built and installed in place successfully, including Sports/detail changes (matching original certificate SHA-256; original APK saved privately). Version 5812 verified on emulator; no user-data reset.
- `testDebugUnitTest`: **422 tests in 53 suites, 14 failures**. All failures were in QuickJS/JS plugin native-loader test classes (`UnsatisfiedLinkError` / dependent `NoClassDefFoundError`). No UI assertions failed in this run. This is a test-environment blocker, not evidence that the native plugin runtime works.
- Film detail navigation and Back exercised; broad D-pad focus traversal, subtitles, loading/error state matrix and hardware performance have **not** yet passed full regression.

## Open items: not approved as finished

1. Reproduce Sports provider-account error after a controlled API failure and verify the localized notice (normal Sports screen and final APK already verified).
2. Establish a working native QuickJS library path and rerun 14 failing tests.
3. Diagnose actual live playback, subtitle discovery/activation and long playback sessions with valid, authorized streams.
4. Inspect every nested Settings pane, Add-ons, Plugins, EPG, Backup/Restore, Multiview, dialogs, empty/disabled/error states, and responsive layouts in additional batches.
5. Run device-level frame timing, memory and D-pad focus traversal on the physical class of Fire TV hardware **only when separately authorized**. This audit modified the emulator only.

Do not present this work as a completed full-screen redesign. Preserve private data, use explicit `adb -s emulator-5554`, keep screenshots outside Git, and maintain accurate verification evidence.
