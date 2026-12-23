# UZGRAM — native Android Telegram client

UZGRAM is an unofficial Android client project. The intended upstream base is the open-source Telegram Android application at https://github.com/DrKLO/Telegram.

## Project identity

- App name: UZGRAM
- Android application ID: `com.uzgram.app`
- Minimum Android version target: API 26, subject to compatibility with the selected upstream revision
- Platform: native Android

## Current state

The `main` branch is an early Kotlin + Jetpack Compose + TDLib prototype. Its successful debug build is **not** a complete Telegram client and does not establish that login persistence, full messaging, media, stickers, GIFs, or voice messages work.

The `uzgram-upstream-migration` branch contains the migration preparation notes. The full Telegram Android source has not yet been imported or adapted, and there is no new upstream-based APK yet.

## Build of the current prototype

Push to `main` or run **Actions → Android build → Run workflow**. The workflow uploads a debug APK artifact named `UZGRAM-debug-apk`. This is only the current prototype build.

## API credentials

Use GitHub Actions repository secrets named `TELEGRAM_API_ID` and `TELEGRAM_API_HASH`. Never commit API credentials or paste them into issues or source files.

## Upstream and licensing

- Telegram Android source: https://github.com/DrKLO/Telegram
- Telegram API documentation: https://core.telegram.org/

Any upstream migration must preserve copyright and license notices and comply with the applicable GPL source-distribution requirements before modified binaries are distributed. UZGRAM must be clearly identified as an unofficial third-party client.
