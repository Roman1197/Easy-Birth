package com.birthease.app.di

import android.content.Context
import com.birthease.app.data.local.databaseBuilder
import com.birthease.app.platform.AndroidHapticEngine
import com.birthease.app.platform.AndroidReminderScheduler
import com.birthease.app.platform.ReminderScheduler
import com.birthease.app.platform.AndroidShareService
import com.birthease.app.platform.AndroidSoundPlayer
import com.birthease.app.platform.AndroidVoiceCoach
import com.birthease.app.platform.HapticEngine
import com.birthease.app.platform.ShareService
import com.birthease.app.platform.SoundPlayer
import com.birthease.app.platform.VoiceCoach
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
    single<HapticEngine> { AndroidHapticEngine(androidContext()) }
    single<SoundPlayer> { AndroidSoundPlayer(androidContext()) }
    single<VoiceCoach> { AndroidVoiceCoach(androidContext()) }
    single<ShareService> { AndroidShareService(androidContext()) }
    single<ReminderScheduler> { AndroidReminderScheduler(androidContext()) }
}
