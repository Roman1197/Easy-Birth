package com.birthease.app.ui.paywall

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.birthease.app.core.AppConfig
import com.birthease.app.data.analytics.AnalyticsTracker
import com.birthease.app.data.repository.FeatureAccessRepository
import com.birthease.app.data.repository.PlanPeriod
import com.birthease.app.data.repository.PurchaseOutcome
import com.birthease.app.data.repository.RestoreOutcome
import com.birthease.app.data.repository.SubscriptionPlan
import com.birthease.app.data.repository.SubscriptionRepository
import com.birthease.app.i18n.AppLanguage
import com.birthease.app.i18n.LocalStrings
import com.birthease.app.i18n.Strings
import com.birthease.app.ui.components.BackTopBar
import com.birthease.app.ui.components.PrimaryButton
import com.birthease.app.ui.theme.Dimens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

enum class PaywallMessage { PLANS_UNAVAILABLE, STORE_UNREACHABLE, PURCHASES_UNAVAILABLE, PURCHASE_FAILED, NOTHING_TO_RESTORE }

data class PaywallState(
    /** Remote Config headline (A/B test copy). Only used for English; other languages use their own default. */
    val remoteHeadline: String,
    val plans: List<SubscriptionPlan> = emptyList(),
    val selectedPackageId: String? = null,
    val isLoading: Boolean = true,
    val isPurchasing: Boolean = false,
    val message: PaywallMessage? = null,
    val unlocked: Boolean = false,
)

class PaywallViewModel(
    source: String,
    private val subscriptions: SubscriptionRepository,
    private val analytics: AnalyticsTracker,
    featureAccess: FeatureAccessRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(PaywallState(remoteHeadline = featureAccess.flags.value.paywallHeadline))
    val state: StateFlow<PaywallState> = _state.asStateFlow()

    init {
        analytics.paywallViewed(source, featureAccess.flags.value.paywallVariant)
        load()
    }

    fun load() {
        _state.update { it.copy(isLoading = true, message = null) }
        viewModelScope.launch {
            subscriptions.loadPlans()
                .onSuccess { plans ->
                    _state.update {
                        it.copy(
                            plans = plans,
                            selectedPackageId = (plans.firstOrNull { p -> p.period == PlanPeriod.YEARLY } ?: plans.firstOrNull())?.packageId,
                            isLoading = false,
                            message = if (plans.isEmpty()) PaywallMessage.PLANS_UNAVAILABLE else null,
                        )
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(isLoading = false, message = PaywallMessage.STORE_UNREACHABLE)
                    }
                }
        }
    }

    fun select(packageId: String) = _state.update { it.copy(selectedPackageId = packageId) }

    fun purchase() {
        val id = _state.value.selectedPackageId ?: return
        _state.update { it.copy(isPurchasing = true, message = null) }
        viewModelScope.launch {
            val outcome = subscriptions.purchase(id)
            _state.update {
                when (outcome) {
                    PurchaseOutcome.Success -> it.copy(isPurchasing = false, unlocked = true)
                    PurchaseOutcome.Cancelled -> it.copy(isPurchasing = false)
                    PurchaseOutcome.Unavailable -> it.copy(isPurchasing = false, message = PaywallMessage.PURCHASES_UNAVAILABLE)
                    is PurchaseOutcome.Failed -> it.copy(isPurchasing = false, message = PaywallMessage.PURCHASE_FAILED)
                }
            }
        }
    }

    fun restore() {
        _state.update { it.copy(isPurchasing = true, message = null) }
        viewModelScope.launch {
            val outcome = subscriptions.restore()
            _state.update {
                when (outcome) {
                    RestoreOutcome.Restored -> it.copy(isPurchasing = false, unlocked = true)
                    RestoreOutcome.NothingToRestore -> it.copy(isPurchasing = false, message = PaywallMessage.NOTHING_TO_RESTORE)
                    RestoreOutcome.Unavailable -> it.copy(isPurchasing = false, message = PaywallMessage.PURCHASES_UNAVAILABLE)
                    is RestoreOutcome.Failed -> it.copy(isPurchasing = false, message = PaywallMessage.STORE_UNREACHABLE)
                }
            }
        }
    }
}

@Composable
fun PaywallScreen(
    source: String,
    onClose: () -> Unit,
    viewModel: PaywallViewModel = koinViewModel { parametersOf(source) },
    config: AppConfig = org.koin.compose.koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val s = LocalStrings.current
    LaunchedEffect(state.unlocked) { if (state.unlocked) onClose() }

    Scaffold(topBar = { BackTopBar(s.plusName, onClose) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                if (s.language == AppLanguage.ENGLISH) state.remoteHeadline else s.defaultPaywallHeadline,
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                s.alwaysFree,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            s.plusFeatures.forEach { feature ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.padding(6.dp))
                    Text(feature, style = MaterialTheme.typography.bodyLarge)
                }
            }

            if (state.isLoading) {
                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(24.dp))
            }

            state.plans.forEach { plan ->
                PlanCard(plan, selected = plan.packageId == state.selectedPackageId) { viewModel.select(plan.packageId) }
            }

            state.message?.let {
                val text = when (it) {
                    PaywallMessage.PLANS_UNAVAILABLE -> s.plansUnavailable
                    PaywallMessage.STORE_UNREACHABLE -> s.storeUnreachable
                    PaywallMessage.PURCHASES_UNAVAILABLE -> s.purchasesUnavailable
                    PaywallMessage.PURCHASE_FAILED -> s.purchaseFailed
                    PaywallMessage.NOTHING_TO_RESTORE -> s.noPurchasesForAccount
                }
                Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                if (state.plans.isEmpty()) TextButton(onClick = viewModel::load) { Text(s.tryAgain) }
            }

            val selected = state.plans.firstOrNull { it.packageId == state.selectedPackageId }
            PrimaryButton(
                text = when {
                    state.isPurchasing -> s.pleaseWait
                    selected?.hasIntroOffer == true && selected.period == PlanPeriod.YEARLY -> s.startTrial
                    selected?.period == PlanPeriod.LIFETIME -> s.buyOnce
                    else -> s.continueLabel
                },
                onClick = viewModel::purchase,
                enabled = selected != null && !state.isPurchasing,
            )
            Text(
                renewalText(selected, s),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = viewModel::restore, enabled = !state.isPurchasing, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(s.restorePurchases)
                }
                TextButton(onClick = { runCatching { uriHandler.openUri(config.termsUrl) } }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(s.termsShort)
                }
                TextButton(onClick = { runCatching { uriHandler.openUri(config.privacyUrl) } }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(s.privacyShort)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PlanCard(plan: SubscriptionPlan, selected: Boolean, onSelect: () -> Unit) {
    val s = LocalStrings.current
    val label = when (plan.period) {
        PlanPeriod.MONTHLY -> s.monthly
        PlanPeriod.YEARLY -> s.yearly
        PlanPeriod.LIFETIME -> s.lifetime
        PlanPeriod.OTHER -> plan.title
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(Modifier.padding(16.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = null)
            Spacer(Modifier.padding(6.dp))
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                if (plan.hasIntroOffer && plan.period == PlanPeriod.YEARLY) {
                    Text(s.trialThenYearly(plan.formattedPrice), style = MaterialTheme.typography.bodyMedium)
                } else if (plan.period == PlanPeriod.LIFETIME) {
                    Text(s.oneTimePurchase, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(plan.formattedPrice, style = MaterialTheme.typography.titleMedium)
        }
    }
}

private fun renewalText(plan: SubscriptionPlan?, s: Strings): String = when (plan?.period) {
    PlanPeriod.MONTHLY -> s.renewsMonthly
    PlanPeriod.YEARLY -> if (plan.hasIntroOffer) s.renewsYearlyAfterTrial else s.renewsYearly
    PlanPeriod.LIFETIME -> s.lifetimeNote
    else -> ""
}
