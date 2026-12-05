# QuechuaBites

### 🌿 Learn Chanka Quechua, one word at a time.

QuechuaBites is an offline-first learning app for Chanka Quechua. It combines short audio-based practice, interactive lessons and a word-search game so people of all ages can build vocabulary through small, enjoyable sessions.

Built for the Kotlin Student Coding Competition.

## Why QuechuaBites?

Chanka Quechua is part of a living cultural heritage, but finding approachable digital learning materials can be difficult. QuechuaBites turns essential vocabulary into a clear learning path that works on Android, Windows, Linux and macOS.

The app focuses on making the first steps feel simple:

- Listen to bundled local pronunciations without relying on an internet connection.
- Learn vocabulary in guided category-based lessons.
- Practice with multiple exercise types and immediate feedback.
- Reinforce words through an interactive Quechua word-search game.
- Keep an account and learning progress across Android and Desktop.

## ✨ Key features

### Guided learning path

Vocabulary is grouped into categories such as Greetings, Family, Body, Nature, Animals and Food. Users finish each category before unlocking the next one, while completed categories remain available for practice.

### Audio practice that works offline

Listen exercises use bundled local PCM WAV files. Users can hear the Chanka Quechua word first and then identify it, without needing a network connection during practice.

### Varied practice

Lessons mix activities such as choosing the Quechua word, listening and choosing, and choosing the correct English meaning. Incorrect and correct answers receive clear, short feedback.

### Word Search

The Word Search game asks users to find four Quechua words. Every board mixes positions and directions: horizontal, vertical, diagonal and backwards. A completed board shows the meanings, XP and an option to play again.

### Accounts and progress

Email sign-in and progress synchronization are powered by Supabase. The app stores only the progress associated with the signed-in user; private server keys are never included in the app or this repository.

## 🎮 Judge walkthrough

1. Create an account or sign in.
2. Open the learning path and start the available category.
3. Complete the short lesson, including a **Listen** exercise.
4. Return to the path to see category progress and unlocked content.
5. Open **Word Search**, find the four Quechua words in mixed directions and view the completion card.
6. Close and reopen the app to confirm that the account and learning path are preserved.

## 🛠️ Tech stack

| Area | Technology |
| --- | --- |
| Language | Kotlin |
| Shared UI | Compose Multiplatform / Material 3 |
| Platforms | Android and Desktop (Windows, Linux and macOS) |
| Authentication and cloud progress | Supabase Auth and PostgreSQL |
| Audio | Native Android media playback and JVM Java Sound |
| Networking | Ktor |

## 🗂️ Project structure

- `shared/src/commonMain` — shared Compose UI, vocabulary, lesson logic and game logic.
- `shared/src/androidMain` — Android audio, local profile storage and platform configuration.
- `shared/src/jvmMain` — Desktop audio, local profile storage and platform configuration.
- `androidApp` — Android launcher and Android configuration.
- `desktopApp` — Windows/Desktop launcher and packaging configuration.
- `supabase` — database schema and security scripts.

## 🚀 Run locally

### Requirements

- Android Studio with the Kotlin Multiplatform plugin.
- JDK 17 or newer.
- An Android device/emulator for the Android build.

### Android

Open the project in Android Studio, choose the Android configuration and run it on a device or emulator.

From PowerShell:

```powershell
.\gradlew.bat :androidApp:assembleDebug
```

### Desktop

From PowerShell, inside the project folder:

```powershell
.\gradlew.bat :desktopApp:run
```

> PowerShell requires the leading `.` in `.\gradlew.bat`.

### Desktop installers

Compose Desktop packages must be generated on the corresponding operating system:

| Platform | Package | Command |
| --- | --- | --- |
| Windows | MSI | `.\gradlew.bat :desktopApp:packageMsi` |
| Ubuntu / Debian | DEB | `./gradlew :desktopApp:packageDeb` |
| Fedora / RPM-based Linux | RPM | `./gradlew :desktopApp:packageRpm` |
| macOS | DMG | `./gradlew :desktopApp:packageDmg` |

### GitHub installer builds

The repository includes a manual GitHub Actions workflow that can build Windows, Ubuntu/Debian, RPM Linux and macOS installers on their native runners. Before running it, add `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` as repository Actions secrets. Then open **Actions → Build QuechuaBites installers → Run workflow** and download the generated artifacts.

## 🔒 Security

`local.properties`, signing keys, keystores and original local audio-source files are intentionally excluded from Git. Do not commit secret keys, database service keys or passwords.

## 📄 License

Copyright © 2026 QuechuaBites contributors. All rights reserved.
