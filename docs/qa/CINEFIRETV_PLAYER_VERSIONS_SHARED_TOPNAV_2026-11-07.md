# CINEFIRETV: Player Versions indicators and shared TV navigation

**Date:** 2026-11-07. **Test target:** Android 9 / API 28 emulator `emulator-5554` only. **Branch:** `main`.

## Problems observed

- **Versions** inside the player used a standard Android single-choice list and displayed no green/red/yellow availability indicators, although **Procurar fontes** already rendered native colored circles.
- **TV ao vivo**, Sports and Catch Up used the older navigation header, while catalog Home, Films and Series used the Cinejoy-inspired header. The difference included layout, dimensions, button order and selected-state styling.

## Implemented fixes

### Player

- Replaced the film, series, live-channel and torrent-release **Versions** rows with a shared native `CheckedTextView` row adapter, preserving selected radio buttons, focus, D-pad behavior and click actions.
- Native 12dp colored circles use exactly the existing `StreamSourceHealth` evidence:
  - **Green:** recent verified media-segment bytes or successful real playback.
  - **Red:** recent confirmed failure. A successful HTTP-only check cannot erase a subsequent real player error.
  - **Yellow:** unverified, unsupported, or expired evidence. A source never becomes green merely by appearing in search results.
- Per-URL direct library/provider version identifiers include media type, item, season, episode and the stream URL, without conflating one episode/provider with another.
- In-player checks start only after the picker appears, run in parallel with at most three concurrent probes, cap probing to eight unique candidates and repaint the menu in place. They do not block selecting a source.
- "Buscar e reproduzir" and the grouped torrent submenu are **actions**, not individual streams; no misleading source dot is attached to them.
- Added playback confirmation after the player actually advances, and per-version failure events.
- Fixed a stale-status bug: once a failed stream later succeeds, expiry of its green status returns to yellow rather than resurrecting an older red status.

### Shared top navigation

- Introduced **`CatalogTopBar`**, a single reusable implementation of the exact same seven controls (brand, Início, TV ao vivo, Filmes, Séries, Search, Settings, Mais).
- Both the native catalog and the Live TV/Sports/Catch Up browse paths now instantiate this same header class; the older duplicate `NavRail` header is hidden while the shared one is visible.
- Switching tabs preserves position, height, horizontal spacing, selected state and focus behavior; the user does not see two simultaneous headers.
- The Live TV submenu remains available for its unique operations, including Multiview and Catch Up, attached to the visible shared Live button. Sports remains reachable via **Mais** when enabled.
- Existing IPTV channels, provider settings, hidden-channel keys, and the media content under the navigation were not modified.

## Verified in actual Android emulator

- Gradle `:app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest`: **BUILD SUCCESSFUL**.
- `sourcehealth` instrumentation: **PASS**, exact-source isolation, unknown yellow, confirmed failure red, real playback green, expiration yellow, state restoration.
- `topheader` instrumentation: **PASS** for **Home → Live → Movies → Series → Live → Sports → Home**. Same header class, exact same dimensions/location, seven controls, live content visible, and no overlapping old header.
- `versiondots` instrumentation: **PASS twice in succession**, actual Cinejoy **Pulp Fiction** HLS movie played with Media3. In-player Versions dialog opened and showed a **native green Cinejoy dot**, verifying 416 expected green pixels in the actual emulator screenshot on both runs, plus matching accessibility status.
- Android 9 can occasionally return a null accessibility root for a visible dialog. The QA runner independently verifies the rendered screenshot pixel color, avoiding false test failures from that emulator instrumentation issue.
- Physical Hisense TV was **not** touched or updated. Production release remains as previously installed.

## Captures (real emulator, no mockups)

### Home
![Home with shared top header](player-versions-topnav-20261107/qa-shared-topbar/01-native-home.png)

### TV ao vivo
![Live TV with identical shared top header](player-versions-topnav-20261107/qa-shared-topbar/02-live-tv.png)

### Filmes
![Films with shared top header](player-versions-topnav-20261107/qa-shared-topbar/03-movies.png)

### Séries
![Series with shared top header](player-versions-topnav-20261107/qa-shared-topbar/04-series.png)

### TV ao vivo, on return
![Live after returning from Series](player-versions-topnav-20261107/qa-shared-topbar/05-live-return.png)

### Esportes
![Sports with same top header](player-versions-topnav-20261107/qa-shared-topbar/06-sports.png)

### Real in-player Versions, Cinejoy status green
![Cinejoy green status dot inside real player Versions picker](player-versions-topnav-20261107/07-player-versions-cinejoy-green.png)

## Scope limitations

The header audit covers the six named primary browsing routes plus the returning Home route; it does not claim visual inspection of every individual settings/overlay screen. Playback health is evidence for specific URLs and episodes at a point in time, **not** proof that every minute, audio track or subtitle will play indefinitely.
