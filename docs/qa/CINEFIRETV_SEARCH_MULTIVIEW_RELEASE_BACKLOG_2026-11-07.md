# CINEFIRETV public-release QA additions: Search return flow and Live Multiview
Date: 2026-11-07. Status: **OPEN / MUST TEST BEFORE PUBLIC RELEASE**.

These acceptance tasks were requested during the current emulator-only release QA. They are additions, NOT substitutes for the existing 50-playback-session regression, real Live playback validation, source indicators, QA fixes, release build and licensing gates. Keep all tests local on Android 9 `emulator-5554`. **Do not access the physical TV.** Preserve imported providers, plugins, Cinejoy links, catalogs, hidden channels and app preferences. Do not submit or log actual source URLs or private credentials.

## P0: SEARCH-RETURN-01 (intermittent stall after Back)

**User report:** Search for content, open result, then Back to Search; the view can feel stuck or become difficult to navigate after entering and returning.

- [ ] Reproduce by repeatedly using the **actual top-bar Search**, not direct Activity calls: type a movie title, select a result with D-pad/OK, open Details, optionally start playback, then Back to Details, Back to Search, move focus and select another result without app restart.
- [ ] Mix 20+ unique films/series (provider-backed, TMDB-only, and Cinejoy-backed), long and short titles, seasons/episodes, search filters, empty/no-match results, and remote Back/Forward keys. Repeat **at least 100 Search -> Details -> Back -> Search loops** in one uninterrupted session.
- [ ] Verify exact previous query, results, active filter, scroll/focus index and visible keyboard state restore. Ensure immediate D-pad response, no invisible focus, duplicate overlays, stale results, accidental wrong title, unexpected Home fallback or app relaunch.
- [ ] Stress rapid typing/deletion, switch between queries before a network response returns, quick Back while loading, reopen Search immediately, and go from Search to playback and back 10+ times.
- [ ] Capture before/after screenshots, focus hierarchy, UI thread traces if stalled, Logcat, input latency, ANR/crash and memory snapshots. Trace root cause in lifecycle/focus/back-stack/asynchronous search cancellation; fix production code, then reproduce and regress.
- [ ] Acceptance: **100/100 loops correct**, no ANR/crash/focus trap, exact selected title, query and focus restored; repeat with no network and partial TMDB/provider failures. Record unresolved limits honestly.

## P1: MULTIVIEW-PICKER-01 (inconsistent channel selection)

**User report:** First multiview channel uses the familiar main Live TV browser, but after two channels are displayed, **Change channel** opens a different, basic flat list; finding a channel is hard.

**Verified source-level distinction:** `enterMultiviewAddMode()` uses the main Live channel browse flow, while `promptChangeSelectedMultiviewPane()` invokes `showMultiviewChannelPicker()` and a bare `AlertDialog` + `MultiviewPickerAdapter` row list. This code inspection is NOT an emulator UI pass.

- [ ] Reproduce visually on emulator: open Live TV, select channel 1, add channel 2, focus a pane, choose Change, and document the difference from the initial channel-selection flow.
- [ ] Investigate making **Change channel reuse the main Live TV browse/search/categories interface** (preferred), rather than maintaining a second inferior picker. Preserve current multiview panes while browsing; replacing a channel must modify **only the selected pane** and retain other panes, positions, audio selection and provider connection allocation.
- [ ] If the browse must differ for technical reasons, match its category grouping, search, current Live filtering/hidden-channel rules and predictable focus/Back behavior; keep channel name, source identity and selected pane visible.
- [ ] Test 1 -> 2 -> 3 (and 4 if emulator decoding budget supports) panes; replace each pane in turn, cancel and reopen selection, return from fullscreen, select from different categories, no-result searches, favorites, hidden channels, duplicate feeds, network errors and provider connection limits. Validate source identity, active pane, stream continuity and cleanup.
- [ ] **Impeccable** UI/UX review of the entire Multiview screen, picker, toolbar and selected-pane controls against the CINEFIRETV design system: TV typography, focus ring, spacing, navigation, contrast, icons, visual hierarchy, loading/error/empty states, remote-only usability. Polish genuine weaknesses without gratuitously redesigning functional screens.
- [ ] Stress at least **50 multiview actions** (add, change, cancel, focus, Back, close pane, fullscreen), across 10+ distinct channels/categories; capture video rendering and Media3 progress per pane. Monitor crashes, ANRs, codec/resource exhaustion and memory. If channel access fails, do not silently hide/modify the channel or provider.
- [ ] Acceptance: replacing a channel is as straightforward as the initial Live selection; consistent categorized/searchable picker, **50/50 correct and responsive actions**, no wrong pane/channel, no focus traps or loss of other streams, and screenshots reviewed.

## Order of execution / release gates

1. Finish the already-in-progress player pause/seek regression and real Live playback QA first, without dropping those results.
2. Reproduce and fix P0 Search return freeze; execute all cycles.
3. Reproduce and improve P1 Multiview channel replacement and menu; validate functional and visual regressions.
4. Run complete available tests, emulator interactions, release build and lint; reconcile outstanding failures; update `docs/qa/` report with screenshots, run IDs, precise pass/fail count and untested cases.
5. Public release remains **NO-GO** until functional regressions AND previously documented noncommercial-source licensing/third-party notice/provenance gates are satisfied. A compiled signed APK is not distribution authorization.

**Status as of insertion:** requirements documented, not yet executed or fixed. Keep status OPEN until verified on emulator.
