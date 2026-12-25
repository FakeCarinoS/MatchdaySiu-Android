# MatchdaySiu Android

[简体中文](README.md) | [English](README_EN.md)

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-green)](https://github.com/FakeCarinoS/MatchdaySiu-Android)
[![Language](https://img.shields.io/badge/Language-Kotlin-blue)](https://github.com/FakeCarinoS/MatchdaySiu-Android)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4)](https://github.com/FakeCarinoS/MatchdaySiu-Android)
[![License](https://img.shields.io/badge/License-Apache%202.0-lightgrey)](LICENSE)

Native **Kotlin + Jetpack Compose** Android port of MatchdaySiu, maintained as an independent project alongside the HarmonyOS (ArkTS + ArkUI) app.

> Phase 1: project scaffold, data layer and build pipeline are working, with Home / Fixtures / Standings implemented. Squad, Team data, Club, News, Settings and live updates are being ported progressively.

## Implemented

- **Data layer**: reads the same bundled 2026/27 season JSON snapshot as the HarmonyOS app (1,896 matches across the top five leagues + Champions League, standings, crests and league logos), fully offline
- **Home**: club header, next match, latest result and quick entries
- **Fixtures**: full fixture list with All / Upcoming / Finished filters
- **Standings**: six competitions switchable, home team row highlighted
- **Theme**: Material 3 light / dark theme following the system
- **Bottom navigation**: Home / Fixtures / Standings / News / Me (last two are placeholders for now)

## Tech Stack

| Item | Value |
|---|---|
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose + Material 3 |
| Build | Gradle 8.9 + Android Gradle Plugin 8.7.3 |
| Min SDK | Android 8.0 (API 26) |
| Target SDK | Android 15 (API 35) |
| Application ID | `com.fctools.matchdaysiu` |

## Project Structure

```text
MatchdaySiu-Android/
├── app/src/main/
│   ├── assets/
│   │   ├── data/            # Bundled season JSON snapshot (same as HarmonyOS app)
│   │   ├── logos/           # Crests for 111 clubs
│   │   ├── logos_small/     # Small crests
│   │   └── leagues/         # League logos
│   ├── java/com/fctools/matchdaysiu/
│   │   ├── MainActivity.kt
│   │   ├── data/            # Data models and JSON repositories
│   │   └── ui/              # Theme, shared components and screens
│   └── res/                 # Strings, themes, icons
├── gradle/                  # Gradle Wrapper
└── build.gradle.kts
```

## Requirements

- JDK 17
- Android SDK: `platforms;android-35`, `build-tools;35.0.0`, `platform-tools`
- Android Studio (optional, for emulator / device debugging) or command-line Gradle

## Build

Make sure `local.properties` points to your Android SDK (Android Studio generates it automatically):

```properties
sdk.dir=C\:\\Users\\<your-name>\\AppData\\Local\\Android\\Sdk
```

Then run:

```bash
./gradlew assembleDebug
```

Windows:

```powershell
.\gradlew.bat assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Install on a connected device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Roadmap

- [ ] Squad (pitch formation map and player profiles)
- [ ] Team data / Club / News
- [ ] Settings (Chinese / English, themes, home team switch, background image, `.ics` export)
- [ ] System calendar and match reminders
- [ ] ESPN live refresh with local cache
- [ ] Full internationalization and tablet / landscape layout

## Data & Disclaimers

- Bundled data and assets come from [MatchdaySiu](https://github.com/FakeCarinoS/MatchdaySiu) (HarmonyOS app); original data comes from public ESPN pages and endpoints.
- Team names, crests, league logos, player photos and news content remain the property of ESPN, clubs, leagues and their rights holders. This project is for learning and personal use only.
- UI and interaction design are inspired by [MatchdaySiuuu](https://github.com/HyperPML/MatchdaySiuuu) (HTML version) by [HyperPML](https://github.com/HyperPML). Many thanks to the original author.

## License

Licensed under the [Apache License 2.0](LICENSE).
