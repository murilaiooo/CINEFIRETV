# CINEFIRETV V2: ordered development roadmap

Status 2026-10-24: source imported; new cinematic UI design is documented but not yet built. Master contract: [29-section design specification](CINEFIRETV_CINEJOY_TV_REDESIGN_MASTER_SPEC.md).

## P0 — baseline and safety
- [ ] Verify installed Fire TV APK via authorized ADB; confirm category sidebar patch version.
- [ ] Preserve working signed APK and private app data outside Git.
- [ ] Collect privacy-safe screenshots, remote focus traces and playback/RAM baseline.
- [ ] Build/test imported Android project, track known failures, security checks.

## P0 — visual system and remote focus
- [ ] Green-black #04120B original CINEFIRETV background design, tokens, gradients and image crop rules.
- [ ] Compact, TV-safe nav and explicit D-pad focus state machine.
- [ ] Shared virtualized poster, episode, source and channel cards.
- [ ] Device screenshots and controller traversal test.

## P0 — Home, Movies, Series, Details
- [ ] Cinematic hero, visible Continue Watching, source shortcuts and tight horizontal rails.
- [ ] Movies/Series filter chips without permanent left category column.
- [ ] True metadata, provider/quality picker, seasons, episode progress and My List.
- [ ] Correct Back/focus restoration and View All on every shelf.

## P0 — Live TV, EPG, Multiview
- [ ] Keep Live TV category column ALWAYS visible; never add a collapse switch.
- [ ] Native EPG grid and docked preview that does not cover program cells.
- [ ] Favorites, Catch Up, recording/reminders and source alternatives.
- [ ] Validate two-pane multiview; gate third/fourth on hardware and source admission.

## P1 — Search, Discover, Sports and plugins
- [ ] Search landing: large prompt, functional input, existing recent chips, real optional trending posters.
- [ ] Preserve keyboard and Live/Movie/Series/EPG search engine.
- [ ] Preserve Discover catalog-only status, Sports channel mapping and real installed plugins.

## P1 — Settings and approved subtitle enhancements
- [ ] Settings cards/row treatments adapted from screenshot with actual CINEFIRETV controls only.
- [ ] Keep Trakt, Simkl, EPG, backup, providers and working player options.
- [ ] Separately implement user-requested subtitle font/color/edge/size/position/sync editor where formats permit.
- [ ] Never add Watch Party, Febbox, ads, new login system or dummy switches.

## P0 — testing and release
- [ ] Regression coverage for all old menus, focus, settings, player subtitles, 4K, multiview, localization.
- [ ] Profile RAM/images/decoder usage on Hisense Fire TV.
- [ ] Signed in-place update with original authorized key, rollback backup and user-approved screenshot comparison.

Each implementation stage must ship as small reviewable changes with tests, user-visible screenshot evidence, performance notes and exact master-spec section references. New functions are not implied by website references.
