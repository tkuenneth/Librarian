# Librarian

*Librarian* recognizes your vinyl records and CDs with the camera and keeps them in a library. The
recognition runs on the device.

<a href='https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22dev.tkuenneth.librarian%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Ftkuenneth%2FLibrarian%22%2C%22author%22%3A%22tkuenneth%22%2C%22name%22%3A%22Librarian%22%7D'><img height="80" alt='Get it on Obtainium' src='artwork/badge_obtainium.png'/></a>

*Scan* shows the camera preview. A press on the camera button recognizes the vinyl record in view. A
record that is not in the library yet can be saved; *Library* lists the saved ones. The model that reads the covers is Google's
Gemma 4, which the app downloads once (2.5 GB, requires a connection without a data limit).

## Build

- `./gradlew :app:assembleDebug` (builds the debug APK)
- `./gradlew :app:testDebugUnitTest` (runs the tests)
- `./gradlew :app:lintDebug` (runs lint)
- `./gradlew :app:testDebugScreenshotTestDefaultTestSuite` (compares the scan screen with its reference images)
- `ANDROID_SERIAL=<emulator> scripts/test_backup.sh` (backs up, reinstalls and restores the app on an emulator)

## Release

- `git tag 0.0.4 && git push origin 0.0.4` (GitHub builds, signs and publishes the APK of that tag)

## License

Licensed under the [Apache License 2.0](LICENSE).
