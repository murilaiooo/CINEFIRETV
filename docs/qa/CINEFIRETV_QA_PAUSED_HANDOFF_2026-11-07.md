# CINEFIRETV QA pause, evidence and handoff
**Local time:** Saturday, 2026-11-07 ~19:36 Arizona. **Status: PAUSED BY USER.** Emulator closed to cool PC. **Physical Hisense TV was not accessed or changed.**

## What was preserved
- Android 9 `emulator-5554` user data / AVD persists on the PC. A graceful emulator exit was requested after stopping the current instrumentation. Do not wipe or uninstall the app.
- Current code modifications, untracked instrumentation tests, QA docs, local evidence, user/provider backup under `private/current/backups/CINEFIRETV_BACKUP_COMPLETO_PC_2026-11-07.zip`, and `private/current/tv-data-backup-after-20261106.json`.
- Full logcat of the interrupted uninterrupted-process QA run at `private/qa-uninterrupted-PAUSED-20261107-193533-logcat.txt` (timestamped file); screen capture at `private/qa-paused-20261107-193533.png`. These are private, not to be pushed.
- **Never include user provider URLs, keys, backup JSON, private screenshots or logs in a public repository.**

## One uninterrupted Android 9 session (PID 11844)
A single instrumented Android process was used for the following phases **without resetting user data or relaunching between phases**. Captures and private logs are the evidence, not claims of unobserved success.

| Phase | Evidence / verdict |
|---|---|
| Search Paramount, switch adjacent Live TV results | **PASS 16/16 loops** (32 real result clicks, 16 video-decoding checks, 12 directional RIGHT presses). Four Paramount results; returning from player focused the exact tile, so RIGHT opened adjacent source, not stale previous content. Same PID. |
| Search -> actual film/episode/Live playback -> Back | **INCONCLUSIVE in combined session**: 3/9 cases passed before test harness threw NPE when a RecyclerView holder was recycled asynchronously. Nine of nine had passed in a separate earlier run. Test code updated to avoid `!!` and re-check identity, but revised combined run remains untested. |
| Search -> Details -> Back | **PASS 100/100 loops**, 301 D-pad/OK/Back remote commands, 10 distinct movie queries, same query restored and visible focus. Same PID. |
| Two-pane Live TV Multiview, change one channel | **PASS**: CazeTV + Red Bull TV BR decoded simultaneously, second pane changed using the *real Live catalog* to AgroMais, first pane unchanged, both streams resumed. The new chooser matches main Live navigation. 50-action multiview durability/visual polish still outstanding. |
| Continuous series navigation | **PASS** 24 shows, 72 seasons, 944 episode cards, 943 imported IDs matched, 576 remote commands, no mismatched show/season/episode in tested rows. |
| 50 actual films/episodes and remote transport keys | **FAIL 46/50**: all 50 selected and decoded video, 129 remote actions; 4 intermittent `MEDIA_PAUSE` failures despite window and player visible: The Last Kingdom S1E1, You S1E1, Game of Thrones S1E1, The Walking Dead S1E1. No wrong-content selection detected. This is a **release-blocking reproducible defect**. |
| Live 35-category sampling | **INTERRUPTED** mid-phase at user's request, after playback phase. Earlier separate sample found 30/35 with decoded video and 29 screen captures visibly lit. |
| Repeat Search / Paramount **after** full stress | **NOT REACHED**, because user requested pause and cooling before phases finished. Do not claim they passed. |

The app's process PSS increased from ~126,000 KiB at the first phase to ~310,000 KiB by the live-test start. Those are point-in-time allocations (native media decoder/cache included), **not proof of a memory leak**. No ANR/crash was observed in completed earlier phases; pause was not reliable.

## Corrections made in code

1. **Search UX**: The shared top-bar `Pesquisar` opens the existing instant-results interface (keyboard on left, matches on right, All/Live/Movies/Series filters), rather than the submit-only catalog search dialog. Search result focus is identified and restored after returning from playback, which passed the 16-loop Paramount reproducer. New-query list resets only on actual adapter commits, preventing stale scroll anchors.
2. **Multiview**: Change selected pane now uses the same categorized Live TV browser as Add. It preserves the selected pane index and other pane stream identities, supports Back/cancel and no longer opens the inferior flat AlertDialog. Two-pane positive and replacement tested.
3. **Resume playback prompt**: Back now cancels the prompt and exits playback via the same cleanup path. The focused/visible modal was an additional reason a remote user could feel trapped after opening an already-watched result.
4. **Player media keys**: After the uninterrupted run revealed **4/50 intermittent PAUSE failures**, updated `MainActivity.dispatchKeyEvent` to handle transport keys without a transient `hasWindowFocus()` gate and added an idempotent KEY_UP fallback for PLAY/PAUSE. The previously implemented queued HLS seek and overlay focus fixes remain. **This latest player correction is NOT yet verified on the emulator. Do not call it fixed until a new long-session QA passes.**
5. **Test harness**: Updated the Search-Watch automation to handle async RecyclerView holder recycling and late Resume prompts rather than dereferencing a null recycled holder. Needs a repeat full mixed-flow run.

## Conditions to resume work
- Run the same **single uninterrupted session**, not many separate instrumentation invocations. Start with Paramount and real mixed Search/Watch/Back; include empty results, changing filters and immediate adjacent tile selection.
- Re-test media PAUSE and REWIND on 50+ real film/episode samples **after** the new key dispatch fix, record exact delivery and state before and after. Zero ignored PAUSE events required.
- Multiview visual/accessibility/Impeccable polish and 50-action test remain incomplete.
- Full lint, compile/release regression and provenance/license approval remain separate release gates. `docs/SECURITY_AND_PROVENANCE.md` notes the derivative's uncertain PolyForm Noncommercial permission; a signed APK does not authorize public distribution.
- **Do not reconnect/touch physical TV without explicit new permission. Do not hide, remove or reorder user Live channels due solely to one sample failure.**

## End-of-session verdict
**QA round archived; NO PUBLIC RELEASE.** Compile the latest changes under low load if practical without launching the emulator. Preserve tests and evidence for next session.
