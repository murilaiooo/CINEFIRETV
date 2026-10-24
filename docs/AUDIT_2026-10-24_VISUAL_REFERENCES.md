# CINEFIRETV V2 | Six-reference visual audit (2026-10-24)

The six user-provided PNGs were individually inspected. They are **web-page screenshots at different raster sizes**, not Android screen pixels or dp. None is to be copied as a production asset. Identified zones below are source-pixel estimates (usually ±8-20 px), not claims about original CSS. Physical TV screenshots remain unavailable.

## Attachment register
| ID | Provided filename | Raster pixels | Scene | Source SHA-256 prefix |
| --- | --- | --- | --- | --- |
| V1 | `image(20261024-080052).png` | 1920×1711 | Search landing and Trending Today posters | `423e08ad26217c68` |
| V2 | `image(20261024-080056).png` | 1173×2048 | Settings (green art state A) | `a0fd47eb1cce101a` |
| V3 | `image(20261024-080101).png` | 1173×2048 | Settings (green art state B) | `eff0644b25c47729` |
| V4 | `image(20261024-080106).png` | 949×2048 | Film detail: Animals | `e711b2ecc7821a8e` |
| V5 | `image(20261024-080114).png` | 1442×2048 | Series detail: Grey's Anatomy | `b511ca632769e99d` |
| V6 | `image(20261024-080119).png` | 480×2048 | Long Home/catalog, hero plus many shelves | `3d92c5d13cdb3cda` |

## V1: Search landing
- Header has left logo/back, floating top-right translucent navigation. Primary question centered approximately y=125-167; search input around x=675-1245, y=191-241. Recent-chip slot around y=270-310; first large grid starts near y=500.
- Two rows of **five** portrait 2:3 posters, visually x≈160-1765 with narrow but clear gutters. Posters are unlabelled when unfocused. Site footer is not part of TV UI.
- Bright satin-green artwork is decorative, not a required continuous video. Sampled near the lower page the near-black/green is distinct from the vivid header.
- **TV adaptation**: meaningful input focus first; query hint names only searchable Live/Films/Series/EPG, not people; show real saved recent searches only, and real artwork only if loaded from an existing provider; otherwise helpful blank state. Keyboard, result filter and BACK restoration remain current native features.
- Avoid direct 5-column 1920-px coordinate transplant; verify card count against logical ~960×540dp viewport and focus-safe margins.

## V2 + V3: Settings, deliberately inspected independently
- Both have exactly 1173×2048 and essentially identical card/text/control layout: top floating bar; central narrow column x≈347-822 (40.5% of width), heading/tabs y≈61-124, Account panel y≈136-355, Appearance y≈371-779, Playback y≈795-1117, Server Order y≈1132-1324, Subtitles y≈1340-1608, then site-only Ads/Febbox.
- The **green satin top art differs clearly** between V2 and V3: RGB absolute differences in upper 100px average ~39/66/17, while lower 470-1950px average differences only ~0.1/0.18/0.06. This is evidence that the decoration changes while the functional layout stays fixed, NOT a reason to ship a continuously animated backdrop.
- Pixel sample on both: main canvas **#04120B** and large panel fill around **#0E1310**. Rounded dark cards, ultra-thin dividers, compact pill controls, grey explanatory text and sparse active green.
- **TV adaptation**: use a persistent, readable left Settings category column (~210-240dp) plus a large right settings panel, never the web's tiny 40.5%-width column. A cropped, static, low-opacity green header only. Real Trakt/Simkl, playback, subtitles, providers, EPG, privacy and backup. Exclude website-only account, Ads, Febbox, arbitrary server reorder, invented theme switch and inert cosmetic controls.
- The native selected setting and **D-pad focus** require separate visual states, not a single green toggle.

## V4: Film details (Animals)
- Full-bleed image/backdrop in top zone: title and compact facts/actions left; dramatic centered actor image, strong bottom black/green scrim. After hero: horizontal circular cast portraits, trailer thumbnails, dense comments and related portrait posters.
- **TV adaptation**: native Play/Resume, existing supported source picker, My List and actual trailer where available; long synopsis starts collapsed to 2-3 lines with reachable More. Cast row uses stable focusable portrait cards only if data exists. Comments from CineJoy must **not** be implemented without an existing supported backend. Keep related media and real provider availability separate.
- Preserve high contrast for title, year, runtime, quality; no copy of original actor images/trailers.

## V5: Series details (Grey's Anatomy)
- Brighter photographic three-panel hero than V4, light text/scrim left and a clear info box right. Main interactive strip is **Episodes**, landscape thumbnail cards, active Season selector and sorting/watched controls. Below are circular cast, web comments and portrait suggestions.
- **TV adaptation**: episode cards are 16:9 with season, episode number, title, duration/progress and watched indication if known; use actual existing season/episode state, provider choice and BACK return memory. Do not copy web comments, invented ratings, or a season sort action that has no backend.
- Hero must be legible with both very dark and bright art, unlike a single uniform overlay. Place focus on Continue or first episode as context requires.

## V6: Long Home/catalog screenshot
- Narrow 480×2048 stitched/full-page web view. Large cinematic hero at top (Spider-Man art) followed by Continue Watching, provider logo row, personalized/recommended shelf and many movie/TV rows. Images are vivid 2:3 posters with minimal UI chrome and tight gutters. Poster shelves are horizontally oriented despite tall capture.
- **TV adaptation**: keep the hierarchy **hero -> Continue Watching -> actual configured sources -> Live Now -> contextually useful shelves**. Use ~8-9 cards only when 960dp width and focus margins permit. Do not hardcode streaming-service logos (Netflix etc.) unless they represent a real configured source. Do not render every website shelf at startup; virtualize and lazy-load to protect memory/4K.
- Website View All controls should map to accessible TV destinations and not form dead D-pad stops.

## Common visual contract and exceptions
- Palette: sampled `#04120B` background, `#0E1310` settings panel; secondary text muted neutral. Green can be backdrop/state; D-pad focus must use a distinct high-contrast ring (amber or accessible light neutral). Artwork must remain color-faithful rather than washed green.
- Logo/footer and screenshots' film artwork are **references only**; CINEFIRETV needs its own artwork/branding and legally available metadata imagery.
- Set stable poster dimensions about 96-110×144-165dp with 8-12dp corners, 12-16dp gutters on a measured ~960×540dp TV logical canvas. Focus ring 2-3dp, scaling at most ~1.04-1.06; selectors must never crop neighbors or move the scroll anchor.
- No perpetual backdrop animation, hover UI, heavy blur shader or Full-Res image decode on every focus change. Prefer low-cost static texture and fallback dark canvas.
- Priority for the **six** references: V6 Home, V4/V5 details, V1 Search, V2/V3 Settings. Live TV, EPG, player, subtitle editor and Multiview are not depicted in these six; their precise TV behavior must come from current code and master spec rather than fabricated pixel comparisons.
- Requested user-visible name **CINEFIRETV** is a separate future identity decision; package/signing safety and attribution remain mandatory. See technical audit and plan.

## Acceptance evidence required later
For each implemented screen: Fire TV native screenshot with measured safe bounds; 200% crop of header/control/poster focus; DPAD LEFT/RIGHT/UP/DOWN/BACK walk; source action parity check; pt-BR/EN text wraps; screenshot with missing art; memory/frame/scroll observations. No claim of pixel-match can be made before these exist.
