# Build and release policy

CINEFIRETV is a noncommercial derivative of Lumora in a public repository. It is not the upstream Lumora release repository.

## Where things run

- Tests, builds and emulator checks run on the owner's PC. GitHub Actions is not used for releases.
- The upstream release workflow is disabled and kept for reference in `docs/UPSTREAM_RELEASE_WORKFLOW.reference.yml.txt`. It must never be enabled here: it signs and mirrors to the original author's hosts.

## Publishing a version

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts` and describe the version in `CHANGELOG.md`.
2. Run the unit tests and build the signed release with `tools/build-verified-release-win.cmd`. Do **not** pass `-PembedServiceKeys=true`: that puts personal service keys in the APK.
3. Check the APK: package `com.lumora`, the signing certificate of the installed version, no service keys and no personal source lists.
4. Install it over the previous version on the emulator and confirm that sources, favourites, history and settings survive.
5. Keep the previous signed APK locally for rollback.
6. Push to `main` with `[skip ci]`, then create the release with tag `vX.Y.Z` and exactly one `.apk` attached. The app finds it from there (`data/update/AppUpdateChecker.kt`): the tag must be numeric and the release neither draft nor prerelease.

Installing on the physical TV needs the owner's permission each time, unless the owner updates it from inside the app.
