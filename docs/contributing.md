# Contributing

## Before you open a pull request

Run the same checks as CI and make sure all pass:

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

## Product rules

- No ads, tracking or Premium upsell. Premium-only UI goes inside `PremiumGate` and is hidden otherwise.
- Secrets (`TELEGRAM_API_ID`, `TELEGRAM_API_HASH`) belong in `local.properties`, never in source.
- Screenshots and sample data must be fake; do not commit real chats, names or phone numbers.

## Code conventions

- Respect the layers in [architecture.md](architecture.md): only `data/` may import `org.drinkless.tdlib.TdApi`; `domain/`
  stays pure Kotlin.
- A screen is split into `XScreen` (ViewModel wiring) and `XContent` (draws from plain state and an `XActions` object).
- Add icons to `res/drawable/ic_action_*.xml` and expose them through `AppIcons`; do not import Material icon packs.
- Reuse existing building blocks (`ActionTile`, `SettingsSheetHeader`, `greyPageCardColor()`, ...) so new UI matches the
  app's look.
- New TDLib `Update*` classes must be handled in `TelegramStore` or listed in `PassthroughUpdates.kt`.

## Adding a feature (checklist)

1. Domain: model, repository method, use case.
2. Data: implement it in the repository, mapping to and from TDLib types.
3. Presentation: state, actions, ViewModel, then the `Content` composable.
4. Add a unit test for the domain rule, and a `UiPreviewActivity` screen if the UI is new.
5. Update `docs/features.md`, and the screenshots if the UI changed.
