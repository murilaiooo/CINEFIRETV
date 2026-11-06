# Real Live Channel Health Audit: Approved Design

**Date:** 2026-11-05. **Scope:** CINEFIRETV Android 9 emulator only (`emulator-5554`), using the owner's real configured providers and plugins in an isolated debug app.

## Intent and user decisions

Identify which **individual LIVE channel streams** actually play. Hide broken channels permanently in CINEFIRETV's local catalog, reversibly, **never** delete provider accounts, edit provider-hosted playlists, or hide all channels from a provider. Movies, Series and the physical Hisense are outside scope.

- Start playback using the app's actual stream resolver, authentication, headers, quality/version selection and Media3 video player.
- The channel is **PASS immediately** when its exact selected stream renders its first actual video frame, even at 1–2 seconds. Do not wait out the ten-second budget for success.
- Allow **10 seconds maximum per attempt** from Play to first decoded/rendered video frame. A spinner or `STATE_READY` alone is not sufficient proof of a live video.
- If the first attempt times out or fails, retest that *same* version once (another 10-second window) to exclude transient conditions. Test alternative versions separately; a working version keeps that logical channel browsable.
- Never mark a stream healthy because a different provider/version took over automatically. Suspend or attribute automatic fallback during measurement.
- For a definite failure after two trials, add only that provider-specific stream/version to a **reversible hidden list**. If every version is hidden, the composite channel disappears from Live shelves and Live search. A working sibling stays available.
- Distinguish genuine failure/time-out from emulator-only codec/DRM incompatibility, authorization/rate limits, geo restrictions, unsupported plugin protocols, and audio-only content. These are **REVIEW**, not automatically hidden.
- Never issue torrent/magnet resolutions or bypass third-party security controls.

## Data safety and operating environment

- Inspect existing app and git status. Keep the original `I:\codex\lumorav2` user worktree, `com.lumora` signed release app and the physical TV untouched.
- The debug sandbox currently has only **two M3U providers**, not the full personal set. A checksum-verified private November 4 export containing **eight IPTV providers** resides only on the Windows PC under `I:\codex\CINEFIRETV\private\audit\2026-11-04`. Restore into `com.lumora.debug` only after safeguarding its existing state, verifying import, and ensuring data never goes into Git or the public Android storage longer than necessary.
- Stop if import or credentials are invalid; do not claim a stream failed when its provider cannot authorize the test.
- Keep a bounded, sequential audit with a single video decoder. Respect provider connection limits. Persist a resume checkpoint after each stream, and offer safe abort.
- Store hidden identities with a stable **provider scope + stream identity**, not display title or group name. Account for regenerating URLs and duplicate channel names across providers.
- Do not log complete URLs, access tokens, usernames, keys, raw playlists or user screenshots. Local private ledger uses opaque identifiers, status, response category, elapsed time and timestamps. GitHub gets aggregate counts only.

## User-visible outcomes

- Only working/untested/review-needed channels remain visible; confirmed broken individual source variants are hidden.
- A Settings control shows counts and supports **Restore hidden Live channels** (all; optional per-channel controls later). Restore never changes provider configuration.
- A private report records provider-level counts: total, passed, hidden, review, untested, and progress/resume checkpoint. Audit should survive process death, provider refresh and app restart.

## Approaches and selection

1. **Destructive provider-list edits:** rejected, since Xtream/M3U lists are often server-owned, refresh would undo the change, and it risks deleting siblings.
2. **Only temporary dead-stream cooldown:** rejected; current code uses `PREF_DEAD_STREAMS` for an hour and does not remove bad Live cards persistently.
3. **Persistent local per-stream hide + real in-player audit:** selected for reversibility, reliable provider scoping and identical playback behavior to the user's app.

## Acceptance

- Unit tests demonstrate distinct providers with same name/id are not cross-hidden; VOD unaffected; hides persist and restore; refresh and duplicate quality groups behave correctly.
- Instrumentation proves early first-frame PASS, 10-second timeout, one retry, no accidental fallback credit and no auto-hide on unsupported/DRM cases.
- Run a small **real-provider dry-run** with no hiding, review evidence, then a bounded batch with reversible hiding before full sequential scanning.
- Build/test on Windows; report all known 14 QuickJS/JNI JVM baseline failures honestly. No GitHub test runs, no physical-TV testing.
