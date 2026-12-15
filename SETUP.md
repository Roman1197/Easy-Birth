# BirthEase — Setup Guide

Follow these steps once per machine and once per Firebase or RevenueCat project.

## 0. Prerequisites

* Android Studio (a 2026 release) with the Kotlin Multiplatform plugin, or IntelliJ IDEA
* Xcode 16+ on macOS (for iOS)
* JDK 17
* Generate the Gradle wrapper once: `gradle wrapper` (or let Android Studio do it on first sync)

## 1. Firebase

1. Create a project at <https://console.firebase.google.com>.
2. **Add an Android app** with package `com.birthease.app`. Download `google-services.json` to:
   ```
   androidApp/google-services.json
   ```
3. **Add an iOS app** with bundle ID `com.birthease.app`. Download `GoogleService-Info.plist`, then drag it
   into the `iosApp` target in Xcode (tick *Copy items if needed* and the app target).
4. Both files are git-ignored. Do not commit them to this public repo.
5. In the console, enable these:
   * **Authentication → Sign-in method:** Anonymous. Also enable Google and Apple if you will add account linking.
   * **Firestore Database** (production mode), then publish these rules:
     ```
     rules_version = '2';
     service cloud.firestore {
       match /databases/{database}/documents {
         match /users/{uid} {
           allow read, write: if request.auth != null && request.auth.uid == uid;
           match /contractions/{id} {
             allow read, write: if request.auth != null && request.auth.uid == uid;
           }
         }
       }
     }
     ```
   * **Remote Config** parameters (all strings):
     | Key | Default |
     |---|---|
     | `free_exercise_ids` | `cat-cow,standing-pelvic-tilts,hands-and-knees-open-knee-chest` |
     | `paywall_variant` | `control` |
     | `paywall_headline` | `Feel prepared for every wave` |
   * **Crashlytics:** open the page once to activate it.

### iOS: link the Firebase SDK

The GitLive SDK does not bundle Firebase for iOS, so add it in Xcode:
*File → Add Package Dependencies…* → `https://github.com/firebase/firebase-ios-sdk`, then add the products
**FirebaseAuth, FirebaseFirestore, FirebaseAnalytics, FirebaseCrashlytics, FirebaseRemoteConfig**
to the `iosApp` target.

For Crashlytics symbol upload, add a *Run Script* build phase:
`"${BUILD_DIR%/Build/*}/SourcePackages/checkouts/firebase-ios-sdk/Crashlytics/run"`

## 2. RevenueCat

1. Create a project at <https://app.revenuecat.com> and add a Play Store app and an App Store app.
2. Create the store products:
   * `birthease_plus_monthly`: auto-renewing, 1 month
   * `birthease_plus_yearly`: auto-renewing, 1 year, with a **7-day free trial** (Play: a base plan with a free-trial offer; App Store: an introductory offer)
   * `birthease_plus_lifetime`: one-time purchase (Play: in-app product; App Store: non-consumable)
3. In RevenueCat, create the entitlement **`plus`**. The ID must match `RevenueCatSubscriptionRepository.ENTITLEMENT_ID`.
   Attach all three products to it.
4. Create an offering, mark it **Current**, and add the packages `$rc_monthly`, `$rc_annual` and `$rc_lifetime`.
5. Copy the public SDK keys:
   * **Android** goes in `local.properties` (git-ignored):
     ```
     revenuecat.android.key=goog_xxxxxxxxxxxxxxxxxxxxxxxx
     legal.terms.url=https://your-domain.example/terms
     legal.privacy.url=https://your-domain.example/privacy
     ```
     CI can pass the same names as Gradle properties, or as env vars such as `REVENUECAT_ANDROID_KEY`.
   * **iOS** goes in `iosApp/Config.xcconfig` (copy it from `Config.xcconfig.example`). Then add these to `Info.plist`:
     ```xml
     <key>RevenueCatApiKey</key>
     <string>$(REVENUECAT_IOS_API_KEY)</string>
     <key>TermsOfServiceURL</key>
     <string>$(TERMS_URL)</string>
     <key>PrivacyPolicyURL</key>
     <string>$(PRIVACY_URL)</string>
     ```
6. In Xcode, add the **In-App Purchase** capability.

Without a key the app still runs: everyone is on the free tier and the paywall shows "Plans are not available".

## 3. iOS project

1. Create the Xcode project in `iosApp/`, for example with the Kotlin Multiplatform wizard's iOS template. Replace its
   Swift files with `iosApp/iosApp/iOSApp.swift` and `ContentView.swift` from this repo.
2. Add a *Run Script* build phase **before** *Compile Sources*:
   ```sh
   cd "$SRCROOT/.."
   ./gradlew :composeApp:embedAndSignAppleFrameworkForXcode
   ```
3. Under **Build Settings**, set *User Script Sandboxing* to **No** and *Other Linker Flags* to include `-lsqlite3`
   (harmless with bundled SQLite and needed by some Firebase pods).
4. Set the deployment target to **iOS 15.0** or later (required by RevenueCat UI).
5. **Info.plist: background audio.** This lets chimes and the voice coach keep playing with the screen locked:
   ```xml
   <key>UIBackgroundModes</key>
   <array>
       <string>audio</string>
   </array>
   ```
   Or in Xcode: *Signing & Capabilities → + Background Modes → Audio, AirPlay, and Picture in Picture*.
6. Add the **Sign in with Apple** capability if you will add Apple account linking.
7. **Languages.** The app ships English, Hebrew (RTL) and Russian. Declare them so iOS offers per-app language
   under *Settings → BirthEase → Language*:
   ```xml
   <key>CFBundleLocalizations</key>
   <array>
       <string>en</string>
       <string>he</string>
       <string>ru</string>
   </array>
   ```
   Spoken guidance uses the system Hebrew/Russian voices. If a voice isn't installed, cues are skipped and
   haptics and chimes still guide the user. Voices can be added under *Settings → Accessibility → Spoken Content → Voices*.

## 4. Android project

* `minSdk 26`, `targetSdk 36`. The manifest already declares `INTERNET`, `VIBRATE` and a `singleTop` activity
  (RevenueCat needs this so purchase verification is not cancelled).
* Languages: `res/xml/locales_config.xml` registers en/he/ru for Android 13+ per-app language settings.
  Hebrew voice guidance needs a Hebrew text-to-speech voice (Google Speech Services includes one).
* For release builds, configure signing in `androidApp/build.gradle.kts` or through Play App Signing.

## 5. Google sign-in (Android) and Sign in with Apple (iOS)

* **Android:** in Firebase → Authentication → Sign-in method, enable **Google**, then re-download
  `google-services.json` (it now contains the web OAuth client the app needs). Under *Project settings → Your apps*,
  add these SHA fingerprints:
  * Shared debug key (CI test builds):
    `SHA-1 B5:7C:95:6A:6D:F2:90:8C:FA:1D:72:AD:0A:1F:0C:47:A4:F1:45:12`
  * Your upload key: `keytool -list -v -keystore upload.jks`
  * Play App Signing key: Play Console → *Test and release → App integrity*
* **iOS:** enable **Apple** in Firebase Authentication and add the *Sign in with Apple* capability in Xcode.

## 6. Release builds (Google Play)

1. Create an upload key once and **back it up safely**. Losing it means contacting Google support to reset it:
   ```sh
   keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
   base64 -w0 upload.jks > upload.jks.base64     # macOS: base64 -i upload.jks -o upload.jks.base64
   ```
2. Add repository secrets: `RELEASE_KEYSTORE_BASE64` (file contents), `RELEASE_KEYSTORE_PASSWORD`,
   `RELEASE_KEY_ALIAS` (`upload`), `RELEASE_KEY_PASSWORD`, plus `GOOGLE_SERVICES_JSON`, `REVENUECAT_ANDROID_KEY`,
   `TERMS_URL` and `PRIVACY_URL`.
3. Tag a version: `git tag v1.0.0 && git push origin v1.0.0`. CI runs the tests, builds a signed **`.aab`** (for Play)
   and `.apk`, uploads the R8 mapping to Crashlytics, and creates a **draft** GitHub release with both files.
4. In Play Console, enroll in **Play App Signing** and upload the `.aab` to a testing track first.

Every push to `main` also builds the optimized release variant (signed with the debug key) so R8 problems
show up early. Those release APKs are never published.

## 7. App icon

The launcher icon is the "breath circle" (`androidApp/src/main/res/mipmap-anydpi-v26`, adaptive with a themed
monochrome layer). Store and iOS assets: `docs/icon/play-store-icon-512.png` and `iosApp/AppIcon/AppIcon-1024.png`
(drag into the Xcode *AppIcon* asset). Four alternative concepts are in `docs/icon/`.

## 8. Run

```sh
./gradlew :composeApp:allTests          # domain, seed and sync tests
./gradlew :androidApp:installDebug      # Android device or emulator
```
For iOS, open `iosApp/iosApp.xcodeproj` and run on a simulator or device.

## 6. Before you submit

- [ ] Have a midwife, OB-GYN or pelvic-floor physiotherapist review the exercise and breathing content
- [ ] Publish real Terms of Service and Privacy Policy pages. Health-adjacent apps need a clear privacy policy on both stores
- [ ] App Store: complete the "Health & Fitness" privacy labels. Play Store: complete the Data safety form
      (Firebase Auth uid, Crashlytics diagnostics, purchase history. No health data goes to analytics)
- [ ] Test purchases with Play test accounts and StoreKit sandbox / StoreKit Configuration file
- [ ] Replace the animated illustration placeholders (`illustrationKey`) and the default launcher icon
