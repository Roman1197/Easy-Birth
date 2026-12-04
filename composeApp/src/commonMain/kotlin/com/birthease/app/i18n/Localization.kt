package com.birthease.app.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.intl.Locale
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Strings for the composition. Provided once in App(); screens read `LocalStrings.current`. */
val LocalStrings = staticCompositionLocalOf<Strings> { EnStrings }

/**
 * Chosen language: an explicit choice saved on this device, or the phone's language
 * (which on Android 13+ / iOS can itself be a per-app language set in system settings).
 */
class LocalizationRepository(private val settings: Settings) {

    private val _preference = MutableStateFlow(settings.getStringOrNull(KEY)?.let(::parse))
    /** null = follow the phone. */
    val preference: StateFlow<AppLanguage?> = _preference.asStateFlow()

    private var systemLanguage: AppLanguage = AppLanguage.fromCode(Locale.current.language)

    private val _strings = MutableStateFlow(stringsFor(resolve()))
    val strings: StateFlow<Strings> = _strings.asStateFlow()

    val language: AppLanguage get() = _strings.value.language

    fun setPreference(language: AppLanguage?) {
        if (language == null) settings.remove(KEY) else settings.putString(KEY, language.code)
        _preference.value = language
        _strings.value = stringsFor(resolve())
    }

    /** Called by the UI when the platform locale changes (e.g. system language switched). */
    fun onSystemLanguageChanged(code: String) {
        systemLanguage = AppLanguage.fromCode(code)
        _strings.value = stringsFor(resolve())
    }

    private fun resolve(): AppLanguage = _preference.value ?: systemLanguage

    private fun parse(code: String): AppLanguage? = AppLanguage.entries.firstOrNull { it.code == code }

    private companion object {
        const val KEY = "app.language"
    }
}
