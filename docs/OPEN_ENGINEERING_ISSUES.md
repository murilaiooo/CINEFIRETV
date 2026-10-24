# Open issues, investigations and test obligations

As of 2026-10-24. P0 = must fix/verify before declaring working release; P1 = important feature quality; P2 = design polish. Never mark an issue closed just because its intended behavior is described in a Markdown document.

| ID | Priority | Finding / required evidence |
| --- | --- | --- |
| V2-001 | P0 | Check installed TV app build against personal.11 imported source. Historical personal.10 was confirmed installed on October 22 but current latest installed parity has not been reverified. |
| V2-002 | P0 | Fix 16 failed JVM tests out of 378: 13 JsPluginEngineTest, 1 HostExceptionPropagationTest, 1 LocalFilesTest, 1 M3uLocalFileTest. Initial QuickJS native path error; investigate Windows test harness and file fixtures independently. |
| V2-003 | P0 | Audit all magnet/debrid/Stremio/plugin torrent paths. resolveTorrentStream stub returns disabled, but old call paths/comments remain. The user's no-torrent-playback rule must be enforced everywhere and tested. |
| V2-004 | P0 | Live TV categories always visible, including after changing guides, navigating to and from playback, navigating HOME, app suspend and return. Delete obsolete focusable collapse control completely. |
| V2-005 | P0 | Every Fire remote UP/DOWN/LEFT/RIGHT/OK/BACK moves predictably through nav, shelf View All, categories, guide grid, Search, Settings, Details, cast/episodes and modals. |
| V2-006 | P0 | Keep package com.cinefiretv, release signing identity and user data preserved in any update. No APK uninstall/clear data. |
| V2-007 | P0 | Preserve PT-BR preference and exactly one subtitle renderer/track when switching embedded/external/subtitle search, or changing playback source. Regression test previously observed double/triple captions. |
| V2-008 | P0 | Keep existing hardware-specific 4K bounded buffer and decoder settings. Reproduce before claiming stutter eliminated; compare with Just Player and network control. |
| V2-009 | P0 | Make sure no feature disappears from the new nav: Live EPG, Catch Up, DVR, favorites, provider management, plugins, Sports, Multiview, share file browser, source selection, Trakt/Simkl and backup/restore. |
| V2-010 | P1 | Add source-safe cinematic Home, Movies, Series, details and Search landing. Include real content cards only, no fake Netflix/CineJoy providers and no unplayable feature CTAs. |
| V2-011 | P1 | Rebuild EPG preview as docked region, not overlay hiding focusable program cells; repair top-row guide focus, BACK and category transition. |
| V2-012 | P1 | New subtitles appearance editor: size range, font/color/outline, background, vertical position, preview, delay. Respect unsupported ASS/PGS/embedded cue formats; do not represent unwired controls as functional. |
| V2-013 | P1 | Improve provider/plugin/store settings and import flows, hiding credentials; after asynchronous load initial focus should move to real first result (unless user moved elsewhere). |
| V2-014 | P1 | MultiView 2-pane current baseline and one-audible-pane retention; run device admission test before 3/4-pane UI or claims. |
| V2-015 | P1 | Startup, UI frame time, memory/PSS, bitmap cache and hidden decoder profiling on physical Hisense. Avoid permanent animated green background. |
| V2-016 | P1 | Preserve personal update suppression, avoid unexpected update nag after redesign. |
| V2-017 | P1 | Clean stale/obsolete TorrentEngine comments and test that debrid/magnet functionality is not exposed contrary to current scope. |
| V2-018 | P2 | Source screenshot-to-TV screenshot optical review: hero gradient, artwork crop, 2:3 poster density, focus ring, menu spacings and readability at 10 feet. |
| V2-019 | P2 | Translate and review long labels in pt-BR/English and one long-text language; accessible descriptions. |
| V2-020 | P2 | Keep firetv/dumbtv HOME and HDMI behavior completely outside app refactor; basic smoke test physical remote after release. |

## No false green test status

The 2026-10-24 imported repository passed Gradle :app:assembleDebug, while testDebugUnitTest failed 16/378. This is an honest baseline, not a reason to disable failing tests. For each failure classify (a) host-native QuickJS/JNI loader defect, (b) Windows path-specific test fixture, (c) actual production-code defect, then prove the fix by rerunning full suite. Include fail/pass counts in PRs.

## Known UX audit source

Full historical checklist: docs/design-review-2026-10.md. It records prior issues with focus rings, Home View All, Search keyboard/filter navigation, Settings buttons and overlays, guide focus escape, details season/episode transitions, plugin async focus and recycled-view transforms. Some of these were subsequently changed in Nightfall commits. Revalidate *current* checkout and actual installed build before reopening or claiming any issue fixed.

## Design-only boundary

CineJoy screenshot references are visual direction. New design spec Sections 1–29 should guide original components, not introduce Watch Party, CineJoy account, ads, Febbox, new paid service, or website embedded graphics. Source-of-truth feature map governs.
