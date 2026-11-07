# CINEFIRETV: honest pre-play source verification
Date: 2026-11-07. Branch: codex/movie-link-import-20261107.

## Problem
A source returned by a plugin, embed site, Stremio addon or Cinejoy did not prove that
the source could deliver real media. Marking every direct result green was misleading.
Requiring the user to play each movie to obtain a green indicator was also cumbersome.

## Fix
- **Green:** recent real Media3 playback advanced at least 1.5 s, OR a fresh background
  preflight received recognizable media bytes from the HLS media playlists and first
  video segment, including the audio initialization and first audio segment when the
  master provides separate audio.
- **Red:** the actual player has failed recently (this overrides any later HTTP-only
  success), or the preflight received a definitive unavailable HTTP status (404 / 410).
- **Yellow:** no evidence yet, timeout, blocked embed page, ambiguous response,
  page with HTTP 200 but no media data, or an addon/plugin that cannot be verified
  cheaply. HTTP 403 alone is inconclusive because probing and playback may use
  different access rules. All statuses are per exact movie and source identity.
- The search checks up to eight distinct source families with a limit of three
  simultaneous preflights. Each preflight has a five-second budget, running on the
  IO dispatcher in parallel with existing provider searches, without delaying the
  source-picker dialog. The native colored dots refresh in place as results arrive.
- Last preflight evidence remains cached for 20 minutes; verified playback proof
  for 30 minutes; actual playback failures take precedence for one hour.
  Provider success and failure history continues to influence fallback ranking.
  Cinejoy remains the first source when it has not failed for that movie.
- The HLS probe uses actual HTTP Range bytes, validates an HLS manifest, follows
  the first available variant playlist and reads MP4/CMAF/TS signatures from an
  initialization fragment and video segment. Audio is checked where the master
  advertises a separate audio rendition. Cinejoy's `.png` segment names are in
  fact ISO BMFF/CMAF fragments; URL extensions cannot establish media type.
- A direct stream with no .mp4 suffix can still be verified by media magic bytes.
  HTML login pages, anti-bot interstitials and other non-media responses do not pass.
  Unresolved plugins and slow embed providers remain yellow rather than getting
  a false green.

## Tests (Android 9 emulator only; physical TV never touched)
- JVM tests: **527 passed, 0 failures**. Added three parser/media-signature
  tests demonstrating that an HTTP 200 HTML response is not a video.
- SourceHealthAudit: PASS, with unplayed-yellow, verified-green, failed-red,
  cross-title isolation, expiring evidence and state restoration.
- **SourcePreflightAudit: PASS 6/6**, against six distinct original user-provided
  Cinejoy HLS URLs, without launching the player:
    - Parasite (2019), TMDB 496243
    - Django Unchained (2012), TMDB 68718
    - Mad Max: Fury Road (2015), TMDB 76341
    - Toy Story (1995), TMDB 862
    - The Lion King (1994), TMDB 8587
    - Everything Everywhere All at Once (2022), TMDB 545611
- A negative-control check of an unchanged actual HLS URL with the known malformed
  trailing-slash Origin was rejected. No guessed URLs or simulated media responses
  were used for the six preflight successes.
- Earlier VerifiedMoviePlaybackAudit also PASS 10/10 actual movie streams reaching
  confirmed Media3 playback, independently of the new preflight.

## Limitations
This is evidence of a working **sample at the time of checking**, not a guarantee
that the entire film, alternative bitrates, all audio tracks, subtitles, DRM or
device-specific decoding will work. Embedded sites that need slow login/JavaScript
resolution cannot be honestly marked green by a simple URL check. Yellow is the
correct status when a quick non-playing check cannot establish real media delivery.

The new debug build is installed only on emulator-5554. Do not change the physical
Hisense TV or main branch without a new explicit deployment request.
