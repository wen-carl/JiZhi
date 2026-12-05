# JiZhi - Today's Poetry

<div align="center">

![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-blue?logo=kotlin)
![Jetpack Compose](https://img.shields.io/badge/Compose-BOM%202026.12.00-blue)
![License](https://img.shields.io/badge/License-Apache%202.0-green)
![Min SDK](https://img.shields.io/badge/Min%20SDK-24-orange)

</div>

JiZhi (几枝) is an elegant Android poetry app that delivers a classic Chinese poem to you every day. Built with pure Kotlin and Jetpack Compose, it offers a smooth and natural reading experience.

## Features

### Core Features
- **Daily Poetry**: Auto-fetch and display精选 poetry each day
- **History**: Automatically save viewed poems with browse and delete support
- **Poem Details**: Show complete poem content, author, and dynasty information
- **Translation**: Provide modern Chinese translations
- **Favorites**: One-tap收藏 favorite poems

### Smart Detection
- **Ci Detection**: Intelligently detect the poetic form (Poem vs. Ci 词牌) and switch layout styles
- **1200+ Ci-form (词牌) Database**: built-in database with variant mappings

### Home Screen Widget
- **Multiple Sizes**: Support 1x1, 2x2, 2x4, 3x4 widget sizes
- **Scheduled Updates**: Customizable update frequency from 15 minutes to 1 day
- **Background Color**: 12 preset colors + custom color support
- **Text Color**: 8 preset text colors
- **Custom Fonts**: System font switching + custom font file support

### Personalization
- **Multi-language**: Support Chinese, English, and System Default
- **Line Break Modes**: Default, Smart Punctuation, Force Punctuation
- **Theme Support**: Dark/Light theme auto-adaptation

## Tech Stack

| Category | Technology |
|----------|------------|
| **Language** | Kotlin 2.4.21 |
| **UI Framework** | Jetpack Compose (BOM 2026.12.00) |
| **Dependency Injection** | Hilt 2.61 |
| **Local Storage** | Room 2.8.5 + DataStore 1.3.0 |
| **Networking** | Retrofit 2.12.0 + OkHttp 4.12.1 |
| **Background Tasks** | WorkManager 2.12.0 |
| **Architecture** | MVI (State / Intent / SideEffect) with a pure reducer |
| **Build** | AGP 9.4.1 / Gradle 9.9.3 / compileSdk 37 / minSdk 24 |

## Project Structure

```
JiZhi/
├── core/
│   ├── model/            Pure Kotlin/JVM — zero Android dependencies
│   │   ├── Sentence.kt           Domain model
│   │   ├── PoemTypeDetector.kt   Poem vs. Ci (词牌) detection
│   │   ├── LineFormatter.kt      Three-tier line breaking (single implementation)
│   │   ├── Highlighter.kt        Precise highlight of the daily short line
│   │   ├── TextHighlighter.kt    Segment splitting for highlighting
│   │   ├── WidgetOptions.kt      Font / colour / interval options
│   │   └── resources/ci_titles.json   Ci-form database (1200+ entries)
│   └── data/             Android Library
│       ├── db/           Room: entity / DAO / database / migrations
│       ├── prefs/        DataStore: token / widget cache / user settings
│       ├── remote/       Retrofit API and DTOs
│       ├── repo/         Repository interfaces and implementations
│       └── di/           Hilt modules
└── app/                  Android Application
    ├── ui/               Four screens (main / detail / history / settings)
    │   └── theme/        Theme and fonts
    ├── ui/customtheme/   Custom theme editor and colour picker
    ├── ui/navigation/    Compose Navigation
    ├── widget/           Glance home-screen widget
    ├── worker/           WorkManager background update
    └── di/               Hilt modules
```

## Getting Started

### Requirements

- Android Studio Arctic Fox or higher
- JDK 17+
- Android SDK 37

### Build Project

```bash
# Debug build
./gradlew assembleDebug

# Debug build and install to device
./gradlew installDebug

# Release build
./gradlew assembleRelease
```

### Import Project

1. Clone the project locally
2. Open the project with Android Studio
3. Wait for Gradle sync to complete
4. Run or build

## API

App data is provided by [今日诗词 API](https://www.jinrishici.com/), thanks for the free open-source poetry data API.

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/token` | GET | Get user token |
| `/sentence` | GET | Get daily sentence |

## Contributing

Issues and Pull Requests are welcome!

1. Fork the project
2. Create feature branch (`git checkout -b feature/xxx`)
3. Commit your changes (`git commit -m 'Add xxx'`)
4. Push to the branch (`git push origin feature/xxx`)
5. Create a Pull Request

## License

This project is licensed under the Apache License 2.0.

---

<div align="center">

**Every time you open your phone, meet a poem**

</div>
