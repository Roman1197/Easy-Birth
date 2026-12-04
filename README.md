# BirthEase

Prenatal and labor pain-relief exercises, guided labor breathing, and a contraction timer.
Android and iOS share one Kotlin Multiplatform codebase, with the UI built in Compose Multiplatform.

## Project structure

```
BirthEase/
├── gradle/
│   ├── libs.versions.toml           # Version catalog: one place for every dependency
│   └── wrapper/gradle-wrapper.properties
├── settings.gradle.kts
├── build.gradle.kts                 # Root build file: plugins declared once (apply false)
├── androidApp/                      # Android application shell (AGP 9: the app plugin goes in its own module)
│   ├── build.gradle.kts             # google-services, Crashlytics, RevenueCat key via BuildConfig
│   └── proguard-rules.pro
├── composeApp/                      # Shared KMP module: domain, data, UI
│   ├── build.gradle.kts             # Android (KMP library) + iosArm64 + iosSimulatorArm64, Room/KSP
│   └── src/
│       ├── commonMain/kotlin/com/birthease/app/
│       │   ├── domain/model/        # Exercise, BreathingPattern, ContractionRecord, UserProfile
│       │   ├── domain/contraction/  # ContractionAnalyzer (5-1-1 / 4-1-1 / 3-1-1 rules, export text)
│       │   └── data/seed/           # Exercise library, breathing patterns, safety copy and tips
│       ├── commonTest/              # Seed integrity, gestational age and 5-1-1 tests
│       ├── androidMain/             # actual implementations (step 4)
│       └── iosMain/                 # actual implementations (step 4)
└── iosApp/                          # Xcode project (step 6)
```

## Roadmap

1. ✅ Project structure & Gradle configuration
2. ✅ Domain models & seed data
3. Repositories: Subscription (RevenueCat), Auth & Sync (Firebase), Contraction (Room)
4. Platform `expect`/`actual`: haptics, keep screen on, audio player
5. Compose UI: navigation, Home, Library, Player, Breathing visualizer, Contraction timer, Paywall
6. Setup guide: Firebase config files, Info.plist background audio, RevenueCat keys

## Free vs. premium

Free (emergency tools are never paywalled): the contraction timer, Up-Breathing, Cat-Cow,
Standing Pelvic Tilts, and Hands & Knees. The Remote Config key `free_exercise_ids` overrides the free exercise list.

## First build

* Generate the wrapper once with `gradle wrapper`, or open the project in Android Studio or IntelliJ IDEA.
* Put secrets in `local.properties` (it is git-ignored): `revenuecat.android.key=goog_...`
* Firebase config files are git-ignored. See step 6 for where they go.

> Content is educational, not medical advice. Have a licensed clinician review it before release.
