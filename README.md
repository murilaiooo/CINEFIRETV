# CINEFIRETV

A native, remote-first entertainment player for Android TV and Fire TV. CINEFIRETV brings the user's configured live channels, films, series and compatible media providers together in one cinematic interface.

> **Current verified release, November 9, 2026:** GitHub `main` contains CINEFIRETV **5.8-cinefire.10 (build 5821)**. It is installed on the Hisense Fire TV and on the Android 9 emulator. The signed APK was compiled with unit tests, R8 and release lint passing. The Home now checks the TMDB daily trending films and refreshes its seven featured titles on a new calendar day. A real day-rollover test passed in the emulator without restarting the app. See [daily Home QA](docs/qa/HOME_DAILY_FEATURED_REFRESH_2026-11-09.md).
>
> **Live channel imports:** the installed TV retains 327 added Live TV source references (217 from Lista 1, 110 from Lista 2), plus prior configured sources, accounts and local preferences. Source validation was selective; not every stream has confirmed Android playback. See [Live import QA](docs/qa/VERIFIED_LIVE_IMPORT_2026-11-08.md).

**Windows development workspace:** `I:\codex\CINEFIRETV` is the sole active checkout and tracks `main`. The current signed APK is in `private/current/releases/CINEFIRETV-5821-signed.apk`. The external TV snapshot, original private playlists, rollback APK 5820, signing material and working JDK/native tools remain Git-ignored under `private/`. See [current TV baseline](docs/CURRENT_TV_BASELINE.md) and [operations and recovery](docs/OPERATIONS_AND_RECOVERY.md).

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

## Screenshots (current release 5821)

Captured on the Android 9 / API 28 emulator with CINEFIRETV **5.8-cinefire.10** installed in place. The images document real D-pad-compatible screens. They do not establish that every Live TV source is playable. Private account settings, streaming URLs, tokens and TV data are not included.

### Home and daily featured films

![Current CINEFIRETV Home with TMDB featured carousel](docs/screenshots/01-home-5821.png)

### Live TV

![Current Live TV horizontal category shelves](docs/screenshots/02-live-tv-5821.png)

### Movies

![Current movie catalog and genre filtering](docs/screenshots/03-movies-5821.png)

### Series

![Current series catalog and genre filtering](docs/screenshots/04-series-5821.png)

### Movie details

![Current movie details, play, search sources and trailer controls](docs/screenshots/05-movie-details-5821.png)

## Compatibility-first rebrand

The visible name is **CINEFIRETV**. The internal Android package remains `com.lumora` deliberately. This preserves the app's existing data directory, exported backup compatibility, provider authorities and in-place update path. Debug builds use `com.lumora.debug` and are isolated from the release installation.

Never uninstall, clear data or change signing certificates just to apply a visual update. An in-place upgrade requires an APK signed by the same certificate as the installed release.

## Build

Open the project in Android Studio, or run from its Windows project directory:

```powershell
.\gradlew.bat :app:assembleDebug
.\tools\test-quickjs-windows.ps1 # native QuickJS and Windows JVM tests
.\tools\build-verified-release-win.cmd # validated signed release + JVM tests
```

The release build reads local, Git-ignored signing configuration when available. Signing keys, API credentials and user settings are never committed. Generate launcher images and Leanback banners reproducibly with `tools/generate-cinefire-assets.ps1`.

The canonical emulator target is `Lumora_FireTV7_API28` (Android 9/API 28, 1920 × 1080, density 320). Explicitly select `emulator-5554` for every ADB action because a physical Fire TV may also be connected. Never interpret emulator performance as a physical 4K benchmark.

## Development and review

| Start here | Purpose |
| --- | --- |
| [Current release and TV baseline](docs/CURRENT_TV_BASELINE.md) | Installed 5821, release identity, backup locations and validation |
| [Daily Home QA](docs/qa/HOME_DAILY_FEATURED_REFRESH_2026-11-09.md) | TMDB date rollover, tests, build workaround and emulator evidence |
| [Live TV imports QA](docs/qa/VERIFIED_LIVE_IMPORT_2026-11-08.md) | Source counts, imported playlists, limits and stream verification |
| [GitHub workboard](docs/GITHUB_WORKBOARD_2026-11-04.md) | Historical issue/PR triage and ordered acceptance gates |
| [Navigation stress audit](docs/CINEFIRETV_NAVIGATION_STRESS.md) | Remote-key routes, fixes and pending verification |
| [Issue #20 QA matrix](docs/qa/CINEFIRETV_TEST_MATRIX.md) | Verified build, catalog, D-pad, subtitles and recovery status with explicit remaining gates |
| [In-process D-pad stress](docs/qa/ISSUE20_INPROCESS_NAVIGATION_STRESS.md) | Android 9 View-focus instrumentation and reproducible stress commands |
| [Isolated backup/restore proof](docs/qa/ISSUE20_BACKUP_RESTORE.md) | Separate synthetic QA app, verified restore, conflict gate and checksum tamper rejection |
| [Screenshot regression decision](docs/qa/ISSUE20_SCREENSHOT_TEST_DECISION.md) | Roborazzi vs Paparazzi evaluation, compatibility constraints and staged proof-of-concept plan |
| [Release-gate audit](docs/qa/ISSUE20_RELEASE_GATE_AUDIT.md) | Toolchain, provenance, signing, backup and physical-device blockers |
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

## Credits and licence

CINEFIRETV is a modified version of [Lumora](https://github.com/LumoraPlayer/Lumora) by LumoraPlayer, and a large part of the code comes from that project. It is distributed under the same [PolyForm Noncommercial License 1.0.0](LICENSE): noncommercial use only. See [NOTICE.md](NOTICE.md).
