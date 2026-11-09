# CINEFIRETV: Verified Live source import (2026-11-08)

This document contains **no private stream URLs, tokens, provider credentials, or playlists**. The original lists, generated local M3U files, probing evidence and data backups remain under the git-ignored `private/imports/20261108/verified-lists-task/` folder on the owner's Windows PC.

## Inputs and decisions

| Input | Count | Action |
| --- | ---: | --- |
| Lista 1, existing zLive | 256 working HLS entries | Preserved unchanged; not retested |
| Lista 1, one explicitly broken zLive row | 1 | Remained excluded |
| Lista 1, SportsBite `/247/` endpoints | 217 | Added as a private M3U provider with explicit HLS manifest hints |
| Lista 1, Cinevid CDN-live | 41 | Not imported: timed session URLs are not durable channel sources |
| Lista 1, StreamFree | 4 | Not imported: embedding pages are not directly playable HLS |
| Lista 1, event streams | 95 | Not imported as permanent 24/7 channels |
| Lista 1, DaddyLive proxy catalog | 899 | Not imported: local proxy/dependency unavailable and only five representative streams were individually tested by the original report |
| Lista 2, Roxiestreams | 67 references | One independently verified stable public HLS (beIN SPORTS XTRA) imported. The others did not pass the local probe |
| Lista 2, other six groups | 3,449 references | Not imported; see statuses below |

The seven Lista 2 groups are DamiTV (338), PPV.ST (233), TimStreams (220), Cinevid (1,252), SportsBite (738), Strumyk (668), and Roxiestreams (67), totaling **3,516 listed references**. A sample of 70 URLs was checked from the owner's PC, including the 58 distinct Roxiestreams URLs. Three samples yielded readable HLS manifests and real transport-stream segments, but two were dated SportsBite *event* URLs, not suitable as permanent channels. Only the stable beIN SPORTS XTRA feed was imported from Lista 2.

Sample failure modes: DamiTV and PPV.ST served HTML embeds rather than bare HLS; TimStreams returned HTTP 502; Cinevid and Strumyk returned HTML pages; most Roxiestreams media paths returned HTTP 403. A 200/206 HTTP response alone is **not** proof of playback. No DRM, authentication, anti-bot, or token-generation bypass was implemented.

## Source import and preservation

The private bootstrap imports only local opt-in files, never places their contents in APK assets or repository files, and uses stable provider IDs. Existing zLive, other providers, favorites, hidden-stream decisions, and personal settings remain in place. Each imported entry carries its provider ID; the browse long-press source menu and player's version picker show its provider label.

The saved global `group_channels=false` setting is preserved. Outside explicitly classic/flat mode, imported sources with matching channel identities merge into alternatives, while unrelated existing duplicate rows remain ungrouped. The derived Live cache key was versioned to prevent stale pre-import grouping results.

On the Android 9 emulator with 256 prior source rows: 217 SportsBite entries and one public HLS entry produced **474 source rows, 459 Live cards, 203 additional cards, and 15 alternative source rows merged**. These are catalog/integration counts, **not individual playback certifications**.

## Verification

- Gradle `:app:testDebugUnitTest :app:assembleRelease` passed, including imported-source/legacy-hide/extensionless-HLS regression tests and release lint.
- Signed release installed **only on** `Lumora_FireTV7_API28` via `adb -s emulator-5554 install -r`, preserving emulator app data.
- D-pad flow: Home → Live TV → select → Player → Back; then on-screen Search → type a channel name → D-pad to Live result → Player → Back → next result. Screenshots and hierarchy are saved privately.
- Positive playback: an imported SportsBite `/247/` endpoint produced actual video frames in Media3 on the emulator, independently corroborating H.264/AAC playback in desktop `ffprobe`.
- Known limitation: that tested entry was named Abu Dhabi Sports 1, but the displayed feed watermark identified Abu Dhabi Sports 2. This likely indicates an upstream labeling/content issue; do not treat the display identity as certified.
- Known existing-source failure: a tested zLive ACC Network feed returned HTTP 403 in Media3. This is **not** evidence that the corresponding imported source failed.
- UIAutomator could not capture the on-screen-search hierarchy during some transitions; visual screenshots and D-pad controls were used instead. Do not count unavailable hierarchy as a pass.
- Full 217-channel Android playback coverage and physical Fire OS hardware coverage were **not** claimed. No physical TV connection or installation was attempted.

## Private deployment

The release APK does not contain stream URLs. When explicitly deploying to another device, copy the private M3U files into that app's `files/imports` directory before the first app start, or import them using the existing playlist management UI. Do not push private M3Us to GitHub or ship them inside signed release artifacts.

All test evidence, input inventories, and rollback backups are under the git-ignored `private/imports/20261108/verified-lists-task/` folder. The original app code and private source materials are independent.
