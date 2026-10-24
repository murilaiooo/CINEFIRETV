# Product decisions and accepted constraints

Status codes: REQUIREMENT is requested behavior; SOURCE means observed in checked-in code; HISTORY is dated observation; PROPOSED is a design feature not yet implemented.

| ID | Status | Decision and engineering consequence |
| --- | --- | --- |
| DEC-01 | REQUIREMENT | Preserve Lumora name, original source notices, package com.lumora and noncommercial license. |
| DEC-02 | REQUIREMENT | Preserve every user's provider/source, EPG configuration, plugin, favorite, watched state, preference and credentials across signed upgrades. Never wipe installed data. |
| DEC-03 | REQUIREMENT | Live TV categories are PERMANENTLY visible. No hide/collapse setting. Movies/Series can use full-width cinematic rails instead. |
| DEC-04 | SOURCE | Local personal.11 changes remove collapse utility row and correct adapter glyph corruption; separately preserve portrait-phone handling. |
| DEC-05 | REQUIREMENT | New native TV UI inspired by provided CineJoy screenshots, adapted for D-pad remote and constrained Fire TV hardware; no WebView site clone or protected scripts/artwork. |
| DEC-06 | REQUIREMENT | Any visible action must work with remote; no focus traps, dead menus, inaccessible category tabs or unexplained disappearing nav. Restore focused card/scroll after Back. |
| DEC-07 | REQUIREMENT | Keep present Live TV/Guide, Movies, Series, Sports, Catch Up, recordings/reminders, Favorites, Multiview, Discover, Search, plugins, providers and shares. |
| DEC-08 | REQUIREMENT | Do not support BitTorrent/magnet playback. A torrent engine was removed, but remaining debrid/plugin magnet references require audit and regression tests. |
| DEC-09 | SOURCE | Personal updates disabled through PERSONAL_UPDATES_DISABLED in current source; cosmetic redesign must not reactivate nagging prompts. |
| DEC-10 | REQUIREMENT | Prefer PT-BR or Portuguese subtitles automatically when available, yellow text with black outline, readable size and exactly one active subtitle layer. |
| DEC-11 | PROPOSED | New subtitle appearance controls and preview are user-requested additions but NOT implemented. Test format limitations; keep as separate work package. |
| DEC-12 | REQUIREMENT | Optimize performance without interfering with working 4K playback, decode buffers, underlying player, provider failover or TV software. |
| DEC-13 | HISTORY + REQUIREMENT | Two-pane multiview used; 3–4 panes desired ONLY if CPU/RAM/codec/network/provider limits prove feasible. |
| DEC-14 | REQUIREMENT | Do not add CineJoy-only Watch Party, account login, Febbox, ads or fictional settings/services. |
| DEC-15 | REQUIREMENT | Always keep a safe rollback path: original signing identity and release APK outside Git. No unapproved system/router modifications. |
| DEC-16 | REQUIREMENT | Home button/launcher, physical TV control and HDMI inputs must not regress from Lumora-only UI work. |
| DEC-17 | REQUIREMENT | VPN/router troubleshooting stays separate from app UI changes. A WAX202 bottleneck was plausible but not conclusively proven. |
| DEC-18 | REQUIREMENT | Commit small, testable milestones and document current actual state vs proposals. |
| DEC-19 | REQUIREMENT | No secrets/private backups/credentials/API keys from personal settings in the repository, even private. |
| DEC-20 | REQUIREMENT | Original app's accessible options should remain accessible through clearer Settings screens; no fake toggles or unsupported provider icons. |

A historical observation is not continuous verification. If multiple requirements conflict, preserve functioning app and user data, then explicitly document tradeoffs rather than silently removing features.

## Owner update — 2026-10-24 (identity permission only)
The owner now allows the future **CINEFIRETV** visual/product name. This supersedes the *owner preference* portion of DEC-01 saying the visible app name can never change. It does **not** cancel DEC-01's original work attribution/license, DEC-02 data safety or DEC-15 signer/update requirements. The imported source currently enforces Lumora identity via a Gradle check; resolve this conflict only in a separately reviewed, tested branding PR. Audit/preparation work does not change any production identifiers or assets.
