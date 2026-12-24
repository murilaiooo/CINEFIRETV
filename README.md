# CINEFIRETV

A remote-first player for Android TV and Fire TV. It brings the live channels, films, series and media servers you configure together in one interface built for the sofa.

The app ships without accounts, playlists or service keys. You add your own sources, and they stay on your device.

## What it does

- **Live TV** in full-width category shelves, with programme information when a guide is available.
- **Films and series** with artwork, genres, watch progress, seasons and next episode.
- **One search** across channels, films and series. Going back returns to the same query, result and position.
- **Sports** schedule, matched to the channels you have.
- **Several sources for one title.** The app asks them what they serve before opening one, and moves on when a source is silent.
- **Player** with subtitles, audio tracks, versions, quality, speed and resume.
- **Sources:** M3U, Xtream, Stalker, Jellyfin, Plex, SMB, WebDAV and compatible add-ons.
- **Backup and restore** of settings, sources and history.

## Install and update

Download the APK from [Releases](https://github.com/murilaiooo/CINEFIRETV/releases) and install it on the TV. After that the app checks this page for new versions, and Settings, About has a manual check. An update is installed over the current version, so sources, favourites, history and settings stay.

Do not uninstall the old version first: uninstalling erases that data.

Film and series artwork and descriptions come from TMDB. The published APK has no TMDB key, so the app asks for your own free key when it needs one.

## Visual identity

The **Midnight Sapphire** design uses a near-black navy canvas, soft sapphire actions, bright D-pad focus and distinct live-status red. A custom open-C/play symbol appears in the app icon, TV launcher banner and navigation.

| Role | Color |
| --- | --- |
| Canvas | `#080D18` |
| Surface | `#161E2E` |
| Primary action | `#98AFFF` |
| Focus | `#D4E0FF` |
| Main text | `#F5F7FD` |
| Live status | `#F06472` |

See [DESIGN.md](DESIGN.md) for tokens, typography, components and focus rules.

## Screenshots

Captured on an Android 9 TV emulator. They show the interface and do not mean that any given channel or title is available.

| Home | Continue watching and services |
| --- | --- |
| ![Home](docs/screenshots/01-home.png) | ![Continue watching and streaming services](docs/screenshots/02-continue-watching.png) |
| **Films** | **Series** |
| ![Films](docs/screenshots/03-films.png) | ![Series](docs/screenshots/04-series.png) |
| **Series page** | **Search** |
| ![Series page with seasons and episodes](docs/screenshots/05-series-page.png) | ![Search with on-screen keyboard](docs/screenshots/06-search.png) |

## Build

Requires JDK 17 or later and the Android SDK.

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
```

The plugin-engine tests need the QuickJS native library. They are skipped on a computer without it and run on an Android emulator instead (`-e testMode jsplugins`).

`tools/build-verified-release-win.cmd` runs the unit tests and builds the signed release. Signing material is read from local files that Git ignores. Service keys enter an APK only with `-PembedServiceKeys=true`, and an APK built that way must never be published.

The package name stays `com.lumora`. Changing it would cut existing installations off from their data and updates.

## Documentation

| Document | Subject |
| --- | --- |
| [DESIGN.md](DESIGN.md) | Tokens, type, components and focus rules |
| [Feature map](docs/FEATURE_AND_CODE_MAP.md) | Which module does what |
| [Product decisions](docs/PROJECT_DECISIONS.md) | Accepted behaviour and compatibility |
| [Operations and recovery](docs/OPERATIONS_AND_RECOVERY.md) | Backup, signing and safe upgrades |
| [Playback findings](docs/PLAYBACK_AND_DEVICE_FINDINGS.md) | Fire OS and Media3 observations |
| [Security and provenance](docs/SECURITY_AND_PROVENANCE.md) | Source lineage and privacy rules |
| [Changelog](CHANGELOG.md) | What changed in each version |

## Credits and licence

CINEFIRETV is a modified version of [Lumora](https://github.com/LumoraPlayer/Lumora) by LumoraPlayer, and a large part of the code comes from that project. Original copyright notices are kept. It is distributed under the same [PolyForm Noncommercial License 1.0.0](LICENSE): noncommercial use only. See [NOTICE.md](NOTICE.md).

This project grants no rights to third-party media, services or trademarks.
