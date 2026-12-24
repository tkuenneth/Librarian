# Librarian

*Librarian* recognizes your vinyl records and CDs with the camera and keeps them in a library. The
recognition runs on the device.

<a href='https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22dev.tkuenneth.librarian%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Ftkuenneth%2FLibrarian%22%2C%22author%22%3A%22tkuenneth%22%2C%22name%22%3A%22Librarian%22%7D'><img height="80" alt='Get it on Obtainium' src='artwork/badge_obtainium.png'/></a>

*Scan* shows the camera preview. A press on the camera button recognizes the vinyl record in view. A
record that is not in the library yet can be saved; *Library* shows the saved ones, which can be edited and deleted. The model that reads the covers is Google's
Gemma 4, which the app downloads once (2.5 GB, requires a connection without a data limit).

## Gradle cheat sheet

- `./gradlew :app:assembleDebug` (builds the debug APK)
- `./gradlew :app:testDebugUnitTest` (runs the tests)
- `./gradlew :app:lintDebug` (runs lint)
- `./gradlew :app:testDebugScreenshotTestDefaultTestSuite` (compares the screens with their reference images)
- `ANDROID_SERIAL=<emulator> scripts/test_backup.sh` (backs up, reinstalls and restores the app on an emulator)
- `ANDROID_SERIAL=<serial> scripts/test_records.py` (adds 20 test albums to the debug app, `--remove` deletes them; needs librsvg and ImageMagick)
- `ANDROID_SERIAL=<emulator> ./gradlew :app:generateReleaseBaselineProfile` (updates the baseline profile on an emulator)
- `python3 artwork/render_app_icon.py` (recreates all app icon files; needs librsvg and ImageMagick)
- `python3 artwork/render_github_preview.py` (recreates the GitHub social media preview; needs librsvg and ImageMagick)
- `git tag 0.0.7 && git push origin 0.0.7` (GitHub builds, signs and publishes the APK of that tag)

## Third-party software

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for third-party components and their licenses.
