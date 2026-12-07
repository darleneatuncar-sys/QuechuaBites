# QuechuaBites — Learn Chanka Quechua 🌿

QuechuaBites is a **Kotlin Multiplatform** learning app that helps people build Chanka Quechua vocabulary through short lessons, local audio and play.

> 🏆 Built for the Kotlin Student Coding Competition.
>
## Demo

🎥 **[Watch the Android and Desktop demos](https://drive.google.com/drive/folders/1VjTOrIAyehslJpJMyBPRcNRfREY5pWnx?usp=drive_link)**

Two short screencasts show account creation, lessons, local audio, progress, and Word Search on both platforms.

### Home screens

| Desktop | Android |
| :--- | :--- |
| ![QuechuaBites desktop home screen](docs/assets/Screenshot%202026-12-07%20005729.png) | <img src="docs/assets/WhatsApp%20Image%202026-12-07%20at%2000.59.35.jpeg" alt="QuechuaBites Android home screen" width="260"> |

## Motivation

Chanka Quechua is a living language, but beginner-friendly digital learning materials are limited. QuechuaBites makes the first steps approachable through small, visual and interactive practice sessions.

## Features

- **Cross-platform** — Android + Desktop with Kotlin Multiplatform
- **Offline audio** — 46 bundled Chanka Quechua recordings
- **Guided learning path** — categories unlock in order and can be practiced again
- **Varied exercises** — listen and select, choose the Quechua word, and choose the English meaning
- **Word Search** — Quechua words appear horizontally, vertically, diagonally and backwards
- **Account progress** — sign-in and learning progress synchronization with Supabase

## How it works

1. Create an account and choose a learning goal.
2. Complete the available vocabulary category to unlock the next one.
3. Practice with local audio and short exercises.
4. Reinforce vocabulary through the Word Search game.

## Download

[**Download the latest contest release**](https://github.com/darleneatuncar-sys/QuechuaBites/releases/latest)

- **Android:** signed APK
- **Windows:** MSI installer
- **Ubuntu/Debian, RPM Linux and macOS:** packages are built on native runners through [GitHub Actions](https://github.com/darleneatuncar-sys/QuechuaBites/actions)

## Tech stack

**Kotlin Multiplatform** · **Compose Multiplatform** · **Material 3** · **Supabase** · **Ktor**

## Notes

- Lesson audio is bundled inside the app, so listening practice does not need internet.
- Internet is used only for account sign-in and learning-progress synchronization.
- `local.properties`, signing keys and private server keys are excluded from the repository.
