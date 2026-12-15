package com.birthease.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.birthease.app.core.AppConfig
import com.birthease.app.data.repository.AuthRepository
import com.birthease.app.data.repository.FeatureAccessRepository
import com.birthease.app.data.repository.ProfileRepository
import com.birthease.app.data.repository.RestoreOutcome
import com.birthease.app.data.repository.SubscriptionRepository
import com.birthease.app.data.repository.SyncRepository
import com.birthease.app.data.repository.SyncStatus
import com.birthease.app.domain.model.NotificationPreferences
import com.birthease.app.domain.model.ThemePreference
import com.birthease.app.data.repository.LinkResult
import com.birthease.app.platform.SignInProvider
import com.birthease.app.platform.SignInResult
import com.birthease.app.platform.rememberNotificationPermissionRequest
import com.birthease.app.platform.rememberSignInLauncher
import com.birthease.app.ui.components.SecondaryButton
import androidx.compose.material3.FilterChip
import com.birthease.app.platform.GuidancePreferences
import com.birthease.app.platform.GuidanceSettings
import com.birthease.app.ui.components.BackTopBar
import com.birthease.app.ui.components.SectionCard
import com.birthease.app.i18n.AppLanguage
import com.birthease.app.i18n.LocalStrings
import com.birthease.app.i18n.LocalizationRepository
import com.birthease.app.i18n.formatTimeOfDay
import com.birthease.app.ui.theme.Dimens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

data class SettingsState(
    val languagePreference: AppLanguage? = null,
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val guidance: GuidancePreferences = GuidancePreferences(),
    val isPremium: Boolean = false,
    val isAnonymous: Boolean = true,
    /** False when Firebase is not configured (no user at all), so linking cannot work. */
    val hasUser: Boolean = false,
    val accountLabel: String? = null,
    val sync: SyncStatus = SyncStatus.Idle,
    val notifications: NotificationPreferences = NotificationPreferences(),
)

class SettingsViewModel(
    private val profiles: ProfileRepository,
    private val guidanceSettings: GuidanceSettings,
    private val subscriptions: SubscriptionRepository,
    private val sync: SyncRepository,
    private val localization: LocalizationRepository,
    private val auth: AuthRepository,
    access: FeatureAccessRepository,
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private data class Base(
        val theme: ThemePreference,
        val notifications: NotificationPreferences,
        val guidance: GuidancePreferences,
        val isPremium: Boolean,
    )

    val state: StateFlow<SettingsState> = combine(
        combine(profiles.profile, guidanceSettings.prefs, access.access) { p, g, a ->
            Base(p.themePreference, p.notifications, g, a.isPremium)
        },
        auth.currentUser,
        sync.status,
        localization.preference,
    ) { base, user, syncStatus, language ->
        SettingsState(
            languagePreference = language,
            theme = base.theme,
            guidance = base.guidance,
            isPremium = base.isPremium,
            isAnonymous = user?.isAnonymous ?: true,
            hasUser = user != null,
            accountLabel = user?.email ?: user?.displayName,
            sync = syncStatus,
            notifications = base.notifications,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsState())

    fun setReminderEnabled(enabled: Boolean) =
        profiles.update { it.copy(notifications = it.notifications.copy(dailyRoutineReminder = enabled)) }

    fun setReminderHour(hour: Int) =
        profiles.update { it.copy(notifications = it.notifications.copy(reminderHour = hour, reminderMinute = 0)) }

    fun showNotificationsBlocked() {
        _message.value = localization.strings.value.notificationsBlocked
    }

    /** Links the anonymous account to Google/Apple so history survives a reinstall or new phone. */
    fun onSignInResult(result: SignInResult) {
        val s = localization.strings.value
        viewModelScope.launch {
            val link = when (result) {
                is SignInResult.Google -> auth.linkWithGoogle(result.idToken, accessToken = null)
                is SignInResult.Apple -> auth.linkWithApple(result.idToken, result.rawNonce)
                SignInResult.Cancelled -> return@launch
                SignInResult.Unavailable -> {
                    _message.value = s.signInUnavailable
                    return@launch
                }
                is SignInResult.Failed -> {
                    _message.value = s.signInFailed
                    return@launch
                }
            }
            _message.value = when (link) {
                is LinkResult.Linked -> s.accountLinked
                is LinkResult.SwitchedAccount -> s.switchedAccount
                is LinkResult.Failed -> s.signInFailed
            }
            if (link !is LinkResult.Failed) sync.syncNow()
        }
    }

    fun signOut() {
        viewModelScope.launch { auth.signOut() }
    }

    fun setLanguage(language: AppLanguage?) = localization.setPreference(language)

    fun setTheme(theme: ThemePreference) = profiles.update { it.copy(themePreference = theme) }
    fun setHaptics(on: Boolean) = guidanceSettings.update { it.copy(hapticsEnabled = on) }
    fun setChimes(on: Boolean) = guidanceSettings.update { it.copy(chimesEnabled = on) }
    fun setVoice(on: Boolean) = guidanceSettings.update { it.copy(voiceEnabled = on) }

    fun syncNow() {
        viewModelScope.launch { sync.syncNow() }
    }

    fun restore() {
        viewModelScope.launch {
            val s = localization.strings.value
            _message.value = when (subscriptions.restore()) {
                RestoreOutcome.Restored -> s.plusRestored
                RestoreOutcome.NothingToRestore -> s.noPurchasesFound
                RestoreOutcome.Unavailable -> s.purchasesUnavailable
                is RestoreOutcome.Failed -> s.storeUnreachable
            }
        }
    }
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onUnlock: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
    config: AppConfig = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val s = LocalStrings.current
    val signIn = rememberSignInLauncher(viewModel::onSignInResult)
    val requestNotifications = rememberNotificationPermissionRequest { granted ->
        if (granted) viewModel.setReminderEnabled(true) else viewModel.showNotificationsBlocked()
    }

    Scaffold(topBar = { BackTopBar(s.settings, onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.CardSpacing),
        ) {
            SectionCard {
                Text(s.languageTitle, style = MaterialTheme.typography.titleLarge)
                (listOf<Pair<AppLanguage?, String>>(null to s.languageSystem) + AppLanguage.entries.map { it to it.nativeName })
                    .forEach { (language, label) ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                .selectable(state.languagePreference == language, role = Role.RadioButton) {
                                    viewModel.setLanguage(language)
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = state.languagePreference == language, onClick = null)
                            Spacer(Modifier.padding(6.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
            }

            SectionCard {
                Text(s.display, style = MaterialTheme.typography.titleLarge)
                listOf(
                    ThemePreference.SYSTEM to s.themeSystem,
                    ThemePreference.LIGHT to s.themeLight,
                    ThemePreference.LOW_LIGHT_DARK to s.themeLowLight,
                ).forEach { (theme, label) ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp)
                            .selectable(state.theme == theme, role = Role.RadioButton) { viewModel.setTheme(theme) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = state.theme == theme, onClick = null)
                        Spacer(Modifier.padding(6.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            SectionCard {
                Text(s.remindersTitle, style = MaterialTheme.typography.titleLarge)
                ToggleRow(s.dailyReminder, state.notifications.dailyRoutineReminder) { on ->
                    if (on) requestNotifications() else viewModel.setReminderEnabled(false)
                }
                if (state.notifications.dailyRoutineReminder) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(9 to s.morning, 13 to s.afternoon, 19 to s.evening).forEach { (hour, label) ->
                            FilterChip(
                                selected = state.notifications.reminderHour == hour,
                                onClick = { viewModel.setReminderHour(hour) },
                                label = { Text(label) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }

            SectionCard {
                Text(s.account, style = MaterialTheme.typography.titleLarge)
                if (state.isAnonymous) {
                    Text(s.accountBenefit, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    signIn.providers.forEach { provider ->
                        SecondaryButton(
                            text = when (provider) {
                                SignInProvider.GOOGLE -> s.continueWithGoogle
                                SignInProvider.APPLE -> s.continueWithApple
                            },
                            onClick = {
                                if (state.hasUser) signIn.launch(provider) else viewModel.onSignInResult(SignInResult.Unavailable)
                            },
                        )
                    }
                } else {
                    Text(s.signedInAs(state.accountLabel), style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = viewModel::signOut, modifier = Modifier.heightIn(min = 48.dp)) { Text(s.signOut) }
                    Text(s.signOutNote, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            message?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
            }

            SectionCard {
                Text(s.guidance, style = MaterialTheme.typography.titleLarge)
                ToggleRow(s.vibrationCues, state.guidance.hapticsEnabled, viewModel::setHaptics)
                ToggleRow(s.softChimes, state.guidance.chimesEnabled, viewModel::setChimes)
                if (state.isPremium) {
                    ToggleRow(s.voiceCoach, state.guidance.voiceEnabled, viewModel::setVoice)
                } else {
                    TextButton(onClick = onUnlock, modifier = Modifier.heightIn(min = 48.dp)) { Text(s.voiceCoachPlus) }
                }
            }

            SectionCard {
                Text(s.subscription, style = MaterialTheme.typography.titleLarge)
                Text(if (state.isPremium) s.plusActive else s.freePlan, style = MaterialTheme.typography.bodyLarge)
                if (!state.isPremium) TextButton(onClick = onUnlock, modifier = Modifier.heightIn(min = 48.dp)) { Text(s.seePlus) }
                TextButton(onClick = viewModel::restore, modifier = Modifier.heightIn(min = 48.dp)) { Text(s.restorePurchases) }
                TextButton(onClick = { runCatching { uriHandler.openUri(config.manageSubscriptionsUrl) } }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(s.manageSubscription)
                }
            }

            SectionCard {
                Text(s.backupSync, style = MaterialTheme.typography.titleLarge)
                Text(
                    when (val sync = state.sync) {
                        SyncStatus.Idle -> s.syncIdle
                        SyncStatus.Syncing -> s.syncing
                        is SyncStatus.Synced -> s.backedUpAt(formatTimeOfDay(sync.atEpochMillis))
                        is SyncStatus.Deferred -> s.syncDeferred
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (state.isAnonymous) {
                    Text(
                        s.anonymousNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = viewModel::syncNow, modifier = Modifier.heightIn(min = 48.dp)) { Text(s.syncNow) }
            }

            SectionCard {
                Text(s.safetyLegal, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(s.disclaimerBody, style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { runCatching { uriHandler.openUri(config.termsUrl) } }, modifier = Modifier.heightIn(min = 48.dp)) { Text(s.termsOfService) }
                TextButton(onClick = { runCatching { uriHandler.openUri(config.privacyUrl) } }, modifier = Modifier.heightIn(min = 48.dp)) { Text(s.privacyPolicy) }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
