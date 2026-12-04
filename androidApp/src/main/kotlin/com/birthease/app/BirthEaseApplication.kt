package com.birthease.app

import android.app.Application
import com.birthease.app.core.AppConfig
import com.birthease.app.di.initKoin
import org.koin.android.ext.koin.androidContext

class BirthEaseApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // FirebaseApp is initialized automatically by the google-services plugin's provider.
        initKoin(
            AppConfig(
                revenueCatApiKey = BuildConfig.REVENUECAT_API_KEY,
                isDebug = BuildConfig.DEBUG,
                termsUrl = BuildConfig.TERMS_URL,
                privacyUrl = BuildConfig.PRIVACY_URL,
                manageSubscriptionsUrl = "https://play.google.com/store/account/subscriptions?package=$packageName",
            ),
        ) {
            androidContext(this@BirthEaseApplication)
        }
    }
}
