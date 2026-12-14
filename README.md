# IRON MODE

Offline-first Android strength-training tracker.

## Features
- Workout logging: exercise, sets, reps, working weight.
- Local persistence with Room (no account or server required).
- Training history and volume overview.
- Dark Material 3 interface.
- One-tap shortcut to ChatGPT for coaching questions.
- GitHub Actions builds a debug APK automatically.

## Build
JDK 17 and Gradle 8.9:
```bash
gradle assembleDebug
```

APK artifact: `IRON-MODE-debug`. All workout data stays on the device.
