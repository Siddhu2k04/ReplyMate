# ReplyMate AI — Android keyboard source

## Build APK without installing Android Studio

1. Upload the contents of this folder to your GitHub repository (keep the `.github/workflows` folder).
2. Open **Actions** in GitHub and run **Build ReplyMate APK**, or push to `main`.
3. Download the `ReplyMateAI-debug-apk` artifact from the successful workflow.
4. Extract `app-debug.apk`, transfer it to your Android phone and install it.
5. Open ReplyMate AI, add your AI provider key, enable notification access and enable/select the ReplyMate keyboard.

The workflow always builds a debug APK. It also builds a signed release APK only after you configure the four signing secrets below.

## Configure a persistent signed Release APK

**Important:** Keep the same keystore for every future update. If you lose it or generate a different one, Android will not allow the new APK to update the previously installed app with the same package name.

Generate the keystore once on your own computer (Java `keytool` is included with a JDK):

```powershell
keytool -genkeypair -v -keystore replymate-release.jks -storetype JKS -keyalg RSA -keysize 2048 -validity 10000 -alias replymate
```

Keep `replymate-release.jks` and its passwords private. Do not commit or upload the keystore into the repository.

In GitHub, open **Settings → Secrets and variables → Actions → New repository secret** and add:

- `KEYSTORE_BASE64` — Base64 text of the keystore file. In PowerShell, run:
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes(".\replymate-release.jks")) | Set-Clipboard
  ```
  Paste the clipboard value as the secret.
- `KEYSTORE_PASSWORD` — the keystore password you chose.
- `KEY_ALIAS` — `replymate` (or the alias you chose).
- `KEY_PASSWORD` — the key password you chose.

After all four secrets are saved, run the workflow again. It will upload a second artifact named `ReplyMateAI-signed-release-apk`, containing `app-release.apk`. Save a secure backup of the keystore and passwords.

## AI setup

Open the app and enter Groq and/or Gemini API keys, then tap **Save AI settings**. API keys are stored in app-private preferences for personal testing; this is not equivalent to secure server-side secret storage. Never publish an APK with your personal API key embedded.

## Important limitations and privacy

- This is a functional starter app, not a production-polished Gboard replacement. It has basic QWERTY typing, space, backspace and enter; swipe typing, autocorrect, symbols/numbers pages, multilingual layouts and voice typing are not included.
- Android notification access only exposes previews made available by the other app and Android. It cannot read complete chat history, hidden notification content or messages that are not shown in notifications.
- When generating replies, the notification preview text is sent to the selected AI provider over HTTPS. Use this only if you consent.
- API free-tier limits and model availability can change.
- A signed Release APK is not a guarantee that Google Play Protect will allow installation or that the app is production-safe. This source still needs security/privacy review and testing on real devices.
- This workflow does not publish the app to Google Play.


## WhatsApp notification-to-keyboard flow

1. Install ReplyMate and open it once.
2. In **Setup & Access**, enable ReplyMate under Android's **Notification access** settings.
3. Enable and select **ReplyMate AI Keyboard** under Android's keyboard settings.
4. Add a Groq and/or Gemini API key and save the settings.
5. Allow WhatsApp message notifications and make sure notification previews are not hidden.
6. Open a WhatsApp chat and select ReplyMate as the keyboard. When Android delivers a WhatsApp notification preview, ReplyMate stores that preview and displays three AI reply suggestions in the keyboard. Tap a suggestion to insert it into the WhatsApp message composer.

**Important limitation:** Android's notification listener receives only the content WhatsApp exposes in notifications. It cannot read the full WhatsApp conversation or messages whose previews are hidden, suppressed, or not delivered as notifications. When no new notification preview is available, the keyboard may show the last received preview. ReplyMate does not use Accessibility Service to scrape the WhatsApp screen.

**Privacy:** When generating replies, the notification preview is sent over HTTPS to the configured Groq or Google Gemini API. Do not use this app with sensitive messages unless you are comfortable sharing that preview with the selected provider.
