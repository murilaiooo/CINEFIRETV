# CINEFIRETV: Android 9 public-release QA and readiness (2026-11-07)

## Scope and safety
- Target: Windows workspace `I:\codex\CINEFIRETV`; `main` branch; Android 9/API 28 `emulator-5554` (ranchu). All ADB operations explicitly selected this emulator. **No physical Hisense Fire TV access**.
- User's imported Cinejoy movies and series, IPTV configuration, plugins and hidden channels remain local. Do not publish source URLs, account values, backups, screenshots containing private data, signed APKs or keys.
- The tests run in the debug app `com.lumora.debug`; instrumentation tests are sandbox/device-restricted. Installing an APK with `adb install -r` does not deliberately clear app data, but playback tests can update playback history and source-health status.

## Evidenced results

| Area | Test or evidence | Result |
| --- | --- | --- |
| Navigation through many shows | `seriesmasslive` | **PASS**: 576 D-pad keys, 24 shows, 72 inspected seasons, 944 episode cards (943 matched configured imported sources), 7 screenshots, no wrong show/season/episode observed |
| Actual film/series playback | `realplaybackstress` | Earlier isolated run **PASS 50/50** after first transport correction. **Latest uninterrupted-session run FAILED 46/50** on remote MEDIA_PAUSE in four episodes after prolonged Search/Multiview/Series activity; all 50 played decoded video and matched titles, 129 media actions. The earlier green result **does not override the latest reproducible regression**. Latest new key-dispatch patch is not yet verified. See [paused handoff](CINEFIRETV_QA_PAUSED_HANDOFF_2026-11-07.md). |
| Real deep-episode selection | `seriesrowplayback` | **PASS**: The Mentalist S2E1, The 100 S7E1, Breaking Bad S3E5; real episode row -> source identity -> video progression |
| Live TV original sample | `realliveplayback` | **FAIL in old sampling strategy**: 2/8 streams confirmed; 5 shelf-holder timeouts. Does not establish dead channels. No channels hidden. |
| Live TV expanded source selection | `liveworking` | **PASS: 30/35** distinct real channel cards rendered decoded frames across Sports, News, Music and Cinema; **29/35 with visibly non-black captures**, one rendered-video capture inconclusive, five streams unconfirmed in 14s. 0 tile/shelf focus timeouts, 226s. See [verified Live channels](CINEFIRETV_WORKING_LIVE_CHANNELS_2026-11-07.md). |
| Two-pane real Multiview playback | `knownmultiview` | **PASS bounded scenario after UI change, including uninterrupted run**: CazeTV + Red Bull TV BR decoded concurrently; replacing second pane via the **main categorized Live TV browser** with AgroMais preserved first and both resumed. 50-action full stress and accessibility/Impeccable polish still OPEN. |
| Player overlay, subtitles and quality | `playercontrols` | **PASS** after focus fix: 18 commands; pause 5.3 s with controls visible, subtitles selected and disabled with D-pad, quality picker and Back, Back to browse |
| Multiple audio tracks and versions | `playertracks` | **PASS**: 2 AAC tracks switched both ways, physical D-pad navigation, local video version switch with 65 ms saved-timeline difference |
| Player focus stress | `playerstress` | **PASS**: 189 commands, 160 left/right cycles, 10 picker open/back cycles, no focus trap; sample PSS 159597 -> 172039 KB (does not establish leak-free behavior) |
| Native Home/Live/Movies/Series header | `topheader` | **PASS**: seven buttons, consistent geometry and route, six screenshots |
| Search | `unifiedsearch`, `searchreturn`, `paramountadjacent`, `searchwatchreturn` | **PASS**: original search 3 queries; uninterrupted 100/100 film detail-and-Back cycles (301 remote keys); 16/16 Paramount adjacent TV channel swaps (32 real clicks, 16 decoded streams) with focus restored correctly; separate 9/9 mixed Search/Play/Back earlier. **Combined mixed-mode test failed after 3/9 due a recycled RecyclerView holder in test harness**; harness updated but combined rerun incomplete due pause. |
| Source dots | `versiondots`, `sourcehealth` | **PASS**: green rendered on Cinejoy source after actual playback, yellow not-yet-verified, red on failure, per-source isolation and expiry; source-health test restores temporary preference edits |
| Native Home lifecycle | `nativelifecycle` | **PASS**: native Home/Movies/Series D-pad routing, Back to Home, three Android launcher Home/resume cycles with visible focus and stable sampled PSS (149625/149841/149517 KiB). |
| Secondary navigation Back | `secondary` | **PASS after correction**: secondary Sports route, D-pad and Back with visible focus, 6 commands; legacy hidden tab focus error no longer reproduced in this bounded test. |

## Historical QA caveat

The old `home`, `live` and `lifecycle` instrumentation modes still assert that the **legacy** `homeContent`, `liveShelves`, and synthetic `filmsContent` data are visible on TV. The current TV implementation uses `CatalogBrowserView` and a shared native top header. Those tests failed against the new architecture and cannot establish defects in the new UI without a corresponding native test. Keep the failures visible; do not convert them to passes by suppressing assertions. New `topheader` and `nativelifecycle` tests cover the native routes.

## Defects addressed in this session
1. `MainActivity.kt`: a VOD RIGHT press in an already-visible player overlay with focus stuck on an invisible browse TextView previously skipped focus recovery and sought forward repeatedly. Now the bar regains focus before directional navigation in that state.
2. `MainActivityEpg.kt`: the first focus request can race the player's initial layout. Added a guarded post-layout retry that does not steal valid player/dialog focus.
3. `MainActivity.kt` `goHomeFromBack()`: native TV Back must not redirect focus to the now-hidden legacy `tabHome`. Native catalog owns focus restoration; legacy fallback now checks `isShown`.
4. `MainActivity.kt`: central media-key dispatch initially passed isolated playback 50/50, **but prolonged uninterrupted QA reproduced four ignored PAUSE commands (46/50)**. A new fix removes the transient window-focus gate and applies idempotent MEDIA_PLAY/MEDIA_PAUSE on KEY_UP when needed. **NOT TESTED YET**; do not mark pause reliable before an uninterrupted replay.
5. `PlayerManager.kt`: defers relative seek briefly while HLS timeline is temporarily unseekable, bounded to 4.5 seconds and invalidated on media change, explicit scrub, stop and release.
6. Tests updated to use the actual native TV header, to exercise local QA playback fixtures directly where no synthetic catalog is present, and to capture failure state diagnostics. No provider/plugin/TV data migration was performed.

## Visual/Impeccable audit
- Inspected emulator screenshots of native Home, Live TV shelves, Settings (including scrolling to all 14 sections), a real playing film/episode with overlay, and the Versions popup. Checked Midnight Sapphire palette, focus contour, typography, section navigation, consistent header, track control availability.
- Impeccable `context` read `PRODUCT.md` and `DESIGN.md`. The `detect` CLI scan of native `activity_main.xml` reported regex-only support; it **cannot prove** Android runtime focus, text contrast or accessibility. UI assertions and screenshots therefore provide the primary evidence.
- Native player/QA screenshots are in the gitignored local `private\` folder and debug app private external files, **not** committed.

## Newly reported release-blocking UX regressions (partially corrected)
- **Search -> playback -> Back -> Search focus:** Paramount-specific adjacent-tile defect reproduced, corrected with stable-result identity and async RecyclerView focus restoration; **16/16 switch loops passed** in one uninterrupted run. Also 100/100 Search -> Details -> Back. The cross-type full watch sequence and post-stress repeated Search were interrupted/inconclusive, so **do not mark exhaustive QA complete**.
- **Multiview replacement:** replaced the inferior flat picker with the same categorized main Live TV browser for Add and Change, including correct selected-pane retention. **PASS** two-panel playback and replacement after previous stress; 50-action soak and Impeccable final visual QA still OPEN.
- Detailed reproducible steps and acceptance criteria: [Search and Multiview release backlog](CINEFIRETV_SEARCH_MULTIVIEW_RELEASE_BACKLOG_2026-11-07.md). Existing playback and Live QA continue first; do not mark either as complete merely because it is on the list.

## Incomplete release requirements / blockers
- **Live TV coverage:** expanded real UI selection found 30/35 channels with decoded video (29 visibly non-black); five not confirmed within 14s and one screenshot inconclusive. Prior first-item-per-category test had 2/8 and recycler-view timeouts; treat that as a sampling limitation, not evidence all sources fail. More provider/category, extended reliability and multiview stress remain outstanding. Keep all user hidden-channel settings untouched.
- **Distribution rights:** `docs/SECURITY_AND_PROVENANCE.md` documents PolyForm Noncommercial origin and no confirmed derivative/public distribution clearance; root `LICENSE` is 2 bytes. Obtain rights-holder authorization and a proper license before any public distribution; do not infer rights from the project's working build.
- **Source/content rights:** users must configure sources they have rights to access; this engineering test does not validate rights to every imported channel or title.
- **Upstream key exposure:** the provenance file notes an upstream Google-API-key-shaped literal in source. Audit it before public source distribution. Runtime-configured external API credentials embedded via `BuildConfig` are extractable from an APK.
- **Hardware:** Fire OS physical TV not tested because the user forbids touching it. Emulator performance, DRM behavior and remote fidelity cannot establish physical-device compatibility.
- **Distribution gates:** local minified release build/signing, lint, regression on final code and current QA failures must be resolved before marking the app ready. Public release publishing is not authorized by a passing debug build alone.

## Final release verdict
**QA PAUSED BY USER at ~19:36 Arizona 2026-11-07; emulator stopped to cool PC. NOT YET APPROVED for public distribution.** Full single-session handoff: [CINEFIRETV_QA_PAUSED_HANDOFF_2026-11-07.md](CINEFIRETV_QA_PAUSED_HANDOFF_2026-11-07.md). The latest 46/50 player test supersedes a separate 50/50 pass. The new media-key fix must compile and pass repeat long-session QA. Preserve exact failures, data and evidence; never touch the physical TV without permission.

## Private evidence
Logs are under `I:\codex\CINEFIRETV\private\qa-final-*.log`, `private\qa-final-runs-20261107.tsv`, `private\qa-focusfix-*.log`; screenshots under `private\`. Keep all of these private.
