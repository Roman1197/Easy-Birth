package com.birthease.app.di

import com.birthease.app.core.AppConfig
import com.birthease.app.data.local.databaseBuilder
import com.birthease.app.platform.HapticEngine
import com.birthease.app.platform.IosReminderScheduler
import com.birthease.app.platform.ReminderScheduler
import com.birthease.app.platform.IosHapticEngine
import com.birthease.app.platform.IosShareService
import com.birthease.app.platform.IosSoundPlayer
import com.birthease.app.platform.IosVoiceCoach
import com.birthease.app.platform.ShareService
import com.birthease.app.platform.SoundPlayer
import com.birthease.app.platform.VoiceCoach
import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.Settings
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults

actual fun platformModule(): Module = module {
    single { databaseBuilder() }
    single<Settings> { NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults) }
    single<HapticEngine> { IosHapticEngine() }
    single<SoundPlayer> { IosSoundPlayer() }
    single<VoiceCoach> { IosVoiceCoach() }
    single<ShareService> { IosShareService() }
    single<ReminderScheduler> { IosReminderScheduler() }
}

/**
 * Called from Swift before the first Compose frame:
 * `PlatformModule_iosKt.doInitKoinIos(revenueCatApiKey:isDebug:termsUrl:privacyUrl:)`.
 */
fun initKoinIos(revenueCatApiKey: String, isDebug: Boolean, termsUrl: String, privacyUrl: String) {
    initKoin(
        AppConfig(
            revenueCatApiKey = revenueCatApiKey,
            isDebug = isDebug,
            termsUrl = termsUrl,
            privacyUrl = privacyUrl,
            manageSubscriptionsUrl = "https://apps.apple.com/account/subscriptions",
        ),
    )
}
