import SwiftUI
import FirebaseCore
import ComposeApp

@main
struct iOSApp: App {

    init() {
        // 1. Firebase reads GoogleService-Info.plist from the app bundle.
        FirebaseApp.configure()

        // 2. Keys and links come from Info.plist (filled from Config.xcconfig, which is git-ignored).
        let info = Bundle.main.infoDictionary ?? [:]
        let revenueCatKey = info["RevenueCatApiKey"] as? String ?? ""
        let termsUrl = info["TermsOfServiceURL"] as? String ?? ""
        let privacyUrl = info["PrivacyPolicyURL"] as? String ?? ""

        #if DEBUG
        let isDebug = true
        #else
        let isDebug = false
        #endif

        PlatformModule_iosKt.doInitKoinIos(
            revenueCatApiKey: revenueCatKey,
            isDebug: isDebug,
            termsUrl: termsUrl,
            privacyUrl: privacyUrl
        )
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
