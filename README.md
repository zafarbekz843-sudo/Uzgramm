# UZGRAM — Native Android Telegram client

UZGRAM is an Android Telegram client project built with Kotlin, Jetpack Compose, Material 3, and TDLib.

- Android package: `com.uzgram.app`
- Minimum Android version: Android 8.0 (API 26)
- Target SDK: 35
- Native UI: Kotlin + Jetpack Compose
- Telegram protocol/client engine: TDLib Android AAR

## Implemented in the current branch

- TDLib initialization and Telegram authorization flow (phone, login code, 2-step password, email verification when requested).
- Chat list loading and live chat updates.
- Search across chat titles and latest text.
- Filters for all chats, private chats, groups, and channels.
- Message history and text message sending.
- Image picker and file picker in the chat composer.
- TDLib photo and document send requests.
- Encrypted local storage for API ID/API Hash using Android Keystore AES-GCM.

## Known limitations — not a complete Telegram replacement yet

- Incoming photo/video/document content is currently represented by message labels; full media downloading and rendering is not complete.
- Video sending, voice recording/playback, stickers/GIF handling, contact/location sharing, message replies/edits/deletes, forwarding, reactions, and advanced chat management still need implementation and testing.
- Push notifications/background delivery, calls, group/channel administration, profile/settings screens, accessibility review, and end-to-end device testing are not complete.
- A successful GitHub Actions build confirms compilation and APK packaging only. It does not prove every Telegram feature works on a real device.

## Build

GitHub Actions runs the Android build for pushes to `main` and `uzgram-rebuild`, and for pull requests targeting `main`. The workflow runs:

```bash
gradle --no-daemon :app:assembleDebug
```

The generated artifact is named `UZGRAM-debug-apk`.

## Telegram API credentials

Create API credentials at https://my.telegram.org. Never commit API credentials, bot tokens, or personal secrets. If credentials are not supplied through the build environment, the app asks the user to enter the API ID and API Hash once; they are encrypted locally using Android Keystore.

## References

- [TDLib documentation](https://core.telegram.org/tdlib/)
- [TDLib Android Java API](https://core.telegram.org/tdlib/Java_API)
- [TDLib license](https://github.com/tdlib/td/blob/master/LICENSE)
