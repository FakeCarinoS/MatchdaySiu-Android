# MatchdaySiu Android

[简体中文](README.md) | [English](README_EN.md)

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-green)](https://github.com/FakeCarinoS/MatchdaySiu-Android)
[![Language](https://img.shields.io/badge/Language-Kotlin-blue)](https://github.com/FakeCarinoS/MatchdaySiu-Android)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4)](https://github.com/FakeCarinoS/MatchdaySiu-Android)
[![License](https://img.shields.io/badge/License-Apache%202.0-lightgrey)](LICENSE)

Native **Kotlin + Jetpack Compose** Android port of MatchdaySiu, maintained as an independent project alongside the HarmonyOS (ArkTS + ArkUI) app.

> Feature parity with the HarmonyOS app's main screens and capabilities: Home, Fixtures calendar, Standings, Squad, Team data, Club, News, Me and Settings, including live refresh, local cache, system calendar reminders, `.ics` export and Chinese/English UI.

## Sister project · HarmonyOS version

**[MatchdaySiu for HarmonyOS](https://github.com/FakeCarinoS/MatchdaySiu)** is the native **ArkTS + ArkUI** app for HarmonyOS 26 (API 26); this Android project is its independent port.

Both apps share the same bundled 2026/27 season dataset (1,896 matches across the top five leagues + Champions League, 96 clubs) and track the same feature set: full fixtures and standings, squad and player profiles, team data, club info, team news, bilingual UI, live refresh with local cache, `.ics` export and more. The HarmonyOS version also ships a home-screen service card, Live View and system-integrated reminders.

## Implemented

- **Data layer**: reads the same bundled 2026/27 season JSON snapshot as the HarmonyOS app (2,448 matches across the top five leagues + Championship + Champions League, standings, crests and league logos), fully offline; refreshes incrementally from ESPN / mirror sources when online and caches locally
- **Home**: club header, next match (countdown / calendar / copy), latest result, standings, scorers, squad card and editable quick entries
- **Fixtures & calendar**: list / calendar views, date groups with sticky filters, competition / status / focus / month / keyword filters, favorites (swipe or long-press), match detail with event timeline, `.ics` export
- **Standings**: seven competitions switchable (Championship promotion/play-off/relegation zones included), home team row highlighted with zone legend
- **Explore**: alias/fuzzy search for players, coaches and clubs, filtering/sorting, profiles, comparison, renaming and follows
- **Squad**: formation pitch (common XI / last match XI), player card and bench
- **Team data / Club / News**: standings, leaders, transfers, club profile and honours, news list and favorites
- **Me**: avatar and nickname, followed clubs, saved matches and news, settings entry
- **Settings**: theme and language, text size, wallpaper and club, frosted glass and materials, notifications, dock, live updates and source, cache and export, reset and about
- **System**: live refresh and cache, kickoff / score / news notifications, quiet hours, system calendar reminders, `.ics` export
- **Adaptation**: three breakpoints (compact / medium / expanded), side rail and floating dock on wide screens, edge-to-edge system bars, Chinese/English UI

## Tech Stack

| Item | Value |
|---|---|
| Language | Kotlin 2.3.21 |
| UI | Jetpack Compose (BOM 2026.05.01) + Material 3 |
| Build | Gradle 8.14.3 + Android Gradle Plugin 8.13.2 |
| Image loading | Coil 3.5.0 (Compose + OkHttp) |
| Min SDK | Android 8.0 (API 26) |
| Target SDK | Android 16 (API 36) |
| Application ID | `com.fctools.matchdaysiu` |

## Project Structure

```text
MatchdaySiu-Android/
├── app/src/main/
│   ├── assets/
│   │   ├── data/            # Bundled season JSON snapshot (same as HarmonyOS app)
│   │   ├── logos/           # Crests for 120 clubs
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
- Android SDK: `platforms;android-36`, `build-tools;35.0.0`, `platform-tools`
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

- [x] Squad (pitch formation map and player profiles)
- [x] Team data / Club / News
- [x] Settings (Chinese / English, themes, home team switch, background image, `.ics` export)
- [x] System calendar and match reminders
- [x] ESPN live refresh with local cache
- [x] Full internationalization and tablet / landscape layout
- [ ] Keep following HarmonyOS interaction details and new features

## Data & Disclaimers

- Bundled data and assets come from [MatchdaySiu](https://github.com/FakeCarinoS/MatchdaySiu) (HarmonyOS app); original data comes from public ESPN pages and endpoints.
- Team names, crests, league logos, player photos and news content remain the property of ESPN, clubs, leagues and their rights holders. This project is for learning and personal use only.
- UI and interaction design are inspired by [MatchdaySiuuu](https://github.com/HyperPML/MatchdaySiuuu) (HTML version) by [HyperPML](https://github.com/HyperPML). Many thanks to the original author.

## License

Licensed under the [Apache License 2.0](LICENSE).
