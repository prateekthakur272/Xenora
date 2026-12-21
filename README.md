# Xenora

A native Android Telegram client built with Kotlin, Jetpack Compose and [TDLib](https://core.telegram.org/tdlib).
Free, open source, **ad-free**, with no Premium upsell dialogs. Aims to be a Telegram X-like client with a cleaner UI
that works on phones, foldables and tablets.

<p align="center">
  <img src="docs/screenshots/chats-light.png" width="230" alt="Chat list">
  <img src="docs/screenshots/chat-light.png" width="230" alt="Conversation">
  <img src="docs/screenshots/attach.png" width="230" alt="Attachment sheet">
</p>

## Features

- **Chats**: folders, archive, filters (groups, channels, bots), search, multi-select, unread and mute indicators.
- **Conversations**: text, photos, videos and files; replies, edits, forwarding, deleting (for me / for everyone),
  pinning, message links, in-chat search, typing indicators and delivery status.
- **Attachments**: gallery (photo or video), files, music, current location and contacts, from one Attach sheet.
- **Secret chats**: end-to-end encrypted chats with key verification and auto-delete timers.
- **Calls**: call history (voice and video, with All / Missed filters); tap a call to open that chat.
- **Profiles and contacts**: other people's profiles, contact list, blocking and reporting.
- **Profile tab**: your own profile with settings underneath: account, appearance (system / light / dark), privacy,
  notifications and open-source licenses.
- **Adaptive layout**: single-pane on phones, list + conversation side by side on wide screens.
- **Premium features stay hidden** unless the account really has Premium (see `PremiumGate`).

## Screenshots

All screenshots use sample data from the debug-only preview screen, not real accounts.

| Chats | Chat | Chat (dark) |
|---|---|---|
| <img src="docs/screenshots/chats-light.png" width="240"> | <img src="docs/screenshots/chat-light.png" width="240"> | <img src="docs/screenshots/chat-dark.png" width="240"> |

| Group | Contacts | Profile |
|---|---|---|
| <img src="docs/screenshots/group.png" width="240"> | <img src="docs/screenshots/contacts.png" width="240"> | <img src="docs/screenshots/profile.png" width="240"> |

| Calls | Missed calls | Profile and settings |
|---|---|---|
| <img src="docs/screenshots/calls.png" width="240"> | <img src="docs/screenshots/calls-missed.png" width="240"> | <img src="docs/screenshots/me.png" width="240"> |

| Dark chat list |
|---|
| <img src="docs/screenshots/chats-dark.png" width="240"> |

Wide screens show the list and the conversation together:

<img src="docs/screenshots/tablet.png" width="720" alt="Tablet layout">

## Getting started

Requirements: Android Studio (latest stable) with JDK 21, and Android SDK 37.

1. Get an API ID and hash at <https://my.telegram.org/apps>.
2. Add them to `local.properties` (this file is git-ignored):

   ```properties
   TELEGRAM_API_ID=123456
   TELEGRAM_API_HASH=0123456789abcdef0123456789abcdef
   ```

3. Build and run:

   ```sh
   ./gradlew :app:installDebug
   ```

If `local.properties` has no value, the build reads the environment variable of the same name. With neither, the app
still builds (it falls back to `0` / empty), but it cannot sign in to Telegram.
More detail in [docs/getting-started.md](docs/getting-started.md).

## Documentation

| Doc | Contents |
|---|---|
| [Getting started](docs/getting-started.md) | Setup, credentials, running, tests, the sample-data preview screen |
| [Architecture](docs/architecture.md) | Layers, package layout, how TDLib data flows to the UI |
| [Features](docs/features.md) | What each screen does and how attachments work |
| [Releasing](docs/releasing.md) | Signing secrets, tagging a release, what the workflow publishes |
| [Contributing](docs/contributing.md) | Conventions, checks to run, how to add a feature |

## Tech stack

Kotlin · Jetpack Compose (Material 3) · TDLib (`io.github.tdlib-android:core`) · Hilt + KSP · Coroutines / Flow ·
Navigation Compose · Coil · Media3 · Firebase Cloud Messaging and Crashlytics (optional).

## Continuous integration

Every push and pull request runs unit tests, lint and a debug build via
[GitHub Actions](.github/workflows/ci.yml). No secrets are needed. Pushing a `v*` tag builds a signed release and
publishes it to GitHub Releases ([how](docs/releasing.md)).

## License

No license file has been added to the repository yet. Add one (for example MIT or GPL-3.0) before accepting outside
contributions or redistributing. Third-party libraries are listed in the app under Profile → Open source licenses.

Xenora is an unofficial client and is not affiliated with Telegram.
