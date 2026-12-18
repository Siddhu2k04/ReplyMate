# ReplyMate AI — AI-integrated Android keyboard source

## AI is implemented
- Groq Chat Completions API: `https://api.groq.com/openai/v1/chat/completions`
- Gemini `generateContent` API.
- AUTO mode tries Groq first and Gemini as backup.
- Requests exactly 3 short replies in the selected mood.

## Add your API keys
Open the app and enter Groq and/or Gemini keys, then tap **Save AI settings**. Alternatively replace placeholders in `app/src/main/java/com/siddhant/replymate/ApiConfig.kt`. Never publish an APK containing your private API key. API keys entered in-app are stored in app-private preferences; this is convenient for personal testing but not secure server-side secret management.

## Build APK without Android Studio on your PC
1. Upload all files in this project to a GitHub repository.
2. Open GitHub **Actions** and run **Build ReplyMate APK** (or push to `main`).
3. Download the `ReplyMateAI-debug-apk` artifact from the completed workflow.
4. Extract `app-debug.apk`, transfer it to your Android phone and install it.
5. Open ReplyMate AI, add API keys and save. Enable notification access and the keyboard in Android settings, then select ReplyMate from the keyboard picker.

## Limitations to understand
- This is a functional starter app/source, not a production-polished Gboard replacement. Basic QWERTY, space, backspace and enter are present; swipe typing, autocorrect, symbols/numbers pages, multilingual layouts and voice typing are not.
- Android notification access only provides previews that other apps expose. It cannot read complete chat history, hidden notification content or messages not shown in notifications.
- When generating replies, message preview text is sent to the selected AI provider over HTTPS. Do not enable this if you do not consent.
- Free API access has rate limits and model availability can change. Current model IDs are in `ApiConfig.kt` and can be changed.
- Workflow creates a debug APK. Production release needs signing, privacy policy, security review and device testing.
