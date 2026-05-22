# OmniVoice Android Native App

A complete, native Android application for OmniVoice text-to-speech, built with Jetpack Compose and Material 3.

## Features

- 🎨 **Modern UI**: Built with Jetpack Compose and Material 3 design
- 📱 **Full TTS Functionality**: Text-to-speech synthesis
- ⚙️ **Voice Configuration**: Adjustable speech rate and pitch
- 📜 **History**: Keep track of previous syntheses
- 🎵 **Audio Playback**: Built-in audio playback

## Project Structure

```
android_native/
├── app/
│   ├── src/main/
│   │   ├── java/com/omnivoice/app/
│   │   │   ├── MainActivity.kt          # Main activity
│   │   │   ├── data/                    # Data models
│   │   │   │   ├── HistoryItem.kt
│   │   │   │   ├── TTSError.kt
│   │   │   │   └── VoiceConfig.kt
│   │   │   ├── service/                 # TTS service
│   │   │   │   └── OmniVoiceService.kt
│   │   │   ├── ui/
│   │   │   │   ├── screens/             # UI screens
│   │   │   │   │   ├── HomeScreen.kt
│   │   │   │   │   ├── HistoryScreen.kt
│   │   │   │   │   └── SettingsScreen.kt
│   │   │   │   └── theme/               # Theme configuration
│   │   │   │       ├── Color.kt
│   │   │   │       ├── Theme.kt
│   │   │   │       └── Type.kt
│   │   │   └── viewmodel/               # ViewModel
│   │   │       └── TTSViewModel.kt
│   │   └── res/                         # Resources
│   │       ├── values/
│   │       └── xml/
└── gradle/
```

## Getting Started

### Prerequisites

- Android Studio Hedgehog or later
- JDK 17 or later
- Android SDK 35
- Minimum SDK: 24

### Building

```bash
cd android_native
./gradlew assembleDebug
```

### Installing

```bash
./gradlew installDebug
```

## Technologies

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Architecture**: MVVM
- **Navigation**: Jetpack Navigation Compose
- **Min API**: 24 (Android 7.0)
- **Target API**: 35 (Android 15)

## License

This project is part of the OmniVoice app suite.
