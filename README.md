# QuechuaBites 🌿

### Learn Chanka Quechua, one word at a time.

An offline-first learning app for Chanka Quechua, built for the Kotlin Student Coding Competition.

## Try it

[**Download the contest release**](https://github.com/darleneatuncar-sys/QuechuaBites/releases/latest)

- 🤖 **Android:** signed APK
- 🪟 **Windows:** MSI installer
- 🐧 **Linux / macOS:** Debian, RPM and DMG packages are built by [GitHub Actions](https://github.com/darleneatuncar-sys/QuechuaBites/actions)

## What it does

- 🔊 46 bundled Chanka Quechua audio recordings that work offline
- 📚 Guided category-based lessons with varied exercises
- 🧩 Interactive Word Search with horizontal, vertical, diagonal and backwards words
- ☁️ Sign-in and learning-progress sync with Supabase
- 📱🖥️ Shared Kotlin Multiplatform interface for Android and Desktop

## Quick walkthrough

1. Create an account or sign in.
2. Start the available learning category and complete a lesson.
3. Try a **Listen** exercise and the **Word Search** game.
4. Sign out and return to confirm that lesson progress is preserved.

## Built with

Kotlin · Compose Multiplatform · Material 3 · Supabase · Ktor

## Run from source

```powershell
.\gradlew.bat :androidApp:assembleDebug
.\gradlew.bat :desktopApp:run
```

`local.properties`, signing keys and private server keys are excluded from this repository.
