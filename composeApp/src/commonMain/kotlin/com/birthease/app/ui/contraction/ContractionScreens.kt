package com.birthease.app.ui.contraction

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.birthease.app.core.TimeProvider
import com.birthease.app.data.analytics.AnalyticsTracker
import com.birthease.app.data.repository.ContractionRepository
import com.birthease.app.data.repository.ContractionRepositoryImpl
import com.birthease.app.data.repository.FeatureAccessRepository
import com.birthease.app.domain.contraction.ContractionAnalyzer
import com.birthease.app.domain.contraction.ContractionStats
import com.birthease.app.domain.contraction.ContractionTiming
import com.birthease.app.domain.contraction.LaborPatternRule
import com.birthease.app.domain.contraction.LaborPatternStatus
import com.birthease.app.domain.model.ContractionRecord
import com.birthease.app.domain.model.HapticCue
import com.birthease.app.platform.GuidanceController
import com.birthease.app.platform.KeepScreenOn
import com.birthease.app.platform.ShareService
import com.birthease.app.ui.components.BackTopBar
import com.birthease.app.ui.components.PrimaryButton
import com.birthease.app.ui.components.SectionCard
import com.birthease.app.ui.components.formatClock
import com.birthease.app.ui.theme.BirthEaseColors
import com.birthease.app.ui.theme.Dimens
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant
import org.koin.compose.viewmodel.koinViewModel

fun formatTimeOfDay(epochMillis: Long): String {
    val t = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}"
}

fun formatDate(epochMillis: Long): String {
    val t = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${t.date} ${formatTimeOfDay(epochMillis)}"
}

// ---------------------------------------------------------------- Timer

data class TimerState(
    val active: ContractionRecord? = null,
    val elapsedSeconds: Long = 0,
    val sessionTimings: List<ContractionTiming> = emptyList(),
    val stats: ContractionStats = ContractionStats(0, null, null),
    val pattern: LaborPatternStatus = LaborPatternStatus.NotEnoughData,
    val secondsSinceLastStart: Long? = null,
    val isPremium: Boolean = false,
)

class ContractionTimerViewModel(
    private val repository: ContractionRepository,
    private val guidance: GuidanceController,
    private val share: ShareService,
    private val analytics: AnalyticsTracker,
    private val time: TimeProvider,
    access: FeatureAccessRepository,
) : ViewModel() {

    private val rule = LaborPatternRule.FIVE_ONE_ONE
    private var matchLogged = false

    /** Re-evaluates once per second so the running clock and 5-1-1 staleness stay current. */
    private val clock = flow {
        while (true) {
            emit(time.nowMillis())
            delay(1_000)
        }
    }

    val state: StateFlow<TimerState> = combine(
        repository.activeContraction,
        repository.currentSession,
        clock,
        access.access,
    ) { active, session, now, accessState ->
        val pattern = ContractionAnalyzer.evaluate(session, now, rule)
        if (pattern is LaborPatternStatus.Matched && !matchLogged) {
            matchLogged = true
            analytics.laborPatternMatched(rule.name)
        }
        TimerState(
            active = active,
            elapsedSeconds = active?.let { (now - it.startedAtEpochMillis) / 1000 } ?: 0,
            sessionTimings = ContractionAnalyzer.timings(session).reversed(),
            stats = ContractionAnalyzer.stats(session),
            pattern = pattern,
            secondsSinceLastStart = session.maxOfOrNull { it.startedAtEpochMillis }?.let { (now - it) / 1000 },
            isPremium = accessState.isPremium,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimerState())

    fun toggle() {
        viewModelScope.launch {
            val record = repository.toggle()
            guidance.tap(if (record.isInProgress) HapticCue.INHALE_RISE else HapticCue.EXHALE_FALL)
            analytics.contractionTimerUsed()
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { repository.delete(id) }
    }

    /** Sharing the current labor session is always free; it is what the midwife needs right now. */
    fun shareCurrentSession() {
        val records = state.value.sessionTimings.map { it.record }
        share.shareText("Contraction log", ContractionAnalyzer.formatLog(records, ::formatTimeOfDay))
    }
}

@Composable
fun ContractionTimerScreen(
    onOpenHistory: () -> Unit,
    onBreathe: () -> Unit,
    viewModel: ContractionTimerViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    KeepScreenOn()
    val running = state.active != null
    val buttonColor by animateColorAsState(
        if (running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
        animationSpec = tween(900),
        label = "contraction-button",
    )
    var pendingDelete by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Wave Tracker", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = viewModel::shareCurrentSession, enabled = state.sessionTimings.isNotEmpty()) {
                    Icon(Icons.Filled.Share, contentDescription = "Share contraction log")
                }
            }
        }

        item { PatternBanner(state.pattern) }

        item {
            Button(
                onClick = viewModel::toggle,
                modifier = Modifier
                    .size(240.dp)
                    .semantics { contentDescription = if (running) "Stop contraction" else "Start contraction" },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (running) "Stop" else "Start",
                        style = MaterialTheme.typography.displaySmall,
                    )
                    Text("contraction", style = MaterialTheme.typography.titleMedium)
                    if (running) {
                        Spacer(Modifier.height(8.dp))
                        Text(formatClock(state.elapsedSeconds), style = MaterialTheme.typography.headlineMedium)
                    }
                }
            }
        }

        item {
            Text(
                when {
                    running -> "Breathe slowly. Tap stop when the wave fades."
                    state.secondsSinceLastStart != null -> "Last one started ${formatClock(state.secondsSinceLastStart!!)} ago"
                    else -> "Tap start when a contraction begins."
                },
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Avg duration", state.stats.averageDurationMillis?.let(ContractionAnalyzer::formatDuration) ?: "—", Modifier.weight(1f))
                StatTile("Avg frequency", state.stats.averageIntervalMillis?.let(ContractionAnalyzer::formatDuration) ?: "—", Modifier.weight(1f))
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onBreathe, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) { Text("Breathe with me") }
                TextButton(onClick = onOpenHistory, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) { Text("Full history") }
            }
        }

        if (state.sessionTimings.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text("Start", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    Text("Duration", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    Text("Frequency", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    Spacer(Modifier.size(48.dp))
                }
            }
            items(state.sessionTimings, key = { it.record.id }) { timing ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(formatTimeOfDay(timing.record.startedAtEpochMillis), modifier = Modifier.weight(1f))
                    Text(ContractionAnalyzer.formatDuration(timing.durationMillis), modifier = Modifier.weight(1f))
                    Text(timing.intervalMillis?.let(ContractionAnalyzer::formatDuration) ?: "—", modifier = Modifier.weight(1f))
                    IconButton(onClick = { pendingDelete = timing.record.id }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete this contraction", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    pendingDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete this contraction?") },
            text = { Text("Use this if you tapped by mistake.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(id)
                    pendingDelete = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Keep") } },
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    SectionCard(modifier) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun PatternBanner(status: LaborPatternStatus) {
    when (status) {
        is LaborPatternStatus.Matched -> SectionCard(containerColor = BirthEaseColors.Attention.copy(alpha = 0.22f)) {
            Text(ContractionAnalyzer.matchedMessage(status.rule), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Follow your provider's instructions—they may want you to call sooner or later. " +
                    "Call right away if your water breaks, you're bleeding, or your baby moves less.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        is LaborPatternStatus.Building -> SectionCard(containerColor = BirthEaseColors.Calm.copy(alpha = 0.18f)) {
            Text("Contractions are close and regular", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(progress = { status.progress }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Text(
                "Sustained for ${status.sustainedMillis / 60_000} of 60 minutes.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        else -> Unit
    }
}

// ---------------------------------------------------------------- History

data class SessionGroup(val sessionId: String, val startedAt: Long, val records: List<ContractionRecord>)

data class HistoryState(
    val isPremium: Boolean = false,
    val sessions: List<SessionGroup> = emptyList(),
)

class ContractionHistoryViewModel(
    private val repository: ContractionRepository,
    private val share: ShareService,
    private val time: TimeProvider,
    access: FeatureAccessRepository,
) : ViewModel() {

    val state: StateFlow<HistoryState> = access.access.flatMapLatest { a ->
        val since = if (a.hasUnlimitedHistory) null else time.nowMillis() - ContractionRepositoryImpl.FREE_HISTORY_WINDOW_MILLIS
        repository.observeHistory(since).map { records ->
            HistoryState(
                isPremium = a.isPremium,
                sessions = records.groupBy { it.sessionId }
                    .map { (id, rs) -> SessionGroup(id, rs.minOf { it.startedAtEpochMillis }, rs.sortedBy { it.startedAtEpochMillis }) }
                    .sortedByDescending { it.startedAt },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryState())

    fun export(session: SessionGroup) {
        share.shareText(
            "Contraction log ${formatDate(session.startedAt)}",
            ContractionAnalyzer.formatLog(session.records) { formatDate(it) },
        )
    }

    fun exportAll() {
        val text = state.value.sessions.joinToString("\n\n") { s ->
            "Session starting ${formatDate(s.startedAt)}\n" + ContractionAnalyzer.formatLog(s.records, ::formatTimeOfDay)
        }
        share.shareText("BirthEase contraction history", text)
    }
}

@Composable
fun ContractionHistoryScreen(
    onBack: () -> Unit,
    onUnlock: () -> Unit,
    viewModel: ContractionHistoryViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            BackTopBar("Contraction history", onBack) {
                if (state.isPremium && state.sessions.isNotEmpty()) {
                    IconButton(onClick = viewModel::exportAll) { Icon(Icons.Filled.Share, contentDescription = "Export all") }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.CardSpacing),
        ) {
            if (!state.isPremium) {
                item {
                    SectionCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                        Text("Showing the last 24 hours", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Everything you log is kept. BirthEase Plus shows your full history and the doctor export.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton("See BirthEase Plus", onUnlock)
                    }
                }
            }
            if (state.sessions.isEmpty()) {
                item { Text("No contractions logged yet.", style = MaterialTheme.typography.bodyLarge) }
            }
            items(state.sessions, key = { it.sessionId }) { session ->
                val stats = ContractionAnalyzer.stats(session.records, lastN = session.records.size)
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(formatDate(session.startedAt), style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${session.records.size} contractions · avg " +
                                    (stats.averageDurationMillis?.let(ContractionAnalyzer::formatDuration) ?: "—") +
                                    " every " + (stats.averageIntervalMillis?.let(ContractionAnalyzer::formatDuration) ?: "—"),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        IconButton(onClick = { viewModel.export(session) }) {
                            Icon(Icons.Filled.Share, contentDescription = "Share this session", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
