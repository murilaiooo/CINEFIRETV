# CINEFIRETV QA acceptance matrix

PASS applies only to the exact tested step/build. PARTIAL is not full acceptance.

| ID | Status | Evidence / next action |
| --- | --- | --- |
| ENV-01 emulator | PASS | API 28, emulator-5554, 1920x1080, 320dpi, release 5812. |
| ENV-02 debug candidate | PASS (installation only) | com.lumora.debug updated via same-signer install -r; prior APK retained privately; release unaffected. |
| BUILD-01 debug | PASS (uncached) | assembleDebug --rerun-tasks, 48/48 tasks. |
| UNIT-01 JVM | FAIL (known) | 449 tests, 435 passed, 14 unchanged QuickJS/JNI failures (#12); newly added episodes test passed. |
| CAT-INGEST M3U boundaries | PASS (parser only) | 0 to 10,000 VOD entries plus 1,600 LIVE in mixed fixture. |
| CAT-STREMIO complete responses | PASS (parser only) | 101 initially RED, fixed and GREEN through 10,000, with 2 MiB HTTP guard retained. |
| CAT-STREMIO 40 catalog manifest | PASS (enumeration only) | 16 ceiling caught RED; 40 recognized GREEN (20 movies, 20 series). |
| CAT-STREMIO initial concurrency | PASS (scheduler only) | 24 tasks, peak 2-3, results ordered; end-to-end loading latency NOT RUN. |
| CAT-STREMIO series meta episodes | PASS (parser only) | Old 2,000-video slice reproduced RED at episode 2,001; 0/1/19/20/21/30/31/100/1,000/2,000/2,001/10,000 entries GREEN after removal, 2 MiB transport guard intact. |
| NAV-01 Home | PARTIAL | Live to Home UP LEFT OK; homeHeroPlay focused. |
| NAV-EMPTY first run | PASS (debug) | RED: root focus after DOWN; GREEN: emptyChooseBoth after touch-mode focus fix; emulator-only regression. |
| NAV-02 Details/Player Back | PARTIAL | Release and new debug synthetic: Movies tabFilms -> DOWN first poster -> OK detailPlayButton -> BACK same poster [67,560][281,944]. Actual Player NOT RUN. |
| NAV-03 Rapid OK/Back | NOT RUN | Deterministic extended stress. |
| NAV-04 Async tab changes | NOT RUN | Stale request/focus checks. |
| NAV-05 Background/resume | NOT RUN | Restore usable focus. |
| NAV-SMOKE directional 120 keys | PASS (short smoke only) | 15.4 s, zero command errors. |
| PERF-01 45-60 minute stress | FAIL (instrumentation, no app failure established) | Requested 2,700 s, aborted after 1,103.7 s / 210 focus-validated cycles / 926 keys when Android 9 UIAutomator returned `null root node` 3 times. App PID 9452 and Activity focus survived, manual UI dump subsequently succeeded; debug PSS 88,772–92,365 KiB. A single bounded recovery/retest is pending. |
| PERF-02 graphics | PARTIAL | 873 frames, 90.15% janky in emulator. |
| CAT-01 19/20/21/30/31 UI | NOT RUN | Parser boundary tests passed; screen-level reachability pending. |
| CAT-02 1000/10000 VOD | PARTIAL | 10,000 synthetic movies imported into debug; Movies shows Action (2500) with See All. Last item and end-to-end pagination not yet navigated. |
| CAT-03 1600 LIVE | PARTIAL | Debug UI displayed Sports (800), News (799), Cinema (1); deliberately movie-named LIVE entry remained in TV. Last-channel D-pad reach pending. |
| CAT-04 duplicates/errors | NOT RUN | Dedupe, backpressure, cancellation. |
| ACT-01 Search providers | PARTIAL | Separate 'Procurar fontes' action visible on Movies detail; activation/search NOT RUN. |
| ACT-02 Play automatically | PARTIAL | Separate 'Reproduzir' action visible/focused on detail; playback outcome NOT RUN. |
| PLY-01 PT-BR subtitles | NOT RUN | Non-PT audio, one layer. |
| PLY-02 PT dubbed | NOT RUN | No forced captions. |
| PLY-03 errors/recovery | NOT RUN | Bounded retry/failover. |
| VIS-01 snapshots | PARTIAL | 8 private UI captures (Search image only) and Movies detail; no approved goldens. |
| NAV-SEARCH automation | BLOCKED | Search image captured privately via fallback, but UIAutomator returned 'null root node'; D-pad focus remains unverified. |
| TOOL-01 emulator lab | PASS (capture behavior) | 18 Python tests GREEN, including synthetic-fixture generator and bounded D-pad runner; private snapshots retained. |
| REL-01 backup/restore | BLOCKED | Prior APK inventoried, restore not tested. |
| REL-02 signed release | BLOCKED | Licensing, native tests, signing and TV approval. |

Do not commit raw screenshots, logs, provider URLs or user data.
