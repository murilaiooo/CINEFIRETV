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
| Lista 2, SportsBite additional `/247/` | 148 distinct candidates | 109 confirmed HLS with real segments and imported; 39 failed validation |
| Lista 2, remaining HTML/embed/blocked sources | 3,301 references | Excluded: not demonstrated as stable and directly playable HLS |

The seven Lista 2 groups are DamiTV (338), PPV.ST (233), TimStreams (220), Cinevid (1,252), SportsBite (738), Strumyk (668), and Roxiestreams (67), totaling **3,516 listed references**. A sample of 70 URLs was checked from the owner's PC, including the 58 distinct Roxiestreams URLs. Three samples yielded readable HLS manifests and real transport-stream segments, but two were dated SportsBite *event* URLs, not suitable as permanent channels. The initial import included only the stable beIN SPORTS XTRA feed from Lista 2. A follow-up audit identified **148 separate SportsBite `/247/` endpoints absent from Lista 1**, probed each manifest and segment, and found **109 independently media-valid sources**, with **14 HTTP-unavailable and 25 segment-unavailable**. A spread of 20 of the 109 sources was additionally checked with FFmpeg and **all 20 decoded a real video frame**. Those 109 sources are imported through a separate private M3U provider in release 5820. The 590 additional SportsBite embeds are not considered direct HLS.

Of 3,516 Lista 2 references, **110 were imported** (109 SportsBite `/247/` and one Roxiestreams public HLS); **3,406 remain unimported**. Most HTML/embed entries were classified by URL structure and representative requests, **not individually verified as permanently dead**.

Sample failure modes: DamiTV and PPV.ST served HTML embeds rather than bare HLS; TimStreams returned HTTP 404/502; Cinevid and Strumyk returned HTML pages; most Roxiestreams media paths returned HTTP 403. A 200/206 HTTP response alone is **not** proof of playback. No DRM, authentication, anti-bot, or token-generation bypass was implemented.

## Source import and preservation

The private bootstrap imports only local opt-in files, never places their contents in APK assets or repository files, and uses stable provider IDs. Existing zLive, other providers, favorites, hidden-stream decisions, and personal settings remain in place. Each imported entry carries its provider ID; the browse long-press source menu and player's version picker show its provider label.

The saved global `group_channels=false` setting is preserved. Outside explicitly classic/flat mode, imported sources with matching channel identities merge into alternatives, while unrelated existing duplicate rows remain ungrouped. The derived Live cache key was versioned to prevent stale pre-import grouping results.

On the Android 9 emulator with 256 prior source rows, the first pass (217 SportsBite entries and one public HLS) produced **474 source rows, 459 Live cards, 203 additional cards, and 15 alternative source rows merged**. The second pass imported **109 further SportsBite sources** from Lista 2. Final release 5820: **583 source rows, 552 Live cards**, representing **327 additional source rows, 296 new cards and 31 alternative source rows merged** versus the original 256. Catalog counts are not individual Android playback certifications.

## Verification

- Gradle `:app:testDebugUnitTest :app:assembleRelease` passed, including imported-source/legacy-hide/extensionless-HLS regression tests and release lint.
- Signed release installed **only on** `Lumora_FireTV7_API28` via `adb -s emulator-5554 install -r`, preserving emulator app data.
- D-pad flow: Home → Live TV → select → Player → Back; then on-screen Search → type a channel name → D-pad to Live result → Player → Back → next result. Screenshots and hierarchy are saved privately.
- Positive playback: an imported SportsBite `/247/` endpoint produced actual video frames in Media3 on the emulator (Lista 1), independently corroborating H.264/AAC playback in desktop `ffprobe`. From the second import, **ESPN 5 BRAZIL** also produced decoded video in the emulator; the frame showed an advertisement, so channel identity cannot be inferred solely from that screenshot.
- Known limitation: that tested entry was named Abu Dhabi Sports 1, but the displayed feed watermark identified Abu Dhabi Sports 2. This likely indicates an upstream labeling/content issue; do not treat the display identity as certified.
- Known existing-source failure: a tested zLive ACC Network feed returned HTTP 403 in Media3. This is **not** evidence that the corresponding imported source failed.
- Android limitation: newly imported **USA NETWORK** (Lista 2) passed PC manifest/segment validation and FFmpeg decoding, but Media3 received HTTP 403 on the emulator. Its Fire TV playability is **not established**. Other imported sources must not be declared Android-playable solely from PC probing. This provider remains separate and removable, and a 403 is never treated as a working stream.
- UIAutomator could not capture the on-screen-search hierarchy during some transitions; visual screenshots and D-pad controls were used instead. Do not count unavailable hierarchy as a pass.
- Full individual Android playback coverage for all 326 imported SportsBite references and physical Fire OS hardware coverage were **not** claimed. No physical TV connection or installation was attempted.

## Private deployment

The release APK does not contain stream URLs. When explicitly deploying to another device, copy the private M3U files into that app's `files/imports` directory before the first app start, or import them using the existing playlist management UI. Do not push private M3Us to GitHub or ship them inside signed release artifacts.

All test evidence, input inventories, and rollback backups are under the git-ignored `private/imports/20261108/verified-lists-task/` folder. The original app code and private source materials are independent.


## Random Lista 2 follow-up (2026-11-08, late evening)

A reproducible random sample (seed `202611082331`) tested **115 distinct source URLs**, distributed across all seven Lista 2 groups, without using the physical TV.

| Group | Sample | Result |
| --- | ---: | --- |
| DamiTV | 15 | 15 HTML/player pages, not direct HLS |
| PPV.ST | 15 | 15 HTML/player pages, not direct HLS |
| TimStreams | 15 | 13 HTTP 502, 2 HTTP 404 |
| Cinevid | 15 | 15 HTML/player pages, not direct HLS |
| Strumyk | 15 | 15 HTML/player pages, not direct HLS |
| SportsBite | 26 | 26 connection errors; later diagnostic requests timed out |
| Roxiestreams | 14 | 13 HTTP 403, 1 valid HLS with a decoded video frame |

**No new usable source was discovered or imported** in this pass. The lone successful Roxiestreams feed, beIN SPORTS XTRA, was already integrated. The other 114 were not proven playable; HTML/embed sources are unverified for supported Android playback rather than permanently declared broken.

The SportsBite sample contained both previously validated and unimported source URLs. Six diagnostic probes timed out on the Windows PC; a separate real Android attempt generated a 15-second connection timeout. This is a present access failure, **not proof of expired URLs**. No existing streams were removed or hidden.

### Android player checks without app restarts

Using the actual CINEFIRETV search field and D-pad result navigation:
- `A SPOR TR` and `ESPN 3 NETHERLANDS`: both attempts stayed in buffering; the latter logged a SportsBite host timeout. Screenshots appeared to display an ESPN 6 feed but showed the exact same background pixels in four independent screen regions, with only a changing spinner. These **did not demonstrate new stream playback**.
- `beIN SPORTS XTRA`: playback actually started. Frames captured ~3 seconds apart showed different video content with the correct channel watermark and no buffering spinner.

**Player UX regression found:** the fullscreen video surface can retain an old video frame while a new source is buffering. A screenshot showing a TV image is not proof of a successful switch. The source must reach actual decoded moving video, and the channel identity must match. This issue remains open for a targeted UI fix; do not confuse old frames with newly validated streams.

Detailed per-source observations and screenshots are saved exclusively in the git-ignored `private/imports/20261108/verified-lists-task/` directory. The current signed release is still build **5820**; no physical TV was accessed or modified.
