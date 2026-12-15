package com.birthease.app.platform

import androidx.compose.runtime.Composable
import com.birthease.app.data.repository.ProfileRepository
import com.birthease.app.i18n.LocalizationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** Text shown in the reminder, already in the user's language. */
data class ReminderContent(val title: String, val body: String, val channelName: String)

/**
 * One repeating daily local notification.
 * Android: WorkManager periodic work. iOS: UNCalendarNotificationTrigger.
 */
interface ReminderScheduler {
    fun scheduleDaily(hour: Int, minute: Int, content: ReminderContent)
    fun cancel()
}

/**
 * Returns a function that asks for notification permission (Android 13+ runtime permission,
 * iOS authorization) and reports whether it was granted.
 */
@Composable
expect fun rememberNotificationPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit

/**
 * Keeps the scheduled reminder in step with the saved preference and the current language:
 * turning the reminder off, changing its time, or switching language all reschedule it.
 */
class ReminderCoordinator(
    private val profiles: ProfileRepository,
    private val localization: LocalizationRepository,
    private val scheduler: ReminderScheduler,
) {
    private data class Plan(val enabled: Boolean, val hour: Int, val minute: Int, val content: ReminderContent)

    fun start(scope: CoroutineScope) {
        scope.launch {
            combine(profiles.profile, localization.strings) { profile, strings ->
                val prefs = profile.notifications
                Plan(
                    enabled = profile.onboardingCompleted && prefs.dailyRoutineReminder,
                    hour = prefs.reminderHour,
                    minute = prefs.reminderMinute,
                    content = ReminderContent(strings.reminderTitle, strings.reminderBody, strings.reminderChannelName),
                )
            }
                .distinctUntilChanged()
                .collect { plan ->
                    runCatching {
                        if (plan.enabled) scheduler.scheduleDaily(plan.hour, plan.minute, plan.content) else scheduler.cancel()
                    }
                }
        }
    }
}
