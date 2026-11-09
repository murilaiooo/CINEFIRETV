# Personal Lumora releases, changes and migrations

## 2026-11-09: CINEFIRETV 5.8-cinefire.10 (5821)

The signed release was built from the validated `main` feature `HOME_DAILY_FEATURED_REFRESH_2026-11-09` with passing JVM tests, lint, and R8. The Fire TV and Android 9 emulator were upgraded **in place**, preserving user data; 327 previously imported new Live sources and the Cinejoy content files remained available. Home featured movies now refresh once per local calendar day and retry conservatively on failure. A true emulator date-rollover test passed without app restart. The previous 5820 TV APK and external data were preserved privately for recovery. See [current TV baseline](CURRENT_TV_BASELINE.md).


Collected 2026-10-24 from user conversation, saved production artifact names, local Git history and release reports. This is dated provenance, not a full byte-for-byte reconstruction of installed APK content.

| Personal build | Date | Main known purpose |
| --- | --- | --- |
| 5.8 baseline | October 2026 | Original upstream source and baseline behavior |
| personal.2 | 2026-10-21 | Disable personal auto-update prompts |
| personal.5 | 2026-10-21/22 | Correct TMDB key/Discover configuration path on TV; loading not independently guaranteed |
| personal.6 | 2026-10-22 | Larger Home/Films/Series poster cards |
| personal.7 | 2026-10-22 | PT-BR subtitle preference and larger classic yellow/black subtitle styling |
| personal.8 | 2026-10-22 | Fix double/multiple subtitle layers; no local torrent playback |
| personal.9 | 2026-10-22 | Nightfall complete visual refactor: spotlight, menus, focus, player, source/settings/dialogs |
| personal.10 | 2026-10-22 | Bounded Fire OS 7 buffering, async MediaCodec queue, 4K diagnostics |
| personal.11 local source | 2026-10-23/24 | Category collapse removed, categories stay visible on TV; adapter Unicode fixed |
| lumorav2 GitHub import | 2026-10-24 | Custom source baseline + complete V3 design specification, documentation and debug-build validation |

Important local source commits: 1a36c66 (5.8 starting baseline), b32f791 (personal.8 no torrent baseline), 7e0b6e4 (Nightfall tokens), 19c258a (nav rail), 393cc18 (spotlight, details, player), ce8dcde (Search/Settings/guide focus), 7cea743 (loading and episodes), 825b47d (cast, multiview, catch up), 29466ae (personal.9), d5146a4 (focus fallback), a080239 (Fire OS 4K tuning).

Historical installed observation: prior 5.8-personal.9 and 5.8-personal.10 release updates used adb install -r and matching app signature, preserving the app's data and configured lists in spot checks. The 5.8-personal.10 artifact was reported installed as versionCode 5810. **Fresh installed-state verification remains necessary**. The later personal.11 source is NOT confirmed installed on TV.

Historical personal backup on 2026-10-22 included eight IPTV providers, fifteen EPG sources and addon/config references; source activation and list counts later changed. A previously observed IPTV catalog exceeded 1,900 channels. These are HISTORICAL examples, NOT facts about the current device or a license to include any source URLs in Git.

A signed personal.10 production APK is retained privately on the authorized computer. Its previously recorded SHA256 was 99f9dcac1f8841048e4427cfc3494bd8699a619a05c5d315eaf307a5f154f1a4. This hash identifies only that saved build, not the next one. Do not put APKs, ZIP/TAR backups, export files or user config in this repo.

The new design is NOT a shipping release. A native GitHub fork is also not claimed: the user made a standalone empty repository and a derivative source import with attribution.
