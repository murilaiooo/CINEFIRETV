# CINEFIRETV FINAL BUILD: Codex + Claude Engineering Playbook
> **This is the implementation contract, not a suggestion board.** Read with [MASTER PLAN](NEXT_PHASE_ULTIMATE_IPTV_2026-11-22.md), [Epic #40](https://github.com/murilaiooo/CINEFIRETV/issues/40) and [issues #41–#52](https://github.com/murilaiooo/CINEFIRETV/issues/41).
> Status: PLANNING / NOT IMPLEMENTED. Updated 2026-11-22. Owner grants broad permission to redesign/re-architect/rebuild the CINEFIRETV software, but **not** permission to erase data or touch/install on the physical Fire TV without explicit fresh approval.

## A. READ THIS FIRST: WHAT TO BUILD (zero ambiguity)

A **single, personal, native Android/Fire TV app** optimized specifically for Hisense 58U6HF / Fire OS 7 / Android 9 API 28, called **CINEFIRETV**. It combines three *roles*, NOT three separate apps:

1. **NuvioTV = premium appearance, information architecture, poster/hero/shelf design, D-pad state and configurable addon ecosystem.**
2. **IPVIO Stream = IPTV specialist (M3U/Xtream/Stalker, multi-playlist behavior, live channel browsing, optional disk timeshift/recording, remotes).**
3. **Existing CINEFIRETV = canonical application and personal data; independent full films/series catalog; verified/supplied providers, IPTV, Sports, subtitle language behavior, favorites, hidden channels and Cinejoy-style shelves.**

**Build the experience below, not an NuvioTV fork, an IPVIO fork, a webview clone, a new unrelated project, or a generic streaming demo.** Any choice not dictated here must be based on a measured prototype and recorded rationale. Existing useful components may be kept; broken architecture may be replaced completely.

### Explicit product decisions: DO NOT reinterpret

| Dimension | DECIDED final behavior | Not allowed |
|---|---|---|
| Target | 58U6HF Fire TV, Android 9; couch viewing at 1080p / 4K | Desktop-first, phone-only, relying on Android 12+ APIs without guards |
| Branding | CINEFIRETV / own Midnight Sapphire visual identity (may polish tokens) | Nuvio, IPVIO, Lumora, Cinejoy branding or other projects' logos |
| Home | Cinematic featured hero + fast category shelves, usable with **zero stream sources**, with distinct availability | Empty library merely because no stream addon is installed |
| Global navigation | **Top strip:** Início, TV ao Vivo, Filmes, Séries, Esportes. Separate visible Search and Settings actions. Same on all catalog sections | A left categories sidebar; different Live menu; two Search experiences |
| Live browsing | One **full-width horizontal shelf per category**; LEFT/RIGHT cards, UP/DOWN shelves; \`Ver tudo\` accessible on every category, fast channel switch | Mandatory full-screen EPG grid/timeline or preview decoder while browsing |
| Movies/Series | Complete metadata discovery, independent of playable source; paginated/virtualized, real genre shelves and \`Ver tudo\` | Arbitrary 20/30-item caps; incorrectly mixed live channels in VOD |
| Sports | Events separate from 24/7 channels, ESPN-first duplicate policy, correct timezone and broadcast region | Mistaking scheduled broadcaster listing for confirmed playable stream |
| Sources | Existing sources retained; one canonical resolver for local/native plugins, supported addons, M3U/Xtream/Stalker and personal servers | Hardcoded public playlists or no-source titles disappearing; torrent/magnet engine |
| Search | **One** instant search, categories All/Live/Movies/Series (Sports when appropriate), query/filter/focus restored on Back | Separate slow Search screens, cursor/focus reset after watching |
| Player | Media3-first, advanced fallback only when proved; accurate HTTP/HLS errors, resume-preserving source switch, one caption layer, PT-BR preferred | Infinite spinner/retries, green indicators without playback proof, promise to fix missing HLS segments |
| UI effects | Original, premium but resource-bounded. Bright visible focus separate from selection. No focus jumps or stale video frame flashes | Persistent GPU-heavy blur, live preview decoders, clipped overlay, decorative UI that steals D-pad input |
| Storage | All user-configured sources, identities, hidden/favorites, accounts, watch state, subtitles and settings preserved through migration | Factory reset, changing applicationId or signature without approved proven migration |
| Hardware | Normal playback with one decoder; explicit resource admission for Multiview, optional disk-buffered timeshift | Assuming RAM or HLS live-window can hold 2 minutes of source not provided |
| Release | Evidence-based P0/P1 acceptance + explicit physical TV installation approval | Installing on Hisense because code compiled or emulator passed |

### Canonical top-level information architecture

\`\`\`
CINEFIRETV
  Início (daily hero + Continue Watching + favorites + recommendations + shelves)
  TV ao Vivo (horizontal category shelves, See All, quick actions, source versions)
  Filmes (unrestricted metadata-backed browse + genres + details)
  Séries (unrestricted metadata-backed browse + seasons/episodes + details)
  Esportes (today/upcoming scores + broadcast validation)
  Search (one unified instant search; typed query and focus never lost)
  Settings (Essentials / Advanced; addons/playlists/providers; backups)
  Player (fullscreen; overlays only on control interaction; back restores context)
\`\`\`

Original styling should be **NuvioTV Modern-level polish**, not a pixel-for-pixel trademark/artwork copy. Keep existing Cinejoy-inspired catalog density and Midnight Sapphire brand. Every clickable UI affordance must be meaningful and have real behavior.

## B. VERIFIED UPSTREAM SOURCE MAP — SPECIFIC FILES AND WHAT TO EXTRACT

**Source ref snapshots when checked:** NuvioTV default \`dev\` branch; IPVIO Stream default \`main\` branch; CINEFIRETV default \`main\`. They evolve. Before implementation, record the exact SHA/commit and verify these paths; do not silently assume snippets apply to current HEAD. Each link points to inspected source or to a documented upstream issue.

### B1. NuvioTV: exact engineering references

Base: https://github.com/NuvioMedia/NuvioTV/tree/dev . The repo is GPLv3.

| Required behavior | Inspect this verified upstream code | How to use / mandatory caveat |
|---|---|---|
| Premium Modern hero layout and poster/background state | [ModernHomeContent.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/ui/screens/home/ModernHomeContent.kt), [ModernHomeHero.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/ui/screens/home/ModernHomeHero.kt) | Study hero proportions, focus states, content hierarchy, backdrop handling; implement CINEFIRETV-branded original UI on constrained Fire OS; don't copy images/assets |
| Horizontal shelf UX and precise D-pad row navigation | [ModernHomeRowsList.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/ui/screens/home/ModernHomeRowsList.kt), [ModernHomeRows.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/ui/screens/home/ModernHomeRows.kt) | Observe LazyList/FocusRequester/focusRestorer/BringIntoView relationships. Reimplement equivalent with Compose or tested RecyclerView, **not** an untested full UI migration |
| **Stable keyed focus state** across navigation | [HomeScreenFocusState.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/ui/screens/home/HomeScreenFocusState.kt) | Important: stores focused row key, focused *content ID* per row and row-scroll anchors, not just stale position integers. Extend to Search/episodes in CINEFIRETV |
| Home composition and layout boundaries | [HomeScreen.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/ui/screens/home/HomeScreen.kt), [HomeViewModel.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/ui/screens/home/HomeViewModel.kt) | Study loading, cached catalogs and navigation; use a **single chosen** visual system, no three parallel production home variants |
| Addon manifest and profile-scoped persistence | [AddonRepositoryImpl.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/data/repository/AddonRepositoryImpl.kt), [AddonRepository.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/domain/repository/AddonRepository.kt) | Manifest caching/TTL/URL canonicalization, persistence and asynchronous refresh; preserve CINE existing addon URLs/config and avoid exposing secrets |
| Unified stream source aggregation/isolation | [StreamRepositoryImpl.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/data/repository/StreamRepositoryImpl.kt), [StreamRepository.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/domain/repository/StreamRepository.kt), [StreamRepositoryPluginIsolationTest.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/test/java/com/nuvio/tv/data/repository/StreamRepositoryPluginIsolationTest.kt) | Source-specific cancellation, dedupe, searching, stream candidate normalization. **Do not** migrate Usenet/torrent infrastructure where excluded from CINE project |
| Plugins and scraper boundaries | [PluginScreen.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/ui/screens/plugin/PluginScreen.kt), [PluginDataStore.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/data/local/PluginDataStore.kt) | Provider icon/status, enabled flags, source control and persistence; no global failure when one provider fails |
| Player error taxonomy | [PlayerRuntimeControllerErrorRecovery.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/ui/screens/player/PlayerRuntimeControllerErrorRecovery.kt) | Error-code-specific handling, bounded retries, fatal codec/DRM classification; MUST adapt to Media3 versions and actual device |
| General **autoplay source** fallbacks | [PlayerRuntimeControllerSourceFallback.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/ui/screens/player/PlayerRuntimeControllerSourceFallback.kt), [AutoPlaySourceFallback.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/ui/screens/player/AutoPlaySourceFallback.kt) | Source start deadline/no-first-frame handling and candidate attempt budget. This is distinct from [STREAM_FALLBACK.md](https://github.com/NuvioMedia/NuvioTV/blob/dev/STREAM_FALLBACK.md) which documents **Usenet-specific** fallback. Do not claim Usenet feature applies to HTTP Live |
| Player surface and overlays | [PlayerScreen.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/ui/screens/player/PlayerScreen.kt), [PlayerOverlayScaffold.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/ui/screens/player/PlayerOverlayScaffold.kt) | Study A/V overlays, focus/back and presentation. Reconcile with existing CINE Media3 player, subtitle rules and Fire OS 7 codec constraints |
| Essential vs advanced options | [ExperienceModeSelectionScreen.kt](https://github.com/NuvioMedia/NuvioTV/blob/dev/app/src/main/java/com/nuvio/tv/ui/screens/ExperienceModeSelectionScreen.kt), [essential-mode.md](https://github.com/NuvioMedia/NuvioTV/blob/dev/docs/essential-mode.md) | Default is easy and uncluttered; advanced settings exist, **no mandatory onboarding choice** if unnecessary |
| Accessibility audit and reality check | [ACCESSIBILITY_HANDOVER.md](https://github.com/NuvioMedia/NuvioTV/blob/dev/ACCESSIBILITY_HANDOVER.md) | Treat documented focus semantics and incomplete device checks as known risks; test real D-pad, do not assume Compose alone fixes focus |

### B2. IPVIO Stream: exact engineering references

Base: https://github.com/Emrodev/IPVIO-Stream/tree/main . The repo is GPLv3, relatively young, and has documented technical debt.

| Required behavior | Inspect this verified source | How to use / mandatory caveat |
|---|---|---|
| Multi-playlist data and filters | [PlaylistStore.kt](https://github.com/Emrodev/IPVIO-Stream/blob/main/app/src/main/java/com/ipvio/stream/PlaylistStore.kt), [MultiLogic.kt](https://github.com/Emrodev/IPVIO-Stream/blob/main/app/src/main/java/com/ipvio/stream/MultiLogic.kt) | Study M3U/Xtream import, background filters, list merging and dedupe. **Do not** copy giant singleton implementation blindly; use adapters and structured state |
| Xtream Codes adapter | [XtreamApi.kt](https://github.com/Emrodev/IPVIO-Stream/blob/main/app/src/main/java/com/ipvio/stream/XtreamApi.kt) | Authentication, category/playlist/stream/episode fetching and failure handling; preserve each user's own credentials and only their configured hosts |
| Stalker/Ministra integration | [StalkerApi.kt](https://github.com/Emrodev/IPVIO-Stream/blob/main/app/src/main/java/com/ipvio/stream/StalkerApi.kt) | Study session/token/429 handling and safe expiry. Implement only for legitimately configured portals and test with synthetic/mock responses |
| Live TV remote ergonomics | [LiveTab.kt](https://github.com/Emrodev/IPVIO-Stream/blob/main/app/src/main/java/com/ipvio/stream/LiveTab.kt), [PlayerScreen.kt](https://github.com/Emrodev/IPVIO-Stream/blob/main/app/src/main/java/com/ipvio/stream/PlayerScreen.kt) | Channel zapping, held-D-pad behavior, selected channel preservation, quality/audio controls. **Our browse layout stays horizontal shelves**, not IPVIO left column |
| **Disk-backed LIVE timeshift** | [LiveTimeshift.kt](https://github.com/Emrodev/IPVIO-Stream/blob/main/app/src/main/java/com/ipvio/stream/LiveTimeshift.kt) | Its \`LiveSettings\` exposes 256/512/1024/2048 MB disk quotas; \`TapDataSource\` and \`LiveTimeshift\` read buffered bytes. **Not an ordinary Media3 2GB RAM buffer;** pilot and test stream eligibility, disk writes/wear, ring eviction, low storage and source interruptions. Opt-in only |
| Recording and catch-up | [Recorder.kt](https://github.com/Emrodev/IPVIO-Stream/blob/main/app/src/main/java/com/ipvio/stream/Recorder.kt), [CatchupLogic.kt](https://github.com/Emrodev/IPVIO-Stream/blob/main/app/src/main/java/com/ipvio/stream/CatchupLogic.kt) | Recording permissions/storage, playlist archive support; preserve current CINE recordings/reminders; optional capability |
| Per-playlist Xtream host failover | [HostFailover.kt](https://github.com/Emrodev/IPVIO-Stream/blob/main/app/src/main/java/com/ipvio/stream/HostFailover.kt) | Failover to **hosts configured for that same playlist**. Never send credentials to untrusted/mismatched hosts or blindly conflate host failover with source failover |
| Phone setup and remote | [PhoneImport.kt](https://github.com/Emrodev/IPVIO-Stream/blob/main/app/src/main/java/com/ipvio/stream/PhoneImport.kt), [SECURITY.md](https://github.com/Emrodev/IPVIO-Stream/blob/main/docs/SECURITY.md) | Read as a UX prototype, **not security-ready code**. Its local HTTP pairing has documented risks. For CINE require opt-in, authenticated/expiring tokens, trusted LAN binding, input limits, no secrets embedded in QR or page source |
| Sports UI/filters | [SportHub.kt](https://github.com/Emrodev/IPVIO-Stream/blob/main/app/src/main/java/com/ipvio/stream/SportHub.kt), [SportData.kt](https://github.com/Emrodev/IPVIO-Stream/blob/main/app/src/main/java/com/ipvio/stream/SportData.kt) | Study competition organization, fixture state and watch flow; existing CINE ESPN/SportAPI.ai and strict regional broadcaster checks stay authoritative |
| Scope and known debt | [FEATURES.md](https://github.com/Emrodev/IPVIO-Stream/blob/main/docs/FEATURES.md), [TECH-DEBT.md](https://github.com/Emrodev/IPVIO-Stream/blob/main/docs/TECH-DEBT.md), [TESTING.md](https://github.com/Emrodev/IPVIO-Stream/blob/main/docs/TESTING.md) | Its docs explicitly identify big files/global state, missing physical-device checks. Import the **behavior**, not the architecture debt |

### B3. Existing CINEFIRETV: actual files to audit/migrate, don't throw away data

Base: https://github.com/murilaiooo/CINEFIRETV/tree/main (PRIVATE; accessible only to owner).

| Component of current CINEFIRETV | Concrete location to inspect | Required invariant |
|---|---|---|
| Top-level TV app and routing | [MainActivity.kt](https://github.com/murilaiooo/CINEFIRETV/blob/main/app/src/main/java/com/lumora/MainActivity.kt) | \`com.lumora\` installation/data identity; consistent global navigation |
| Full-width browse shelves & return focus | [MainActivityBrowseShelves.kt](https://github.com/murilaiooo/CINEFIRETV/blob/main/app/src/main/java/com/lumora/MainActivityBrowseShelves.kt) | Respect full-width shelves and stable item identity; replace weak View references with durable keyed navigation state as needed |
| Existing search and focus restoration | [MainActivitySearch.kt](https://github.com/murilaiooo/CINEFIRETV/blob/main/app/src/main/java/com/lumora/MainActivitySearch.kt) | Migrate query/results/focus; eliminate duplicate search entry flows |
| Classification & providerless behavior | [MainActivityCatalog.kt](https://github.com/murilaiooo/CINEFIRETV/blob/main/app/src/main/java/com/lumora/MainActivityCatalog.kt) | Metadata catalog even when channels empty; strict LIVE/VOD types |
| VOD category shelves | [VodGenreShelfBuilder.kt](https://github.com/murilaiooo/CINEFIRETV/blob/main/app/src/main/java/com/lumora/VodGenreShelfBuilder.kt) | All items and genre identity; no hard cap |
| Source selection | [StreamResolver.kt](https://github.com/murilaiooo/CINEFIRETV/blob/main/app/src/main/java/com/lumora/StreamResolver.kt) | Keep installed native source types and per-title variants; unify, don't delete |
| Source status/probes | [StreamSourceHealth.kt](https://github.com/murilaiooo/CINEFIRETV/blob/main/app/src/main/java/com/lumora/StreamSourceHealth.kt) | Playable proof distinct from manifest/API reachability. Green only when evidence supports it |
| Player orchestration | [MainActivityPlayer.kt](https://github.com/murilaiooo/CINEFIRETV/blob/main/app/src/main/java/com/lumora/MainActivityPlayer.kt), [PlayerManager.kt](https://github.com/murilaiooo/CINEFIRETV/blob/main/app/src/main/java/com/lumora/player/PlayerManager.kt) | Preserve non-torrent source policy, playable version fallback and A/V controls; solve player source-switch old-frame flashes |
| Live window recovery | [LiveWindowRecoveryPolicy.kt](https://github.com/murilaiooo/CINEFIRETV/blob/main/app/src/main/java/com/lumora/player/LiveWindowRecoveryPolicy.kt), [LIVE_BUFFER_HISENSE report](https://github.com/murilaiooo/CINEFIRETV/blob/main/docs/qa/LIVE_BUFFER_HISENSE_2026-11-09.md) | Keep bounded Media3 behind-live-window recovery; missing upstream HLS segments cannot be fabricated |
| Sports and mapping | [MainActivitySports.kt](https://github.com/murilaiooo/CINEFIRETV/blob/main/app/src/main/java/com/lumora/MainActivitySports.kt) | Preserve ESPN/SportAPI.ai and truthful verified broadcaster/channel match |
| Backup and user-data continuity | [ProductionLocalRestore.kt](https://github.com/murilaiooo/CINEFIRETV/blob/main/app/src/main/java/com/lumora/ProductionLocalRestore.kt), [CURRENT_TV_BASELINE.md](https://github.com/murilaiooo/CINEFIRETV/blob/main/docs/CURRENT_TV_BASELINE.md) | Schema-level migration test; no \`pm clear\`, uninstall, or new signing key on personal installed release |

**Do not treat a file's presence as proof its runtime path works.** Some older docs refer to outdated builds. Audit local Windows worktree, SHA and actual installed app independently before refactor.

## C. TARGET ARCHITECTURE: DELIVERABLE CONTRACTS

Declare these responsibilities even if the precise Kotlin package structure differs:
1. **Catalog model:** canonical media ID (TMDB/IMDb/provider-mapped when reliable), \`MediaKind\` (LIVE_CHANNEL/LIVE_EVENT/MOVIE/SERIES/EPISODE), title, metadata, availability independent of sources; stable mapping across reloads.
2. **Source adapter:** \`discover()\`, \`resolve(id)\`, \`health()\`, cancellation, resource budget, adapter-specific validation; secrets contained behind credential store; no direct UI calls to provider networking.
3. **StreamCandidate:** stream identity, owning provider, kind, protocol, selectable quality, URL + required headers (private), subtitle/audio hints, expiry, known-good/failure timestamps, validated decode capability. Never use a provider logo or list result as playback proof.
4. **Source health:** UNKNOWN / RECENTLY_PLAYABLE / RECENTLY_FAILED; decay by TTL and separate transient failure from auth/codec/HTTP/segment expiry. Optional source ranking uses measured stability + user preference and never runs unbounded background checks.
5. **Playback session:** isolated Media3 lifecycle, position and paused state, current source attempt budget, available alternatives, active tracks, audio focus, decoder resources, buffering phase, live-edge limitation; deterministic lifecycle cleanup.
6. **UI navigation state:** screen/route + stable content ID + focused shelf key + position anchor + query/filter + season/episode + transient overlay; save *before* entering details/player and restore *after* visible layout is ready.
7. **Persistence/migration:** versioned schemas for sources/IDs/favorites/hide state/history/settings and dry-run restore. Do not merge different channels by display name alone.
8. **Observability:** sanitized first-frame time, stalls/rebuffer time, HTTP failure type, cache-hit stats, heap/PSS, disk use and navigation latency; NEVER log full URLs/tokens/cookies.
9. **Advanced extras:** timeshift, recording, multiview, phone remote and profiles behind feature gates. Keep the default app fast when extras disabled.

Avoid copying deprecated code architecture simply because source license permits it. If copying code, record upstream repository, path, commit SHA, license, original copyright header, changed behavior, dependent licenses and whether it can coexist with Lumora PolyForm-based code. Private use is the target; get a separate compliance review before any redistribution or external sharing.

## D. VISUAL + INTERACTION SPEC: EXACT ACCEPTANCE FLOWS

### D1. Home
- Hero occupies a meaningful cinematic portion but NEVER hides the first visible shelf or primary nav. Featured title is real and updates daily from metadata, with last-good local cache and **no focus theft** during auto refresh.
- Beneath hero: Continue Watching, Live Favorites, Trending Films, Trending Series, Recently Added and topic/genre shelves, only where data exists; honest placeholders if empty.
- Large 2:3 film/series posters and 16:9 channels. Art placeholders keep stable card dimensions, then load without reflow. Cached covers should show quickly; prove by timing, not adjectives.
- Play button visible only if verified/selectable source; otherwise \`Procurar fontes\` or equivalent clearly named action. A title with zero sources is still visible.
- Home/Movies/Series/Live must share same menu, spacing and style; no second header implementation.

### D2. Live
- Up/down switches shelves, left/right cards, long OK context, OK plays; Back restores card. Ver tudo is always accessible via D-pad with a clear focus indicator.
- Fast channel zapping inside player and previous channel; display temporary channel name/status without full-screen overlay.
- Normal Live browse must NOT mount a decoder or always-visible guide. Optional EPG view only when deliberately requested.
- Green = actual recent playable proof; yellow = not verified or stale; red = recently confirmed bad. Unavailability doesn't erase favorites or user source metadata.

### D3. Movies/Series/Search
- Catalog exhaustiveness: \`0, 1, 20, 21, 30, 31, 100, 1000, 10000\` items in synthetic fixtures, paging all the way to the end, no duplicate cross-source title unless identity genuinely distinct.
- Season/episode return keeps original episode highlighted; subtitle/quality picker return keeps player controls reachable.
- Search examples **Paramount**, **Matrix**, **Batman**: edit query, open first result, play/fail, Back, focus adjacent result, open it, Back. Repeat without app restart. No two simultaneous search focus trees.
- Screens preserve loaded scroll and card focus after async catalog updates, process resume and friendly failure dialogs.

### D4. Sports
- ESPN-first dedupe; human-readable local kickoff time; show pending/finished/live correctly. Match broadcaster/region/EPG truthfully. \`Watch\` only with an actual matching stream, otherwise \`Find Sources\`/unavailable state.
- Sports Live Event NOT duplicated in 24/7 channel list. Back restores same fixture row.
- No raw API response/error JSON shown to users.

### D5. Player
- Fullscreen video by default. On OK/Pause/remote interaction, show transport + subtitle/audio/quality/sources/status with enough time to navigate; no overlay covering another control.
- Actual source health dots in Versions screen AND inside Player as requested, with meaningful status labels and timestamps.
- For VOD, allow pause to prebuffer where CDN/source/device can support it, while protecting memory. Stable resume after switching sources.
- For Live, optional delay only where source and buffer support; no forced 1–2 min delay if HLS history is 3s. Timeshift uses disk/quota, independently of ExoPlayer loadControl RAM.
- Error policies: recover bounded expired HLS window, fail/retry finite 403/404, detect no-first-frame and try a proven compatible alternate when available. Never restart entire app.
- PT-BR preferred captions, exception for matching Portuguese-dubbed audio when appropriate, one active subtitle layer, black outline/yellow text user settings, manual selection preserved.

## E. TEST CASES AND RELEASE GATES: MAKE "FINAL" MEAN SOMETHING

**There is no credible promise of literally zero weaknesses. There MUST be zero KNOWN unresolved P0 functional defects in accepted paths and no unverified claims.** Treat upstream source instability separately from app defects.

### Non-negotiable P0 proofs
- No destructive migration; full restore parity for real *privately held* data tested in safe isolated environment, original signing/package path verified.
- Build/release test suites green for target code, no suppressed failing tests or unexplained skipped tests; no known critical lint/security failures in new code.
- 100 consecutive **varied** Search→Details/Player→Back cycles across Live/Movie/Series, preserving input, selected result, filter, shelf and focus.
- 45–60 minutes of **actual diverse user-like navigation in ONE PROCESS**: Home→Live→Sports→Search→Movie→Series→episode→player settings→alternatives→Back, multiple transitions; no repetitive single route standing in for coverage. No restart, unintended screen jumps, wrong content activation, D-pad focus trap or uncontrollable overlay.
- Every visible action and first/last card in every browse area reachable via D-pad. Test holding keys, rapid zapping, player errors, offline, no sources, keyboard, subtitle/audio dialogs and background/resume.
- Stable controlled reference HLS/VOD with decoded frames, error fallback tests for 401/403/404/timeout/behind-live-window/DRM/codec, correct source and position across switches. Long-running adverse source test counts stalls and has correct unavailable state; does not pass just because playback once reached READY.
- PSS/heap/media decoder/disk usage measured under realistic API28 conditions; no ANR/OOM/crash in chosen full-session coverage. Multiview/timeshift optional extras must not break core.
- Clear version/baseline vs build evidence with replayable logs and sanitized screenshots. Real 4K HDR requires approved physical-hardware test, not emulator-only success.

### Case IDs to include in the test ledger
\`BASE-001\` signature/package/checksum and private backup, \`MIG-001\` restore across app architecture, \`UX-001\` global top nav, \`UX-002\` every action focusable, \`UX-003\` Back exact state, \`SEARCH-001\` Paramount test, \`SEARCH-002\` 100 varied no-restart cycles, \`CAT-001\` full 10k, \`LIVE-001\` >1600 channels/hidden IDs, \`SRC-001\` multi-provider success, \`SRC-002\` no-source metadata, \`SRC-003\` bounded failure, \`PLY-001\` actual frames, \`PLY-002\` 4K/Codec/hardware, \`PLY-003\` subtitle/audio, \`PLY-004\` 403/404/HLS-window recovery, \`PLY-005\` switching/resume, \`BUF-001\` disk quota/source window, \`SPORT-001\` region/guide truth, \`PERF-001\` 60-min memory, \`SEC-001\` secrets/licenses, \`REL-001\` signed rollout permission.

Each completed test record: **test ID; source SHA; build/APK and signature; device/emulator serial and API; prepared data; exact D-pad/actions; expected vs actual; duration; counters; PASS/PARTIAL/FAIL/BLOCKED/NOT RUN; redacted artifact path**. No invented pass counts.

### Performance criteria
Before promising launch times, instant covers or stutter improvements: benchmark on same devices/fixtures and publish comparative p50/p95 of cold and warm loads, poster cache hit, first decoded frame, playback stall rate and wall-clock stalled seconds/10 min, main-thread/render jank, app PSS, decoder use, disk usage. Set thresholds AFTER baseline and state regressions explicitly. A faster start with broken focus or buffering is not a win.

## F. IMPLEMENTATION SEQUENCE FOR AGENTS (MANDATORY)

1. Read this playbook, master roadmap, \`AGENTS.md\`, issue #40 and all task dependencies. Inspect actual workspace \`I:\codex\CINEFIRETV\`, repository status, mounted local assets and data boundaries. **Local unpushed changes may be newer than GitHub main.**
2. Identify upstream Git SHA/tag and inspected exact files listed in B1/B2. Build an explicit source-code reuse/provenance table. Do not copy blindly or change layout before migration plan.
3. Execute [#41 baseline/migration](https://github.com/murilaiooo/CINEFIRETV/issues/41) FIRST. Preserve owner data using verified local backup/restore and isolate all test fixtures. Make a measured, written ADR: incremental or modular rebuild. The owner accepts complete rewrite **after** safety gate, not data loss.
4. Implement a **vertical slice**: one original cinematic Home shelf → click/details → source resolver → working controlled player → Back same card. Prove it with emulator actual keys before multiplying screens.
5. Build unified state/navigation/Search, then catalog/source adapters and channel shelves; then playback health/buffers and optional extras. Use small PRs/commits with a clear scope and matching tests. Reconcile existing issues rather than closing them without proof.
6. Distinguish phases/features behind working flags; keep the app runnable on emulator and known-good APK preserved outside Git.
7. For each task use a table in PR/issue: \`Upstream refs inspected\` | \`Adapted/reimplemented code\` | \`Why this approach\` | \`Tests/screenshots\` | \`Current limitations\`. Update test ledger and related issue.
8. Treat every manual test involving personal device as **requires fresh explicit approval**. No background/automatic TV install, wipe, signing rotation, or actual credential upload.
9. Final release requires all mandatory gates, user-facing walkthrough, notes of residual upstream-only failures, and **owner authorization before actual Hisense APK installation**.

### If instructions conflict
Priority: (1) latest explicit owner's constraints; (2) data/physical-device safety, credentials and legal rights; (3) this playbook + master roadmap + #40; (4) active new-phase issue; (5) older \`PROJECT_DECISIONS.md\`, old workboard and upstream suggestions where not superseded. **Never silently change a decided UX contract because one upstream project does it differently.** Record any justified deviation and obtain owner decision on material tradeoffs.

### Target result
CINEFIRETV launches directly into a gorgeous, fast, content-first Home; shows complete film/series catalogs independently of playback sources; organizes all configured Live TV and Sports clearly; lets one TV remote navigate for an hour without broken focus; chooses working source intelligently; plays supported 1080p/4K smoothly when upstream allows; recovers predictably when upstream fails; keeps the original user's data; can eventually be installed in-place safely on their Hisense Fire TV after separate approval.

**This is the target for the FINAL app. The word "complete" cannot be used until the above gates are evidenced.**
