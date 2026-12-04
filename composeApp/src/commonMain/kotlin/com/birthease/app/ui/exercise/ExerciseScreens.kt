package com.birthease.app.ui.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.birthease.app.core.TimeProvider
import com.birthease.app.data.analytics.AnalyticsTracker
import com.birthease.app.data.repository.FeatureAccessRepository
import com.birthease.app.data.repository.ProfileRepository
import com.birthease.app.data.seed.ExerciseSeedData
import com.birthease.app.domain.model.Exercise
import com.birthease.app.domain.model.IntervalSegment
import com.birthease.app.i18n.LocalStrings
import com.birthease.app.i18n.LocalizationRepository
import com.birthease.app.i18n.localized
import com.birthease.app.platform.GuidanceController
import com.birthease.app.platform.KeepScreenOn
import com.birthease.app.ui.components.BackTopBar
import com.birthease.app.ui.components.BulletList
import com.birthease.app.ui.components.ExerciseIllustration
import com.birthease.app.ui.components.PrimaryButton
import com.birthease.app.ui.components.SecondaryButton
import com.birthease.app.ui.components.SectionCard
import com.birthease.app.ui.components.formatClock
import com.birthease.app.ui.theme.Dimens
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

// ---------------------------------------------------------------- Detail

data class ExerciseDetailState(val exercise: Exercise, val unlocked: Boolean, val favorite: Boolean)

class ExerciseDetailViewModel(
    exerciseId: String,
    private val profiles: ProfileRepository,
    access: FeatureAccessRepository,
    localization: LocalizationRepository,
) : ViewModel() {
    private val exercise: Exercise = requireNotNull(ExerciseSeedData.byId(exerciseId)) { "Unknown exercise $exerciseId" }

    val state: StateFlow<ExerciseDetailState> =
        combine(access.access, profiles.profile, localization.strings) { a, p, strings ->
            ExerciseDetailState(exercise.localized(strings), a.canUse(exercise), exercise.id in p.favoriteExerciseIds)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            ExerciseDetailState(
                exercise.localized(localization.strings.value),
                unlocked = access.access.value.canUse(exercise),
                favorite = false,
            ),
        )

    fun toggleFavorite() = profiles.toggleFavorite(exercise.id)
}

@Composable
fun ExerciseDetailScreen(
    exerciseId: String,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onUnlock: () -> Unit,
    viewModel: ExerciseDetailViewModel = koinViewModel { parametersOf(exerciseId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val exercise = state.exercise
    val s = LocalStrings.current
    Scaffold(
        topBar = {
            BackTopBar(exercise.title, onBack) {
                IconButton(onClick = viewModel::toggleFavorite) {
                    Icon(
                        if (state.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (state.favorite) s.removeFavorite else s.addFavorite,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        bottomBar = {
            Column(Modifier.padding(Dimens.ScreenPadding)) {
                if (state.unlocked) {
                    PrimaryButton(s.startWithDuration(s.exerciseDuration(exercise.totalDurationSeconds)), onStart)
                } else {
                    PrimaryButton(s.unlockWithPlus, onUnlock)
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ExerciseIllustration(exercise.category, s.category(exercise.category))
            Text(exercise.summary, style = MaterialTheme.typography.bodyLarge)
            if (exercise.equipment.isNotEmpty() || exercise.requiresPartner) {
                Text(
                    s.youllNeed(
                        buildList {
                            addAll(exercise.equipment.map(s::equipment))
                            if (exercise.requiresPartner) add(s.aBirthPartner)
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SectionCard {
                Text(s.howToDoIt, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                BulletList(exercise.steps, numbered = true)
            }
            SectionCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                Text(s.whyItHelpsTitle, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(exercise.whyItHelps, style = MaterialTheme.typography.bodyLarge)
            }
            SectionCard {
                Text(s.safetyPrecautions, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                BulletList(exercise.precautions)
                Spacer(Modifier.height(10.dp))
                Text(
                    "${s.stopIfUnwell} ${s.emergencyNotice}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                s.suitableFor(exercise.stages.map(s::stage)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

// ---------------------------------------------------------------- Player

data class PlayerState(
    val exercise: Exercise,
    val round: Int = 1,
    val segmentIndex: Int = 0,
    val remainingSeconds: Int = exercise.intervals.first().durationSeconds,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val voiceAllowed: Boolean = false,
) {
    val segment: IntervalSegment get() = exercise.intervals[segmentIndex]
    val segmentProgress: Float get() = 1f - remainingSeconds / segment.durationSeconds.toFloat()
}

class ExercisePlayerViewModel(
    exerciseId: String,
    private val guidance: GuidanceController,
    private val analytics: AnalyticsTracker,
    private val time: TimeProvider,
    access: FeatureAccessRepository,
    localization: LocalizationRepository,
) : ViewModel() {
    private val baseExercise: Exercise = requireNotNull(ExerciseSeedData.byId(exerciseId)) { "Unknown exercise $exerciseId" }
    private var exercise: Exercise = baseExercise.localized(localization.strings.value)
    private val _state = MutableStateFlow(PlayerState(exercise, voiceAllowed = access.access.value.hasVoiceGuidance))
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    /** Defense in depth: a locked exercise opened via a deep link refuses to play. */
    val isAllowed: StateFlow<Boolean> = access.access.map { it.canUse(baseExercise) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, access.access.value.canUse(baseExercise))

    private var ticker: Job? = null

    init {
        viewModelScope.launch { guidance.prepare() }
        // Language switched mid-session: re-label the current segment and future cues.
        viewModelScope.launch {
            localization.strings.collect { strings ->
                exercise = baseExercise.localized(strings)
                _state.update { it.copy(exercise = exercise) }
            }
        }
    }

    fun toggle() = if (_state.value.isRunning) pause() else start()

    fun start() {
        if (_state.value.isFinished || !isAllowed.value) return
        val wasFresh = _state.value.let { it.round == 1 && it.segmentIndex == 0 && it.remainingSeconds == it.segment.durationSeconds }
        _state.update { it.copy(isRunning = true) }
        if (wasFresh) announceSegment()
        ticker?.cancel()
        ticker = viewModelScope.launch {
            // Wall-clock based so the countdown does not drift if frames are dropped.
            var nextTick = time.nowMillis() + 1_000
            while (isActive && _state.value.isRunning) {
                delay((nextTick - time.nowMillis()).coerceAtLeast(0))
                nextTick += 1_000
                tick()
            }
        }
    }

    fun pause() {
        ticker?.cancel()
        guidance.stop()
        _state.update { it.copy(isRunning = false) }
    }

    fun skipSegment() = advance()

    fun restart() {
        pause()
        _state.value = PlayerState(exercise, voiceAllowed = _state.value.voiceAllowed)
    }

    private fun tick() {
        val s = _state.value
        if (s.remainingSeconds > 1) {
            _state.update { it.copy(remainingSeconds = it.remainingSeconds - 1) }
        } else {
            advance()
        }
    }

    private fun advance() {
        val s = _state.value
        val lastSegment = s.segmentIndex == exercise.intervals.lastIndex
        val lastRound = s.round == exercise.rounds
        if (lastSegment && lastRound) {
            ticker?.cancel()
            _state.update { it.copy(isRunning = false, isFinished = true, remainingSeconds = 0) }
            guidance.complete()
            analytics.exerciseCompleted(exercise.id, exercise.totalDurationSeconds)
            return
        }
        val nextIndex = if (lastSegment) 0 else s.segmentIndex + 1
        val nextRound = if (lastSegment) s.round + 1 else s.round
        _state.update {
            it.copy(
                segmentIndex = nextIndex,
                round = nextRound,
                remainingSeconds = exercise.intervals[nextIndex].durationSeconds,
            )
        }
        if (_state.value.isRunning) announceSegment()
    }

    private fun announceSegment() {
        val s = _state.value
        guidance.segment(s.segment.haptic, s.segment.voiceCue, s.voiceAllowed)
    }

    override fun onCleared() {
        guidance.stop()
    }
}

@Composable
fun ExercisePlayerScreen(
    exerciseId: String,
    onClose: () -> Unit,
    viewModel: ExercisePlayerViewModel = koinViewModel { parametersOf(exerciseId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val allowed by viewModel.isAllowed.collectAsStateWithLifecycle()
    val s = LocalStrings.current
    KeepScreenOn()
    DisposableEffect(Unit) { onDispose { viewModel.pause() } }

    Scaffold(topBar = { BackTopBar(state.exercise.title, onClose) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(Dimens.ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!allowed) {
                Text(s.lockedExercise, style = MaterialTheme.typography.titleMedium)
                return@Column
            }
            Text(
                if (state.isFinished) s.wellDone else s.roundOf(state.round, state.exercise.rounds),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
            ExerciseIllustration(state.exercise.category, state.segment.label, height = 180.dp)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { if (state.isFinished) 1f else state.segmentProgress },
                        modifier = Modifier.size(180.dp),
                        strokeWidth = 10.dp,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    Text(formatClock(state.remainingSeconds.toLong()), style = MaterialTheme.typography.displaySmall)
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    if (state.isFinished) s.restAndNotice else state.segment.voiceCue,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
            if (state.isFinished) {
                PrimaryButton(s.done, onClose)
                SecondaryButton(s.doItAgain, viewModel::restart)
            } else {
                PrimaryButton(if (state.isRunning) s.pause else s.start, viewModel::toggle)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecondaryButton(s.restart, viewModel::restart, Modifier.weight(1f))
                    SecondaryButton(s.skip, viewModel::skipSegment, Modifier.weight(1f))
                }
            }
        }
    }
}
