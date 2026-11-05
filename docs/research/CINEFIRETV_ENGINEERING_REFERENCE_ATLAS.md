# CINEFIRETV Engineering Reference Atlas

**Status:** Research and planning only. No dependency, UI, playback, CI, or release changes are authorized by this document alone.
**Prepared:** 2026-11-03 (America/Phoenix)
**Repository:** https://github.com/murilaiooo/CINEFIRETV
**Target:** Hisense 58U6HF, Fire OS 7 / Android 9 (API 28), with a native Kotlin Android Views/XML interface and Media3/ExoPlayer.
**Companion execution document:** [Final Quality Activation Runbook](CINEFIRETV_FINAL_QUALITY_ACTIVATION_RUNBOOK.md)

## 1. Objective and standard of evidence

The objective is to make CINEFIRETV feel like a premium, dependable TV streaming client. A comparison with Netflix is an aspirational quality bar, not a verified superiority claim. Prioritize predictable remote navigation, fast rendering, readable UI, reliable player behavior, comprehensive catalogs, recoverable errors, and safe in-place updates.

The evaluation of repositories below is a curated engineering recommendation, NOT proof that their code works in this app. Inspect current source, license, maintenance, transitive dependencies, Android 9 compatibility, and behavior on the physical Fire TV before adopting anything.

Evidence hierarchy:
1. Current local working tree, its Git status, actual source, and reproducible test results.
2. Current installed application, package/signature and directly observed physical-TV behavior.
3. Current GitHub branch and issue acceptance contracts.
4. Dated reports and historical observations.
5. Suggested design patterns and outside references.

Never mark tests as passed merely because a third-party project demonstrates a technique. Report PASS, FAIL, BLOCKED, and NOT RUN honestly.

## 2. Current product contract and historical caveats

- The GitHub README, old roadmap, and historical validation records describe an October 24 state. They are not evidence that the November local emulator/TV code is unchanged.
- The developer should compare the Windows working tree with GitHub before pulling, rebasing, or writing over any user changes. Preserve all uncommitted work.
- The newer November 3 GitHub issues supersede obsolete October layout proposals:
  - [#16 Live TV](https://github.com/murilaiooo/CINEFIRETV/issues/16): full-width horizontal channel-category shelves, no normal-screen left sidebar or EPG grid/preview. Preserve EPG data, recording, reminder, catch-up, and provider configuration rather than deleting it.
  - [#17 Movies](https://github.com/murilaiooo/CINEFIRETV/issues/17): VOD films only, full-width genre/category shelves, no hard first-page cap, lazily reachable complete catalog, playable-source honesty.
  - [#18 Series](https://github.com/murilaiooo/CINEFIRETV/issues/18): actual VOD series/episodes, all available seasons, progressive loading, focus restoration, no linear channels masquerading as series.
  - [#15 Classification](https://github.com/murilaiooo/CINEFIRETV/issues/15): separate LIVE channels from VOD at ingestion and search.
- Existing [#2 Navigation](https://github.com/murilaiooo/CINEFIRETV/issues/2), [#7 Release validation](https://github.com/murilaiooo/CINEFIRETV/issues/7), [#6 Subtitles](https://github.com/murilaiooo/CINEFIRETV/issues/6), and [#1 Baseline safety](https://github.com/murilaiooo/CINEFIRETV/issues/1) remain relevant; their older visual details must be reconciled against newer user decisions.
- The user specifically wants Home polished screen by screen, complete D-pad navigation tested throughout the app, and stress tests recording problems before a consolidated correction pass.
- Search and Play are separate actions on a movie/series detail screen: manual source discovery versus immediate best-available-source playback, as required by current user instructions. Auto-switching sources must be bounded and observable.
- Portuguese captions should be searched/selected when the audio is not dubbed in Portuguese; avoid automatic captions when suitable Portuguese dubbing is used. Never render multiple caption layers.
- The old validation report recorded 16/378 failing JVM tests; this is a historical baseline, NOT a current test result.
- Do not make a debug/test build overwrite the signed production installation, clear app data, uninstall, import private backups automatically, or change Fire OS launcher/VPN/router settings.

## 3. Repository shortlist: official Android and production references

| Rank | Repository | What to inspect | Applicability | Decision |
| --- | --- | --- | --- | --- |
| 1 | [android/tv-samples](https://github.com/android/tv-samples) | Leanback Showcase, ClassicsKotlin, ReferenceAppKotlin, JetStream TV focus patterns, accessibility | TV focus, cards, remote semantics, readable design | **P0 STUDY**. Port ideas to Views/XML, not Compose code wholesale. |
| 2 | [android/testing-samples](https://github.com/android/testing-samples) | UiAutomator, Espresso RecyclerView, screenshot capturing, instrumentation patterns | Deterministic remote tests and UI state assertions | **P0 STUDY**. Establish repeatable on-device paths. |
| 3 | [android/performance-samples](https://github.com/android/performance-samples) | Macrobenchmark, startup/scroll tests, JankStats, Baseline Profiles | Quantify perceived speed and dropped frames | **P0 STUDY**. Benchmark actual hardware. |
| 4 | [androidx/media](https://github.com/androidx/media) | Media3 demo apps, player errors, track selection, analytics, buffering and lifecycle | Streaming, subtitles, 4K/HDR/device compatibility | **P0 STUDY**. No blind dependency upgrade. |
| 5 | [android/skills](https://github.com/android/skills) | testing-setup, android-profiler, r8-analyzer, Android CLI/Codex integration | Better coding-agent diagnostic and verification workflows | **P0 EVALUATE**. Install only selected, vetted skills when activation is authorized. |
| 6 | [android/nowinandroid](https://github.com/android/nowinandroid) | Demo data flavor, repository test doubles, UI state, screenshot tests, baseline profile, component catalog | Reliable test fixtures, reproducible UI and evidence | **P0 STUDY**. The reference app uses Compose; retain our Views/XML UI. |
| 7 | [moneytoo/Player](https://github.com/moneytoo/Player) | Media3 playback controls, external/embedded subtitle handling, audio tracks, decoder behavior and format options | Player edge cases and Fire TV playback polish | **P1 STUDY**. License and transitive-dependency review before reuse. |
| 8 | [jellyfin/jellyfin-androidtv](https://github.com/jellyfin/jellyfin-androidtv) | Real production Android/Fire TV client, playback modules, catalogs, language support, settings | Mature TV application architecture and failure handling | **P1 REFERENCE ONLY**. GPL-2.0; no code copying without explicit compatibility review. |
| 9 | [damontecres/Wholphin](https://github.com/damontecres/Wholphin) | D-pad seek controls, player overlays, media information, ExoPlayer/MPV architecture, TV-first browsing | Premium media controls and source/track UX | **P1 REFERENCE ONLY**. GPL-2.0; independently implement concepts. |
| 10 | [yuliskov/SmartTube](https://github.com/yuliskov/SmartTube) | Remote-first video browsing, focus and playback interaction ideas | Qualitative TV usability comparison | **P2 OBSERVE**. Do not copy assets or protected implementation. |

Official reference pages:
- [Android TV navigation](https://developer.android.com/training/tv/get-started/navigation)
- [Media3 ExoPlayer demo](https://developer.android.com/media/media3/exoplayer/demo-application)
- [Android performance overview](https://developer.android.com/topic/performance/measuring-performance)
- [Paging 3 for large catalogs](https://developer.android.com/topic/libraries/architecture/paging/v3-overview)

## 4. Repository shortlist: targeted tooling

| Repository | Why it may help | Evaluation or guardrail |
| --- | --- | --- |
| [takahirom/roborazzi](https://github.com/takahirom/roborazzi) | Screenshot regression testing for Android screens/components; used as reference in Now in Android | Pilot against one XML/View component; canonical baselines must be reproducible on the same rendering environment. |
| [cashapp/paparazzi](https://github.com/cashapp/paparazzi) | Render Android Views and compare screenshots without device/emulator | Compare with Roborazzi using one identical component and build configuration; choose ONE as primary to avoid duplicate infrastructure. |
| [square/leakcanary](https://github.com/square/leakcanary) | Detect retained Activities, adapters, images and player-related references | Debug-only; test on hardware with enough headroom and do not bundle into the production app. |
| [bumptech/glide](https://github.com/bumptech/glide) | Request cancellation, image downsampling, cache and bitmap reuse in RecyclerView | Audit the existing image loader and memory profile before adopting; avoid double memory/disk caches. |
| [ChuckerTeam/chucker](https://github.com/ChuckerTeam/chucker) | Inspect OkHttp requests and server error responses during development | Debug-only/no-op release; redact Authorization/Cookie/URL tokens, request bodies, private playlists and provider credentials. |
| [appium/appium-uiautomator2-driver](https://github.com/appium/appium-uiautomator2-driver) | Black-box testing on emulator and actual Android devices; key events and log retrieval | Optional if AndroidX UiAutomator plus ADB suffice. Use deterministic key sequences and verify state. |
| [ReactiveCircus/android-emulator-runner](https://github.com/ReactiveCircus/android-emulator-runner) | Automated instrumented testing in GitHub Actions | Evaluate cost, API-28 image availability, runtime and CI privacy; not a substitute for physical Fire TV. |
| [detekt/detekt](https://github.com/detekt/detekt) | Kotlin static analysis, complexity and possible defects | Start with a report-only baseline and focus on production bugs, not cosmetic mass rewrites. |
| [kotest/kotest](https://github.com/kotest/kotest) | Data-driven/property tests for parsers, normalization, deduplication and boundary cases | Optional; first assess existing JUnit/MockWebServer tests to avoid another framework for no gain. |

## 5. General engineering reference collections already reviewed

These are reading indexes, not installable production dependencies.

| Source | Selective value | Relevance |
| --- | --- | --- |
| [mtdvio/every-programmer-should-know](https://github.com/mtdvio/every-programmer-should-know) | Debugging mindset, latency/memory principles, production-readiness checklist, architecture/code design, internationalization and false assumptions | Turn broad principles into measurable Android TV acceptance checks. |
| [mtdvio/going-to-production](https://github.com/mtdvio/going-to-production) | Resilience, logging, observability, tests, recovery, backups, licensing | Its original checklists target web/server applications: adapt, do not transplant web-specific tasks. |
| [JStumpp/awesome-android](https://github.com/JStumpp/awesome-android) | Discovery of LeakCanary, Glide, image loaders, testing, logging and performance references | A curated directory includes older libraries; every candidate requires independent maintenance and compatibility checks. |
| [kdeldycke/awesome-falsehood](https://github.com/kdeldycke/awesome-falsehood) | Dates, time zones, Unicode, language and metadata assumptions | EPG time calculations, localized title sorting, subtitles and metadata fallbacks. |
| [android/architecture-samples](https://github.com/android/architecture-samples) | Local/remote repositories, test seams and UI-state ownership | Borrow design principles where existing code suffers; avoid a release-time full architecture rewrite. |

## 6. Decisions on adoption, duplication and platform constraints

1. **Preserve native Views/XML.** The current repo was historically built on Kotlin, RecyclerView, ViewBinding, Room, WorkManager, OkHttp and Media3; verify current dependencies before edits. Do not migrate to Compose just to use Google examples.
2. **Do not install every library.** Tooling is valuable only when it addresses a measured bug or creates durable test coverage. Start with built-in AndroidX and existing dependencies.
3. **Use Media3 as the default engine.** Study MPV/FFmpeg alternatives for incompatible audio/subtitles/codec cases, but assess APK size, ABI, licensing, native crashes, decoder availability and regression risk before embedding a second engine.
4. **Use one screenshot harness.** Roborazzi versus Paparazzi requires a small proof of concept on XML Views. Unit-render screenshots complement, but do not replace, device screenshots and real D-pad tests.
5. **Use existing network and persistence capabilities where possible.** Current historical dependencies include OkHttp, Room, WorkManager and MockWebServer. Prefer targeted test doubles, caching and paging over a new networking/database stack.
6. **Progressively load complete inventories.** User-visible content must have no arbitrary first-20/first-30 limit; paginate or virtualize until the source's actual end, with dedupe and bounded memory.
7. **Maintain physical-device performance discipline.** A Fire OS 7 TV and an emulator behave differently. Decoder counts, HDR, buffering, PSS and navigation latency require real-TV checks.
8. **Treat licensing as a release gate.** The repository is historically derived from Lumora under PolyForm Noncommercial 1.0.0; confirm provenance, copyrights, rebranding/trademark implications, distribution and each dependency's license before publishing. Never claim all derivative code is original or copy GPL-2.0 Jellyfin/Wholphin code into this differently licensed project without review.
9. **Do not expose private provider information.** No account tokens, M3U/Xtream URLs, backup files, TV pairing codes, private screenshot contents, signing keys or network addresses in GitHub/CI/artifacts.
10. **Never infer local state from a dated README.** At activation, reconcile the GitHub state against the actual local code, emulator and TV.

## 7. Specific research-to-implementation mappings

### Remote navigation and UX
- Refer to Android TV Samples and official navigation guidance.
- Centralize a reusable focus strategy only after locating actual failures.
- Test every visible actionable element, edge transitions, modals, asynchronous list population and back-stack restoration.
- Validate short/long labels, high contrast, 10-foot readability, overscan safe margins and smooth focus movement.
- Preserve last focused item and both shelf offsets after Details -> Playback -> Back.

### Offline synthetic catalog and data integrity
- Follow Now in Android's test-double idea, not its Compose UI implementation.
- Synthetic fixtures: empty, 1, 20, 21, 100, 1,000, 10,000 movies/series; 1,600+ Live channels; long translated names; malformed metadata; duplicate IDs; absent artwork; slow page load; provider errors.
- Include LIVE/VOD classification fixtures and multi-provider dedupe.
- Assert every item is reachable through pagination and that no provider-specific page cap or infinite duplication exists.
- Honor source playability; discovery metadata without a stream is not a playable item.

### Visual regression
- Prepare canonical screenshot cases for Home, Live, Movies, Series, Search, Details, Settings, player overlays and dialogs.
- Include focused/unfocused, selected/unselected, loading, empty, error, scrolled, locale and oversized text variants.
- Record baseline only after human verification; compare pixel differences and investigate meaningful changes.
- Keep personal artwork/account data out of stored golden images.

### Playback and subtitles
- Compare Media3 demo, Just Player and player implementations for error classification, track behavior and lifecycle.
- Inspect HLS/DASH/RTSP, timeout, decoder failure, stalls and source retry. Retry only when justified; bound attempts and protect user intent.
- Track language selection and caption renderer ownership. Ensure one visible caption layer, PT-BR preference for non-dubbed audio, and none by default when Portuguese dubbing is suitable.
- Confirm 4K/HDR and audio compatibility on the target device; avoid changing previously tuned buffer settings without reproducible evidence.

### Performance
- Record baseline and after-change startup, render times, frame jank, remote-command response, heap/PSS, bitmap cache, decoder instances, network calls and playback readiness.
- Compare repeated runs in the same device state. Use Macrobenchmark/JankStats/Perfetto where compatible.
- Treat Baseline Profiles and R8 rule tuning as measured optimizations; release and debug builds must be distinguished.

### Security and release
- Inspect user-data export/import and rollback behavior using private test fixtures.
- Verify license attribution, API/JS plugin boundaries, network security configuration and accidental logging.
- Keep CI validation-only until release is separately authorized.
- Require signed in-place upgrade compatibility and proof of unchanged user data.

## 8. Explicitly deferred, unsuitable or risky approaches

- Full Compose migration or broad modularization solely because a sample uses those techniques.
- Replacing the existing player with MPV/VLC without a measured incompatibility.
- Adding multiple image loaders, multiple screenshot frameworks or multiple DI systems.
- Blind upgrades of Kotlin, Gradle, Android Gradle Plugin or Media3 during visual polish.
- Unreviewed GPL-licensed code/assets in the existing noncommercial derivative.
- An always-on background preview decoder, unbounded bitmap caches, heavy blur/animations, or huge eagerly materialized catalogs on a resource-constrained TV.
- Using real customer/provider playlists in public test fixtures, screenshots, logs or CI.
- Publishing or modifying the production installation as part of a research/documentation task.

## 9. Next session: how to activate the research

1. Read [Final Quality Activation Runbook](CINEFIRETV_FINAL_QUALITY_ACTIVATION_RUNBOOK.md).
2. Inspect the actual Windows checkout, uncommitted changes, emulator and installed TV build; never overwrite local modifications.
3. Reconcile current user decisions and issue contracts with the dated design docs.
4. Start with P0 remote navigation and controlled test data; select a screenshot testing PoC.
5. Measure performance and playback only after the functionality baseline is reproducible.
6. Create narrowly scoped branches/changes with evidence; review before merging.
7. Do not claim ready for release without all documented acceptance gates.

## 10. Research provenance and limitations

Links were reviewed during the November 3, 2026 research conversation. Availability, latest releases, supported SDKs and licenses can change: re-check official repositories and documentation at integration time. This document contains recommendations, not installed dependencies or runtime test results. No app source, manifests, Gradle settings, credentials, APKs, TV settings, or production data were modified to create this document.


## November 4 local acceptance evidence

[Experience stabilization](../qa/ISSUE20_EXPERIENCE_STABILIZATION.md) adopted Android framework instrumentation, main-thread View inspection, actual D-pad events, finite deadlines and private emulator captures. No Compose migration, new UI testing dependency or screenshot-library baseline was introduced. Reproduced loading races were corrected only after failing device assertions. Research suggestions remain separate from demonstrated runtime acceptance.
