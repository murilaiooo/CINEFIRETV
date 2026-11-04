# CINEFIRETV QA acceptance matrix

PASS applies only to the exact tested step/build. PARTIAL is not full acceptance.

| ID | Status | Evidence / next action |
| --- | --- | --- |
| ENV-01 emulator | PASS | API 28, emulator-5554, 1920x1080, 320dpi, release 5812. |
| ENV-02 debug candidate | PASS (installation only) | com.lumora.debug updated via same-signer install -r; prior APK retained privately; release unaffected. |
| BUILD-01 debug | PASS | Original uncached 48/48 build passed; updated error recovery/native loader also compiled and installed on API 28. `:app:assembleDebugAndroidTest` compiled the no-dependency View-focus stress instrumentation in 14s (52 tasks). |
| UNIT-01 JVM | PASS (Linux CI) | Run 41861528658: pinned upstream QuickJS JNI built successfully and the complete `:app:testDebugUnitTest` task passed without skips or exclusions. Windows local JVM remains unconfigured for desktop JNI; prior run had 14 native load failures. |
| CAT-INGEST M3U boundaries | PASS (parser only) | 0 to 10,000 VOD entries plus 1,600 LIVE in mixed fixture. |
| CAT-STREMIO complete responses | PASS (parser only) | 101 initially RED, fixed and GREEN through 10,000, with 2 MiB HTTP guard retained. |
| CAT-STREMIO 40 catalog manifest | PASS (enumeration only) | 16 ceiling caught RED; 40 recognized GREEN (20 movies, 20 series). |
| CAT-STREMIO initial concurrency | PASS (scheduler only) | 24 tasks, peak 2-3, results ordered; end-to-end loading latency NOT RUN. |
| CAT-STREMIO series meta episodes | PASS (parser only) | Old 2,000-video slice reproduced RED at episode 2,001; 0/1/19/20/21/30/31/100/1,000/2,000/2,001/10,000 entries GREEN after removal, 2 MiB transport guard intact. |
| NAV-01 Home | PARTIAL | Live to Home UP LEFT OK; homeHeroPlay focused. |
| NAV-EMPTY first run | PASS (debug) | RED: root focus after DOWN; GREEN: emptyChooseBoth after touch-mode focus fix; emulator-only regression. |
| NAV-02 Details/Player Back | PARTIAL | Debug Android 9: 2 offline movies played, BACK returned to details and second BACK to their movie shelf; failed LIVE terminal dialog Back returned to Live with a focused card. Multiview and real provider Back remain untested. |
| NAV-03 Rapid OK/Back | NOT RUN | Deterministic extended stress. |
| NAV-04 Async tab changes | NOT RUN | Stale request/focus checks. |
| NAV-05 Background/resume | NOT RUN | Restore usable focus. |
| NAV-SMOKE directional 120 keys | PASS (short smoke only) | 15.4 s, zero command errors. |
| PERF-01 45-60 minute stress | PARTIAL (focused route **PASS**) | New Android framework View-focus test **PASS**: **2,700 seconds / 3,748 movie→Details→Back cycles / 16,497 D-pad events**, PSS 132,492–141,853 KiB, 0 recorded focus traps in this route; `INSTRUMENTATION_CODE: -1` and exit 0. Earlier shell UIAutomator attempts failed as collectors after 1,103.7s (`null root node`) and 109.7s (`could not get idle state`), not demonstrated app crashes. Other tabs/Player remain untested under long stress. |
| PERF-02 graphics | PARTIAL | 873 frames, 90.15% janky in emulator. |
| PERF-03 cold start / repeated relaunch | **BLOCKED (intermittent crash)** | Six successful `am start -W` samples measured 1,562–1,594 ms, but sample 7 stalled and the benchmark was aborted; **no accepted p50/p95**. AndroidRuntime recorded two separate `com.lumora.debug` startup crashes (16:59:24 and 17:05:04), `androidx.startup`/WorkManager `NoClassDefFoundError: kotlin.jvm.internal.Intrinsics`. The exact Kotlin class exists in local APK `classes18.dex`, installed APK SHA-256 matched its local build, and `com.lumora.qa` starts normally. Same-APK `adb install -r` (preserving data) restored debug startup on one controlled launch, but the underlying intermittent cause remains unproven. Do not repeat the stress benchmark until triaged; the script now bounds each launch to 15 seconds and aborts on failure. |
| CAT-01 19/20/21/30/31 UI | NOT RUN | Parser boundary tests passed; screen-level reachability pending. |
| CAT-02 1000/10000 VOD | PASS (Search last-item path only) | Debug Movies showed `All movies (10002)`; Search query `QA Movie 10000` displayed 1/1 film result, five DPAD_RIGHT events focused the poster, OK opened its detail page. See All pagination and last-item shelf browsing remain untested. |
| CAT-03 1600 LIVE | PASS (Search last-item path only) | Live shelves Sports (800), News (799), Cinema (1); movie-named LIVE stayed in TV. Search `QA Live Channel 1600` displayed 1/1 LIVE result; five DPAD_RIGHT events focused it, OK started its intentionally invalid stream. Last card through Live shelves not proven. |
| CAT-04 duplicates/errors | NOT RUN | Dedupe, backpressure, cancellation. |
| ACT-01 Search providers | PARTIAL | Separate 'Procurar fontes' action visible on Movies detail; activation/search NOT RUN. |
| ACT-02 Play automatically | PARTIAL | Separate 'Reproduzir' action visible/focused on detail; playback outcome NOT RUN. |
| PLY-01 PT-BR subtitles | PASS (synthetic offline MP4) | Audio-tagged `eng` with embedded `por` mov_text cues displayed exactly one yellow Portuguese caption overlay at timestamp 00:00:03.042 in 1920×1080 emulator screenshot. |
| PLY-02 PT dubbed | PASS (synthetic offline MP4) | Identical 12-s video with `por` AAC and `por` subtitles played at 00:00:03.167 with no automatically forced caption. Both streams verified using ffprobe. Explicit manual subtitle toggle NOT RUN. |
| PLY-03 errors/recovery | PASS (offline synthetic network failure path) | Android 9: four finite `example.invalid` LIVE attempts (5s/15s/30s delays) led to persistent Retry/Back dialog with user-friendly network text and focusable buttons. D-pad Back returned to focused Live grid; D-pad Retry reset the live attempt and generated a new Media3 error. External-player handoff and actual provider failover still NOT RUN. |
| VIS-01 snapshots | PARTIAL | Private 1920x1080 screenshots include English/PT video frames, last movie/detail, LIVE Search focus, terminal network error, return to Live; no approved goldens. [Roborazzi vs Paparazzi evaluated](ISSUE20_SCREENSHOT_TEST_DECISION.md), but no proof-of-concept has run and no dependency was installed. |
| NAV-SEARCH automation | PARTIAL | Search on-screen result focus/OK passed with five D-pad RIGHT presses and screenshots for the last movie and last LIVE channel. Android 9 UIAutomator still returned `null root node` with keyboard active, so accessibility-tree automation remains blocked. |
| TOOL-01 emulator lab | PASS (capture behavior) | 23 Python tests GREEN, including offline MP4 generation, synthetic M3U, finite hierarchy retries and bounded D-pad runner; private snapshots retained. |
| REL-01 backup/restore | PARTIAL (isolated synthetic PASS) | Opt-in `com.lumora.qa` app built/installed separately; production `BackupManager` exported a 1,926-byte synthetic backup, restored 10 settings and 1 fake M3U provider, required confirmation on a duplicate import, and rejected a changed checksum **before** modifying settings. `INSTRUMENTATION_CODE: -1`, exit 0. Repeatability RED→GREEN: accumulated QA settings (16) caught; isolated QA prefs normalized, **two consecutive tests** returned the same 1,926-byte / 10-setting result. Real data, signed app update and full rollback still NOT RUN. [Repro](ISSUE20_BACKUP_RESTORE.md). |
| LINT-01 static Android lint | **BLOCKED (local Java VM crash)** | Two `:app:lintDebug` invocations reached `lintAnalyzeDebug` but the host Temurin 21 JVM crashed natively, once in its C2 compiler thread and again in a GC thread even with a fresh no-daemon process and tiered JIT optimization disabled. No lint report is accepted; private crash logs preserved outside Git. Test on JDK17/compatible toolchain before claiming code quality. |
| REL-02 signed release | BLOCKED | Licensing, native tests, signing and TV approval. |

Do not commit raw screenshots, logs, provider URLs or user data.
