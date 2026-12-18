# Architecture

One Gradle module (`app`) with clean-architecture layers, separated by package under
`io.github.prateekthakur272.xenora`:

```
domain/        Pure Kotlin. Models, repository interfaces, use cases. No Android, no TDLib.
data/          The only layer that touches TdApi. Repository implementations, mappers, TDLib client, push.
presentation/  Compose UI, ViewModels, navigation, theme. Depends on domain only.
di/            Hilt modules that bind repositories and provide the TDLib client.
```

## Data flow

```
TDLib ──updates──▶ TelegramClient ──▶ TelegramStore (in-memory state)
                                         │
              Repository impl ◀──────────┘  (maps TdApi.* to domain models via TdMapper)
                   │
              Use case ──▶ ViewModel ──▶ StateFlow<UiState> ──▶ Composable
                                  ▲                                │
                                  └──────── actions (ChatActions) ─┘
```

- `TelegramClient` owns the TDLib instance, handles authorization state and exposes `request()` and an `updates` flow.
- `TelegramStore` keeps chats, users and chat actions up to date from `Update*` events.
- Repositories translate between TDLib types and domain models. Nothing outside `data/` imports `TdApi`.
- Use cases are thin, single-purpose classes (for example `SendTextMessage`, `SendAttachmentMessage`) and hold the small
  rules, such as trimming text or ignoring blanks.

### Rule: every TDLib update is accounted for

Each `TdApi.Update*` class must either be handled in `TelegramStore` or be listed in
`data/telegram/PassthroughUpdates.kt`. `UpdateCoverageTest` fails the build when a new TDLib version adds an update
that is in neither place.

## Presentation

Each feature folder under `presentation/features/<name>/` follows the same shape:

| Folder | Role |
|---|---|
| `screen/` | `XScreen` wires the ViewModel; `XContent` draws from plain state, so it can be previewed |
| `state/` | `XUiState` data class and `XActions` (callbacks the UI may invoke) |
| `viewmodel/` | Hilt ViewModel exposing a `StateFlow` |
| `composable/` | Smaller pieces: bubbles, sheets, dialogs |

`XContent` never sees a ViewModel. This is what lets `UiPreviewActivity` render screens from sample data.

Shared UI lives in `presentation/common` (icons, tiles, loaders), `presentation/theme` and `presentation/media`.
All icons come from `AppIcons`, backed by vector drawables in `res/drawable/ic_action_*.xml`.

## Premium features

The app never upsells. Premium-only UI is wrapped in `PremiumGate` (`presentation/premium`), which reads TDLib's
`is_premium` option and renders nothing for non-Premium accounts.

## Attachments

```
AttachmentSheet ──pick──▶ system picker / permission
        │                         │
        ▼                         ▼
 AttachmentImport.kt  copies the chosen file into cache/outgoing/ (TDLib needs a real path)
        │                         and reads metadata (video size, audio tags, contact)
        ▼
 OutgoingAttachment (domain sealed type: Video, Audio, File, Location, Contact)
        │
 ChatViewModel.sendAttachment ─▶ SendAttachmentMessage ─▶ MessageRepositoryImpl.sendAttachment ─▶ TdApi.SendMessage
```

Photos use the older `sendPhoto` path. Contacts are read from the picker's one-time grant, so no contacts permission
is needed. Location uses `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`, requested only when the user taps Location.

## Testing

Unit tests live in `app/src/test`. Domain logic is tested with fakes of the repository interfaces; the TDLib coverage
rule above has its own test. UI is checked visually through `UiPreviewActivity`.
