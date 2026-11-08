# CINEFIRETV repository instructions

This is a privately maintained, noncommercial Android TV derivative. Upstream LumoraPlayer source authorship and copyright notices must remain attributed. The user has selected **CINEFIRETV** as the new visible product identity.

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
