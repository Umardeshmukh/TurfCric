# TurfCric

An offline-first Android box cricket scoring app built with Kotlin, Jetpack Compose, and Room.

> Note: The Android app label and package are currently configured as **Scoree** (`com.scoree.app`).

## Features

- **Match setup:** Configurable teams, overs per innings, wickets per innings, wide/no-ball runs, free hit on no-ball, last man stands, and single batter mode.
- **Live scoring:** Ball-by-ball scoring for runs, extras (wide, no-ball, bye, leg bye), wickets (bowled, caught, run out, stumped, LBW, hit wicket, retired out), undo, strike swap, and automatic chase math (target, runs needed, balls remaining, required run rate).
- **Match history & scorecards:** Full innings breakdowns with batting/bowling stats, fall of wickets, over summaries, MVP calculation, and share formatting.
- **Player stats:** Aggregated career batting and bowling stats across stored matches, leaderboard sorting, match logs, and player rename/merge.
- **Local persistence & theming:** Offline Room database with schema export (`app/schemas/`) and system/light/dark theme switching.

## Tech Stack

- **Language:** Kotlin 2.2.10 (Java 17 bytecode)
- **UI:** Jetpack Compose, Material 3, Material Icons Extended
- **Persistence:** Room 2.7.0 (KSP 2.3.5)
- **Async:** Kotlin Coroutines 1.10.2
- **Build:** Gradle 9.3.1, Android Gradle Plugin 9.1.1
- **Android SDK:** `minSdk 24`, `compileSdk 36`, `targetSdk 36`

## Getting Started

### Prerequisites

- JDK 17
- Android SDK with platform `android-36` and `platform-tools`
- An Android emulator or physical device with USB debugging enabled

Create a `local.properties` file in the project root pointing to your Android SDK:

```properties
sdk.dir=/path/to/Android/sdk
```

### Build & Test

```bash
# Run unit tests
./gradlew test

# Build the debug APK
./gradlew assembleDebug

# Run Android lint
./gradlew lint
```

### Install & Run

```bash
# Verify a connected device or running emulator
adb devices

# Build and install debug APK
./gradlew installDebug

# Launch the app
adb shell am start -n com.scoree.app/.MainActivity
```

## Project Structure

```text
app/
├── schemas/                     # Exported Room database schemas
└── src/
    ├── main/java/com/scoree/app/
    │   ├── data/                # Room database, DAO, entities, repository, preferences
    │   ├── domain/              # Cricket engine, models, career stats, share formatter
    │   └── ui/                  # Compose screens, components, navigation, theme, ViewModel
    └── test/java/com/scoree/app/
        └── domain/              # Unit tests (CricketEngineTest)
```
