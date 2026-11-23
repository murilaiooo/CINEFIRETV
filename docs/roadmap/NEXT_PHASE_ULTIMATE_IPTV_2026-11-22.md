# CINEFIRETV NEXT — Ultimate Personal IPTV Experience

**Mandatory companion:** [FINAL BUILD AGENT PLAYBOOK](CINEFIRETV_FINAL_BUILD_AGENT_PLAYBOOK.md). Contains direct verified NuvioTV/IPVIO/CINE source-file links and mandatory Codex/Claude implementation contracts, navigation/source/playback decisions and comprehensive acceptance test IDs. Root `AGENTS.md` and `CLAUDE.md` require reading it **before** implementing this roadmap. For precise implementation instructions, the playbook supersedes generic reference suggestions in this document.
**Status:** PLANNED / NOT IMPLEMENTED  
**Owner brief:** Build the best possible IPTV, movie, series and sports experience on the Hisense Fire TV; full freedom to replace UI, player, state architecture and source pipeline, including a clean rebuild when evidence justifies it. Preserve personal data and a working recovery path.  
**Date:** 2026-11-22 (America/Phoenix)  
**Master issue:** [#40](https://github.com/murilaiooo/CINEFIRETV/issues/40)  
**Primary target:** Hisense 58U6HF, Fire OS 7 / Android 9 (API 28), ~2 GiB RAM. Safe target: `Lumora_FireTV7_API28` emulator.  
**Baseline:** installed CINEFIRETV 10.0.3, code 10003, `com.lumora` (per `docs/CURRENT_TV_BASELINE.md`). GitHub main and the installed signed build are not assumed identical without a baseline audit.

## 0. Product philosophy and constraints

This is an *experience rebuild*, not a copy/paste of three UIs and not a guarantee that every weak upstream channel becomes stable. Remove friction and repeated operations; prioritize a responsive remote, smooth **measurable** playback, predictable states, correct source identity and a rich browsable library.

Unlimited freedom to:
- Rewrite screens, architecture, routing, state holders, image handling, playback orchestration and storage adapters.
- Introduce Jetpack Compose for TV, keep XML/RecyclerView, or mix them **after** a tested architecture spike; migration must be justified by results on API 28.
- Replace ineffective provider implementations with compatible adapters and remove obsolete code once verified.
- Reorganize project modules, build pipelines, test harnesses, settings and UI visual language.

Freedom does **not** mean permission to:
- Erase or silently migrate incompatible playlists, favorite/hidden IDs, providers, cookies/tokens, custom sources, user settings, watch history, backup files or installed-app identity.
- Touch or install on the physical Hisense without a new explicit approval.
- Put private sources, credentials, signed APKs or backups on GitHub, even a private repository.
- Claim a source works when availability was not verified, manufacture schedules, or bypass lawful access controls.
- Add a torrent/magnet engine. Preserve explicit project policy.
- Reuse protected artwork/logos/proprietary assets without a rights review.

A source may have fundamental limitations (HLS playlist history, missing segments, upstream bandwidth/404/403, DRM, device decoder). Show accurate failures and alternatives, not impossible buffering promises.

## 1. Reference-app audit: what to borrow, what to fix

### NuvioTV — https://github.com/NuvioMedia/NuvioTV
**Borrow:** Modern cinematic Home, coherent TV Material 3 focus patterns, layout hierarchy, rich metadata/details, configurable catalogs/collections, addon/plugin separation, reliable Back-state patterns, multiple playback engine approaches where supported, advanced options hidden behind simple controls, semantics/accessibility guidance.  
**Do not inherit:** high settings complexity on the main surface; unnecessary layout variants; a source-dependent empty catalog; engine bloat; incomplete accessibility/focus regression coverage; assumptions that its Usenet-only fallback works for generic HTTP/IPTV sources.

### IPVIO Stream — https://github.com/Emrodev/IPVIO-Stream
**Borrow:** IPTV-first protocol adapters (M3U URL/file, Xtream, Stalker where legal and configured); multi-playlist merge; Live categories and quick channel changes; timeshift/recording as optional capabilities; catch-up when upstream supports it; phone/QR setup and remote; profiles/favorites; explicit quality/source fallback; sports categorization.  
**Do not inherit:** giant monolithic player/settings files and global singleton state; unrestricted on-disk buffering; largeheap as substitute for lifecycle control; premature 'feature complete' claims before physical QA; local HTTP remote without security controls. Timeshift is a *recording/replay pipeline*, distinct from ExoPlayer's ordinary forward buffer.

### CINEFIRETV — existing private repository
**Retain/improve:** independent movie/series catalog with metadata even with no playable source; source/provider/plugin inventory and installed personalization; full-width horizontal LIVE/Movie/Series category shelves, `Ver tudo`, accurate LIVE/VOD separation; ESPN/SportAPI.ai fixtures, optional EPG/broadcast validation, search, PT-BR subtitles, Midnight Sapphire recognizable brand, playback resume and 4K-specific work.  
**Eliminate:** focus theft, lost Back position, duplicated search experiences, category/EPG inconsistency, inaccessible actions, delayed error handling, stale video frames, inefficient image loading and source-selection confusion. Reproduce issues before claiming they persist in current build.

**Use upstream sources as engineering references, not blanket runtime dependencies.** Copy individual GPLv3 files only after recording provenance and checking dependencies/license implications with original Lumora PolyForm Noncommercial lineage. No distribution planned; repository remains private.

## 2. Ideal user journeys / screen contract

### Global shell
Top navigation on every non-fullscreen TV screen: **Início | TV ao Vivo | Filmes | Séries | Esportes**, plus search and settings affordances. Same spacing, focus ring, D-pad directions and BACK semantics. Search is **one** global screen. Support large text without clipping. No constant glows, heavy blur, gratuitous animations or auto-playing thumbnails that compete with decoding.

### Home
- Cinematic featured area with art, title, concise metadata and one truthful Play/Find Sources action.
- Daily refreshed trending/featured with last-good offline fallback; do not reset scroll/focus or swap card during active D-pad navigation.
- Sections: Continue Watching, Live Favorites, Trending Movies, Trending Series, Recently Added, Genres and source-aware personal suggestions. Optional section ordering.
- Posters and backdrops render progressive placeholders without reflow. Bounded memory LRU + persistent disk cache with measured storage budget and pressure trimming.
- Metadata independently covers catalog titles even if no provider currently offers playback. Unavailable != nonexistent; avoid fake play buttons.

### TV ao Vivo
- Full-width 16:9 cards organized by category; left/right moves within shelf; up/down moves shelves. Each shelf has accessible **Ver tudo**.
- No compulsory EPG timeline in the main browsing surface. Optional guide/program details separate, preserving EPG data for Catch Up, recording and reminders.
- Channel selection is one OK; long OK opens quick actions: Favorite, Hide, Choose Source, Catch Up (when supported), Add to Multiview (when hardware allows).
- Clear status: **green verified recently**, **yellow unchecked/unknown**, **red confirmed unavailable**. Health TTLs and per-device observed evidence, not static guesses. Do not classify a channel forever based on one network timeout.
- Channel Up/Down and Last Channel during playback; Back returns to exact shelf/card. Hide is persistent across reload/sync and alternatives do not reintroduce hidden items.
- Explicit TV channels != live events; preserve event-to-channel broadcaster/region checks.
- Preserve all prior playlists, identities and exclusions. Multiple M3U/Xtream/Stalker collections may be enabled together with safe dedupe and preferred source order.

### Filmes and Séries
- Complete indexed TMDB/other authorized metadata discovery, virtualized infinite rows, real genre categories, supported personal servers and provider catalogs.
- Details: cover, background, facts/cast, trailer when available, Watch/Resume, Find Sources/Versions, subtitles and audio. Only suggest playable actions backed by a suitable source.
- Series: seasons and episodes correctly grouped; auto-next can be disabled; restore the precise highlighted episode and season after returning.
- Graceful null metadata, unavailable artwork, huge episode lists, locale changes and source mismatch. No 20-/30-item caps or duplicate titles due to source labels.
- Select a title -> source resolver -> playable choice -> player. Bad provider state must not block showing the catalog.

### Global instant search
- Single search screen updating results while typing; debounce/cancel stale requests; categories All, Live, Movies, Series (Sports if appropriate), ranking and exact typed text preserved.
- Search results do not reorder under a currently focused card in a way that steals focus.
- Search -> open -> play -> Back -> Search preserves query, category, selected result, scroll and remote focus for repeat opening of alternatives.
- Results incremental/virtualized for 10,000+ metadata items and large Live inventories, without main-thread scans or network lookups per keystroke.

### Sports
- Events now/upcoming, scores, competition filters, local Arizona time, event detail and broadcaster region verification.
- Do not show 'Watch Now' when an ESPN listing has no verified matching stream; show alternatives and honest unknown status.
- Preserve strict event vs 24/7 channel separation and ESPN deduplication order; validate API response/quotas.

### Settings
- Essentials first: Add Sources, Playback/Subtitles, Favorites/Hidden, Appearance, Backup, About.
- Advanced: source priority/health, diagnostics, buffer/timeshift/disk budgets, detailed codec/decoder toggles and debugging.
- Every setting describes exactly what it does; no dead toggles. Never mutate provider inventory merely by rendering Settings.
- Optional phone QR onboarding and remote as a *secure and opt-in* feature, with expiring pairing, local-only binding, authenticated commands and no exposure of secret playlists in generated pages.

## 3. Unified technical architecture (target, not prescribed framework)

```text
TV UI (Home / Live / Movies / Series / Sports / Search)
    ↓ navigation + durable focus state
Catalog & Identity Layer (canonical media IDs / channel IDs / metadata)
    ↙                   ↘
Metadata (TMDB etc.)    Source Resolver + Health/Ranker
                         ↙       ↓        ↓       ↘
                     Addons   Native    IPTV     Personal servers
                              plugins   adapters (M3U/Xtream/Stalker)
                                   ↓
                        Normalized StreamCandidate
                         identity / protocol / quality / A-V / subtitles
                         auth headers stored securely / expiry / status
                                   ↓
                     Playback Orchestrator + bounded failover
                          ↓           ↓             ↓
                       Media3      optional       tracks/
                       player      timeshift      subtitles
                          ↓
                  non-sensitive telemetry
```

Boundaries:
- Clearly typed `MediaKind`: LIVE_CHANNEL, LIVE_EVENT, MOVIE, SERIES, EPISODE. Never infer VOD from `group-title` alone.
- Stable canonical content IDs independent of source row order; avoid favoriting wrong channel with same display name.
- A `StreamCandidate` includes provider ID, stream fingerprint, protocol, HTTP headers, quality/hints, expiring tokens, track hints, last proof, failure category and timestamp. Store secret-bearing components privately, never in logs.
- Adapter contracts with timeout, cancellation, circuit breaker/backoff, results paging and interface-level tests; plugins run in isolated bounded execution paths.
- Separate source search vs source playback; never mark a source green from manifest existence alone.
- Cache metadata, thumbnails and source availability separately with appropriate TTL and invalidation; no unbounded network polling.
- State preservation across activity resume/process death; server data refresh must not steal navigation focus.
- Preserve existing data via versioned migration adapters with rollback validation and full export/import; don't trust filename-only backups.
- Feature flags/kill switches for risky subsystems, with controlled performance impact.

## 4. Playback quality and buffering policy

### Goals
Prioritize uninterrupted playback, especially unstable Live sources; accept reasonable delay when available. Support pause-to-prebuffer for VOD 4K where the streaming format and cache support it. Avoid overly aggressive initial loading and repeated source thrashing.

### Strategy
1. Characterize source: HLS live sliding window, HLS VOD, MPEG-DASH, progressive, MPEG-TS, local server. Measure available window and effective bitrate, don't assume hours of history or two-minute headroom.
2. Keep Media3 as baseline player unless measurements prove another engine helps particular codecs; lifecycle-aware decoder release, clear SurfaceView on switching, stop unneeded poster/preview decoding.
3. Profiles: Fast / Balanced / Stable; bounded initial/rebuffer thresholds and bytes customized per source class; reliable stable profiles may use larger practical forward buffer. Honor available memory/disk rather than reserving theoretical capacity.
4. Optional LIVE timeshift/tap-to-disk implemented independently with disk quota and segment expiry, only for sources capable of supplying continuous bytes; low-storage fallback and explicit user control.
5. For error: distinguish auth 401/403, upstream 404, expired live window, transient timeout, unsupported codec, DRM restriction, unplayable media, bandwidth bottleneck. Respect finite retries; on `ERROR_CODE_BEHIND_LIVE_WINDOW` seek default position with bounded budget; 404 on missing segments should trigger alternate source when one exists.
6. Candidate scoring uses *measured* first frame latency, stall rate, successful playback, freshness and compatibility. No perpetual background probes and no cross-provider silent credential transfers.
7. On switching, preserve VOD timestamp, track/subtitle preferences and player paused state when feasible; show clear notice on compatibility failure.
8. Limit codec/resource contention, especially 4K HDR and MultiView. Admission checks before allowing >2 simultaneous panes.

### Proof before adopting any technique
CazeTV in 10.0.3 reported ~2.5 seconds ahead then repeated stalls and 404/expired HLS windows; this is not fixed merely by raising Media3 maxBufferMs. Bench against controlled working HLS streams AND problematic sources. Record precise first-frame time, stalls / 10 min, rebuffer time, source HTTP failure, memory PSS/heap, disk consumption, decoder resets and recovered position. Do not promise a target unsupported by upstream data.

## 5. Visual system and remote-first usability

- Midnight Sapphire color identity may be evolved, but preserve strong focus contrast, readable titles from a couch, 16:9 channel artwork and 2:3 film/series posters.
- One global component library: focusable tiles, categories, `Ver tudo`, nav bar, loading/empty/error states, modals, player chips, status indicators.
- Focus <> selected state <> playback state are separately expressed; avoid focus overlays hiding transport controls.
- `BACK` contract maintained via navigation state snapshots: screen, query, filter, shelf/row index, content ID, season, episode and overlay. Loading new async data must not reset it.
- D-pad path matrix for every screen; no edge traps or jumping between columns. Explicit requests for input focus after composition/layout, not arbitrary timers.
- One visual system for player, Search, Movies, Live, Sports and Settings. No second TV-menu pattern.
- Accessibility: labels, semantic role/state, large-font overflow, color contrast and color-blind-redundant status indicators.

## 6. Catalog, cache and network

- Daily Home trending refresh with local date semantics and cached last-good content; update only between active focus actions; 100% deterministic tests for date rollover.
- Library: dedupe by canonical IDs with clear alternate-source grouping; merge metadata but never merge incorrect episode/channel identities.
- Virtualized shelves and result pages: verify 0,1,20,21,30,31,100,1k,10k items; complete browsing without first-page cap.
- Bounded prefetch: next shelf/poster batch based on scroll trajectory, not entire catalogs.
- Disk cache with quotas, eviction and storage-pressure tests; memory cache with ImageDecoder/bitmap size limits.
- Coalesce concurrent TMDB/EPG/provider requests, host-level backoff, offline fallback and cancellation on navigation; no per-card HTTP storms.
- Quality is judged on physical Fire OS 7, not emulator frame timing alone.

## 7. Data, security, legal/source provenance

**Upgrade safety:** Snapshot baseline Git SHA, APK version/signature, real settings schema and private app data without moving secrets to GitHub. Keep a tested export and simulated restore in an isolated debug app before high-risk refactor. `com.lumora` and matching signing key stay for seamless install unless an alternative migration is proved and user approves it.

**Licensing:** NuvioTV and IPVIO Stream are GPLv3. Lumora upstream is PolyForm Noncommercial, and CINEFIRETV root LICENSE is currently empty. User plans personal use only and repository is private, but code mixing still needs per-file provenance and analysis before any later sharing, publication or transfer. Keep original copyright headers, versioned inventory of files and licenses; do not assume 'credit' alone solves incompatibility. Prefer independent reimplementation for conflicts and potentially incompatible assets.

**Privacy:** Even private GitHub issues, screenshots, test fixtures and CI artifacts must not contain real tokens, URLs bearing credentials, device IPs, playlists, account login, signed APKs, backup exports or secret values. Only synthetic/redacted samples in CI; raw evidence on owner's approved local encrypted/private workspace. Never log a full media URL. No external server/cloud dependency without owner request.

## 8. Quality engineering plan and release gates

### Step A: baseline before rewrite
- Inspect actual local working tree (may contain unpushed work); don't overwrite it from remote `main`. Record exact SHA/status, installed emulator/TV versions, APIs and signing identities.
- Inventory user-data stores and producer/consumer schemas, make reversible local snapshot and validate a test restore in an isolated target.
- Establish budget from measured source/device: cold/warm boot, D-pad p50/p95 latency, first decoded frame on known-good source, 4K playback, artwork cache hit rates, memory and media decoder allocation.
- Compare existing #1, #7, #12, #13, #15-#18, #20, #27, #29, #31-#38 and close/replace only based on evidence.

### Step B: per-slice implementation
- Prototype design and focus as one vertical slice, then source adapters, then playback, then advanced features. Feature flags keep emulator usable.
- Small reviewable commits/branches. Tests before broad refactor. New code cannot regress hidden/favorites/provider identity.
- When recreating a feature, assert exact parity or deliberate change documented in migration guide.

### Step C: acceptance suite
1. 45–60 minute varied *single-process* exploratory user session: browse each tab, deep catalog, Search edit/open/play/Back/change result, episodes, subtitles, live channel switching, settings, Sports, resume/background. No repetitive single-route loops counted as realism.
2. 100 Search→Open→Player→Back cycles across Live/Movie/Series, restoring query/filter/card/scroll/focus. Explicit regression test for previous "Paramount" multi-result problem.
3. D-pad matrix with every overlay, keyboard, carousel, menu, context dialog and edge; zero known unrecoverable focus traps or wrong-item activations.
4. Large metadata and source fixtures; no limits, duplicates from wrong canonical ID, hidden channel resurrection or accidental event -> channel conversion.
5. Stable LAN-controlled VOD (1080p, 4K HDR where hardware supports), LIVE HLS, adaptive/low-bandwidth and bad server fixtures (403/404/timeouts/broken segments); measure and compare to baseline with source-specific caveats.
6. Memory/CPU/storage/codec measurements on emulator and, with fresh approval, real Hisense. Soak tests and simulated process death; zero app crashes/ANRs; no sustained unbounded memory growth.
7. Single active subtitle layer; PT-BR preference with correct audio-language exception, timing and offset; episode Back restore; DRM/unsupported codec errors clear and non-blocking.
8. Security/license review, dependency/notice audit, secret scan, signing integrity, backup/restore, migration/rollback rehearsal and acceptance checklist.
9. Publish side-by-side screenshots for **synthetic** UI fixtures and sanitized measured performance; mark PASS, PARTIAL, FAIL, NOT RUN or BLOCKED, no invented results.

**Proposed performance budgets** should be documented after baseline with confidence intervals and hardware specificity, not fabricated now. Defect severity: P0 blockers = data loss, no playback of working reference, focus trap/wrong selection, crash/ANR, unauthorized install, leaks of secrets. P1 = repeated lag, unstable source recovery, significant metadata loss, unbounded cache. P2 = optional feature/polish.

### Release
Do not touch physical Hisense without renewed owner permission. First prove emulator, isolated backup/restore, signed in-place upgrade path, compatible manifest/package/certificate and source/data continuity. On approval, ship staged candidate with measured on-device evidence and retained known-good APK. Do not merge into `main` simply because one emulator UI screenshot looks nice.

## 9. Delivery phases and definition of done

| Phase | Mandatory deliverable | Gate |
|---|---|---|
| 0 — Evidence | Baseline, migration inventory, architectural decision, licence/provenance review | Restore proves no data loss |
| 1 — Experience | Design system, unified nav/Back/focus, Home/Live/Movies/Series/Search/Sports shell | 100 real Search/Back cycles, screen matrix |
| 2 — Content | Canonical types, metadata, source adapters, plugin isolation, caches | Large fixture/catalog tests, source status correctness |
| 3 — Playback | Media3/alternate benchmark, qualified buffers, source health, fallback, A/V | Stable references improve, bad sources fail gracefully |
| 4 — Advanced | Optional timeshift, recording, multiview admission, phone setup, personalization | Opt-in and resource/security gates |
| 5 — QA / delivery | End-to-end emulator, signed candidate, user-approved physical test | No P0 blockers, evidence-based release note |

## Phase issues — implementation work packages
- [#41](https://github.com/murilaiooo/CINEFIRETV/issues/41) — P0: Protected baseline, data migration, legal/provenance audit and rebuild architecture decision.
- [#42](https://github.com/murilaiooo/CINEFIRETV/issues/42) — P0: Cinematic design system, single nav shell and zero-trap D-pad / Back.
- [#43](https://github.com/murilaiooo/CINEFIRETV/issues/43) — P1: Complete film/series catalog, Home metadata, image caches and `Ver tudo`.
- [#44](https://github.com/murilaiooo/CINEFIRETV/issues/44) — P0: Unified addon/plugin/stream adapters, source health and ranked finite fallback.
- [#45](https://github.com/murilaiooo/CINEFIRETV/issues/45) — P0: IPTV-first Live TV: M3U/Xtream/Stalker, favorites/hidden IDs and EPG on demand.
- [#46](https://github.com/murilaiooo/CINEFIRETV/issues/46) — P0: Reliable player: Live/4K VOD, buffer policy, failure recovery and source switches.
- [#47](https://github.com/murilaiooo/CINEFIRETV/issues/47) — P0: One instant search with complete results and exact Play→Back return.
- [#48](https://github.com/murilaiooo/CINEFIRETV/issues/48) — P1: Sports and honest event-to-channel/broadcast mapping.
- [#49](https://github.com/murilaiooo/CINEFIRETV/issues/49) — P1: PT-BR subtitles, audio, track selection, episodes and player control polish.
- [#50](https://github.com/murilaiooo/CINEFIRETV/issues/50) — P2: Opt-in timeshift, recording, multiview and secure phone/QR remote.
- [#51](https://github.com/murilaiooo/CINEFIRETV/issues/51) — P1: Fire OS performance, caching, network and memory/decoder budgets.
- [#52](https://github.com/murilaiooo/CINEFIRETV/issues/52) — P0: Long-session QA, migration/provenance/release gates, approved TV rollout.

Start with [#41](https://github.com/murilaiooo/CINEFIRETV/issues/41) before any destructive implementation. P0 and P1 represent priority, not proof or permission to deploy.

## 10. External references & existing project evidence
- [NuvioTV](https://github.com/NuvioMedia/NuvioTV) (GPLv3); [Essential Mode](https://github.com/NuvioMedia/NuvioTV/blob/dev/docs/essential-mode.md); [Accessibility handover](https://github.com/NuvioMedia/NuvioTV/blob/dev/ACCESSIBILITY_HANDOVER.md); [Usenet-specific failover](https://github.com/NuvioMedia/NuvioTV/blob/dev/STREAM_FALLBACK.md).
- [IPVIO Stream](https://github.com/Emrodev/IPVIO-Stream) (GPLv3); [Features](https://github.com/Emrodev/IPVIO-Stream/blob/main/docs/FEATURES.md); [LiveTimeshift implementation](https://github.com/Emrodev/IPVIO-Stream/blob/main/app/src/main/java/com/ipvio/stream/LiveTimeshift.kt); [Technical debt](https://github.com/Emrodev/IPVIO-Stream/blob/main/docs/TECH-DEBT.md); [Security](https://github.com/Emrodev/IPVIO-Stream/blob/main/docs/SECURITY.md).
- [Lumora upstream license](https://github.com/LumoraPlayer/Lumora/blob/main/LICENSE) and CINEFIRETV `docs/SECURITY_AND_PROVENANCE.md`.
- CINEFIRETV `docs/CURRENT_TV_BASELINE.md`, `docs/qa/LIVE_BUFFER_HISENSE_2026-11-09.md`, `docs/qa/FINAL_RELEASE_10.0.2_2026-11-09.md`, `docs/CINEFIRETV_NAVIGATION_STRESS.md`, `docs/PROJECT_DECISIONS.md`.

**Planning only. No working app code, TV installation, secrets or local data changed by this roadmap.**
