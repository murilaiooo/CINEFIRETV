# CINEFIRETV

A native, remote-first entertainment player for Android TV and Fire TV. CINEFIRETV brings the user's configured live channels, films, series and compatible media providers together in one cinematic interface.

> **Current development source, 2026-11-07:** GitHub `main` includes the latest redesigned catalog, independent TMDB discovery, unified search, source-health indicators, and the indexed Cinejoy movie/series sources. The project passed **539 local JVM tests** plus representative Android 9 emulator playback and stress checks ([series QA](docs/qa/CINEFIRETV_SERIES_MASS_EMULATOR_2026-11-07.md)). This is not blanket proof that every link works or public-release approval.
>
> **Physical TV remains on the earlier release:** The last confirmed Hisense installation was private build `5.8-cinefire.2` (5813), deployed November 6. Source changes merged on November 7 were **not installed on the TV**; its user data and signing identity remain separate.

**Windows development workspace:** `I:\codex\CINEFIRETV` is the sole active checkout and tracks `main`. Old local feature branches and duplicate audit folders were cleaned after source integration. The latest TV data backup, a rollback APK, signing material and required native toolchain are protected under Git-ignored `private/`; see [operations and recovery](docs/OPERATIONS_AND_RECOVERY.md).

## What it does

- Live TV with full-width channel/category shelves and EPG-backed information.
- Movies and series with genre shelves, details, watch progress and favorites.
- Source/provider configuration, compatible plugins and local/media server integrations.
- Search, Discover, Sports, Catch Up, supported Multiview and playback controls.
- Subtitle, audio, quality and player settings through D-pad-accessible interfaces.
- Import/export of user settings and backups.

CINEFIRETV stores no user's private accounts or provider credentials in Git. The current build **does include user-supplied Cinejoy HLS URL indexes** for movies and individual series episodes, in addition to catalog metadata. Stream availability and lawful access are separate from the presence of these URLs; configured private IPTV/providers remain on the device.

## Visual identity

The new **Midnight Sapphire** design uses a near-black navy canvas, soft sapphire actions, bright D-pad focus and distinct live-status red. A custom open-C/play symbol appears in the app icon, TV launcher banner and navigation.

| Role | Color |
| --- | --- |
| Canvas | `#080D18` |
| Surface | `#161E2E` |
| Primary action | `#98AFFF` |
| Focus | `#D4E0FF` |
| Main text | `#F5F7FD` |
| Live status | `#F06472` |

See [DESIGN.md](DESIGN.md) for tokens, typography, components and focus rules.

## Screenshots (historical TV release 5813)

Real 1920 × 1080 captures from the Android 9 emulator after installing the signed 5813 candidate. These document the older November 6 TV release, not the newest catalog redesign on `main`. Current emulator evidence is in the [November 7 mass-series report](docs/qa/CINEFIRETV_SERIES_MASS_EMULATOR_2026-11-07.md), with seven screenshots. Some example streams may be unavailable in the emulator.

### Home

![CINEFIRETV home and watch history](docs/screenshots/01-home-5813.png)

### Live TV

![Live TV channel shelves](docs/screenshots/02-live-tv-5813.png)

### Movies

![Movies by genre](docs/screenshots/03-movies-5813.png)

### Series

![Series by genre](docs/screenshots/04-series-5813.png)

### Sports

![Sports fixtures](docs/screenshots/05-sports-5813.png)

### Settings

![TV settings and configured public sample providers](docs/screenshots/06-settings-5813.png)

### Player controls

![D-pad player overlay with subtitles, audio, quality and versions](docs/screenshots/07-player-5813.png)

The video surface is black because this emulator capture does not prove a working stream.

## Compatibility-first rebrand

The visible name is **CINEFIRETV**. The internal Android package remains `com.lumora` deliberately. This preserves the app's existing data directory, exported backup compatibility, provider authorities and in-place update path. Debug builds use `com.lumora.debug` and are isolated from the release installation.

Never uninstall, clear data or change signing certificates just to apply a visual update. An in-place upgrade requires an APK signed by the same certificate as the installed release.

## Build

Open the project in Android Studio, or run from its Windows project directory:

```powershell
.\gradlew.bat :app:assembleDebug
.\tools\test-quickjs-windows.ps1 # builds native QuickJS JNI and runs all Windows JVM tests
.\gradlew.bat :app:assembleRelease
```

The release build reads local, Git-ignored signing configuration when available. Signing keys, API credentials and user settings are never committed. Generate launcher images and Leanback banners reproducibly with `tools/generate-cinefire-assets.ps1`.

The canonical emulator target is `Lumora_FireTV7_API28` (Android 9/API 28, 1920 × 1080, density 320). Explicitly select `emulator-5554` for every ADB action because a physical Fire TV may also be connected. Never interpret emulator performance as a physical 4K benchmark.

## Development and review

| Start here | Purpose |
| --- | --- |
| [GitHub workboard](docs/GITHUB_WORKBOARD_2026-11-04.md) | Active issue/PR triage, integrated state and ordered acceptance gates |
| [Navigation stress audit](docs/CINEFIRETV_NAVIGATION_STRESS.md) | Remote-key routes, fixes and pending verification |
| [Issue #20 QA matrix](docs/qa/CINEFIRETV_TEST_MATRIX.md) | Verified build, catalog, D-pad, subtitles and recovery status with explicit remaining gates |
| [In-process D-pad stress](docs/qa/ISSUE20_INPROCESS_NAVIGATION_STRESS.md) | Android 9 View-focus instrumentation and reproducible stress commands |
| [Isolated backup/restore proof](docs/qa/ISSUE20_BACKUP_RESTORE.md) | Separate synthetic QA app, verified restore, conflict gate and checksum tamper rejection |
| [Screenshot regression decision](docs/qa/ISSUE20_SCREENSHOT_TEST_DECISION.md) | Roborazzi vs Paparazzi evaluation, compatibility constraints and staged proof-of-concept plan |
| [Release-gate audit](docs/qa/ISSUE20_RELEASE_GATE_AUDIT.md) | Toolchain, provenance, signing, backup and physical-device blockers |
| [Private signed 5813 candidate](docs/qa/ISSUE20_PRIVATE_TV_CANDIDATE_5813.md) | Verified local APK, signing continuity, privacy and safe TV installation checklist |
| [Visual audit and progress](docs/CINEFIRETV_DESIGN_AUDIT.md) | Screen inventory, defects, before/after references, current limitations |
| [Reference atlas and quality runbook](docs/research/CINEFIRETV_ENGINEERING_REFERENCE_ATLAS.md) | Curated Android engineering patterns and test/release plan |
| [Emulator lab](tools/EMULATOR_LAB.md) | Emulator-safe diagnostics and screenshot procedures |
| [UI iteration feasibility](docs/LIVE_EDIT_FEASIBILITY_AUDIT.md) | Measured debug iteration and Apply Changes limitations |
| [Product decisions](docs/PROJECT_DECISIONS.md) | Features, compatibility and accepted behavior |
| [Knowledge index](docs/PROJECT_KNOWLEDGE_INDEX.md) | Engineering history and evidence hierarchy |
| [Feature map](docs/FEATURE_AND_CODE_MAP.md) | Kotlin modules and implementation ownership |
| [Operations and recovery](docs/OPERATIONS_AND_RECOVERY.md) | Backup, signing and safe upgrade procedure |
| [Playback/device findings](docs/PLAYBACK_AND_DEVICE_FINDINGS.md) | Known Fire OS and Media3 observations |
| [Design master spec](docs/LUMORA_CINEJOY_TV_REDESIGN_MASTER_SPEC.md) | Historical design brief, superseded where the new design system differs |
| [Security and provenance](docs/SECURITY_AND_PROVENANCE.md) | Source lineage and privacy constraints |

Only the reviewed, non-credential emulator screenshots above are tracked. Private TV captures, the user's playlists, plugins with credentials, signing material, signed test APK and imported backup files remain outside Git.

## Source and attribution

This independent repository is a source-based derivative of [LumoraPlayer/Lumora](https://github.com/LumoraPlayer/Lumora). The original upstream authorship and source copyright notices are retained. The CINEFIRETV name, monogram, palette and derivative visual treatment are developed separately.

The tracked root `LICENSE` is currently empty; original source headers refer to a noncommercial upstream license. Licensing, derivative-brand permissions and third-party notices must be reconciled before any public or signed release. Do not assume this project grants rights to third-party media, provider services or upstream trademarks.
