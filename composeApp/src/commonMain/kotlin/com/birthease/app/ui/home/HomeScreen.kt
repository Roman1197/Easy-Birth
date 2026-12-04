package com.birthease.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.birthease.app.core.TimeProvider
import com.birthease.app.data.repository.FeatureAccessRepository
import com.birthease.app.data.repository.ProfileRepository
import com.birthease.app.data.seed.ExerciseSeedData
import com.birthease.app.data.seed.SafetyContent
import com.birthease.app.domain.model.Exercise
import com.birthease.app.i18n.LocalStrings
import com.birthease.app.i18n.LocalizationRepository
import com.birthease.app.i18n.localized
import com.birthease.app.domain.model.GestationalAge
import com.birthease.app.domain.model.PregnancyStage
import com.birthease.app.ui.components.PremiumBadge
import com.birthease.app.ui.components.SectionCard
import com.birthease.app.ui.theme.Dimens
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.koin.compose.viewmodel.koinViewModel

data class RoutineItem(val exercise: Exercise, val unlocked: Boolean)

data class HomeState(
    val gestationalAge: GestationalAge? = null,
    val daysUntilDue: Int? = null,
    val tipIndex: Int = 0,
    val routine: List<RoutineItem> = emptyList(),
    val isPremium: Boolean = false,
) {
    val routineMinutes: Int get() = (routine.sumOf { it.exercise.totalDurationSeconds } + 59) / 60
}

class HomeViewModel(
    profiles: ProfileRepository,
    access: FeatureAccessRepository,
    localization: LocalizationRepository,
    time: TimeProvider,
) : ViewModel() {
    val state: StateFlow<HomeState> = combine(profiles.profile, access.access, localization.strings) { profile, accessState, strings ->
        val today = time.today()
        val age = profile.gestationalAge(today)
        val stage = age?.trimester?.stage ?: PregnancyStage.SECOND_TRIMESTER
        HomeState(
            gestationalAge = age,
            daysUntilDue = profile.daysUntilDue(today),
            tipIndex = SafetyContent.tipIndexForWeek(age?.weeks ?: 20),
            routine = ExerciseSeedData.dailyRoutineFor(stage).map { RoutineItem(it.localized(strings), accessState.canUse(it)) },
            isPremium = accessState.isPremium,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())
}

@Composable
fun HomeScreen(
    onLaborMode: () -> Unit,
    onOpenExercise: (String) -> Unit,
    onOpenBreathing: () -> Unit,
    onOpenSettings: () -> Unit,
    onUnlock: () -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val s = LocalStrings.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(s.todayTitle, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onOpenSettings) { Icon(Icons.Filled.Settings, contentDescription = s.settings) }
        }

        LaborSosButton(onLaborMode)

        SectionCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
            val age = state.gestationalAge
            Text(
                if (age != null) s.weekAndTrimester(age.weeks, age.trimester) else s.yourPregnancy,
                style = MaterialTheme.typography.titleLarge,
            )
            state.daysUntilDue?.let { days ->
                Text(s.dueDateLine(days), style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(12.dp))
            Text(s.todaysTip, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            Text(s.dailyTips[state.tipIndex], style = MaterialTheme.typography.bodyLarge)
        }

        SectionCard {
            Text(s.routineTitle(state.routineMinutes), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            state.routine.forEach { item ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(item.exercise.title, style = MaterialTheme.typography.titleMedium)
                        Text(s.exerciseDuration(item.exercise.totalDurationSeconds), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (item.unlocked) {
                        TextButton(onClick = { onOpenExercise(item.exercise.id) }) { Text(s.start) }
                    } else {
                        TextButton(onClick = onUnlock) { PremiumBadge() }
                    }
                }
            }
        }

        SectionCard(onClick = onOpenBreathing) {
            Text(s.calmBreathingTitle, style = MaterialTheme.typography.titleLarge)
            Text(s.calmBreathingBody, style = MaterialTheme.typography.bodyMedium)
        }

        if (!state.isPremium) {
            SectionCard(onClick = onUnlock, containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Text(s.unlockFullPrep, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(s.unlockFullPrepBody, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Always-visible, high-contrast entry to the contraction timer. Never gated. */
@Composable
fun LaborSosButton(onClick: () -> Unit) {
    val s = LocalStrings.current
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp)
            .semantics { contentDescription = s.laborButtonDescription },
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(s.laborButtonTitle, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.width(4.dp))
            Text(s.laborButtonSubtitle, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
