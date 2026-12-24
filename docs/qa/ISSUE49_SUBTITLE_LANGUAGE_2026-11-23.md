# Issue #49: Portuguese subtitle language classification

Scope: one independent, low-risk correction on baseline daab525. No storage schema, player lifecycle, UI shell, provider data or signing changes. Issues #41 and #42 and their draft PRs are untouched. This is not acceptance of the entire #49 work package.

## Defects reproduced

Explicit English/Spanish language codes with conflicting Portuguese labels could be ranked as Portuguese. Brazilian regional variants such as por-BR, pt-Latn-BR and label-only Portuguese (Brazil) were not consistently ranked as Brazilian; an explicit pt-PT tag could be overridden by a Brazilian display label.

The existing shared classifier in PortugueseSubtitleLanguage.kt is used by embedded/sidecar selection and online subtitle search. The fix gives structured language and region precedence, recognizes Portuguese aliases and Brazilian regions, and allows display-label refinement for generic/undefined tags. The selected-audio rule and manual selection pathways are not rewritten.

## Provenance

- Existing CINEFIRETV classifier, PlayerManager.kt, PlayerTrackController.kt and MainActivitySubs.kt at [daab525](https://github.com/murilaiooo/CINEFIRETV/tree/daab52538b341393565f24046deb43677c6606e0): independently amend existing code; no upstream code imported.
- [NuvioTV PlayerOverlayScaffold.kt](https://github.com/NuvioMedia/NuvioTV/blob/dc89d4bec800a4b25c92ed4f2e68f08b0ea8447f/app/src/main/java/com/nuvio/tv/ui/screens/player/PlayerOverlayScaffold.kt), GPLv3: inspected overlay reference; no overlay changes in this slice.
- [IPVIO PlayerScreen.kt](https://github.com/Emrodev/IPVIO-Stream/blob/f4a0360665db92d303b3cca4c55776b56f060256/app/src/main/java/com/ipvio/stream/PlayerScreen.kt), GPLv3: inspected language preferences and foreign-audio subtitle policy. Existing CINEFIRETV behavior remains authoritative; no copying.

## Test ledger (PLY-003, partial)

- RED: baseline daab525 plus the two new JUnit methods; targeted Gradle test on Windows/JDK 21, 9 tests, 2 failed, 0 errors, 0 skipped. Both new methods failed for the intended defects. Private evidence: private/qa/issue49-20261123/red.log and red.xml.
- Emulator API 28 synthetic embedded/external playback, manual track changes, formats, D-pad controls and episode return: NOT RUN in this slice. The emulator was not running. Physical TV untouched; no APK installed.
- Full issue remains open, including runtime caption/audio tests, unsupported tracks, manual choice persistence, control focus and series continuity.
- GREEN (isolated JVM): compiled the exact two modified Kotlin files with the cached Gradle Kotlin compiler and ran JUnit 4.13.2. All 9 tests passed, including both red cases; private/qa/issue49-20261123/isolated-green.log. Full Gradle suite is a separate gate.

## Second slice: supported tracks and manual-choice precedence

- Shared Media3 selector checks support per individual subtitle track, not just group support. Initial and late discovery use the same selector and set the actual override. Unsupported subtitle choices are omitted from the picker; stale or invalid IDs cannot re-enable captions.
- Manual Off/track selection/search invalidates the automatic lookup generation and cancels both Portuguese and forced one-shot listeners. Old callbacks cannot act after replacement; Portuguese audio suppression cancels pending subtitle selection.
- PASS: 11/11 isolated language-policy tests, including unsupported Portuguese and forced/SDH preference. PASS: full offline Gradle :app:testDebugUnitTest, 569 tests, 0 failures/errors/skipped. Evidence: private/qa/issue49-tracks-20261123/gradle.log and isolated.log. API28 playback and manual selection race tests remain NOT RUN. Same-source retry and episode persistence are a separate slice. No TV access.

## Third slice: explicit subtitle Off across verified same-content retries

- Session-only policy keeps manual Off across direct replay, retry, known movie-version/failover/quality switches and matched series episode alternatives. New content and player exit reset to normal defaults. Explicit supported track selection or successful manual sidecar application clears Off. Forced and automatic caption selection respect Off. Provider-specific manual track remapping and alternate found-source flows are not covered by this slice; sidecar files are not transferred between different copies with unknown timing.
- PASS: full offline Gradle :app:testDebugUnitTest, 572 tests, zero failures/errors/skips, including 3 new policy tests. Evidence: private/qa/issue49-session-20261123/gradle.log. Emulator runtime and physical TV NOT RUN. No APK installation or personal data changes.

## Final implementation and issue-specific acceptance (2026-11-23)

- Manual subtitle intent now remaps supported tracks by explicit language and label across same-title retries and source switches; absent tracks stay off rather than selecting an unrelated language. New titles reset intent. Audio changes re-evaluate automatic Portuguese captions without overriding manual choices. Generation guards prevent stale subtitle downloads and sync tasks from attaching to another title.
- Individual supported audio/video/text tracks only, native Media3 overrides, HLS fixed/automatic quality, existing bounded fallback and provider health indicators. Subtitle sync shifts SRT/WebVTT cue timestamps only, retains dialogue, and refuses unsupported retiming; ASS/SSA MIME mapping is corrected.
- Remote activity renews the 12-second control timeout, with no automatic hiding while paused or modal focus is active. Auto-next preference defaults on; manual Next remains available when off. Countdown can advance after playback ends; episode focus restores on normal Back and real playback error.
- PASS: full offline Gradle :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest; 577 JVM tests, 0 failures/errors/skips. Evidence: private/qa/issue49-final-20261123/build-acceptance.log and Gradle XML results. Debug app SHA256: 0C02B30CDDA4F9C900C9B032965F2BA93A036BA6973847943DBEFA3A1553BF63. Final instrumentation APK SHA256: BF9C424E9347D46D985E678320E26FB194ECAD77A2DC3FF669BCA7DC46356AE8.
- PASS: isolated Android 9 API28 emulator-5554, com.lumora.debug, real Media3 decoded synthetic MKV/HLS, embedded SRT and external WebVTT. Final instrumentation summary: syntheticDecoded=true autoPortuguese=true audioSwap=true externalVtt=true alternateLanguage=true missingLanguage=true retryOff=true dubOff=true remoteControls=true scrollNoOverlap=true idleHide=true pickerBack=true errorDialogBack=true qualitySwap=true healthGreen=true healthDots3=true episodeNextToggle=true autoplayAdvance=true exactEpisodeBack=true actualErrorBack=true. Instrumentation code -1, 43.86 seconds including build/install wrapper. Evidence: emulator-acceptance-isolated.log and acceptance-stages.log in the private QA directory. Fixture generator: tools/qa_issue49_fixture.ps1 (PowerShell syntax verified; equivalent FFmpeg fixture generation executed). Probe: Issue49SubtitlePlaybackAudit.kt. Earlier expanded run failed at direct offscreen row lookup; another repeat timed out with persisted fixture progress. Final probe uses D-pad to move to the row and unique synthetic identities per run; no app data was cleared.
- PARTIAL: real third-party source fallback and provider-specific subtitle downloads were not exercised against live services; controlled synthetic alternate copies, unavailable manual language, real invalid-media error and existing bounded retry paths covered. Full integrated regression after #41/#42 and player/session changes remains pending. Physical Hisense and release signing/installation NOT RUN; no physical TV access or production data modifications. Do not close the issue or merge before dependency integration and the applicable final gates.
