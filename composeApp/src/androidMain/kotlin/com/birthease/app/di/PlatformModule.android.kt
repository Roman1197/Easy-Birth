package com.birthease.app.di

import android.content.Context
import com.birthease.app.data.local.databaseBuilder
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single { databaseBuilder(androidContext()) }
    single<Settings> {
        SharedPreferencesSettings(
            androidContext().getSharedPreferences("birthease_prefs", Context.MODE_PRIVATE),
        )
    }
}
