package com.birthease.app.ui.breathing

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.birthease.app.data.analytics.AnalyticsTracker
import com.birthease.app.data.repository.AccessState
import com.birthease.app.data.repository.FeatureAccessRepository
import com.birthease.app.data.seed.BreathingSeedData
import com.birthease.app.domain.model.BreathPhase
import com.birthease.app.domain.model.BreathingPattern
import com.birthease.app.domain.model.BreathingTechnique
import com.birthease.app.i18n.LocalStrings
import com.birthease.app.i18n.LocalizationRepository
import com.birthease.app.i18n.Strings
import com.birthease.app.i18n.localized
import com.birthease.app.platform.GuidanceController
import com.birthease.app.platform.KeepScreenOn
import com.birthease.app.ui.components.PremiumBadge
import com.birthease.app.ui.components.PrimaryButton
import com.birthease.app.ui.components.SectionCard
import com.birthease.app.ui.components.BulletList
import com.birthease.app.ui.theme.Dimens
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

data class BreathingSession(
    val pattern: BreathingPattern,
    val isRunning: Boolean = false,
    val cycle: Int = 0,
    val phaseIndex: Int = -1,
    val eyesClosed: Boolean = false,
    val completedCycles: Int = 0,
) {
    val phase: BreathPhase? get() = pattern.phases.getOrNull(phaseIndex)
    /** Wave Breathing restarts per contraction; the others run continuously until stopped. */
    val isPerContraction: Boolean get() = pattern.technique == BreathingTechnique.WAVE_BREATHING
}

data class BreathingUiState(
    val session: BreathingSession,
    val patterns: List<Pair<BreathingPattern, Boolean>>,
    val unlocked: Boolean,
)

class BreathingViewModel(
    initialPatternId: String,
    private val guidance: GuidanceController,
    private val analytics: AnalyticsTracker,
    private val access: FeatureAccessRepository,
    private val localization: LocalizationRepository,
) : ViewModel() {

    private val session = MutableStateFlow(
        BreathingSession(BreathingSeedData.byId(initialPatternId) ?: BreathingSeedData.upBreathing),
    )

    val state: StateFlow<BreathingUiState> =
        combine(session, access.access, localization.strings) { s, a, strings -> uiState(s, a, strings) }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                uiState(session.value, access.access.value, localization.strings.value),
            )

    private var loop: Job? = null

    init {
        viewModelScope.launch { guidance.prepare() }
    }

    /** Session keeps the seed pattern (stable ids); text is localized for display only. */
    private fun uiState(s: BreathingSession, a: AccessState, strings: Strings) = BreathingUiState(
        session = s.copy(pattern = s.pattern.localized(strings)),
        patterns = BreathingSeedData.all.map { it.localized(strings) to a.canUse(it) },
        unlocked = a.canUse(s.pattern),
    )

    fun selectPattern(pattern: BreathingPattern) {
        stop()
        val seed = BreathingSeedData.byId(pattern.id) ?: return
        session.update { BreathingSession(seed, eyesClosed = it.eyesClosed) }
    }

    fun setEyesClosed(enabled: Boolean) = session.update { it.copy(eyesClosed = enabled) }

    fun toggle() = if (session.value.isRunning) stop() else start()

    fun start() {
        val a = access.access.value
        val pattern = session.value.pattern
        if (!a.canUse(pattern)) return
        loop?.cancel()
        session.update { it.copy(isRunning = true, cycle = 0, phaseIndex = -1) }
        loop = viewModelScope.launch {
            val totalCycles = if (session.value.isPerContraction) 1 else Int.MAX_VALUE
            var cycle = 0
            while (cycle < totalCycles) {
                pattern.phases.forEachIndexed { index, phase ->
                    session.update { it.copy(cycle = cycle, phaseIndex = index) }
                    // Look up the cue at speak time so a language switch applies on the next phase.
                    val cue = pattern.localized(localization.strings.value).phases[index].cue
                    guidance.breathPhase(phase.type, phase.haptic, cue, voiceAllowed = a.hasVoiceGuidance)
                    delay(phase.durationMillis)
                }
                cycle++
                session.update { it.copy(completedCycles = it.completedCycles + 1) }
            }
            finish()
        }
    }

    fun stop() {
        loop?.cancel()
        guidance.stop()
        val s = session.value
        if (s.isRunning && s.completedCycles > 0) analytics.breathingCompleted(s.pattern.id, s.completedCycles)
        session.update { it.copy(isRunning = false, phaseIndex = -1, completedCycles = 0) }
    }

    private fun finish() {
        guidance.complete()
        analytics.breathingCompleted(session.value.pattern.id, session.value.completedCycles)
        session.update { it.copy(isRunning = false, phaseIndex = -1, completedCycles = 0) }
    }

    override fun onCleared() {
        loop?.cancel()
        guidance.stop()
    }
}

@Composable
fun BreathingScreen(
    patternId: String,
    onUnlock: () -> Unit,
    viewModel: BreathingViewModel = koinViewModel { parametersOf(patternId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val session = state.session
    val s = LocalStrings.current
    if (session.isRunning) KeepScreenOn()
    DisposableEffect(Unit) { onDispose { viewModel.stop() } }

    val eyesClosedActive = session.eyesClosed && session.isRunning
    val background by animateColorAsState(
        if (eyesClosedActive) Color.Black else MaterialTheme.colorScheme.background,
        animationSpec = tween(800),
        label = "bg",
    )

    Column(
        Modifier.fillMaxSize().background(background).safeDrawingPadding().padding(Dimens.ScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!eyesClosedActive) {
            Text(s.breathingTitle, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.patterns.forEach { (pattern, unlocked) ->
                    FilterChip(
                        selected = pattern.id == session.pattern.id,
                        onClick = { viewModel.selectPattern(pattern) },
                        label = { Text(if (unlocked) pattern.title else s.lockedPatternChip(pattern.title)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(session.pattern.subtitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            BreathingCircle(session, dimmed = eyesClosedActive)
            Text(
                text = session.phase?.cue ?: if (state.unlocked) s.tapStartWhenReady else "",
                style = MaterialTheme.typography.titleLarge,
                color = if (eyesClosedActive) Color(0xFF8A8278) else MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 48.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }

        if (!state.unlocked) {
            SectionCard {
                PremiumBadge()
                Spacer(Modifier.height(6.dp))
                Text(session.pattern.description, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(s.unlockAllBreathing, onUnlock)
            return@Column
        }

        if (!session.isRunning) {
            SectionCard {
                Text(session.pattern.description, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                BulletList(session.pattern.safetyNotes)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.eyesClosedTitle, style = MaterialTheme.typography.titleMedium)
                    Text(s.eyesClosedBody, style = MaterialTheme.typography.bodyMedium)
                }
                Switch(checked = session.eyesClosed, onCheckedChange = viewModel::setEyesClosed)
            }
            Spacer(Modifier.height(12.dp))
        }

        if (eyesClosedActive) {
            TextButton(onClick = viewModel::stop, modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)) {
                Text(s.tapToStop, color = Color(0xFF8A8278), style = MaterialTheme.typography.titleMedium)
            }
        } else {
            PrimaryButton(
                text = when {
                    session.isRunning -> s.stop
                    session.isPerContraction -> s.startWave
                    else -> s.start
                },
                onClick = viewModel::toggle,
            )
        }
    }
}

/** Expanding/contracting circle. Each phase animates to its target scale over its exact duration. */
@Composable
private fun BreathingCircle(session: BreathingSession, dimmed: Boolean) {
    val phase = session.phase
    val scale by animateFloatAsState(
        targetValue = phase?.targetScale ?: 0.45f,
        animationSpec = tween(
            durationMillis = (phase?.durationMillis ?: 600L).toInt(),
            easing = FastOutSlowInEasing,
        ),
        label = "breath-scale",
    )
    val inner = if (dimmed) Color(0xFF3A3F3A) else MaterialTheme.colorScheme.secondary
    val glow = if (dimmed) Color(0xFF2A2D2A) else MaterialTheme.colorScheme.primary
    val ring = if (dimmed) Color(0xFF2A2D2A) else MaterialTheme.colorScheme.outline

    Canvas(Modifier.fillMaxWidth(0.9f).aspectRatio(1f)) {
        val center = Offset(size.width / 2, size.height / 2)
        val maxRadius = size.minDimension / 2
        // Guide ring shows the full-breath size.
        drawCircle(color = ring, radius = maxRadius * 0.98f, center = center, style = Stroke(width = 2.dp.toPx()))
        // Soft glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glow.copy(alpha = 0.35f), Color.Transparent),
                center = center,
                radius = maxRadius * scale * 1.15f,
            ),
            radius = maxRadius * scale * 1.15f,
            center = center,
        )
        // Breathing body
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(inner.copy(alpha = 0.85f), inner.copy(alpha = 0.45f)),
                center = center,
                radius = maxRadius * scale,
            ),
            radius = maxRadius * scale,
            center = center,
        )
    }
}
