# CINEFIRETV

A native, remote-first entertainment player for Android TV and Fire TV. CINEFIRETV brings the user's configured live channels, films, series and compatible media providers together in one cinematic interface.

> **Development status, 2026-11-04:** The CINEFIRETV rebrand and first visual-quality batch are in progress. The Android 9 emulator is the current test target. This repository is not yet a verified final TV release.

## What it does

- Live TV with full-width channel/category shelves and EPG-backed information.
- Movies and series with genre shelves, details, watch progress and favorites.
- Source/provider configuration, compatible plugins and local/media server integrations.
- Search, Discover, Sports, Catch Up, supported Multiview and playback controls.
- Subtitle, audio, quality and player settings through D-pad-accessible interfaces.
- Import/export of user settings and backups.

CINEFIRETV includes **no playlists, accounts, provider credentials or content sources**. Users configure the media they are entitled to access.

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

## Compatibility-first rebrand

The visible name is **CINEFIRETV**. The internal Android package remains `com.lumora` deliberately. This preserves the app's existing data directory, exported backup compatibility, provider authorities and in-place update path. Debug builds use `com.lumora.debug` and are isolated from the release installation.

Never uninstall, clear data or change signing certificates just to apply a visual update. An in-place upgrade requires an APK signed by the same certificate as the installed release.

## Build

Open the project in Android Studio, or run from its Windows project directory:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleRelease
```

The release build reads local, Git-ignored signing configuration when available. Signing keys, API credentials and user settings are never committed. Generate launcher images and Leanback banners reproducibly with `tools/generate-cinefire-assets.ps1`.

The canonical emulator target is `Lumora_FireTV7_API28` (Android 9/API 28, 1920 × 1080, density 320). Explicitly select `emulator-5554` for every ADB action because a physical Fire TV may also be connected. Never interpret emulator performance as a physical 4K benchmark.

## Development and review

| Start here | Purpose |
| --- | --- |
| [GitHub workboard](docs/GITHUB_WORKBOARD_2026-11-04.md) | Active issue/PR triage, integrated state and ordered acceptance gates |
| [Navigation stress audit](docs/CINEFIRETV_NAVIGATION_STRESS.md) | Remote-key routes, fixes and pending verification |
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

Private screenshots, the user's playlists, plugins with credentials, signing material and imported backup files are deliberately excluded from Git.

## Source and attribution

This independent repository is a source-based derivative of [LumoraPlayer/Lumora](https://github.com/LumoraPlayer/Lumora). The original upstream authorship and source copyright notices are retained. The CINEFIRETV name, monogram, palette and derivative visual treatment are developed separately.

The repository's upstream licensing terms and distribution permissions should be reviewed before publishing a public branded release. Do not assume this project grants rights to third-party media, provider services or upstream trademarks.
