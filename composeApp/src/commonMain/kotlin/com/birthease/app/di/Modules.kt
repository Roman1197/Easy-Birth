package com.birthease.app.di

import com.birthease.app.core.AppConfig
import com.birthease.app.core.AppJson
import com.birthease.app.core.IdGenerator
import com.birthease.app.core.SystemTimeProvider
import com.birthease.app.core.TimeProvider
import com.birthease.app.core.UuidGenerator
import com.birthease.app.data.analytics.AnalyticsTracker
import com.birthease.app.data.analytics.FirebaseAnalyticsTracker
import com.birthease.app.data.local.BirthEaseDatabase
import com.birthease.app.data.local.buildDatabase
import com.birthease.app.data.repository.AuthRepository
import com.birthease.app.data.repository.ContractionRepository
import com.birthease.app.data.repository.ContractionRepositoryImpl
import com.birthease.app.data.repository.FeatureAccessRepository
import com.birthease.app.data.repository.FirebaseAuthRepository
import com.birthease.app.data.repository.ProfileRepository
import com.birthease.app.data.repository.RevenueCatSubscriptionRepository
import com.birthease.app.data.repository.SubscriptionRepository
import com.birthease.app.data.repository.SyncRepository
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.analytics.analytics
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.crashlytics.crashlytics
import dev.gitlive.firebase.firestore.firestore
import dev.gitlive.firebase.remoteconfig.remoteConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import com.birthease.app.platform.GuidanceController
import com.birthease.app.platform.ReminderCoordinator
import com.birthease.app.i18n.LocalizationRepository
import com.birthease.app.platform.GuidanceSettings
import com.birthease.app.ui.breathing.BreathingViewModel
import com.birthease.app.ui.contraction.ContractionHistoryViewModel
import com.birthease.app.ui.contraction.ContractionTimerViewModel
import com.birthease.app.ui.exercise.ExerciseDetailViewModel
import com.birthease.app.ui.exercise.ExercisePlayerViewModel
import com.birthease.app.ui.home.HomeViewModel
import com.birthease.app.ui.library.LibraryViewModel
import com.birthease.app.ui.onboarding.OnboardingViewModel
import com.birthease.app.ui.paywall.PaywallViewModel
import com.birthease.app.ui.settings.SettingsViewModel
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

/** Platform bindings: Room builder and key-value Settings (see androidMain / iosMain). */
expect fun platformModule(): Module

fun dataModule(config: AppConfig): Module = module {
    single { config }
    single<CoroutineScope> { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single<TimeProvider> { SystemTimeProvider() }
    single<IdGenerator> { UuidGenerator() }
    single { AppJson }

    // Firebase singletons (GitLive SDK)
    single { Firebase.auth }
    single { Firebase.firestore }
    single { Firebase.analytics }
    single { Firebase.crashlytics }
    single { Firebase.remoteConfig }

    // Local persistence
    single<BirthEaseDatabase> { buildDatabase(get()) }
    single { get<BirthEaseDatabase>().contractionDao() }

    // Repositories
    single<AnalyticsTracker> { FirebaseAnalyticsTracker(get(), get()) }
    single<AuthRepository> { FirebaseAuthRepository(get(), get()) }
    single { ProfileRepository(get(), get(), get()) }
    single<ContractionRepository> { ContractionRepositoryImpl(get(), get(), get()) }
    single<SubscriptionRepository> { RevenueCatSubscriptionRepository(get(), get()) }
    single { FeatureAccessRepository(get(), get(), get(), get()) }
    single { SyncRepository(get(), get(), get(), get(), get(), get(), get()) }
    single { AppInitializer(get(), get(), get(), get(), get(), get(), get()) }
    single { ReminderCoordinator(get(), get(), get()) }

    // Guidance (platform engines come from platformModule)
    single { GuidanceSettings(get()) }
    single { GuidanceController(get(), get(), get(), get(), get()) }
    single { LocalizationRepository(get()) }
}

fun viewModelModule(): Module = module {
    viewModel { OnboardingViewModel(get(), get(), get()) }
    viewModel { HomeViewModel(get(), get(), get(), get()) }
    viewModel { LibraryViewModel(get(), get(), get()) }
    viewModel { params -> ExerciseDetailViewModel(params.get(), get(), get(), get()) }
    viewModel { params -> ExercisePlayerViewModel(params.get(), get(), get(), get(), get(), get()) }
    viewModel { params -> BreathingViewModel(params.get(), get(), get(), get(), get()) }
    viewModel { ContractionTimerViewModel(get(), get(), get(), get(), get(), get(), get()) }
    viewModel { ContractionHistoryViewModel(get(), get(), get(), get(), get()) }
    viewModel { params -> PaywallViewModel(params.get(), get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get(), get(), get(), get(), get()) }
}

/**
 * Starts the background pieces in an order that never blocks the UI:
 * offline data is usable immediately; auth, billing, flags and sync catch up when online.
 */
class AppInitializer(
    private val reminders: ReminderCoordinator,
    private val scope: CoroutineScope,
    private val auth: AuthRepository,
    private val subscriptions: SubscriptionRepository,
    private val featureAccess: FeatureAccessRepository,
    private val sync: SyncRepository,
    private val analytics: AnalyticsTracker,
) {
    private var started = false

    fun start() {
        if (started) return
        started = true

        sync.start(scope)
        reminders.start(scope)
        scope.launch { featureAccess.refresh() }
        scope.launch {
            val user = auth.ensureSignedIn().onFailure(analytics::recordNonFatal).getOrNull()
            runCatching { subscriptions.configure(user?.uid) }.onFailure(analytics::recordNonFatal)
            subscriptions.refresh()
            // Keep RevenueCat and analytics aligned with the Firebase uid (account link/switch).
            auth.currentUser
                .filterNotNull()
                .map { it.uid }
                .distinctUntilChanged()
                .collect { uid ->
                    analytics.setUserId(uid)
                    if (uid != user?.uid) subscriptions.identify(uid)
                }
        }
    }
}

/** Single entry point for both platforms. Android passes androidContext via [platformDeclaration]. */
fun initKoin(config: AppConfig, platformDeclaration: KoinAppDeclaration = {}): KoinApplication =
    startKoin {
        platformDeclaration()
        modules(dataModule(config), viewModelModule(), platformModule())
    }.also { it.koin.get<AppInitializer>().start() }
