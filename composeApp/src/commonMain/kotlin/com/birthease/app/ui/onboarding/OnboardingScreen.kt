package com.birthease.app.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.birthease.app.core.TimeProvider
import com.birthease.app.data.repository.ProfileRepository
import com.birthease.app.i18n.AppLanguage
import com.birthease.app.platform.rememberNotificationPermissionRequest
import com.birthease.app.i18n.LocalStrings
import com.birthease.app.i18n.LocalizationRepository
import com.birthease.app.domain.model.BirthGoal
import com.birthease.app.domain.model.NotificationPreferences
import com.birthease.app.domain.model.UserProfile
import com.birthease.app.ui.components.BulletList
import com.birthease.app.ui.components.PrimaryButton
import com.birthease.app.ui.components.SectionCard
import com.birthease.app.ui.theme.Dimens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.koin.compose.viewmodel.koinViewModel

data class OnboardingState(
    val step: Int = 0,
    val week: Int = 24,
    val weekUnknown: Boolean = false,
    val goal: BirthGoal? = null,
    val dailyReminder: Boolean = true,
    val reminderHour: Int = 19,
) {
    val totalSteps: Int get() = 4
}

class OnboardingViewModel(
    private val profiles: ProfileRepository,
    private val time: TimeProvider,
    private val localization: LocalizationRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    val language: StateFlow<AppLanguage?> = localization.preference

    fun setLanguage(language: AppLanguage?) = localization.setPreference(language)

    fun acceptDisclaimer() {
        profiles.acceptDisclaimer()
        next()
    }

    fun setWeek(week: Int) = _state.update { it.copy(week = week.coerceIn(4, 42), weekUnknown = false) }
    fun setWeekUnknown(unknown: Boolean) = _state.update { it.copy(weekUnknown = unknown) }
    fun setGoal(goal: BirthGoal) = _state.update { it.copy(goal = goal) }
    fun setDailyReminder(enabled: Boolean) = _state.update { it.copy(dailyReminder = enabled) }
    fun setReminderHour(hour: Int) = _state.update { it.copy(reminderHour = hour) }
    fun next() = _state.update { it.copy(step = (it.step + 1).coerceAtMost(it.totalSteps - 1)) }
    fun back() = _state.update { it.copy(step = (it.step - 1).coerceAtLeast(1)) }

    fun finish(remindersAllowed: Boolean) {
        val s = _state.value
        profiles.update { profile ->
            profile.copy(
                dueDate = if (s.weekUnknown) null else UserProfile.estimateDueDate(s.week, time.today()),
                goal = s.goal,
                notifications = NotificationPreferences(
                    dailyRoutineReminder = s.dailyReminder && remindersAllowed,
                    reminderHour = s.reminderHour,
                ),
                onboardingCompleted = true,
            )
        }
    }
}

@Composable
fun OnboardingScreen(onFinished: () -> Unit, viewModel: OnboardingViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val languagePreference by viewModel.language.collectAsStateWithLifecycle()
    val s = LocalStrings.current
    // Whatever the answer, finish onboarding; a declined permission simply means no reminder is shown.
    val requestNotifications = rememberNotificationPermissionRequest { granted ->
        viewModel.finish(remindersAllowed = granted)
        onFinished()
    }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(Dimens.ScreenPadding),
    ) {
        if (state.step > 0) {
            LinearProgressIndicator(
                progress = { state.step / (state.totalSteps - 1).toFloat() },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
        }
        AnimatedContent(targetState = state.step, modifier = Modifier.weight(1f), label = "onboarding") { step ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                when (step) {
                    0 -> {
                        LanguageChips(selected = languagePreference ?: s.language, onSelect = viewModel::setLanguage)
                        Spacer(Modifier.height(16.dp))
                        DisclaimerStep()
                    }
                    1 -> WeekStep(state, viewModel)
                    2 -> GoalStep(state, viewModel)
                    else -> NotificationStep(state, viewModel)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        when (state.step) {
            0 -> PrimaryButton(s.disclaimerAccept, viewModel::acceptDisclaimer)
            state.totalSteps - 1 -> PrimaryButton(s.startUsing, {
                if (state.dailyReminder) {
                    requestNotifications()
                } else {
                    viewModel.finish(remindersAllowed = false)
                    onFinished()
                }
            })
            else -> PrimaryButton(
                s.continueLabel,
                viewModel::next,
                enabled = state.step != 2 || state.goal != null,
            )
        }
        if (state.step > 1) {
            TextButton(onClick = viewModel::back, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(s.back) }
        }
    }
}

@Composable
private fun LanguageChips(selected: AppLanguage, onSelect: (AppLanguage) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppLanguage.entries.forEach { language ->
            FilterChip(
                selected = selected == language,
                onClick = { onSelect(language) },
                label = { Text(language.nativeName) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
private fun DisclaimerStep() {
    val s = LocalStrings.current
    Text(s.welcome, style = MaterialTheme.typography.displaySmall)
    Spacer(Modifier.height(8.dp))
    Text(s.disclaimerTitle, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
    Spacer(Modifier.height(16.dp))
    Text(s.disclaimerBody, style = MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(20.dp))
    SectionCard {
        Text(s.warningSignsIntro, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        BulletList(s.warningSigns)
        Spacer(Modifier.height(10.dp))
        Text(s.emergencyNotice, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun WeekStep(state: OnboardingState, vm: OnboardingViewModel) {
    val s = LocalStrings.current
    Text(s.weekQuestion, style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(8.dp))
    Text(s.weekExplain, style = MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(32.dp))
    Text(
        if (state.weekUnknown) s.weekNotSure else s.weekLabel(state.week),
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth(),
    )
    Slider(
        value = state.week.toFloat(),
        onValueChange = { vm.setWeek(it.toInt()) },
        valueRange = 4f..42f,
        steps = 37,
        enabled = !state.weekUnknown,
    )
    Spacer(Modifier.height(16.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(checked = state.weekUnknown, onCheckedChange = vm::setWeekUnknown)
        Spacer(Modifier.padding(6.dp))
        Text(s.weekPreferNot, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun GoalStep(state: OnboardingState, vm: OnboardingViewModel) {
    val s = LocalStrings.current
    Text(s.goalQuestion, style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(20.dp))
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.CardSpacing)) {
        BirthGoal.entries.forEach { goal ->
            val selected = state.goal == goal
            SectionCard(
                containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = { vm.setGoal(goal) }),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = selected, onClick = null)
                    Spacer(Modifier.padding(6.dp))
                    Column {
                        Text(s.goal(goal), style = MaterialTheme.typography.titleMedium)
                        Text(s.goalDescription(goal), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationStep(state: OnboardingState, vm: OnboardingViewModel) {
    val s = LocalStrings.current
    Text(s.remindersTitle, style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(8.dp))
    Text(s.remindersBody, style = MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(24.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(checked = state.dailyReminder, onCheckedChange = vm::setDailyReminder)
        Spacer(Modifier.padding(6.dp))
        Text(s.dailyReminder, style = MaterialTheme.typography.titleMedium)
    }
    if (state.dailyReminder) {
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(9 to s.morning, 13 to s.afternoon, 19 to s.evening).forEach { (hour, label) ->
                FilterChip(
                    selected = state.reminderHour == hour,
                    onClick = { vm.setReminderHour(hour) },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}
