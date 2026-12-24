# Issue #47 - Unified Search state and navigation QA (2026-11-23)

Branch: codex/issue47-search-state, based on main daab525. No physical TV or production app changes.

## Implementation
- One active Search surface for all entry points; removed the unused Discover-only implementation while preserving existing resource IDs for compatibility/tests.
- Snapshot query, selected filter, input cursor, loaded result window, exact media/program identity, visible anchor and pixel offset on activation. Restore the snapshot on Back from detail/player, without rerunning a completed initial query. Preserve local/provider-scoped identities and distinct EPG programme timestamps; reject recycled/stale result activation and raw-ID guide collisions.
- Preserve published ordering and loaded pages when remote metadata or EPG arrives; do large result merges off Main. Clear old results synchronously when the query/filter changes; cancel stale jobs and guard publication by generation. Restore the keyboard when the grid becomes empty.
- Metadata API pagination uses the returned page count (TMDB's maximum 500 pages), fetches additional pages on list demand, and automatically advances very short or duplicate-only pages. The actual OkHttp call is cancelled when the search coroutine is cancelled. Remote failure, offline/no cached results and provider loading are distinct from a valid empty result. Existing local index and 50-card incremental rendering retained.

## Verified first implementation
- JDK 21 offline Gradle build and 568 JVM tests, zero failures/errors/skips. Three new unit tests: stable asynchronous ordering, distinct provider/programme identity, 10,000-result deep return window.
- Android 9 API28, ranchu emulator-5554, com.lumora.debug only. Actual configured Paramount sources: PARAMOUNT + 1, Paramount Network, Paramount Network (United States) (1080p), Paramount+ Picks. All four decoded video and returned to the exact Search tile with query/filter retained. D-pad remained usable. No repeats of failed sources; no failed sources in this sample.
- 10,000 local synthetic LIVE matches, 200 loaded cards, play index 155 and return to that exact result with the loaded window retained. PASS.
- 100 varied consecutive Search -> Player/Details/episode -> Back cycles on a single Activity/process, actual Media3 decoded frames on synthetic H264/AAC content, 34 live/33 movie/33 series cycles. Every cycle checked exact result key, original query/filter and visible focus after Back. 100/100 passed, 138,527 ms. No restart inside the run. Summary: `PASS realAttempts=4 realDecoded=4 realBack=4 deep=10000 deepIndex=155 cycles=100 decoded=100 failures=0 durationMs=138527`, instrumentation code -1.
- Private evidence: `private/qa/issue47-20261123/build-final.log`, `emulator.log`, `first-acceptance-stages.log`. Later additions undergo a separate full build and controlled rerun. No provider URLs or personal fixtures committed.

## References and reproducibility
NuvioTV pinned e0be1a8e7ad56d5841848102d1fac2bd3b0c25e7: `app/src/main/java/com/nuvio/tv/ui/screens/home/HomeScreenFocusState.kt` and `app/src/main/java/com/nuvio/tv/ui/screens/search/SearchUiState.kt` inspected for stable keyed focus/scroll and separate query/result loading state. Original implementation adapted independently to existing RecyclerView code, no upstream code copied.
- `gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest --offline --max-workers=2`
- Generate a 60-second H264/AAC MP4 with FFmpeg testsrc2 + sine; push only to `/sdcard/Android/data/com.lumora.debug/files/issue48/fixture.mp4` on emulator-5554. The controlled QA builds the 10k catalog in memory, not in the user's saved playlists.
- `adb -s emulator-5554 shell am instrument -w -e testMode issue47search com.lumora.debug.test/com.lumora.qa.Issue20ViewStressInstrumentation` includes real configured Paramount sample. `issue47controlled` skips real stream sampling and reruns controlled playback/edge cases. Never use the physical TV for this procedure.
## Final branch validation
- Full non-incremental build PASS (JDK 21, offline, --max-workers=2 -Pkotlin.incremental=false -Pkotlin.compiler.execution.strategy=in-process), 568 JVM tests, zero failures/errors/skips. Initial incremental compiler failure retained in build-paging.log; complete recompilation passed.
- Final controlled run PASS: 100/100 decoded cycles, deep index 155 restored, genuine invalid-media error exact Back, rapid query/filter isolation, actual Batman metadata next page with stable prefix (42 results). Instrumentation code -1, durationMs=152904. No repeat of real Paramount sources. Logs: build-paging-retry.log, emulator-paging.log, final-acceptance-stages.log.
- Remaining integrated acceptance: free-form remote-only exploratory navigation, full shell/content identity integration, offline/IME matrix and release gate. Automated fixture navigation is regression evidence, not proof of unrestricted real-world UX. Per owner direction, complete remaining implementations before extensive integrated testing. Keep issue open until applicable final acceptance. Physical TV untouched.
