# Issue #20: Windows-local experience stabilization

> **2026-11-06 follow-up:** The 14 QuickJS JNI Windows failures below are historical. All **500 JVM tests now pass locally, 0 skipped**, using the pinned QuickJS desktop DLL. See [current verification](WINDOWS_QUICKJS_JVM_TEST_FIX_2026-11-06.md). The remaining navigation, lint, and device-quality gates are separate.

Date: 2026-11-04 (America/Phoenix). Machine: `DESKTOP-OEAGULM`.
Worktree: `I:\codex\cinefiretv-integration-20261104`.
Branch: `codex/issue20-quality-20261104`, resumed after `b89e18a`.
Verified source/probes committed locally as `5bc7325`; no push.
Device: `emulator-5554`, Android 9/API 28, ranchu, 1920x1080.

All execution is local. No push, GitHub Actions, cloud runner, workflow changes,
release publication, production-data mutation or physical-TV installation.
Raw logs, APK rollback copies and captures remain outside Git under
`I:\codex\CINEFIRETV\private\debug-history`.

## Verified defects and regression evidence

### Live focus: instrumentation error, not a demonstrated shelf defect

The initial row was **Sports, 800 items**, card index 0 (`QA Live Channel 0002`),
with five rendered children. Android focus search resolved RIGHT to channel 0004.
The Activity's window had **no window focus** after OK on the already-selected
Live tab. Source confirms that action intentionally opens a focusable Live /
Multiview / Catch Up popup; the test was inspecting the remembered card behind it.

The probe now detects the popup, closes it with real Back, waits for window focus,
and only then tests the shelf. It also handles singleton shelves using bounded
real DOWN input. **PASS:** 6 keys; 0002 -> 0004 -> 0002; Sports -> News -> Sports;
menu Back verified; `INSTRUMENTATION_CODE: -1`. No production focus routing changed.

### Stale empty message over populated Movies/Series

Opening Series during the asynchronous VOD derive pass rendered real cards while
leaving the earlier "No on-demand series" message on screen. The same message
also covered the See All grid. Captures exposed this beyond the initial navigation
assertions. A new assertion failed with a focused QA Show card and a visible empty
note, before the production fix.

`deriveFilmsSeries()` now updates the empty note when publishing the derived
shelves for the currently visible shelf adapter. It does not switch tabs, request
focus, or replace a grid/overlay. **RED -> GREEN:** Series passed after the fix;
Movies also passed including nonempty grid and Back. Before/after captures were
inspected. Actual empty/first-run configurations are separate coverage.

### Search query completed before VOD catalog arrival

A Search opened immediately after startup returned no result for a known local
MP4. Bounded diagnostics showed the exact query, filter ALL, **10,002 films** and
**zero results**, even 15 seconds later. Both fixture files and cached URLs matched.
The search ran before the asynchronous catalog was populated and was never rerun.

A lifecycle-scoped callback now refreshes the visible query after catalog publication,
reusing the existing debounce/run-id guard. Query text and selected filter are retained;
the callback is released when Search closes. The regression now finds the local
fixture during startup and opens Details using real D-pad/OK: **PASS, 9 keys**.
This does not assert remote provider search reliability.

### Home focus stolen by asynchronous first paint

The early-entry regression repeatedly failed after DOWN from the top Home tab.
A bounded focus trace showed DOWN focusing hero Play, followed 43 ms later by
`classifyAndShowLiveFirst -> selectHome -> updateTabStyles` unconditionally
requesting focus on the Home tab. Native ADB input exposed the same asynchronous
competition; this was a production race, unlike the Live popup test error.

Catalog-driven Home refreshes now use `selectHome(takeFocus = false)`. Explicit
user tab selection retains the default focus behavior. The same early-entry
regression now passes without delaying input beyond catalog completion: **7 keys**,
next visible action and LEFT restoration, vertical movement, root Back finishing
the Activity. Temporary stack/focus tracing was removed before the final build.

### Captions covered by visible player controls

A paused synthetic clip exposed captions underneath transport controls. The new
regression failed with caption viewport bottom 1080 and controls top 528. The
subtitle drawing viewport now reserves the controls panel's measured screen area
while controls are visible and returns to full height when they hide. Saved
subtitle style/position, cues and decoder behavior are preserved. The layout
listener is released with the Activity.

**RED -> GREEN:** 13 real keys, one active cue, caption viewport above controls,
full viewport restored after auto-hide. Final private screenshots were inspected
in both states. Font-scale, portrait/car layouts and physical TV remain NOT RUN.

## Bounded screen probes

PASS below applies only to the listed route. Complete all-state/device acceptance
remains PARTIAL; a probe PASS does not certify an entire screen.

| Surface | Status | Exact evidence |
| --- | --- | --- |
| Home | PARTIAL | Final early-entry regression PASS, 7 keys: next visible hero action/LEFT restoration, vertical movement and root Back finishes Activity. Earlier 3/3 six-key runs are historical. Details intentionally hidden on some LIVE heroes. Full shelves/empty coverage remains open. |
| Live TV | PARTIAL | Corrected 6-key probe PASS: popup Back, RIGHT/LEFT exact card and DOWN/UP shelf restoration; Sports 800 / News 799. |
| Movies | PARTIAL | Final 18-key probe PASS: two-card Continue Watching shelf, horizontal traversal, Details OK/Back exact card, adjacent shelf and See All two-item grid/Back. Earlier 102-key/30-card Newest traversal also passed; saved playback history explains the final first shelf. |
| Series | PARTIAL | 17-key probe PASS: two grouped shows, 20 episode rows in the first show, five DOWN moves in Details, exact card restoration, See All two-item grid/Back. |
| Search | PARTIAL | 27-key probe PASS: on-screen keyboard OK, no-result query, QA Movie 10000, Details/Back query restoration, Search Back. Separate early-query regression PASS after fix. |
| Settings | PARTIAL | Final 58-key probe PASS: 14 selected sections and 14 actual entries into content outside the navigation rail; LEFT returns to rail and Back restores browsing. No settings values changed. |
| Secondary | PARTIAL | Sports basic OK/directional/Back probe PASS (6 keys). Downloads and Discover are hidden by the synthetic configuration, not tested or forced visible. Account/provider editors, Multiview and other modal flows remain open. |
| Player | PARTIAL | Final 42-key probe PASS: saved-position Start Over via real D-pad, English automatic Portuguese captions, Portuguese-dub no forced captions, manual subtitle opt-in with one active cue, remote pause, Player -> Details Back and terminal invalid-LIVE error -> Back recovery. |
| Background/resume | PARTIAL | Isolated probe PASS: three system-Home/resume cycles returned to QA Movie 00006 at the same card index; final PSS 132,367 / 132,539 / 132,691 KiB. Four rapid Series/Movies switches retained final Movies content and no stale empty note. This short sample does not prove absence of leaks. Earlier HOME injection failure and overlapping-run invalidation are excluded. |
| First-run/empty | PASS (isolated route) | Fresh disposable com.lumora.qa only: 9 keys, Provider/Public/Both focus, Provider OK and Settings Back; no public-source action activated. |
| Backup/restore | PASS (isolated synthetic route) | Rebuilt QA app, two identical 1,928-byte exports, 10 settings / 1 synthetic provider restored; duplicate confirmation and checksum tamper rejection retained. No production restore claim. |

## Local execution infrastructure

`Issue20ExperienceAudit` extends the existing Android framework View-focus runner;
no UI test dependency was added. It sends actual D-pad/OK/Back keys, reads Views on
the main thread, uses finite per-state deadlines, validates synthetic media URLs
before playback and saves private device screenshots. Search text uses supported
hardware-keyboard events; result traversal and activation use D-pad. Reported key
counts include explicit navigation/control keys, excluding generated query characters.

`tools/qa_issue20_navigation.ps1` runs selectable screen probes against only
`com.lumora.debug` on emulator-5554/ranchu/API 28. It checks the host exit, exactly
one PASS result and `INSTRUMENTATION_CODE: -1`; ADB exit 0 alone is insufficient.
A named local mutex refuses overlapping suite executions. It bounds each process and stops the synthetic debug process on timeout. Evidence
paths are restricted to the private backup directory outside Git.

Builds use the existing isolated Temurin 17.0.21, Gradle 8.12/AGP 8.10.1 and
Kotlin in-process. No global Java changes or new dependencies.

## Release assessment

**NO-GO.** Remaining gates include the historical ART/WorkManager class-resolution
incident, full native Windows JVM execution, genuine lint/security findings,
complete screen states and large-catalog end traversal, authoritative licensing
and notices, signed upgrade/rollback continuity and explicitly authorized physical
Fire OS 7 acceptance. The bounded passing routes do not remove those gates.

The original failing ART installation was replaced in an earlier session; its
state cannot now be compared. Do not call it fixed or repeatedly reinstall to
make launch samples pass. Preserve the installed state and collect diagnostics
first if it returns.
## TLS validation regression

A new instrumented probe uses a public self-signed synthetic certificate and a
local SSLSession. It performs **zero network requests**. The fixture private key
is kept outside Git; the committed PEM is only the public test certificate, not
an application signing key or user credential.

Before the fix, all four inspected clients accepted both an unrelated hostname
and the untrusted certificate: DoH, the legacy shared scraper client, AniWorld
fallback and SerienStream fallback. The runner correctly rejected ADB exit 0 /
instrumentation code 0. These eight failures establish the unsafe policy directly.

The permissive trust managers/hostname verifiers were removed from DoH and the
three provider-specific fallback factories (including AnimeWorld). The shared
legacy `trustAll` property now aliases the normal validating client, preserving
its call sites and the existing older-Android ISRG compatibility path. Provider
settings, cookies, headers and timeouts were not replaced. Invalid certificates
now fail through existing error paths instead of bypassing authentication.

**GREEN:** all four clients reject the unrelated hostname and untrusted certificate.
Full lint/JVM results are recorded in the final gates
below. Valid real-provider connectivity is NOT RUN; this probe checks validation
policy and does not contact a provider or external test server. Legacy TLS protocol
allowances, cleartext-provider requirements and broader security review remain
separate findings; this change does not establish a complete security audit.
## Full Windows JVM execution

The complete local `:app:testDebugUnitTest` ran without test filters/exclusions:
**450 tests, 436 passed, 14 failed, 0 errors, 0 skipped**, across 59 XML reports.
All 14 failures are `JsPluginEngineTest` initialization failures. The earliest
cause is `UnsatisfiedLinkError: Expecting an absolute path of the library:`:
Gradle passes an empty `test.quickjs.so` and the test initializer calls `System.load`.
The native plugin assertions did not execute successfully. This is FAIL, not PASS
or a substituted Linux/cloud result. The cached JNI libraries are Android ELF
ABIs; no Windows desktop QuickJS DLL or native C++ build toolchain was configured.
A Windows JNI build/integration remains necessary; do not point Windows at an
Android `.so`, skip the tests or manufacture a green result.

This JVM initializer failure is separate from the historical Android
ART/WorkManager `kotlin.jvm.internal.Intrinsics` incident.

## Final candidate evidence

The final debug APK includes all five production correction groups above. Twelve
probes passed across the two private runs `issue20-verified-candidate-suite` and
`issue20-verified-candidate-remaining`, totaling **214 explicit navigation/control
keys**. Each accepted result has host success, one PASS summary and instrumentation
code -1. The first run stopped at a normal saved-position Resume dialog. The
harness was corrected to choose Start Over using actual D-pad, then only the
remaining probes were run. The earlier failure is retained in its raw log.

| Mode | Status | Explicit keys |
| --- | --- | --- |
| Home | PASS | 7 |
| Live | PASS | 6 |
| Movies | PASS | 18 |
| Series | PASS | 17 |
| Search | PASS | 27 |
| Early Search | PASS | 9 |
| Playback | PASS | 42 |
| Lifecycle | PASS | 11 |
| Settings | PASS | 58 |
| Secondary configured route | PASS | 6 |
| TLS validation | PASS | 0; four clients, zero requests |
| Caption viewport | PASS | 13 |

The secondary result does not count hidden Downloads/Discover as tested. Final
caption/control and terminal-error-dialog captures were visually inspected.
Short lifecycle PSS growth is documented, not interpreted as proof of no leak.

After the final source changes, **5/5 cold starts PASS**: p50 1,579 ms, p95
1,621 ms, mean 1,588 ms, range 1,562-1,621 ms. This does not establish the cause
of the historical ART failure. The previous 45-minute stress was not repeated.

Debug and AndroidTest incremental builds passed locally. The isolated QA build,
first-run and backup probes preceded the final TLS/Home/caption edits; they verify
the unchanged first-run/backup paths, not a QA build of the final source snapshot.
The installed and locally built debug APK SHA-256 matched:
`6284ecfdea5cc3fad223bdeafbeb0c565ddb06f58f07eb016843de61e207e23e`.
The final local full `:app:lintDebug` completed in 2m49s: **FAIL, 854 errors /
600 warnings**. `:app:verifyCinefiretvIdentity` completed successfully in the same
invocation before lint failed. No baseline, detector disabling or broad suppression
was introduced. Local logs: `issue20-final-candidate-lint.log`,
`issue20-final-cold-start.log`, `issue20-home-async-fix-build.log` (2m24s PASS),
`issue20-resume-aware-probe-build.log` (24s PASS), all outside Git.

| Remaining lint error category | Count | Triage |
| --- | --- | --- |
| MissingTranslation | 563 | Localization completeness; do not fabricate translated strings. |
| UnsafeOptInUsageError | 215 | Experimental Media3 API integration requires source-level review and explicit compatibility decisions. |
| UseAppTint | 68 | AppCompat tint compatibility and actual themed behavior require review. |
| DiffUtilEquals | 3 | Kotlin Map/List equality in PosterGridAdapter; warning text alone does not prove broken item comparison. Regression before changing comparison semantics. |
| MissingQuantity | 2 | Locale plural forms require correct translations, not copied placeholder strings. |
| WrongConstant | 2 | Car focus direction and Media3 LibraryResult annotations/constants require targeted contract review; car runtime NOT RUN. |
| AppCompatCustomView | 1 | RoundedImageView base-class/tint compatibility requires targeted UI regression. |

`NewApi`, `TrustAllX509TrustManager` and `BadHostnameVerifier` each have **zero**
findings. This does not mean all compatibility/security issues are resolved.
Warnings still include seven StaticFieldLeak, three SetJavaScriptEnabled, five
InlinedApi and one CustomX509TrustManager. The remaining custom manager delegates
to platform/bundled-ISRG validators; the API-25 branch was not exercised on API 28.
The exact-alarm MissingPermission warning has an API-31 canScheduleExactAlarms
check and an inexact fallback in source; API-31 permission transitions remain
NOT RUN. These findings stay visible rather than being treated as proven crashes
or silently suppressed. The 34-coordinate [local notice inventory](ISSUE20_DEPENDENCY_NOTICE_INVENTORY.md)
is PARTIAL and does not resolve upstream/redistribution rights.

## Remaining concrete acceptance work

- Full shelf/grid end traversal for 10,000 films / 1,600 LIVE channels and every
  synthetic boundary; current last-film reachability is the Search path.
- Downloads/Discover require an explicitly configured synthetic fixture before
  their hidden destinations can be exercised. Multiview, provider editors,
  external-player handoff and account/plugin modal flows remain NOT RUN here.
- Per-section empty/loading/error states, font scale and additional device classes
  remain incomplete. First-run QA coverage is not all possible empty states.
- Original ART incident remains unroot-caused; preserve a future failing install.
- Complete Windows JNI/JVM, remaining lint/compatibility/security findings,
  authoritative license/third-party notices and signed upgrade/rollback continuity.
- Physical Hisense/Fire OS installation and signed publication remain blocked
  pending the user's explicit authorization; licensing provenance needs authoritative
  rights confirmation. No merge or issue closure is authorized by these probe results.