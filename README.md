# AnoPlay

Android music player built with Kotlin, Jetpack Compose and Media3.

## Features
- Dark UI with purple accent
- Jamendo catalogue search
- Local audio library
- Background Media3 playback
- Favorites and playlist storage
- Equalizer interface
- GitHub Actions APK build

## Requirements
- Android Studio
- JDK 17
- Android SDK 35
- Gradle 8.9

## Build
Open this folder in Android Studio and sync Gradle.

Run:
gradle assembleDebug

APK:
app/build/outputs/apk/debug/app-debug.apk

## Jamendo
The Client ID is configured in app/build.gradle.kts.
Review Jamendo API terms and track licenses before redistribution.