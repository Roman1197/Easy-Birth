package com.birthease.app.di

import com.birthease.app.core.AppConfig
import com.birthease.app.data.local.databaseBuilder
import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.Settings
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults

actual fun platformModule(): Module = module {
    single { databaseBuilder() }
    single<Settings> { NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults) }
}

/** Called from Swift: `PlatformModule_iosKt.doInitKoinIos(revenueCatApiKey: key, isDebug: false)`. */
fun initKoinIos(revenueCatApiKey: String, isDebug: Boolean) {
    initKoin(AppConfig(revenueCatApiKey = revenueCatApiKey, isDebug = isDebug))
}
