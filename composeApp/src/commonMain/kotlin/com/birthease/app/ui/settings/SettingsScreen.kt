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
import com.birthease.app.data.seed.SafetyContent
import com.birthease.app.domain.model.ThemePreference
import com.birthease.app.platform.GuidancePreferences
import com.birthease.app.platform.GuidanceSettings
import com.birthease.app.ui.components.BackTopBar
import com.birthease.app.ui.components.SectionCard
import com.birthease.app.ui.contraction.formatTimeOfDay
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
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val guidance: GuidancePreferences = GuidancePreferences(),
    val isPremium: Boolean = false,
    val isAnonymous: Boolean = true,
    val sync: SyncStatus = SyncStatus.Idle,
)

class SettingsViewModel(
    private val profiles: ProfileRepository,
    private val guidanceSettings: GuidanceSettings,
    private val subscriptions: SubscriptionRepository,
    private val sync: SyncRepository,
    auth: AuthRepository,
    access: FeatureAccessRepository,
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val state: StateFlow<SettingsState> = combine(
        profiles.profile,
        guidanceSettings.prefs,
        access.access,
        auth.currentUser,
        sync.status,
    ) { profile, guidance, a, user, syncStatus ->
        SettingsState(profile.themePreference, guidance, a.isPremium, user?.isAnonymous ?: true, syncStatus)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsState())

    fun setTheme(theme: ThemePreference) = profiles.update { it.copy(themePreference = theme) }
    fun setHaptics(on: Boolean) = guidanceSettings.update { it.copy(hapticsEnabled = on) }
    fun setChimes(on: Boolean) = guidanceSettings.update { it.copy(chimesEnabled = on) }
    fun setVoice(on: Boolean) = guidanceSettings.update { it.copy(voiceEnabled = on) }

    fun syncNow() {
        viewModelScope.launch { sync.syncNow() }
    }

    fun restore() {
        viewModelScope.launch {
            _message.value = when (val outcome = subscriptions.restore()) {
                RestoreOutcome.Restored -> "BirthEase Plus restored."
                RestoreOutcome.NothingToRestore -> "No previous purchases were found."
                is RestoreOutcome.Failed -> outcome.message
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

    Scaffold(topBar = { BackTopBar("Settings", onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.CardSpacing),
        ) {
            SectionCard {
                Text("Display", style = MaterialTheme.typography.titleLarge)
                listOf(
                    ThemePreference.SYSTEM to "Match my phone",
                    ThemePreference.LIGHT to "Light",
                    ThemePreference.LOW_LIGHT_DARK to "Low-Light Labor mode",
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
                Text("Guidance", style = MaterialTheme.typography.titleLarge)
                ToggleRow("Vibration cues", state.guidance.hapticsEnabled, viewModel::setHaptics)
                ToggleRow("Soft chimes", state.guidance.chimesEnabled, viewModel::setChimes)
                if (state.isPremium) {
                    ToggleRow("Voice coach", state.guidance.voiceEnabled, viewModel::setVoice)
                } else {
                    TextButton(onClick = onUnlock, modifier = Modifier.heightIn(min = 48.dp)) { Text("Voice coach · BirthEase Plus") }
                }
            }

            SectionCard {
                Text("Subscription", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (state.isPremium) "BirthEase Plus is active." else "You're on the free plan.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (!state.isPremium) TextButton(onClick = onUnlock, modifier = Modifier.heightIn(min = 48.dp)) { Text("See BirthEase Plus") }
                TextButton(onClick = viewModel::restore, modifier = Modifier.heightIn(min = 48.dp)) { Text("Restore Purchases") }
                TextButton(onClick = { runCatching { uriHandler.openUri(config.manageSubscriptionsUrl) } }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Manage subscription")
                }
                message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary) }
            }

            SectionCard {
                Text("Backup & sync", style = MaterialTheme.typography.titleLarge)
                Text(
                    when (val s = state.sync) {
                        SyncStatus.Idle -> "Waiting to sync."
                        SyncStatus.Syncing -> "Syncing…"
                        is SyncStatus.Synced -> "Backed up at ${formatTimeOfDay(s.atEpochMillis)}."
                        is SyncStatus.Deferred -> "Saved on this phone. Will back up when you're online."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (state.isAnonymous) {
                    Text(
                        "Your data is backed up privately to this install. Link a Google or Apple account to use it on another phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = viewModel::syncNow, modifier = Modifier.heightIn(min = 48.dp)) { Text("Sync now") }
            }

            SectionCard {
                Text("Safety & legal", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(SafetyContent.DISCLAIMER_BODY, style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { runCatching { uriHandler.openUri(config.termsUrl) } }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Terms of Service") }
                TextButton(onClick = { runCatching { uriHandler.openUri(config.privacyUrl) } }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Privacy Policy") }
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
