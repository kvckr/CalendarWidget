# CalendarWidget

A minimal Android home-screen month calendar widget, built with [Jetpack Glance](https://developer.android.com/jetpack/androidx/releases/glance). Tapping the widget opens your default calendar app.

Requires **Android 16+** (API 36).

## Install

Download the latest APK from [Releases](../../releases) and sideload it. Release APKs are debug-signed — intended for sideloading, not app stores.

## Build

```bash
./gradlew assembleDebug
```

Requires JDK 17+ and the Android SDK. Every push to `main` is built by GitHub Actions; pushing a `v*` tag publishes a release with the APK attached.
