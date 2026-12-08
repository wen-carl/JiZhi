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
- **Daily Poetry**: Auto-fetch and display a curated poem each day
- **Shuffle**: Browse randomly from local history (never the same line twice in a row), works offline
- **Refresh**: Re-fetch today's recommendation from the server
- **History**: Automatically save viewed poems, with browse, per-item delete, clear-all and favorites
- **Poem Details**: Show the full poem, author, dynasty, recommendation reason and tags
- **Translation**: Provide modern Chinese translations
- **Favorites**: One-tap favorite; favorited items are never removed by history trimming
- **Immersive Full Screen**: Double-tap the blank area to enter full screen — the top bar and buttons retract and the poem lands dead center; double-tap again to leave
- **Smooth Transitions**: The old line fades out while the new one fades in, and tapping a poem card flies it into the detail page's title area before the full poem unfolds

### Smart Detection
- **Ci Detection**: Intelligently detect the poetic form (Poem vs. Ci 词牌) and switch layout styles
- **1200+ Ci-form (词牌) Database**: 1237 canonical names plus 272 alias mappings, built in
- **Precise Highlighting**: Highlights only the characters of the daily short line, not the whole paragraph

### Theme & Color
- **Light/Dark Mode**: Follow system / Always light / Always dark
- **Follow Wallpaper**: Material You dynamic color (Android 12+; older versions fall back to derived palettes)
- **Six Traditional Chinese Palettes**: Qinghua, Yanzhi, Zhuansha, Zhuqing, Dunhuang, Qiuxiang
- **Custom Theme**: Four seed slots (primary / secondary / tertiary / background); every other color role is derived automatically by Material's HCT algorithm, so one setup works for both light and dark
- **Color Picker**: Palette grid (12 Material base hues × 4 lightness steps = 48 colors, plus 34 named traditional colors), HSV picker, RGB editor and hex input
- **Live Preview**: The whole app re-renders while you pick a color; leaving without saving rolls back

### Home Screen Widget
- **Always Visible**: Shows today's poem as a Glance widget; tap to open the app
- **Scheduled Updates**: Customizable frequency from 15 minutes to 1 day, or never
- **Offline Fallback**: Falls back to local history without network; shows a built-in default line when the cache is empty
- **Background Color**: 12 preset colors + custom ARGB
- **Text Color**: 8 preset colors + custom ARGB
- **Font**: System font family switching (serif / sans-serif / monospace / default)

> Widget size is decided by the launcher (3×2 cells by default, freely resizable).
> All widget instances share one configuration; Glance cannot load custom font files, so custom ttf applies to the app only.

### Personalization
- **Multi-language**: Chinese, English, or System Default
- **Line Break Modes**: Default, Smart Punctuation, Force Punctuation
- **App Font**: 4 system fonts + custom ttf/otf files (app only, does not affect the widget)
- **History Retention**: Keep 100 / 200 / 500 / 1000 items, or keep forever

### About & Updates
- **About Page**: App icon, version number, source code and open-source license links
- **Check for Updates**: Queries GitHub Releases, compares versions and offers a direct APK link
- **No ads, no data collection**: Every feature works offline; data never leaves the device

## Tech Stack

| Category | Technology |
|----------|------------|
| **Language** | Kotlin 2.4.21 |
| **UI Framework** | Jetpack Compose (BOM 2026.12.00) + Material 3 |
| **Navigation** | Navigation Compose 2.10.2 (single Activity) |
| **Dependency Injection** | Hilt 2.61 |
| **Local Storage** | Room 2.8.5 + DataStore 1.3.0 |
| **Networking** | Retrofit 3.0.0 + OkHttp 5.5.1 + kotlinx.serialization 1.13.0 |
| **Background Tasks** | WorkManager 2.12.0 |
| **Home Screen Widget** | Glance AppWidget 1.2.0 |
| **Architecture** | MVI (State / Intent / SideEffect) with a pure reducer |
| **Build** | AGP 9.4.1 / Gradle 9.9.3 / compileSdk 37 / minSdk 24 / targetSdk 37 / JDK 17 |
| **Quality** | detekt 1.23.8, Roborazzi 1.81.0 (visual regression), Robolectric, Turbine |

## Project Structure

```
JiZhi/
├── core/
│   ├── model/                    Pure Kotlin/JVM — zero Android dependencies
│   │   ├── Sentence.kt               Domain model
│   │   ├── PoemType.kt               Poem vs. Ci (词牌) enum
│   │   ├── PoemTypeDetector.kt       Poem vs. Ci (词牌) detection
│   │   ├── LineBreakMode.kt          Line break mode enum
│   │   ├── LineFormatter.kt          Three-tier line breaking (single implementation)
│   │   ├── Highlighter.kt            Precise location of the daily short line
│   │   ├── TextHighlighter.kt        Segment splitting for highlighting
│   │   ├── ColorParser.kt            ARGB color string parsing
│   │   ├── ColorPalette.kt           Picker palette (12 hues × 4 steps + 34 traditional colors)
│   │   ├── PaletteId.kt              Palette identity (wallpaper / six presets / custom)
│   │   ├── PresetPalettes.kt         Six traditional Chinese seed palettes
│   │   ├── ThemeSeeds.kt             The four seed colors
│   │   ├── ThemeMode.kt              Light/dark mode
│   │   ├── ColorRole.kt              ColorScheme roles and PaletteColors
│   │   ├── Contrast.kt               WCAG contrast
│   │   ├── WidgetOptions.kt          Font / color / interval / retention options
│   │   ├── CiTitlesLoader.kt         Ci-form database loader
│   │   └── resources/ci_titles.json  Ci-form database (1237 entries + 272 aliases)
│   └── data/                     Android Library
│       ├── db/                   Room: entity / DAO / database / converters / migrations / domain mapping
│       ├── prefs/                DataStore: token / current-poem pointer / user settings
│       ├── remote/               Retrofit API and DTOs
│       ├── repo/                 Repository interfaces and implementations, history trimming
│       ├── theme/                TonalSchemeBuilder (HCT-derived palettes)
│       ├── di/                   Hilt modules (incl. @IoDispatcher)
│       └── schemas/              Exported Room schemas (1.json / 2.json)
├── app/                          Android Application
│   ├── ui/
│   │   ├── main/                 Home screen
│   │   ├── detail/               Detail screen
│   │   ├── history/              History screen
│   │   ├── setting/              Settings screen
│   │   ├── customtheme/          Custom theme editor and color picker
│   │   ├── about/                About page and update check
│   │   ├── components/           Shared widgets (card / section header / divider / setting row / selection sheet)
│   │   ├── text/                 Poem typesetting (line breaking by measured width)
│   │   ├── navigation/           Compose Navigation
│   │   └── theme/                Theme, color scheme mapping, fonts, localized labels, spacing, shape and motion tokens
│   ├── widget/glance/            Glance home-screen widget
│   ├── worker/                   WorkManager background update
│   ├── src/sharedTest/           Fakes shared by unit and instrumented tests
│   ├── src/test/                 Unit tests + screenshot tests
│   ├── src/androidTest/          Compose UI tests
│   └── src/test/screenshots/     Roborazzi baselines (40 images)
├── baselineprofile/              Baseline Profile collection (macrobenchmark, needs a real device)
├── site/                         Intro site (static, deployed to GitHub Pages)
├── config/detekt/                detekt config and per-module baselines
├── buildSrc/                     Gradle convention plugins (single source for compile targets / static analysis)
├── tools/                        Ci-form cleanup / site static + runtime checks / screenshot capture scripts
└── docs/superpowers/             Design and plan documents (historical)
```

Dependencies flow one way: `app → core:data → core:model`.

## Tests & Quality Gates

| Layer | Count | Command |
|-------|-------|---------|
| `core:model` unit tests (pure JVM, milliseconds) | 85 | `./gradlew :core:model:test` |
| `core:data` unit tests (Room converters / migrations / JSON contract / palette derivation) | 38 | `./gradlew :core:data:testDebugUnitTest` |
| `app` unit tests (ViewModel state machines / routing / theme config) | 125 | `./gradlew :app:testDebugUnitTest` |
| Compose UI tests (device or emulator required) | 22 | `./gradlew connectedDebugAndroidTest` |

```bash
# All unit tests
./gradlew :core:model:test :core:data:testDebugUnitTest :app:testDebugUnitTest

# Static analysis (existing issues live in baselines; only new ones fail the build)
./gradlew detekt

# Visual regression: verify baselines / re-record baselines
./gradlew verifyRoborazziDebug
./gradlew recordRoborazziDebug
```

### Baseline Profile

The profiles shipped by the AndroidX libraries are merged into the release
APK automatically by AGP (`assets/dexopt/baseline.prof`). The app's **own**
hot paths are collected by the `:baselineprofile` module through
macrobenchmark:

```bash
./gradlew :app:generateBaselineProfile
```

This needs a **physical device** (or a rooted emulator) and a release
signature — without `keystore.properties` the release build is unsigned and
cannot be installed. The result is written to `app/src/release/generated/baselineProfiles/`;
it holds expected values, so it is committed alongside the code.

Unit tests cover: poem type detection, Ci-form database integrity, line-break rules,
short-line highlighting, color parsing and palette completeness, WCAG contrast,
update-interval conversion, Room type converters and the v1→v2 migration, API JSON contract,
HCT palette derivation, every state transition of the six ViewModels, and route argument escaping.

Visual regression covers the three picker components (palette grid / HSV picker / RGB editor)
under both light and dark themes, plus baselines for the settings and about pages —
40 baselines in total, stored in `app/src/test/screenshots/`.

## Getting Started

### Requirements

- Android Studio (must support AGP 9.4 and compileSdk 37)
- JDK 17
- Android SDK Platform 37 (API 37.2)

### Build Project

```bash
# Debug build
./gradlew assembleDebug

# Debug build and install to device
./gradlew installDebug

# Release build (signing required, see below)
./gradlew assembleRelease
```

APKs are named `JiZhi-$versionName-$versionCode-$buildType.apk`.
`versionName` is incremented from the latest git tag (format `XX.YY.ZZ`); `versionCode` is the
build-time Unix timestamp in seconds. Debug builds carry a `.debug` suffix and can coexist with release builds.

### Signing Configuration

Signing info is read from `keystore.properties` in the project root, **which is never committed**:

```bash
cp keystore.properties.example keystore.properties
# Fill in storeFile / storePassword / keyAlias / keyPassword
```

Without it, `assembleRelease` produces an unsigned APK; debug builds use the default debug signing key.

### Import Project

1. Clone the project locally
2. Open the project with Android Studio
3. Wait for Gradle sync to complete
4. Run or build

## API

App data is provided by [今日诗词 API](https://www.jinrishici.com/), thanks for the free open-source poetry data API.

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/token` | GET | Get user token (sent as the `X-User-Token` header) |
| `/sentence` | GET | Get daily sentence |

> The endpoint returns the same line per day, so "shuffle" reads from local history instead of re-requesting.

## Contributing

Issues and Pull Requests are welcome!

1. Fork the project
2. Create a feature branch (`git checkout -b feature/xxx`)
3. Commit your changes (`git commit -m 'Add xxx'`)
4. Push to the branch (`git push origin feature/xxx`)
5. Create a Pull Request

### After changing dependencies

The project enables Gradle dependency verification
(`gradle/verification-metadata.xml`, plus one for buildSrc), so every
build checks the SHA-256 of each artifact. After adding or upgrading a
dependency, regenerate the metadata — otherwise the build fails with
"Dependency verification failed":

```bash
./gradlew --write-verification-metadata sha256 :app:assembleDebug
./gradlew -p buildSrc --write-verification-metadata sha256 build
```

Commit the regenerated files — they hold the expected checksums, they are
not build intermediates.

### After changing the Gradle version

The Gradle distribution is downloaded from the Tencent mirror. Both the root
project and `buildSrc` carry a `gradle-wrapper.properties` with
`distributionSha256Sum`, so the wrapper aborts if the downloaded bytes do not
match the official `gradle-9.9.3-bin.zip.sha256`.

**When upgrading Gradle, update the version *and* the checksum in both places** —
miss one and the IDE falls back to the official distribution for buildSrc, or
the checksum comparison fails outright.

## License

This project is licensed under the Apache License 2.0.

---

<div align="center">

**Every time you open your phone, meet a poem**

</div>
