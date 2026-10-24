# CINEFIRETV V2 | Small-change implementation plan (2026-10-24)

This is a **preparation plan**, not permission to replace the existing TV installation. Base `main` remains untouched by this audit. The visual reference map and technical triage are in `AUDIT_2026-10-24_*.md`. Work starts only when acceptance gates below are satisfied.

## Global gates
- All changes on one-purpose branches and reviewable PRs; no mix of diagnostics, player changes, identity change or screen layout in one PR.
- Every task starts with existing behavior baseline and one failing automated regression when changing logic (TDD).
- Preserve package/signing and persistent preferences/Room paths; no uninstall, `pm clear`, data migration or forced launcher/VPN/router change.
- Existing screen paths and actions must be inventoried before any layout removal. No screenshot-only Ads/Febbox/Watch Party/social comments or fabricated providers.
- TV D-pad checks use actual Hisense remote and include held-key repeat; no invisible/unreachable focus.
- Compare user-visible functionality and source performance after each screen, not only optical match.

## P0 Phase 0: testing and device evidence (before visual work)
1. **QuickJS host test harness**: inspect `app/build.gradle.kts:287-292` and `JsPluginEngineTest.kt`; replace empty `System.load` path behavior with explicit preconditions, provision appropriate native desktop library on Windows CI/local if feasible; verify real JS engine tests, not exclusions. **Accept**: full `:app:testDebugUnitTest` runs with 0 failures or blocking external dependency documented transparently. Separate PR.
2. **Torrent policy**: model plugin result, Stremio infoHash/magnet and debrid paths into regression tests before cleanup. **Accept**: all disallowed paths yield no stream/playback; existing HTTP/HTTPS direct streams remain playable; remove outdated entry points only with evidence. Separate PR.
3. **Installed parity**: when authorized ADB connection becomes available, read-only package version, signature digest and local signed APK digest; report mismatch without touching app data. **Accept**: source/installed identity comparison recorded privately, secrets redacted.
4. **Subtitle baseline**: existing PT preference/size/color/renderer transitions and external subtitles. **Accept**: tests for one cue layer on source switch and embedded/external transitions; Fire TV visual verification once connected.
5. **Hardware baseline**: log decoded format/bitrate, PSS/RAM, dropped frames, decoder count, buffering and input-to-focus response for 4K and 2-pane Multiview. **Accept**: before-UI measurements reproducible; no 3/4-pane UI yet.

## P0 Phase 1: navigation/design foundation
6. Build **CINEFIRETV-compatible visual tokens** in existing resource selectors/dimensions; retain tested code paths. Keep `com.lumora` until the separate identity decision. **Accept**: screenshot no overlap, EN/PT-BR, high-contrast distinct selected vs focused state; Android 9/API 28 compatibility.
7. Update one shared poster/card adapter's view-binding focus reset + image cancellation only after measuring current behavior. **Accept**: no focus scaling left on recycled card, no redundant bitmap requests, stable held-DPAD scroll. Avoid new UI framework/dependency without proof.
8. Global D-pad rail/navigation: graph for Home, Live, Films, Series, Sports, Search, More, Settings/Back. **Accept**: all old actionable destinations accessible; focus restored; no dead View All.

## P0 Phase 2: browse screens, separately per PR
9. **Home** (`MainActivitySpotlight.kt`, `MainActivityCatalog.kt`, `adapter/ShelfAdapter.kt`): hero, Continue Watching, actual sources, optional Live Now and virtualized shelves. **Accept**: real data, no empty fake rails; artwork fallback; D-pad Back/Resume and no decoder while browsing.
10. **Live/EPG** (`MainActivityCategories.kt`, `MainActivityEpg.kt`, `adapter/LiveGuideAdapter.kt`): always-visible categories, nonoverlapping preview, program grid. **Accept**: LEFT returns to category, guide cell visibility, EPG program/time correct, resumed live channel retained.
11. **Films/Series details** (`MainActivityLists.kt`, `MainActivityCast.kt`, `MainActivityPlayer.kt` presentation only): distinct film and series hero, cast, seasons/episodes, source picker and watched state. **Accept**: no metadata/availability deception, BACK restores exact card/scroll, all existing providers playable.
12. **Search** (`MainActivitySearch.kt`, `ui/OnScreenKeyboard.kt`): blank-query landing then existing filtered results, real recent chips, optional real catalog grid. **Accept**: first focus input, filters accessible, correct live/EPG queries, keyboard and Back preserve state.
13. **Settings** (`activity_settings.xml`, `MainActivitySettings.kt`, `ui/NavRail.kt`): existing controls only grouped in readable two-column TV page, preserving all keys; no account/Ads/Febbox. **Accept**: each visible toggle persists, Trakt/Simkl launch their existing flows, no focus traps or phantom Save button.
14. **Sports/Catch Up/Plugins/Multiview**: visual-only reskin after parity check. **Accept**: sports-to-channel action, archived-source restrictions, plugin settings, two-pane audio/decoder behavior preserved.

## P1 Phase 3: standalone improvements
15. Subtitle appearance and sync editor: separate change with format/cue limitations and yellow/black defaults. **Accept**: PT-BR selected automatically when available, one renderer, user choices persisted without unsupported controls.
16. Audit export/backup rules, broad cleartext and storage permission boundaries. **Accept**: compatible direct HTTP IPTV, private accounts not backed up unintentionally or logged. This is a security review, not an unexplained network restriction.
17. CINEFIRETV name/icon policy: reconcile `AGENTS.md`, `PROJECT_DECISIONS.md`, `verifyLumoraIdentity` with user-approved name. **Accept**: explicit provenance/attribution/license check, brand assets original, in-place package ID/signing/data compatibility proved. Make no untested mass namespace rename.

## P0 Final acceptance (after all phases)
- Full unit suite and build/CI pass, all previously known failures explained.
- TV manual script: Home -> Live categories -> Guide -> playback -> subtitles -> BACK -> film/series -> Search -> Settings -> Sports -> Multiview -> HOME launcher. No lost access or uncontrolled system change.
- 4K playback and Multiview benchmarks no worse than recorded baseline; no hidden live player and no extra video decoders in catalog.
- Signed **in-place** update only after TV current build, backup and signer parity verified; preserve installed sources, EPGs, watch history, keys and settings.
- Final screenshots and user acceptance for each image-derived screen. No release/publishing workflow switched on by this documentation.

## Current deliverables and dependency order
- Audit docs: this plan, technical audit, visual audit, index addendum and spec addendum.
- Existing test correction: draft **PR #9**, two Windows-portable assertions, independent of this audit and unmerged.
- **Blocking prerequisites:** QuickJS native test setup and physical-device connection for true installed-state checks.
- Recommended next independent PR: QuickJS host test harness, **not** a broad UI rewrite.

## Additional P0 gate (concurrent main changes)
Review remote main commits `ebbaa2c` and `19a4193` before release or branding changes: the current `AGENTS.md` claims the derivative is an original CINEFIRE/CINELANDIA work, and main's `LICENSE` was emptied. Draft [PR #11](https://github.com/murilaiooo/lumorav2/pull/11) restores the exact original license; do not consider this merged until reviewed. Preserve upstream copyright/attribution, and evaluate the user's requested **CINEFIRETV** visual identity in a dedicated PR without changing applicationId, signer or installed data.
