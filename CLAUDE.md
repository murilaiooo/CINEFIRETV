# Claude Code instructions — CINEFIRETV FINAL rebuild

This is the owner's personal CINEFIRETV repo. It is **public** since 2026-12-24, with the original Lumora credits and licence kept. Goal: build the **best daily-use IPTV/Movies/Series/Sports TV application** for the owner's Hisense 58U6HF (Fire OS 7, Android 9/API 28). Owner allows a complete architectural/visual rewrite, but **not** loss of existing user data, credentials, playlists, hidden channels, favorites, history or installation identity.

## Required order before doing anything
1. **Read the complete** [CINEFIRETV FINAL BUILD AGENT PLAYBOOK](docs/roadmap/CINEFIRETV_FINAL_BUILD_AGENT_PLAYBOOK.md). It fixes exact interaction/architecture decisions and links to inspected source files in NuvioTV, IPVIO Stream and CINEFIRETV.
2. Read the [NEXT Phase master roadmap](docs/roadmap/NEXT_PHASE_ULTIMATE_IPTV_2026-11-22.md).
3. Read the [master GitHub issue #40](https://github.com/murilaiooo/CINEFIRETV/issues/40) and its #41–#52 implementation issues. Follow phase dependencies and actual acceptance criteria. First issue: [#41 baseline, recovery and architecture](https://github.com/murilaiooo/CINEFIRETV/issues/41).
4. Read root `AGENTS.md` (the **NEXT PHASE OVERRIDE** section), `docs/CURRENT_TV_BASELINE.md`, `docs/PROJECT_DECISIONS.md`, `PRODUCT.md`, `DESIGN.md`, `docs/SECURITY_AND_PROVENANCE.md`.
5. Inspect actual current Windows checkout `I:\codex\CINEFIRETV` and unpushed work; GitHub main may not reflect latest local changes.

## Product direction (do not invent a different app)
- **NuvioTV** contributes modern premium cinematic UI, shelf/focus semantics, add-on and stream architecture patterns: https://github.com/NuvioMedia/NuvioTV/tree/dev
- **IPVIO Stream** contributes IPTV M3U/Xtream/Stalker, Live remote behavior, multi-playlist, optional disk timeshift, recording and phone/QR patterns: https://github.com/Emrodev/IPVIO-Stream/tree/main
- **CINEFIRETV** remains the owner’s app, with independent entire movies/series metadata catalog, existing private sources and Sports, branded Midnight Sapphire.

Exactly **one top navigation**: Início, TV ao Vivo, Filmes, Séries, Esportes (plus Search and Settings). Full-width category shelves, accessible `Ver tudo` on all, no left category sidebar or compulsory EPG grid, a **single instant search**, exact D-pad focus/scroll/query/episode restoration after BACK, strong original artwork-led visuals, provider status that reflects actual playable evidence, finite source fallback, bounded Media3 buffering and PT-BR subtitles. No torrent/magnet engine. Preserve personal data and signing/applicationId `com.lumora` unless separately proven/approved migration.

## Code reuse, security and physical-device boundaries
- Check upstream code links and pin commit SHAs **before adopting or copying**; preserve GPLv3 copyright headers. Lumora-derived source is under PolyForm Noncommercial upstream; private use planned, but don't assume attribution alone resolves code-combination licensing. Reimplement independently when provenance/license incompatible; do not copy artwork/brand.
- Do not push real URLs with tokens, personal playlists, cookies, backups, keystores, API keys or private TV screenshots to GitHub: the repository is PUBLIC.
- Do not uninstall/clear installed data, switch signing key, restart the app between user-like QA sequences or install to physical TV without fresh explicit user permission. Use emulator `-s emulator-5554` for safe ADB actions and private synthetic data.
- Do not claim that a large buffer fixes unavailable HLS segments. Hisense 10.0.3 CazeTV QA has real repeated 404 and expired live windows.
- A full rewrite is permitted **only after** #41 has documented/rehearsed safe backup/restoration and compatibility.

## Evidence-driven delivery
Every work item must link: upstream reference exact file + commit, intended adapted behavior, tests, screenshots, source commit/APK, before/after metrics, known limitations and a PASS/FAIL/PARTIAL/NOT RUN ledger. No superficial repetitive navigation tests. The FINAL release requires full D-pad, search/Back, subtitles, 4K/Live, source health, memory, source catalog, recovery and migration acceptance specified in the playbook. No P0 defects, and explicit owner sign-off for physical installation.

**If another instruction conflicts with the fixed user experience, consult the newer #40/playbook instead of silently choosing the upstream app's design.**
