# Issue #48 - Sports truth and navigation QA (2026-11-23)

Branch: codex/issue48-sports-truth, based on main daab525. Scope: issue-specific changes only; no production rollout or provider-data migration.

## Changes
- Local date picker (-7 to +7 days), league filter and unconfirmed section; date-aware cache and refresh, with bounded historical date cache separate from today's disk cache.
- ESPN-first existing deduplication retained; DST-safe local dates and plausible overnight live carryover. Expired, future-inconsistent and stale live fixtures cannot initiate playback. Conflicting raw channel IDs are rejected rather than guessed. Sources are checked again against the current catalog at activation and in source dialogs.
- Sports remains selected while initial catalog data arrives; scores can be accessed without an IPTV lineup. Explicit filter and match focus restoration, including after Back.
- Provider exception text is sanitized. Schedule metadata remains distinct from a playable channel; existing event matching and regional broadcaster/EPG checks retained.

## Reproducible verification
- JDK 21, offline Gradle: `gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest --offline --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process`. BUILD SUCCESSFUL. 569 JVM tests, zero failures, errors or skips (includes four new SportsSafetyTest cases). Existing provider dedup/region tests retained.
- Android 9/API 28 emulator, isolated debug package. Local generated H264/AAC MP4 at `getExternalFilesDir(null)/issue48/fixture.mp4`; no personal streams or real API calls required by the synthetic playback fixture. Generate with FFmpeg using testsrc2 (e.g. 1280x720, 30 fps) and a sine audio source, H264 yuv420p/AAC, at least 60 seconds; push to `/sdcard/Android/data/com.lumora.debug/files/issue48/fixture.mp4` on emulator-5554 only.
- `adb -s emulator-5554 shell am instrument -w -e testMode issue48sports com.lumora.debug.test/com.lumora.qa.Issue20ViewStressInstrumentation`
- Final instrumentation: `PASS sportsDatePicker=true competitionPicker=true decodedMatch=true exactBack=true unavailableDetails=true staleBlocked=true`, INSTRUMENTATION_CODE -1, exit 0. Real Media3 decoding, position advance and shutter cleared; exact row focus after Back; no-source details and stale playback block. Date/competition picker open/close and remote focus verified; actual date/league selection against live feeds not exercised. Earlier failures exposed modal focus and asynchronous startup navigation bugs; final rerun passed after fixes.
- Private evidence retained locally under `private/qa/issue48-20261123/` (build-startup.log, emulator-startup.log, earlier failure logs). No private artifacts committed.

## Remaining integration gates
- Live ESPN/SportAPI.ai service availability, real provider streams, selected-day live-feed matrix, and final dedicated event-only playlist versus 24/7 classification must still be validated. Optional competition favorites deferred. Existing event rows remain in Sports; no new event-only playlist classification introduced here.
- Integrate after migration/source identity/UI shell work, then run full regression on the integrated release candidate. Physical Hisense not accessed, production app and personal data untouched. Keep issue open until these gates pass.

## References
IPVIO-Stream pinned f4a0360665db92d303b3cca4c55776b56f060256: SportHub.kt and SportData.kt inspected for date/competition and status organization; implementation independently adapted to existing CINEFIRETV architecture, no upstream code copied.