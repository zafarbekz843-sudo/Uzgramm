# UZGRAM — Native Android Telegram client

Android project: Kotlin + Jetpack Compose + Material 3, package `com.uzgram.app`, minimum Android 8.0 (API 26).

## Current state
This repository starts the native Android client foundation and a branded UI prototype. It is **not yet a complete Telegram client**: authentication, chat synchronization, sending messages and media require the official TDLib Java/JNI runtime and client logic. Do not treat a successful UI build as Telegram connectivity.

## Build
Push to `main` or run **Actions → Android build → Run workflow**. GitHub Actions builds the official TDLib Android Java/JNI libraries from Telegram's upstream source and then assembles a debug APK. The artifact is named `UZGRAM-debug-apk`.

## Telegram API credentials
Create API credentials at https://my.telegram.org. Never commit `api_hash`, tokens, or personal credentials. The current prototype has local entry fields only; they are not yet wired to TDLib. Do not paste secrets into GitHub issues or chat.

## Official references
- [TDLib Android build instructions](https://github.com/tdlib/td/blob/master/example/android/README.md)
- [TDLib documentation](https://core.telegram.org/tdlib/)
- [TDLib license](https://github.com/tdlib/td/blob/master/LICENSE)

## Next implementation milestones
1. Integrate generated TDLib Java bindings and native libraries for supported ABIs.
2. Implement TDLib authorization states: parameters, phone, code and 2FA.
3. Implement real chat list, message history, send/receive, media, contacts and notifications.
4. Add encrypted local session/config storage, error handling and privacy review.
