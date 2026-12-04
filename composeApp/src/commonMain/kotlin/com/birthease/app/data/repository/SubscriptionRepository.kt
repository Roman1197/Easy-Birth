package com.birthease.app.data.repository

import com.birthease.app.core.AppConfig
import com.birthease.app.data.analytics.AnalyticsTracker
import com.revenuecat.purchases.kmp.LogLevel
import com.revenuecat.purchases.kmp.Purchases
import com.revenuecat.purchases.kmp.PurchasesConfiguration
import com.revenuecat.purchases.kmp.ktx.awaitCustomerInfo
import com.revenuecat.purchases.kmp.ktx.awaitLogIn
import com.revenuecat.purchases.kmp.ktx.awaitOfferings
import com.revenuecat.purchases.kmp.ktx.awaitPurchase
import com.revenuecat.purchases.kmp.ktx.awaitRestore
import com.revenuecat.purchases.kmp.models.CustomerInfo
import com.revenuecat.purchases.kmp.models.Offering
import com.revenuecat.purchases.kmp.models.Package
import com.revenuecat.purchases.kmp.models.PackageType
import com.revenuecat.purchases.kmp.models.PurchasesException
import com.revenuecat.purchases.kmp.models.PurchasesTransactionException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PlanPeriod { MONTHLY, YEARLY, LIFETIME, OTHER }

/** UI-ready view of a RevenueCat package. */
data class SubscriptionPlan(
    val packageId: String,
    val period: PlanPeriod,
    val title: String,
    val formattedPrice: String,
    /** True when the store reports a free trial / intro offer (the yearly 7-day trial). */
    val hasIntroOffer: Boolean,
)

data class SubscriptionState(
    val isPremium: Boolean = false,
    val activeProductId: String? = null,
    val willRenew: Boolean = false,
    /** True until the first CustomerInfo arrives, so the UI does not flash a paywall. */
    val isLoading: Boolean = true,
)

/** Outcomes carry no user-facing text; the UI shows localized messages. [detail] is for logs only. */
sealed interface PurchaseOutcome {
    data object Success : PurchaseOutcome
    data object Cancelled : PurchaseOutcome
    /** Billing not configured, or the selected plan is no longer offered. */
    data object Unavailable : PurchaseOutcome
    data class Failed(val detail: String) : PurchaseOutcome
}

sealed interface RestoreOutcome {
    data object Restored : RestoreOutcome
    data object NothingToRestore : RestoreOutcome
    data object Unavailable : RestoreOutcome
    data class Failed(val detail: String) : RestoreOutcome
}

/**
 * Wraps RevenueCat (`Purchases.sharedInstance`): Google Play Billing on Android and StoreKit 2 on iOS.
 * Premium = the "plus" entitlement is active. RevenueCat caches CustomerInfo on disk, so the
 * entitlement survives offline launches.
 */
interface SubscriptionRepository {
    val state: StateFlow<SubscriptionState>
    fun configure(appUserId: String?)
    suspend fun identify(appUserId: String)
    suspend fun refresh()
    suspend fun currentOffering(): Result<Offering?>
    suspend fun loadPlans(): Result<List<SubscriptionPlan>>
    suspend fun purchase(packageId: String): PurchaseOutcome
    suspend fun restore(): RestoreOutcome
}

class RevenueCatSubscriptionRepository(
    private val config: AppConfig,
    private val analytics: AnalyticsTracker,
) : SubscriptionRepository {

    private val _state = MutableStateFlow(SubscriptionState())
    override val state: StateFlow<SubscriptionState> = _state.asStateFlow()

    private var cachedOffering: Offering? = null

    override fun configure(appUserId: String?) {
        if (Purchases.isConfigured) return
        require(config.revenueCatApiKey.isNotBlank()) { "RevenueCat API key is missing. See the setup guide." }
        Purchases.logLevel = if (config.isDebug) LogLevel.DEBUG else LogLevel.WARN
        Purchases.configure(
            PurchasesConfiguration(config.revenueCatApiKey) {
                this.appUserId = appUserId
            },
        )
    }

    override suspend fun identify(appUserId: String) {
        if (!Purchases.isConfigured) return configure(appUserId)
        runSuspendCatching { Purchases.sharedInstance.awaitLogIn(appUserId) }
            .onSuccess { update(it.customerInfo) }
            .onFailure(analytics::recordNonFatal)
    }

    override suspend fun refresh() {
        if (!Purchases.isConfigured) {
            // Billing unavailable (e.g. missing key): treat as free rather than spinning forever.
            _state.value = _state.value.copy(isLoading = false)
            return
        }
        runSuspendCatching { Purchases.sharedInstance.awaitCustomerInfo() }
            .onSuccess(::update)
            .onFailure {
                _state.value = _state.value.copy(isLoading = false)
                analytics.recordNonFatal(it)
            }
    }

    override suspend fun currentOffering(): Result<Offering?> = runSuspendCatching {
        check(Purchases.isConfigured) { "Purchases are not configured" }
        Purchases.sharedInstance.awaitOfferings().current.also { cachedOffering = it }
    }

    override suspend fun loadPlans(): Result<List<SubscriptionPlan>> = currentOffering().map { offering ->
        offering?.availablePackages.orEmpty()
            .map { it.toPlan() }
            .sortedBy { it.period.ordinal }
    }

    override suspend fun purchase(packageId: String): PurchaseOutcome {
        if (!Purchases.isConfigured) return PurchaseOutcome.Unavailable
        val pkg = findPackage(packageId) ?: return PurchaseOutcome.Unavailable
        return try {
            val result = Purchases.sharedInstance.awaitPurchase(pkg)
            update(result.customerInfo)
            analytics.purchaseCompleted(pkg.storeProduct.id)
            PurchaseOutcome.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: PurchasesTransactionException) {
            if (e.userCancelled) PurchaseOutcome.Cancelled else PurchaseOutcome.Failed(e.error.message)
        } catch (e: PurchasesException) {
            PurchaseOutcome.Failed(e.error.message)
        }
    }

    override suspend fun restore(): RestoreOutcome = if (!Purchases.isConfigured) {
        RestoreOutcome.Unavailable
    } else try {
        val info = Purchases.sharedInstance.awaitRestore()
        update(info)
        if (info.isPremium()) RestoreOutcome.Restored else RestoreOutcome.NothingToRestore
    } catch (e: CancellationException) {
        throw e
    } catch (e: PurchasesException) {
        RestoreOutcome.Failed(e.error.message)
    }

    private suspend fun findPackage(packageId: String): Package? {
        val offering = cachedOffering ?: currentOffering().getOrNull()
        return offering?.availablePackages?.firstOrNull { it.identifier == packageId }
    }

    private fun update(info: CustomerInfo) {
        val entitlement = info.entitlements.active[ENTITLEMENT_ID]
        _state.value = SubscriptionState(
            isPremium = entitlement != null,
            activeProductId = entitlement?.productIdentifier,
            willRenew = entitlement?.willRenew ?: false,
            isLoading = false,
        )
    }

    private fun CustomerInfo.isPremium(): Boolean = entitlements.active.containsKey(ENTITLEMENT_ID)

    private fun Package.toPlan() = SubscriptionPlan(
        packageId = identifier,
        period = when (packageType) {
            PackageType.MONTHLY -> PlanPeriod.MONTHLY
            PackageType.ANNUAL -> PlanPeriod.YEARLY
            PackageType.LIFETIME -> PlanPeriod.LIFETIME
            else -> PlanPeriod.OTHER
        },
        title = storeProduct.title,
        formattedPrice = storeProduct.price.formatted,
        hasIntroOffer = storeProduct.introductoryDiscount != null ||
            storeProduct.subscriptionOptions?.freeTrial != null,
    )

    companion object {
        /** Must match the entitlement identifier in the RevenueCat dashboard. */
        const val ENTITLEMENT_ID: String = "plus"
    }
}
