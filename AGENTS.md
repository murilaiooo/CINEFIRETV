# CINEFIRETV repository instructions

This is a noncommercial Android TV derivative in a public repository. Upstream LumoraPlayer source authorship and copyright notices must remain attributed. The user has selected **CINEFIRETV** as the new visible product identity.

## Identity and safety

- Keep `applicationId = "com.lumora"`, namespace `com.lumora`, source directory, provider authorities, and backup formats stable. They are compatibility identifiers, not visible branding.
- The app label, launcher icon, Leanback banner, splash/toolbar mark and user-facing product strings should use CINEFIRETV.
- Do not remove original copyright notices or represent the underlying upstream code as newly authored by this project.
- A Gradle verification task enforces the new visible name and the unchanged Android package identifiers.
- Never commit user playlists, credentials, tokens, backups, exported app data, signing keys, or private screenshots.
- Never uninstall, clear data, reset the emulator, or run `adb` without explicit `-s emulator-5554` targeting. The physical Fire TV is a different connected device and is out of scope for this design task.
- Verify a matching release signing certificate before any in-place APK upgrade. A debug build installs as `com.lumora.debug` and does not access release data.

## Engineering workflow

1. Read `docs/PROJECT_KNOWLEDGE_INDEX.md`, `docs/GITHUB_WORKBOARD_2026-11-04.md`, `docs/PROJECT_DECISIONS.md`, `PRODUCT.md` and `DESIGN.md`. Follow the research atlas/runbook only where current issue contracts and verified source justify the technique.
2. Follow the installed Impeccable native Android guidance for screen critique, audit, polish, harden, adaptation and extraction.
3. Work in batches of roughly five screens, record private before/after captures, inspect focus and Back, and verify real UI states.
4. Make small reversible changes, run Gradle builds/tests, and commit only verified files. Preserve unrelated untracked work.
5. Never claim successful playback, hardware performance, or a complete redesign from emulator-only or partial evidence.
6. Keep public-facing documentation in English and maintain `docs/CINEFIRETV_DESIGN_AUDIT.md` as the living audit.
7. No torrent/magnet playback and no fabricated providers, catalogs, or disabled controls.

## Repository

Writable intended remote: `https://github.com/murilaiooo/CINEFIRETV`. The original `LumoraPlayer/Lumora` is upstream historical attribution only, not a writable mirror. CI is validation-only, and no automatic release should be enabled without a separate security review.

## Canonical Windows workspace (2026-11-06)

- Use only `I:\codex\CINEFIRETV` as the source checkout. Previous `lumorav2` and date-suffixed worktrees have been retired.
- Use `private/` inside this checkout for local backups, signing materials, test artifacts, previous releases and portable build tools; it is Git-ignored. Never commit anything from `private/`.
- Current integration branch: `main`, with the `codex/vod-navigation-reliability-20261105` source included. On 2026-11-08 the user expressly authorized installation of signed **CINEFIRETV `5.8-cinefire.4` (`versionCode=5815`)** on the physical TV. Previous signed release `5814` and matching pre/post-update private backups are retained for rollback under `private/qa/release-5815-tv/`; older backup evidence remains preserved. Future TV installations still require explicit authorization.
- Do not create additional CINEFIRETV project directories under `I:\codex`. Use ordinary Git branches in this checkout until another workflow is explicitly authorized.

## NEXT PHASE OVERRIDE — CINEFIRETV FINAL REBUILD (2026-11-22)

**This section supersedes older visual-scope and release-baseline notes above for NEXT-phase work.** Owner expressly authorizes radical code/UI/architecture replacement after protected migration. Owner has **not** authorized changing the physical Fire TV in this planning phase. The currently documented installed TV baseline is **CINEFIRETV 10.0.3** (not the older 5815 above); verify actual device/local state before execution.

**MANDATORY read order for Codex/any coding agent before planning or changing app code:**
1. [Agent engineering playbook](docs/roadmap/CINEFIRETV_FINAL_BUILD_AGENT_PLAYBOOK.md) — exact NuvioTV/IPVIO/CINE code references, fixed UX decisions, coding contracts and final acceptance gates.
2. [Master roadmap](docs/roadmap/NEXT_PHASE_ULTIMATE_IPTV_2026-11-22.md) — complete long-form product/architecture/QA scope.
3. [Epic #40](https://github.com/murilaiooo/CINEFIRETV/issues/40) and matching actionable subissue #41–#52, plus any dependencies.
4. `docs/CURRENT_TV_BASELINE.md`, `docs/PROJECT_DECISIONS.md`, `docs/SECURITY_AND_PROVENANCE.md`; existing native source, backup/restore contracts, and local unpushed changes.

**Nonnegotiable:** one original premium NuvioTV Modern-level cinematic UI + CINEFIRETV independent film/series catalog + IPVIO-inspired robust IPTV stack. Single top navigation **Início / TV ao Vivo / Filmes / Séries / Esportes** plus Search/Settings, full-width horizontal category shelves with accessible Ver tudo, no main Live EPG grid/left category sidebar, one instant search, exact D-pad Back focus, single unified source resolver, truthful status based on playable frames, PT-BR subtitles and finite fallback. All user content/settings/favorites/hidden channels preserved; no torrent/magnet engine.

**When referencing upstream:** NuvioTV GPLv3 `NuvioMedia/NuvioTV` (dev), IPVIO GPLv3 `Emrodev/IPVIO-Stream` (main); check exact file links and pinned Git SHAs in the playbook. Record per-file license/provenance and do not silently import GPL code into Lumora-derived PolyForm code without compatibility review. GitHub repository is PRIVATE, but never commit secrets/personal source URLs.

**Implementation order:** issue #41 first (baseline, backups, migration proof, ADR), then one end-to-end playable vertical slice on emulator, then UI/source/catalog/player work, then optional extras and extensive QA. Full rewrite permitted; data loss not permitted. No broad refactor ahead of backup proof.

**Claiming FINAL requires:** 100 varied uninterrupted Search→Play→Back cycles, 45–60 minutes of diverse single-process D-pad navigation, complete large catalog/channel fixtures, controlled real decoded media and bad-source error trials, stable resource metrics, proven in-place migration/signature/data retention, no unresolved known P0 bugs and fresh user permission for a Hisense install. Do not treat existing github issue/commit as proof of feature completion.

**Every report/PR:** list exact upstream code links inspected, which behavior adopted/reimplemented and why, exact code/commit, emulator/device and API, PASS/FAIL/PARTIAL/NOT RUN, screenshots/logs redacted, known limitations and next gate. Avoid pointless repeat-key-loop QA without real navigation.
