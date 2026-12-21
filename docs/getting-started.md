# Getting started

## Requirements

- Android Studio (latest stable) or a command line with **JDK 21**
- Android SDK platform **37** (compile and target); `minSdk` is 26 (Android 8.0)
- A Telegram API ID and hash from <https://my.telegram.org/apps>

## Credentials

Put them in `local.properties` at the project root. The file is git-ignored; never commit it.

```properties
TELEGRAM_API_ID=123456
TELEGRAM_API_HASH=0123456789abcdef0123456789abcdef
```

`app/build.gradle.kts` turns them into `BuildConfig.TELEGRAM_API_ID` and `BuildConfig.TELEGRAM_API_HASH`.
Lookup order for each value:

1. `local.properties`
2. an environment variable of the same name (what CI and the release workflow use)
3. `0` / empty, so the project still compiles, but the app cannot sign in

`GOOGLE_AUTH_CLIENT_ID` (optional, enables "Continue with Google") follows the same rule.

## Firebase (optional)

Push notifications and Crashlytics are enabled only when `app/google-services.json` exists. Replace it with your own
Firebase project's file if you fork the app, or delete it to build without Firebase.

## Build and run

```sh
./gradlew :app:installDebug        # install on a connected device or emulator
./gradlew :app:assembleDebug       # APK in app/build/outputs/apk/debug/
```

## Checks

These are the same three steps CI runs:

```sh
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

Reports: `app/build/reports/tests/` and `app/build/intermediates/lint_intermediate_text_report/`.

## Sample-data preview screen (debug builds only)

`UiPreviewActivity` (in `app/src/debug`) draws screens from fake data, with no login. It is how the README
screenshots are made. Launch one with:

```sh
adb shell am start -n io.github.prateekthakur272.xenora/.debug.UiPreviewActivity --es screen chat --ez dark false
```

`screen` values: `chat`, `group`, `attach`, `list`, `list-archive`, `list-search`, `list-select`, `tablet`,
`contacts`, `calls`, `calls-missed`, `settings`, `profile`, `me` (profile with settings rows), `empty`, `loading`. Add `--ez dark true` for the dark theme.
Allow a few seconds for the screen to draw before taking a screenshot.

## Updating screenshots

1. Install a debug build on a device and set it to portrait.
2. Launch each `screen` above, wait ~6 s, then `adb exec-out screencap -p > docs/screenshots/<name>.png`.
3. Crop the status bar so no device or notification icons are shown.

Only use the preview screen for screenshots, so no real chats, names or numbers end up in the repository.
