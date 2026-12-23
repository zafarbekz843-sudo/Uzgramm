# UZGRAM upstream migration notes

## Target

Migrate the Android client UI and application structure to the open-source Telegram Android client maintained at https://github.com/DrKLO/Telegram, while retaining UZGRAM's own application identity:

- Android application ID: `com.uzgram.app`
- Display name: `UZGRAM`
- Minimum Android version: API 26 (must be checked against the selected upstream revision)
- UZGRAM icon and clearly unofficial branding
- Preserve Telegram's upstream license notices and all required third-party notices.

## Important current-state note

The existing `main` branch is a small Jetpack Compose + TDLib prototype. A successful debug build proves only that this prototype compiles; it does not prove complete Telegram functionality, persistent login, sticker/GIF support, or media handling.

This branch is a migration preparation branch. The full upstream Telegram Android source has **not** yet been imported or adapted, and no new APK is claimed here.

## Migration sequence

1. Import/pin a reviewed upstream Telegram Android revision and preserve its license files and notices.
2. Identify upstream Gradle modules, package identifiers, native build requirements, supported ABIs, and minimum Android version.
3. Change the app identity to UZGRAM without copying Telegram's official name/logo as the product identity.
4. Add the UZGRAM launcher icon and app label; retain upstream chat UI and behavior.
5. Configure Telegram API ID/hash through GitHub Actions secrets only. Never commit credentials.
6. Build in GitHub Actions, inspect the APK, then test sign-in, relaunch/session persistence, chats, groups, channels, media, notifications, stickers, GIFs, and voice messages on a physical Android device.
7. Publish the corresponding source and license notices before distributing modified binaries, in accordance with the applicable GPL terms.

## Repository visibility

The current repository is private. Before distributing a modified GPL-covered binary, the corresponding source and required notices must be made available under the applicable license terms. The owner has agreed to make the project public, but repository visibility has not been changed by this preparation commit.

## Existing prototype

The original prototype remains on `main`. Do not delete it until the upstream-based build has been imported and verified.
