# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

CalendarWidget is a single-module Android app (`:app`, package `me.kvckr.calendarwidget`). Its main feature is a home-screen **month calendar widget** built with Jetpack Glance; tapping it opens the device's default calendar app. The launcher activity (`MainActivity`) is still the Compose template placeholder.

## Commands

```bash
./gradlew assembleDebug          # build debug APK
./gradlew installDebug           # build + install on connected device/emulator
./gradlew test                   # JVM unit tests
./gradlew connectedAndroidTest   # instrumented tests (needs device/emulator)
./gradlew :app:testDebugUnitTest --tests "me.kvckr.calendarwidget.ExampleUnitTest"   # single test class
./gradlew lint                   # Android lint
```

Building requires JDK 17+. On this machine the default `java` is 1.8, so prefix Gradle commands with:

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

Widget changes are not hot-reloaded: reinstall (`installDebug`), then remove/re-add the widget on the home screen or wait for the next update cycle to see changes.

## Architecture

Two independent entry points, both declared in `app/src/main/AndroidManifest.xml`:

- **`MainActivity`** — regular Jetpack Compose UI using `ui/theme/` (Material 3).
- **`CalendarWidgetProvider`** (`GlanceAppWidgetReceiver`) → **`CalendarGlanceWidget`** (`GlanceAppWidget`) — the calendar widget. Widget metadata (sizes, 30-min `updatePeriodMillis`) lives in `res/xml/calendar_widget_info.xml`.

Key distinction: the widget uses **Glance composables** (`androidx.glance.*` — `GlanceModifier`, `androidx.glance.text.Text`, `GlanceTheme.colors`), not regular Compose. The two APIs look similar but are not interchangeable; don't import `androidx.compose.foundation`/`material3` components into widget code.

Calendar rendering details in `CalendarGlanceWidget`: weeks start on Monday, and the month header is hard-coded to the `ru-RU` locale while day-of-week labels are hard-coded English letters.

## Build configuration

- **AGP 9.x with built-in Kotlin**: there is no `org.jetbrains.kotlin.android` plugin — AGP provides Kotlin support itself (adding that plugin back breaks the build). The `kotlin` version in the catalog only drives the `org.jetbrains.kotlin.plugin.compose` compiler plugin and must match the Kotlin version embedded in AGP (2.3.10 for AGP 9.2). Kotlin `jvmTarget` defaults to `compileOptions.targetCompatibility`; there is no `kotlinOptions` block.
- Dependency versions are centralized in `gradle/libs.versions.toml` (version catalog); add dependencies there, not as literal strings in `app/build.gradle.kts`.
- `minSdk = 36` (Android 16+ only), `compileSdk = targetSdk = 37`. Current androidx releases require compileSdk ≥ 37; the high minSdk means code can use modern APIs (e.g. `java.time`) without desugaring or API-level guards.
- **Release signing**: `keystore/upload-keystore.jks` + `keystore.properties` at the repo root (both gitignored) hold the release key; `app/build.gradle.kts` picks them up when present and falls back to **debug signing** when absent (e.g. PR builds on CI). CI restores the keystore from the `KEYSTORE_BASE64`/`KEYSTORE_PASSWORD`/`KEY_PASSWORD` repo secrets. Same pattern as the Overdue repo (`../Overdue`).
- `versionName`/`versionCode` default to `1.0-dev`/`1` and are overridden on CI release builds via `-PappVersionName`/`-PappVersionCode` (derived from the git tag and run number).

## CI / releases

`.github/workflows/build.yml`: every push to `main` and every PR builds the release APK (uploaded as a workflow artifact). Pushing a tag matching `v*` additionally creates a GitHub Release with `CalendarWidget-<tag>.apk` attached, versioned from the tag (`v1.2.0` → `versionName=1.2.0`, `versionCode=<run number>`) — no manual version bump needed in the build script.
