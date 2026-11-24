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
