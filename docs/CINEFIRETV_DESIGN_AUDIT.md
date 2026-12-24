# CINEFIRETV: Android TV Visual Audit and Progress

## November 22 navigation checkpoint for issue #42

On `Lumora_FireTV7_API28` at 1920 × 1080, the signed 10.0.3 baseline showed Films and Series before Sports while loading, then moved Sports ahead of both. Pressing Back from the Series header's Search action reopened Series with focus on the hero. The new debug build keeps Home, Live, Films, Series, and Esportes in the same order during loading and on the settled catalog. The TV startup rail links the currently visible controls in that order. Opening Search from the Series header and pressing Back now restores the Search ring while Series stays selected, including when metadata requests fail.

All three D-pad assertions failed before their respective patches and passed afterward on `emulator-5554` at 1.0× and 1.3×. The Settings case returned to the gear while Series stayed selected, replacing the earlier jump to the Genre filter. The original 1.0× setting was restored. Manual traces confirmed both focus rings and the new order. The 1.3× capture showed the five tab labels, Search and Settings fully visible. The build passed `:app:testDebugUnitTest`, `:app:assembleDebug`, and `:app:assembleDebugAndroidTest` with 565 JVM tests and zero failures or skips. The debug package is `com.lumora.debug`, version 10.0.3 / 10003.

The header audit passed through Home → Live → Movies → Series → Live → Sports → Home in one Activity with D-pad activation. It verified matched header geometry and one visible header on each route and wrote six private captures. Private captures and build/test logs are stored under `private/qa/issue42-20261122/`. The signed baseline captures are under `private/qa/issue41-20261122/`. The header checkpoint APK is `private/qa/issue42-20261122/settings-app-debug.apk`, SHA-256 `63D7EE45C04BAF265F327CDA4B457D6BAA19F36928A7FA734AF0FB4D109D260E`. That run ended on Series with the Settings gear focused. The physical TV was untouched.

For focus semantics, inspected [ModernHomeContent](https://github.com/NuvioMedia/NuvioTV/blob/a740755e0f5a43874b3fee1ac808fdfc4c3884e7/app/src/main/java/com/nuvio/tv/ui/screens/home/ModernHomeContent.kt), [ModernHomeRowsList](https://github.com/NuvioMedia/NuvioTV/blob/a740755e0f5a43874b3fee1ac808fdfc4c3884e7/app/src/main/java/com/nuvio/tv/ui/screens/home/ModernHomeRowsList.kt), and [HomeScreenFocusState](https://github.com/NuvioMedia/NuvioTV/blob/a740755e0f5a43874b3fee1ac808fdfc4c3884e7/app/src/main/java/com/nuvio/tv/ui/screens/home/HomeScreenFocusState.kt) under GPLv3 at `a740755`. The patch restores the fixed navigation action independently of the selected content tab. It imports no upstream code or assets.

**Live player return.** `liveshelfreturn` uses D-pad input on Android 9 to open a synthetic Live channel and requires Media3 to render a video frame from a local clip. While the player is open, the probe detaches the original card, renames and moves its category below eight spacer rows, moves the card to a different column, and leaves a copy of the same source at the top. The baseline failed to restore the original shelf and source. The corrected build restored both at 1.0× and 1.3×. The original 1.0× font scale was restored, and the header order, Search and Settings regressions also passed. The fast path still uses the existing on-screen card when its identity and shelf match. If the card has been recycled, the app lays out the outer shelf before locating the card in its nested list. Normal-scale before and after captures are in `private/qa/issue42-20261122/qa-live-shelf-return/`. The debug APK is `private/qa/issue42-20261122/live-return-app-debug.apk`, SHA-256 `F5DD8234A96D05C144CA843531CED4C6861FD11C14966796E1FEB0D48A10455F`. The Android package and schema are unchanged, and all 565 JVM tests passed.

**Live See All return.** The same D-pad probe opens See All, plays the local channel, then replaces the grid and moves the channel to card 81. The prior build failed the return assertion. The corrected build scrolled to the last row, kept the original category open and focused the original channel at 1.0× and 1.3×. The check reasserts focus after the compositor has had time to draw the grid. Captures are under `private/qa/issue42-20261122/grid-font-1.0/` and `grid-font-1.3/`. The earlier basic See All smoke audit also reached the end of an 86-card grid with zero focus losses and returned to its original shelf. An Android 9 ART verifier startup crash interrupted early instrumented attempts. Recompiling the debug APKs' code cache recovered the test without clearing app data. The latest 10.0.3 debug APK is `private/qa/issue42-20261122/live-grid-return-app-debug.apk`, SHA-256 `B740165639787FDEE250643A692898E1D1D8DFA651859F7A7AFCC9E3F3F0B5CE`.

**Issue #42 remains partial.** The startup and browsing implementations still differ in their utility controls. Next, reproduce return to a film or episode after the original view has been rebound under Details. Assert the originating shelf and content key, or the original season and episode, after Back. The full accessibility and long-session acceptance matrices remain open. Metadata requests failed in the debug test profile, so the latest catalog captures confirm navigation in the error state. The populated before-captures are from the signed baseline.

## November 9 release pass

The Android 9 TV emulator showed two visual issues at 1920 × 1080. The Movies and Series grids read as part of the preceding calendar shelf, and scrolled player controls covered the transport buttons. Private before/after captures show the new grid heading and the player controls confined to their own viewport. D-pad focus crossed both catalog headings and reached the scrolled player chips.

Series playback exposed a separate return-focus regression. Back from S02E02 reopened the series at the header. The final candidate restored the selected season and focused episode row after a D-pad resume and Back. A touch tap on the emulator before Back left the episode visible without a focus outline. See the [10.0.2 release verification](qa/FINAL_RELEASE_10.0.2_2026-11-09.md) for screen-level results and limits.

## November 4 baseline

**Audit session:** 2026-11-04 (emulator only)
**Branch:** `codex/cinefiretv-design-20261104`
**Device:** Android TV 9/API 28, 1920 × 1080 at 320 dpi, ADB `emulator-5554`. The physical Fire TV is a separate ADB target and was not touched.
**Installation:** In-place release upgrade, `com.lumora` retained, signed with the installed certificate; version `5.8-cinefire.1` / code `5812`.

## Data and evidence

The emulator retained its imported providers and catalog after the in-place installation. Live TV still showed the populated Sports (785) and News (186) shelves. Movies and Series contained titles. Private PNG captures and the original installed APK reside at `I:\codex\CINEFIRETV\private\audit\2026-11-04\` outside Git. They may contain user's provider details and must not be committed.

## Screen inventory and applied fixes

| Screen / state | Original evidence | Finding and change | Updated evidence / status |
| --- | --- | --- | --- |
| Home | `home_original.png` | P1: clipped empty-state copy and oversized hero title. Shortened PT/EN copy, two-line TV hero, adjusted width and typography. | `home_after.png`, populated recent-watch state verified; empty-state after image not available without clearing data |
| Live TV | `live_original.png` | P2: accent and badges too saturated. Adopted restrained slate/navy surfaces, periwinkle focus and independent live-red status. | `live_after.png`; imported channels remained visible |
| Movies | `movies_original.png` | P1: reserved spotlight blank on tab entry; first shelf pushed down. Prime first available film and reduce reserved height. | `movies_after.png`; film headline, metadata and shelf visible |
| Series | `series_original.png` | P1: blank spotlight and one-line clipping. Prime first series and allow two-line headings. | `series_after.png`; two-line title and populated shelves verified |
| Player / controls | `player_original.png`, `player_controls_original.png` | Initial source stayed black/loading; later tested an imported News source and observed decoded frames after ~12 seconds. Shared palette and Back behavior reviewed; subtitle behavior remains unverified. | `live_player_probe.png`, `live_controls_usable.png`, `live_back_from_player.png` |
| Sports | `sports_original.png` | P1: raw API-Sports JSON, including account failure message, displayed on TV. Replace JSON/overlong account errors with localized concise recovery guidance. | `sports_after.png` and `sports_final.png`; patch compiled and installed, account-error state not reproduced |
| Discover | `nav_after_back.png` | Common navigation and component palette reviewed. | New capture not conclusive, follow-up required |
| Search | `search_original.png`, `search_before_back_resume.png` | Hybrid AVD incorrectly advertised touchscreen input alongside TV/Leanback. The system IME covered the TV screen. Prefer the native on-screen D-pad keyboard on TV, restore its initial focus even after pointer input, and keep Back predictable. | `search_focus_final.png` shows focused G, `search_typed_final.png` shows G entered by remote OK; `search_back_final.png` returns to Live TV in one Back. System IME remains hidden. |
| Settings: Providers | `home_before.png` (legacy misnomer) | Long provider URLs truncated inside cards; selections/focus and red destructive buttons remain differentiated. | `settings_verified.png`; imported provider list still present |
| Film details | `detail_original.png` was not valid | P1: text contrast weak over bright hero art. Added detail-only stronger scrim, leaving poster artwork exposed. Playback/search buttons remained separate. | `detail_verified.png` before, `detail_final2.png` after; increased contrast visually verified |
| Back from film details | n/a | Navigation correctness check. | `back_verified.png`: returned to Movies shelf |

## Branding and design system

Three directions considered: Midnight Sapphire, Graphite/Bronze and Blackberry/Coral. **Midnight Sapphire** selected: canvas `#080D18`, raised surfaces `#161E2E`, accent `#98AFFF`, focus `#D4E0FF`, live `#F06472`. Design rationale and component rules live in `DESIGN.md`.

Original C/play vector logo, adaptive icon foreground/background, raster icons for five densities, Leanback banners, splash drawable, app name and localized visible strings updated. Existing Android `applicationId`, namespaces, backup format and installed signing certificate preserved. Source history and upstream attribution retained.

## Build and regression results

- Debug APK built successfully with offline Gradle.
- Final release APK built and installed in place successfully, including Sports/detail changes (matching original certificate SHA-256; original APK saved privately). Version 5812 verified on emulator; no user-data reset.
- `testDebugUnitTest`: **434 tests, 14 failures** after the last visual fix. All failures were in QuickJS/JS plugin native-loader test classes (`UnsatisfiedLinkError` / dependent `NoClassDefFoundError`). No UI assertions failed in this run. This is a test-environment blocker, not evidence that the native plugin runtime works.
- Film detail navigation and Back exercised; broad D-pad focus traversal, subtitles, loading/error state matrix and hardware performance have **not** yet passed full regression.

## Resumed quality batch: Settings, sports failures, and verified playback

The following additional screens were inspected at 1920 × 1080 with the imported emulator profile: General, Playback, Filters, Privacy, Backup/Restore, EPG sources, Sports settings, Plugins and its installed-plugin list, Trakt, Debrid, Simkl, Diagnostics, Streaming Sites, and About. Private baselines include `settings_general.png`, `settings_playback.png`, `settings_filters.png`, `settings_privacy.png`, `settings_backup.png`, `settings_epg.png`, `settings_sports.png`, `settings_plugins.png`, `panel_trakt.png`, `panel_debrid.png`, `panel_simkl.png`, `panel_diagnostics.png`, `panel_streaming.png`, `settings_about.png`, and `playback_settings_dialog.png`. The last two are additional captures from the resumed session. The Settings sidebar is vertically scrollable and visibly selects the current category; provider rows retain their individual controls. The backup panel was only viewed, not invoked. No imported provider or plugin was edited.

**Accessibility and responsive checks:** Emulator font scale was temporarily set to 1.3x, capturing `settings_font130.png` (the Live TV page was foregrounded); the top navigation compacted Movies/Series labels into recognisable icons without cutting the tabs. A later direct Sports capture at 1.3x (`sports_actual_font130.png`) exposed clipped end times on two of four cards, despite the earlier short-label fix. A first follow-up screenshot (`sports_font130_after_nextday.png`) proved the clipping remained. The dumped accessibility tree showed complete same-day values `até 06:39` and `até 06:00`; the actual cause was the wider text glyphs in a width-constrained four-column pill. The compact visible label has therefore been further shortened to a directional arrow plus the clock (`→ 06:39`), while Android accessibility speaks the complete weekday and end time. Next-day listings additionally have a separate concise `+1d` format with red/green tests. The final after-image `sports_font130_arrow_final.png` verifies all four visible clocks fully rendered (`04:28`, `06:39`, `06:00`, `11:00`) with no time-pill truncation; font scale was restored to 1.0. Font scale was returned to 1.0 after each probe. D-pad hierarchy traces `sports_dpad_pass_1.xml` through `sports_dpad_pass_7.xml` and `sports_dpad_right.xml` confirm focus entering the Sports top tab, the sport filter chips, the first clickable guide card (`[53,687][507,1032]`) and its right neighbor (`[533,687][987,1032]`). This establishes one keyboard-only path across the Sports board, not the full card-to-player accessibility matrix.

**Sports guide card refinement (P1):** Four-column TV cards had cropped end times (`sports_after.png` showed `termina às 0…`). The compact cards now use a directional arrow and end clock (`→ 04:28`) while full-width rows retain their descriptive localized phrase. The full spoken end date remains available to accessibility services. Red/green targeted tests `SportsUntilLabelTest` passed. The visible before/after is `sports_actual_font130.png` versus `sports_font130_arrow_final.png` (1.3x), plus `sports_after_notices_reorder.png` (content-priority fix). All four currently visible American-football guide cards show complete end clocks even with larger text.

**Sports failure-state hardening (P1):** On a live API rejection, several full-width account-error notices occupied the initial viewport before six playable EPG listings (`sports_compact_label_after.png`). The list now prioritizes playable fixtures and channel-guide cards, places optional-feed issues after them, excludes unrelated sport issues when a sport filter is selected, deduplicates repeated provider/sport notices and summarizes multiple issues in one localized notice. A reviewed follow-up preserves partial-coverage warnings when a provider returned some dates before its daily quota was exhausted; partial results are not mislabeled as a complete outage. The `SportsFeedIssueFilterTest` suite passed; `sports_after_notices_reorder.png` verifies the unobstructed first viewport. Provider-request failure counts can vary between captures; this is not proof that the external service recovered.

**Real playback check:** Selected the populated News channel **AgroMais** from Live TV. At approximately 12 seconds, actual decoded video was visible in `live_player_probe.png`; another frame was captured in `live_controls_usable.png`. Android Back returned to the same Live TV shelves (`live_back_from_player.png`), preserving Sports (785) and News (186). No claim is made about every IPTV source, long-session rebuffering, subtitle auto-discovery, or TV hardware performance. The initial black/spinner capture was not sufficient to prove a general player defect.

**Performance limitation:** A single `dumpsys gfxinfo` reading on the software emulator reported 141 rendered frames, 139 janky (98.58%), with a 90th-percentile frame duration of 61 ms. This poor result is recorded rather than dismissed, but emulator graphics and cold-load work can heavily distort physical-TV performance. Obtain a warmed, reset frame-stat sample before interpreting the player or rendering implementation as the cause. The physical Fire TV was never used for testing.

## Open items: not approved as finished

1. Reproduce the final grouped/partial Sports notice under a controlled provider failure. The source-priority fix and per-sport filtering were unit-tested, and the playable-list-first result was visually verified, but dynamic provider outcomes varied between captures.
2. Establish a working native QuickJS library path and rerun 14 failing tests.
3. Live TV successfully decoded one authorized sample; test a longer session, source-specific failures, Portuguese subtitle discovery/activation and dubbed-audio exceptions using controlled titles.
4. Inspect unvisited provider editors, add-on detail dialogs, backup file pickers, Multiview, empty/disabled/error states and responsive layouts at additional font sizes. The main Settings and plugin panes were inspected without editing credentials.
5. Run device-level frame timing, memory and D-pad focus traversal on the physical class of Fire TV hardware **only when separately authorized**. This audit modified the emulator only.

Do not present this work as a completed full-screen redesign. Preserve private data, use explicit `adb -s emulator-5554`, keep screenshots outside Git, and maintain accurate verification evidence.


## Issue #20 experience stabilization, 2026-11-04

[Windows-local experience evidence](qa/ISSUE20_EXPERIENCE_STABILIZATION.md) extends the native D-pad audit to Live, Movies, Series, Search, Player and Settings. Private captures exposed a stale empty-state message over populated VOD cards; a failing assertion reproduced it, and post-fix captures verify its removal. Search during startup also required a real catalog-publication refresh. No visual redesign or physical-TV acceptance is claimed; licensing and full release gates remain open.

Final continuation also reproduced and fixed asynchronous Home focus theft and caption/control overlap. The 7-key Home and 13-key caption viewport regressions PASS; private captures verify captions above controls and full-height captions after auto-hide. Fourteen Settings sections each received actual D-pad content entry. All-state, additional-layout and physical-device acceptance remain PARTIAL.


## Cinejoy discovery for Android TV, 2026-11-07

The native catalog extends Midnight Sapphire with a cinematic hero, 32dp safe gutters, a protected top navigation band, square provider logos, landscape upcoming films, and a portrait discovery grid. Focus and provider type selection have separate treatments. Live TV is in the top bar and continues through the existing Live surface.

[Local verification and comparisons](qa/CINEJOY_CATALOG_2026-11-07.md) record the actual EGO Lite and Android 9 captures, independent design review, catalog/playback boundary and scope of testing.


## Sports screen rebuild, 2026-11-09

The old Sports board was replaced by a new screen (featured match, categories, Ao vivo agora, Próximos jogos, guide listings, results), and Esportes now sits after TV ao vivo in the shared top bar. Broadcasts are offered only when a guide listing names both sides. [Emulator verification and limits](qa/SPORTS_SCREEN_2026-11-09.md). No physical-TV acceptance is claimed.

The feed follow-up preserved the approved layout and validated ESPN and SportAPI.ai with the existing emulator catalog. Current guide evidence takes precedence. ESPN linear TV listings can identify additional channels when the network and region match and the guide does not contradict the listing. [Feed verification and playback limits](qa/SPORTS_SCREEN_2026-11-09.md#espn-and-sportapiai-follow-up).

