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
## Configured-provider validation (2026-11-23, Arizona local time)

The emulator clock was three days behind; synchronized to the Windows host and America/Phoenix before real-date tests. Physical device untouched. The debug catalog loaded 4,878 displayed live channels from eight providers. ESPN returned 64 distinct local-day fixtures and SportAPI.ai contributed eight after dedupe (72 total, seven live). Both APIs returned without recorded issues. Actual date selection loaded 137 tomorrow fixtures (104 ESPN, 33 SportAPI.ai), with zero playable matches and zero guide rows. Actual competition selection passed.

Initial debug EPG had zero configured sources and zero programmes. A read-only query of the emulator release database found 15 stored sources and 700 currently airing programmes. Copied only 2,036 programme rows in a two-hour window to the debug database; no provider credentials or release data changes. On refresh, 160 current guide rows were associated to catalog channels, two matches had guide-backed candidates (19 total), and 12 additional Sports guide events appeared.

Real network playback, no synthetic media: before copying the EPG, ESPN 1 FHD (fortv) passed with 107 decoded frames; ESPN 1 HD (fortv) failed with HTTP-status error. After copying the EPG: five distinct match sources sampled, two decoded (ARG ESPN for Washington/Cincinnati, ESPN 4 Brazil 1080p for Sacramento/San Antonio), three did not decode (ESPN, ARG ESPN 2, BR ESPN vip). All five match returns restored the exact row. Three distinct Sky Racing 1 guide sources decoded, and all three exact Back checks passed. Total distinct sampled sources across these two final rounds: 10, six decoded and four failed. Decoder evidence plus listing/guide association is not an independent visual verification of broadcast content. Unavailable match details, date and competition selections passed. Failures were not hidden, removed or declared permanently offline.

Read-only event separation check: the original verified event section contained 78 distinct HTTP URLs. Zero exact URL overlaps with either the debug (7,093 raw LIVE rows) or release (7,465 raw LIVE rows) catalog. Existing PPV/sports group entries are named broadcasters, not dated match rows; do not exclude that whole group. This verifies the supplied event inventory is not mixed into the current permanent lineup, not a guarantee for arbitrary future provider imports.

Reproducible audit: `Issue48RealSportsAudit.kt`, instrumentation mode `issue48real`; private logs `real-both-run.log`, `real-epg-run.log` and filtered logcat. Final result: `REAL_SPORTS matchesAttempted=5 decoded=2 exactBack=5 guideDecoded=3 details=true competition=true date=true`, instrumentation code -1. Added a no-repeat guard for subsequent audits: skip duplicates and sources with recent recorded red health; no further playback rerun requested. Audit-only compilation checked separately. No private URLs or credentials committed.

Updated gate status: configured ESPN/SportAPI.ai live feeds, real decoded provider playback, actual selected date/competition, and current event-list separation verified. Full integrated regression after #41/#42/source identity remains outstanding; generic future event-only import classification still belongs to the shared import/source pipeline. No physical TV access.
