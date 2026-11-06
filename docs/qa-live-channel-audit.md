# Local LIVE channel image audit

## Purpose

Identify individual LIVE entries that never show a video image within ten seconds
on the Android TV emulator, without removing or disabling their providers.

## Test environment

- **Device:** Local Android 9 / API 28 emulator (never the physical TV).
- **App:** Debug package with the user's own providers and settings imported locally.
- **Privacy:** Provider URLs, credentials, backups and per-user audit results remain on
  the local PC and are not checked into Git.
- **Evidence:** The player telemetry shows playback state, sampled network throughput,
  buffered duration, first rendered video frame, and load/error state.

## Binary decision

1. Open each LIVE channel individually in the emulator.
2. If the new stream renders a visible image, record **IMAGE** immediately and advance.
   This is not a buffering or long-term stability test.
3. If ten seconds pass without an image, record **NO_IMAGE_10S** and advance.
4. If the decoder announces a first frame but the screenshot cannot verify a new
   picture (e.g., a stale frame from the previous channel), record **UNCERTAIN**.
   Never hide uncertain channels automatically.
5. If any attempt showed an image, keep that individual channel visible, even if
   another attempt timed out.

## Reversible per-stream exclusions

The hide store persists provider-scoped SHA-256 identities, never stream URLs or
access tokens. It filters raw LIVE entries before quality/version grouping and
invalidates the derived catalog cache when the hide set changes. Films, series
and other entries from the same provider remain untouched.

In debug builds only, an authorized local test can place
`audit-hide-exact-names.txt` (one exact display name per line) under the
debug app's external files directory. On catalog derivation, the app hides a
name only if it identifies **one unique provider-scoped LIVE stream**.
Ambiguous and unavailable names remain pending. Applied names are archived
locally; the full exclusion set is reversible through the hide store.

For an active channel on the **debug emulator only**, Android TV remote key
`KEYCODE_PROG_RED` (ADB keyevent `183`) hides exactly the currently selected
provider-scoped LIVE entry. The audit driver uses this only after a confirmed
`NO_IMAGE_10S` result, never for a visible picture or an inconclusive result.
It is disabled in release builds.

## Limits

A ten-second timeout means *no visible image during this attempt*, not proof
that the source is permanently offline. Temporary network failures may recover.
The audit must not delete provider settings, playlists, credentials or backups.
