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
│       │   ├── data/seed/           # Exercise library, breathing patterns, safety copy and tips
│       │   ├── data/local/          # Room KMP database, entity, DAO (bundled SQLite)
│       │   ├── data/repository/     # Contraction, Profile, Auth, Sync, Subscription, FeatureAccess
│       │   ├── data/analytics/      # Firebase Analytics + Crashlytics wrapper
│       │   └── di/                  # Koin modules, AppInitializer, initKoin()
│       ├── commonTest/              # Seed integrity, gestational age and 5-1-1 tests
│       ├── commonMain/composeResources/  # chime WAVs, timer icon
│       ├── androidMain/             # Room builder, Vibrator, SoundPool, TextToSpeech, share intent
│       └── iosMain/                 # Room builder, UIImpactFeedbackGenerator, AVAudioPlayer, AVSpeechSynthesizer
└── iosApp/                          # SwiftUI host (iOSApp.swift, ContentView.swift); Xcode project setup in SETUP.md
```

## Roadmap

1. ✅ Project structure & Gradle configuration
2. ✅ Domain models & seed data
3. ✅ Repositories: Subscription (RevenueCat), Auth & Sync (Firebase), Contraction (Room), Remote Config access, Koin wiring
4. ✅ Platform layer: haptics, keep screen on (expect/actual), chimes, voice coach, share sheet
5. ✅ Compose UI: onboarding, navigation and bottom bar, Home, Library, exercise detail and player, Breathing visualizer, Contraction timer and history, Paywall, Settings
6. ✅ Setup guide: see [SETUP.md](SETUP.md)

## Languages

The app is fully translated into **English, עברית (Hebrew, right-to-left) and Русский (Russian)**.
That covers every screen, all exercise and breathing content, the safety text, the shared contraction log and the spoken voice coach.
The language follows the phone, or can be chosen on the first screen and in Settings.
All strings live in `composeApp/src/commonMain/kotlin/com/birthease/app/i18n/`. `Strings` is an interface, so a
missing translation fails the build, and `LocalizationTest` checks that every content item is translated.

## Free vs. premium

Free (emergency tools are never paywalled): the contraction timer, Up-Breathing, Cat-Cow,
Standing Pelvic Tilts, and Hands & Knees. The Remote Config key `free_exercise_ids` overrides the free exercise list.

## Data flow

* **Offline-first:** contractions are written to Room and the profile is written to local settings. Rows marked `PENDING` sync to Firestore when there is a connection.
* **Firestore layout:** `users/{uid}` holds the profile and `users/{uid}/contractions/{id}` holds the log. Conflicts resolve last-write-wins on `updatedAt`.
* **Auth:** each install starts as an anonymous user. Linking Google or Apple keeps the uid. If the account already exists, the app signs into it and re-uploads local data.
* **Billing:** RevenueCat entitlement `plus`. The RevenueCat user ID follows the Firebase uid.

## First build

* Generate the wrapper once with `gradle wrapper`, or open the project in Android Studio or IntelliJ IDEA.
* Put secrets in `local.properties` (it is git-ignored): `revenuecat.android.key=goog_...`
* Firebase config files are git-ignored. See step 6 for where they go.

> Content is educational, not medical advice. Have a licensed clinician review it before release.

## CI and test builds

Every push to `main` runs `.github/workflows/android.yml`. It builds a debug APK and publishes it to the
[`debug-latest` release](https://github.com/Roman1197/Easy-Birth/releases/tag/debug-latest).
Open that page on an Android phone to install it. All builds share one debug key, so each new build installs over the last.

Optional repository secrets (*Settings → Secrets and variables → Actions*) turn on the cloud features:

| Secret | Purpose |
|---|---|
| `GOOGLE_SERVICES_JSON` | Full contents of `google-services.json` (Firebase auth, sync, Remote Config) |
| `REVENUECAT_ANDROID_KEY` | RevenueCat public Android key (`goog_…`) for real purchases |
| `TERMS_URL`, `PRIVACY_URL` | Links shown on the paywall and in Settings |

Without them the APK runs fully offline: the timer, breathing, exercises and history all work.
Sign-in and sync stay inactive, and the paywall says plans are unavailable.
