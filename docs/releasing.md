# Releasing

Releases are built by [`.github/workflows/release.yml`](../.github/workflows/release.yml) when you push a version tag.
It runs the unit tests, builds a **signed APK and AAB**, verifies the signature, and publishes a GitHub Release with
generated notes, checksums and the R8 mapping file.

## One-time setup

1. **Create a release keystore** (keep it and its passwords somewhere safe; losing it means you can never update
   installed apps signed with it):

   ```sh
   keytool -genkeypair -v -keystore xenora-release.jks -alias xenora \
     -keyalg RSA -keysize 4096 -validity 10000
   ```

2. **Add repository secrets** (Settings → Secrets and variables → Actions):

   | Secret | Value |
   |---|---|
   | `KEYSTORE_BASE64` | `base64 -i xenora-release.jks \| pbcopy` (macOS) or `base64 -w0 xenora-release.jks` (Linux) |
   | `KEYSTORE_PASSWORD` | the keystore password |
   | `KEY_ALIAS` | `xenora` (the alias you chose) |
   | `KEY_PASSWORD` | the key password |
   | `TELEGRAM_API_ID` | from <https://my.telegram.org/apps> |
   | `TELEGRAM_API_HASH` | from <https://my.telegram.org/apps> |

   The workflow fails early, naming any secret that is missing. Never commit the keystore. The two Telegram secrets are
passed to Gradle as environment variables; no `local.properties` is written on the runner.

## Cutting a release

```sh
git tag v1.2.0
git push origin v1.2.0
```

- `v1.2.0` is published as a normal release; a tag with a hyphen, like `v1.2.0-beta.1`, is marked **pre-release**.
- `versionName` is the tag without the leading `v`. `versionCode` is the workflow run number, which always increases.
- Assets: `Xenora-<tag>.apk`, `Xenora-<tag>.aab`, `mapping-<tag>.txt`, `SHA256SUMS.txt`.

Keep the mapping file for each release: it is needed to read obfuscated crash stack traces.

## How signing works

`app/build.gradle.kts` picks the release signing key in this order:

1. **`key.properties`** in the project root, if the file exists (for signing on your own machine).
2. **Environment variables** `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` (what the release
   workflow sets).
3. **Neither**: `assembleRelease` still works but produces an unsigned APK, so ordinary local and CI builds are
   unaffected.

If `key.properties` exists it is used on its own; environment variables are not mixed in.

### Signing locally

Create `key.properties` in the project root (it is git-ignored; never commit it):

```properties
storeFile=/absolute/path/to/xenora-release.p12
storePassword=your-keystore-password
keyAlias=xenora
keyPassword=your-key-password
```

Then run `./gradlew :app:assembleRelease`. A relative `storeFile` is resolved from the project root. The `.p12` and
`.jks` extensions are interchangeable as long as the file is a valid keystore.

Version values can be overridden on any build with `-PversionName=... -PversionCode=...`.
