# Provenance, security and publication boundaries

## Upstream

This is a noncommercial derivative of [LumoraPlayer/Lumora](https://github.com/LumoraPlayer/Lumora). Preserve original Lumora logo, app name, application identity and copyright notices.

License: PolyForm Noncommercial License 1.0.0, kept at repository root. This is not MIT for the 5.8 release; no commercialization or rebranding is authorized by this repository.

The owner created murilaiooo/lumorav2 as a separate empty GitHub repository with a README, not using GitHub's Fork button. The imported snapshot cannot be represented as a GitHub-native fork. We imported the personally customized source tree with attribution and retained earlier history in its original local working folder. Local branch history spans baseline 1a36c66 through 4K fix a080239, plus uncommitted personal.11 improvements.

Original README retained at docs/UPSTREAM_README.md; existing source copyrights and LICENSE intact.

## Never push

- Signed APKs, signing keystores, keystore.properties, local.properties, credentials or keys.
- Private IPTV playlists, provider/Xtream logins, personal EPG lists, backups, user app databases, QR pairing screenshots.
- Router/Wi-Fi/VPN data, TV IP address, account cookies or local export archives.
- CineJoy original scripts, logos, copyrighted backdrop art or proprietary site resources.

Personal screenshots and backups from the previous repository were intentionally omitted. The English design specification is included.

## Audit caveat

Pre-publication scanning found a Google-API-key-shaped literal in the original upstream GoogleDriveExtractor Kotlin source. It was not copied from the user's personal account and was preserved to avoid breaking a working extractor. This literal is **already present in upstream application code**, not proof of a secret owned by the user. Reassess before any public release or wider access, and consider a separately tested alternative with user-configured build settings.

Other flagged strings are test-only placeholder URLs/tokens in parser and ClearKey unit tests, not real accounts. Do not place any actual source key in documentation, issues or CI logs.

## Working process

- Main is the import baseline. Keep UI redesign changes in reviewable feature branches.
- Before every push: review staged file paths, check for secrets, compile and run relevant tests.
- Do not mix source/provider migration, player buffering experiments and design-only refactoring.
- Never publish private app backups even if the repository is private today.
