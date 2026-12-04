# Simple Day Counter

A minimalist Android app for tracking important dates and counting days left until upcoming events or days elapsed since past milestones.

Fully free, offline-first, no ads, no accounts, and no internet permission required.

[Get it on Google Play](https://play.google.com/store/apps/details?id=com.happypuppy.daycounter)

---

## Features

- **Countdown & count-up tracking** - Automatically displays days remaining (`days left`), `Today!`, or days elapsed (`days past`) with DST-safe local-date calculations and status-colored cards.
- **Yearly repeating events** - Toggle `Repeats every year` for birthdays and anniversaries to roll automatically to the next occurrence and display years elapsed.
- **Categories & custom categories** - Includes `Personal`, `Work`, `Health`, and `Finance` out of the box, plus custom categories stored in Room with deterministic color badges and a Category Management screen.
- **Custom emoji icons** - Personalize any event with a single emoji character, or fall back to its category icon.
- **Filtering & sorting** - Filter by All, Future, Today, Past, or category; sort ascending or descending by Name, Target Date, Date Added, or Category.
- **Two-stage swipe to delete with Undo** - Swipe an event card to delete it with threshold haptics and an Undo snackbar.
- **Customizable date formats** - Choose between `System default`, `Short (Dec 31, 2020)`, `US (12/31/2020)`, `EU (31/12/2020)`, `ISO (2020-12-31)`, and `Full (December 31, 2020)` with live preview.
- **Material 3, Dynamic Color & Adaptive UI** - Light, Dark, and System themes, optional Material You dynamic color, bundled Inter Variable typography with tabular digits, responsive grid and dialog layouts on tablets/landscape, and hardware keyboard/D-pad shortcuts (`Enter`, `Delete`, `Escape`).

## Privacy

All data stays on your device (with optional Android system backup via standard data extraction rules). No accounts, no analytics, no tracking, and no internet permission (only `VIBRATE` for optional haptic feedback).

## Requirements

- Android 12 (API 31) or higher (`targetSdk 36`)

## Tech Stack

- Kotlin + Jetpack Compose
- Material 3 + Adaptive Layouts
- Room (local database with exported schemas and migrations)
- DataStore Preferences
- Koin (dependency injection)
- Navigation Compose (type-safe `@Serializable` routes)
- Kotlin Coroutines & Flow

## Building & Testing

Gradle's daemon is pinned to JDK 21 (`gradle/gradle-daemon-jvm.properties`) while compiling JVM 17 bytecode.

```bash
# Run unit tests, lint, and assemble debug APK (same as PR CI)
./gradlew testDebugUnitTest lintDebug assembleDebug

# Unit tests only (JVM, no device required)
./gradlew testDebugUnitTest

# Release APK (R8-minified; unsigned unless keystore.properties or ANDROID_KEYSTORE_* env vars are set)
./gradlew assembleRelease

# Release App Bundle (signed when keystore.properties or ANDROID_KEYSTORE_* env vars are set)
./gradlew lintRelease bundleRelease -PversionCode=N -PversionName=X.Y.Z
```

## Architecture

Single-module MVVM + Repository pattern.

```text
app/src/main/java/com/happypuppy/daycounter/
├── MainActivity.kt        # Entry point, system splash, edge-to-edge setup, configChanges
├── StartupSettings.kt     # First resolved settings; releases the splash screen
├── MainApp.kt             # Application class initializing Koin
├── data/
│   ├── database/          # Room Item & Category entities, DAOs, AppDatabase, repositories, migrations
│   ├── preferences/       # DataStoreManager (theme, dynamic color, vibration, date format, sort/filter)
│   └── repository/        # Room DateConverters
├── di/                    # Koin module bindings
├── navigation/            # Type-safe @Serializable routes and NavHost
├── ui/
│   ├── components/        # EventForm, BottomSheet, EventCard, SwipeToDeleteItem, CategorySelector, Sort/Filter menus
│   ├── layout/            # AdaptiveLayout (WindowSizeClass grid & dialog/sheet form container)
│   ├── screens/           # MainScreen, EditEventScreen, SettingsScreen, CategoryManagementScreen, ViewModels
│   └── theme/             # Material 3 themes, Inter Variable typography, EventCardColors, CategoryColors
└── util/                  # DST-safe day count & yearly recurrence math, midnight clock, UiText, AppVersionInfo
```

## License

[MIT](LICENSE)
