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

data class PaywallState(
    val headline: String,
    val plans: List<SubscriptionPlan> = emptyList(),
    val selectedPackageId: String? = null,
    val isLoading: Boolean = true,
    val isPurchasing: Boolean = false,
    val message: String? = null,
    val unlocked: Boolean = false,
)

class PaywallViewModel(
    source: String,
    private val subscriptions: SubscriptionRepository,
    private val analytics: AnalyticsTracker,
    featureAccess: FeatureAccessRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(PaywallState(headline = featureAccess.flags.value.paywallHeadline))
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
                            message = if (plans.isEmpty()) "Plans are not available right now. Please try again later." else null,
                        )
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(isLoading = false, message = "Couldn't reach the store. Check your connection and try again.")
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
                    is PurchaseOutcome.Failed -> it.copy(isPurchasing = false, message = outcome.message)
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
                    RestoreOutcome.NothingToRestore -> it.copy(isPurchasing = false, message = "No previous purchases were found for this account.")
                    is RestoreOutcome.Failed -> it.copy(isPurchasing = false, message = outcome.message)
                }
            }
        }
    }
}

private val PlusFeatures = listOf(
    "Full Birth Ball, partner counter-pressure and trimester routines",
    "Wave Breathing and Down-Breathing for every stage of labor",
    "Voice-guided, eyes-closed sessions",
    "Unlimited contraction history and doctor export",
)

@Composable
fun PaywallScreen(
    source: String,
    onClose: () -> Unit,
    viewModel: PaywallViewModel = koinViewModel { parametersOf(source) },
    config: AppConfig = org.koin.compose.koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(state.unlocked) { if (state.unlocked) onClose() }

    Scaffold(topBar = { BackTopBar("BirthEase Plus", onClose) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(state.headline, style = MaterialTheme.typography.headlineMedium)
            Text(
                "The contraction timer, Up-Breathing and core exercises stay free, always.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PlusFeatures.forEach { feature ->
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
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                if (state.plans.isEmpty()) TextButton(onClick = viewModel::load) { Text("Try again") }
            }

            val selected = state.plans.firstOrNull { it.packageId == state.selectedPackageId }
            PrimaryButton(
                text = when {
                    state.isPurchasing -> "Please wait…"
                    selected?.hasIntroOffer == true && selected.period == PlanPeriod.YEARLY -> "Start 7-day free trial"
                    selected?.period == PlanPeriod.LIFETIME -> "Buy once, keep forever"
                    else -> "Continue"
                },
                onClick = viewModel::purchase,
                enabled = selected != null && !state.isPurchasing,
            )
            Text(
                renewalText(selected),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = viewModel::restore, enabled = !state.isPurchasing, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Restore Purchases")
                }
                TextButton(onClick = { runCatching { uriHandler.openUri(config.termsUrl) } }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Terms")
                }
                TextButton(onClick = { runCatching { uriHandler.openUri(config.privacyUrl) } }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Privacy")
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PlanCard(plan: SubscriptionPlan, selected: Boolean, onSelect: () -> Unit) {
    val label = when (plan.period) {
        PlanPeriod.MONTHLY -> "Monthly"
        PlanPeriod.YEARLY -> "Yearly"
        PlanPeriod.LIFETIME -> "Lifetime"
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
                    Text("7 days free, then ${plan.formattedPrice}/year", style = MaterialTheme.typography.bodyMedium)
                } else if (plan.period == PlanPeriod.LIFETIME) {
                    Text("One-time purchase", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(plan.formattedPrice, style = MaterialTheme.typography.titleMedium)
        }
    }
}

private fun renewalText(plan: SubscriptionPlan?): String = when (plan?.period) {
    PlanPeriod.MONTHLY -> "Renews monthly until cancelled. Cancel any time in your store account settings."
    PlanPeriod.YEARLY -> if (plan.hasIntroOffer) {
        "Free for 7 days, then billed yearly until cancelled. Cancel at least 24 hours before the trial ends to avoid being charged."
    } else {
        "Renews yearly until cancelled. Cancel any time in your store account settings."
    }
    PlanPeriod.LIFETIME -> "A single payment. No subscription."
    else -> ""
}
