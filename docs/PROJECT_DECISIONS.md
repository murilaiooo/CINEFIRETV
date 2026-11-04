# Product decisions and accepted constraints

Status codes: REQUIREMENT is requested behavior; SOURCE means observed in checked-in code; HISTORY is dated observation; PROPOSED is a design feature not yet implemented.

| ID | Status | Decision and engineering consequence |
| --- | --- | --- |
| DEC-01 | SUPERSEDED 2026-11-04 | Formerly required Lumora visible branding; superseded by DEC-25. Original source attribution and the com.lumora Android compatibility identity remain. |
| DEC-02 | REQUIREMENT | Preserve every user's provider/source, EPG configuration, plugin, favorite, watched state, preference and credentials across signed upgrades. Never wipe installed data. |
| DEC-03 | SUPERSEDED 2026-11-03 | ~~Live TV categories are PERMANENTLY visible.~~ Replaced by DEC-22: on TV every category is a full-width shelf, no left category column (the portrait phone keeps its rail). |
| DEC-04 | SOURCE | Local personal.11 changes remove collapse utility row and correct adapter glyph corruption; separately preserve portrait-phone handling. |
| DEC-05 | REQUIREMENT | New native TV UI inspired by provided CineJoy screenshots, adapted for D-pad remote and constrained Fire TV hardware; no WebView site clone or protected scripts/artwork. |
| DEC-06 | REQUIREMENT | Any visible action must work with remote; no focus traps, dead menus, inaccessible category tabs or unexplained disappearing nav. Restore focused card/scroll after Back. |
| DEC-07 | REQUIREMENT (EPG part superseded 2026-11-03) | Keep present Live TV, Movies, Series, Sports, Catch Up, recordings/reminders, Favorites, Multiview, Discover, Search, plugins, providers and shares. The Live TV EPG grid/guide in normal browsing is superseded by DEC-23; EPG data, sources, Catch Up, reminders and recordings are kept. |
| DEC-08 | REQUIREMENT | Do not support BitTorrent/magnet playback. A torrent engine was removed, but remaining debrid/plugin magnet references require audit and regression tests. |
| DEC-09 | SOURCE | Personal updates disabled through PERSONAL_UPDATES_DISABLED in current source; cosmetic redesign must not reactivate nagging prompts. |
| DEC-10 | REQUIREMENT | Prefer PT-BR or Portuguese subtitles automatically when available, yellow text with black outline, readable size and exactly one active subtitle layer. |
| DEC-11 | SOURCE + UNVERIFIED RUNTIME 2026-11-04 | Subtitle Find/Appearance/Sync controls and a single-caption rendering path are present in current source. Real-language/format, embedded/external track transitions and one-layer behavior still require emulator and device tests (#20). |
| DEC-12 | REQUIREMENT | Optimize performance without interfering with working 4K playback, decode buffers, underlying player, provider failover or TV software. |
| DEC-13 | HISTORY + REQUIREMENT | Two-pane multiview used; 3–4 panes desired ONLY if CPU/RAM/codec/network/provider limits prove feasible. |
| DEC-14 | REQUIREMENT | Do not add CineJoy-only Watch Party, account login, Febbox, ads or fictional settings/services. |
| DEC-15 | REQUIREMENT | Always keep a safe rollback path: original signing identity and release APK outside Git. No unapproved system/router modifications. |
| DEC-16 | REQUIREMENT | Home button/launcher, physical TV control and HDMI inputs must not regress from Lumora-only UI work. |
| DEC-17 | REQUIREMENT | VPN/router troubleshooting stays separate from app UI changes. A WAX202 bottleneck was plausible but not conclusively proven. |
| DEC-18 | REQUIREMENT | Commit small, testable milestones and document current actual state vs proposals. |
| DEC-19 | REQUIREMENT | No secrets/private backups/credentials/API keys from personal settings in the repository, even private. |
| DEC-20 | REQUIREMENT | Original app's accessible options should remain accessible through clearer Settings screens; no fake toggles or unsupported provider icons. |
| DEC-21 | REQUIREMENT 2026-11-03 (#15) | Strict media types: Live TV = linear channels, Movies = on-demand films, Series = on-demand shows. An M3U `group-title` alone never makes an entry VOD; precedence is tvg-type → Xtream path → 24/7 marker (live) → finite media file → live. See spec 30.1. |
| DEC-22 | REQUIREMENT 2026-11-03 (#16–#18) | Live TV, Movies and Series on TV: no left category sidebar; one full-width horizontal shelf per category, UP/DOWN between shelves, LEFT/RIGHT within; closing "All" shelf keeps every item reachable; exact focus/scroll restore after Details, Player and See All. See spec 30.2. |
| DEC-23 | REQUIREMENT 2026-11-03 (#16) | Live TV shows large 16:9 channel cards by category; no EPG grid, time ruler, "No programme info" cells or docked preview, and no decoder while browsing. OK plays; hold OK = Favourite / Sources / Catch Up when available. Multiview (max 2), failover and channel up/down preserved. |
| DEC-24 | REQUIREMENT 2026-11-03 (#17, #18) | Movies/Series list only real VOD, complete provider catalogs (no first-30 caps), virtualized rows, bounded artwork loading; no duplicate pages or fake controls. |
| DEC-25 | REQUIREMENT 2026-11-04 | Rename visible product to CINEFIRETV and replace launcher/Leanback/splash/in-app visual branding. Preserve applicationId and namespace com.lumora, data, backups, signing path and upstream attribution. |
| DEC-26 | REQUIREMENT 2026-11-04 | Apply Midnight Sapphire color tokens, two-line TV hero title, seeded Movies/Series spotlight and batch-by-batch emulator screenshot/focus verification. Never claim physical TV results from emulator tests. |
| DEC-27 | RELEASE GATE 2026-11-04 | GitHub `LICENSE` is currently empty despite Lumora derivative source. Verify original notices, rights and distribution terms before any public/signed release; a closed, unmerged prior PR #11 is not proof of resolution. |
| DEC-28 | REQUIREMENT 2026-11-04 | Treat #15–#18 as active screen/data acceptance contracts and #20 as the QA umbrella. Completed code, emulator observation and production acceptance are separate statuses. |

A historical observation is not continuous verification. If multiple requirements conflict, preserve functioning app and user data, then explicitly document tradeoffs rather than silently removing features.
