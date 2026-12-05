package com.mermela.nearby.data.subscription

import android.app.Activity
import com.mermela.nearby.core.crash.CrashReporter
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.remote.dto.nearby.PremiumVerifyRequest
import com.mermela.nearby.domain.model.SubscriptionConstants
import com.mermela.nearby.domain.model.SubscriptionPlan
import com.mermela.nearby.domain.model.SubscriptionStatus
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.Package
import com.revenuecat.purchases.PackageType
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesError
import com.revenuecat.purchases.getOfferingsWith
import com.revenuecat.purchases.interfaces.PurchaseCallback
import com.revenuecat.purchases.models.StoreTransaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SubscriptionManager @Inject constructor(
    private val nearbyApiService: NearbyApiService,
    private val crashReporter: CrashReporter
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _subscriptionStatus = MutableStateFlow(SubscriptionStatus())
    val subscriptionStatus: StateFlow<SubscriptionStatus> = _subscriptionStatus.asStateFlow()

    private val _availablePackages = MutableStateFlow<List<Package>>(emptyList())
    val availablePackages: StateFlow<List<Package>> = _availablePackages.asStateFlow()

    private val _premiumStatusChanged = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
    val premiumStatusChanged: SharedFlow<Boolean> = _premiumStatusChanged.asSharedFlow()

    fun refreshSubscriptionStatus() {
        _subscriptionStatus.value = _subscriptionStatus.value.copy(isLoading = true)
        
        Purchases.sharedInstance.getCustomerInfo(
            callback = object : com.revenuecat.purchases.interfaces.ReceiveCustomerInfoCallback {
                override fun onReceived(customerInfo: CustomerInfo) {
                    updateStatusFromCustomerInfo(customerInfo)
                }

                override fun onError(error: PurchasesError) {
                    Timber.e("Error fetching customer info: ${error.message}")
                    crashReporter.recordHandledException(
                        throwable = IllegalStateException(error.message),
                        source = "SubscriptionManager.refreshSubscriptionStatus"
                    )
                    _subscriptionStatus.value = _subscriptionStatus.value.copy(isLoading = false)
                }
            }
        )
    }

    fun fetchOfferings() {
        Purchases.sharedInstance.getOfferingsWith(
            onError = { error ->
                Timber.e("Error fetching offerings: ${error.message}")
                crashReporter.recordHandledException(
                    throwable = IllegalStateException(error.message),
                    source = "SubscriptionManager.fetchOfferings"
                )
            },
            onSuccess = { offerings ->
                val currentOffering = offerings.current
                if (currentOffering != null) {
                    _availablePackages.value = currentOffering.availablePackages
                    Timber.d("Fetched ${currentOffering.availablePackages.size} packages")
                    currentOffering.availablePackages.forEach { pkg ->
                        Timber.d("Package: ${pkg.identifier} - ${pkg.product.price}")
                    }
                } else {
                    Timber.w("No current offering found")
                }
            }
        )
    }

    fun getWeeklyPackage(): Package? {
        return _availablePackages.value.firstOrNull { it.packageType == PackageType.WEEKLY }
    }

    fun getYearlyPackage(): Package? {
        return _availablePackages.value.firstOrNull { it.packageType == PackageType.ANNUAL }
    }

    fun purchase(
        activity: Activity,
        pkg: Package,
        onSuccess: (CustomerInfo) -> Unit,
        onError: (PurchasesError, Boolean) -> Unit
    ) {
        Purchases.sharedInstance.purchase(
            purchaseParams = com.revenuecat.purchases.PurchaseParams.Builder(activity, pkg).build(),
            callback = object : PurchaseCallback {
                override fun onCompleted(storeTransaction: StoreTransaction, customerInfo: CustomerInfo) {
                    updateStatusFromCustomerInfo(customerInfo)
                    onSuccess(customerInfo)
                    Timber.d("Purchase successful: ${storeTransaction.productIds}")
                }

                override fun onError(error: PurchasesError, userCancelled: Boolean) {
                    if (userCancelled) {
                        Timber.d("User cancelled purchase")
                    } else {
                        Timber.e("Purchase error: ${error.message}")
                        crashReporter.recordHandledException(
                            throwable = IllegalStateException(error.message),
                            source = "SubscriptionManager.purchase",
                            extras = mapOf("package_id" to pkg.identifier)
                        )
                    }
                    onError(error, userCancelled)
                }
            }
        )
    }

    fun restorePurchases(
        onSuccess: (CustomerInfo) -> Unit,
        onError: (PurchasesError) -> Unit
    ) {
        Purchases.sharedInstance.restorePurchases(
            callback = object : com.revenuecat.purchases.interfaces.ReceiveCustomerInfoCallback {
                override fun onReceived(customerInfo: CustomerInfo) {
                    updateStatusFromCustomerInfo(customerInfo)
                    onSuccess(customerInfo)
                    Timber.d("Restore successful")
                }

                override fun onError(error: PurchasesError) {
                    Timber.e("Restore error: ${error.message}")
                    crashReporter.recordHandledException(
                        throwable = IllegalStateException(error.message),
                        source = "SubscriptionManager.restorePurchases"
                    )
                    onError(error)
                }
            }
        )
    }

    fun isProUser(): Boolean =
        !SubscriptionConstants.SUBSCRIPTIONS_ENABLED || _subscriptionStatus.value.isProUser

    private fun updateStatusFromCustomerInfo(customerInfo: CustomerInfo) {
        val entitlement = customerInfo.entitlements[SubscriptionConstants.ENTITLEMENT_PRO]
        val isActive = entitlement?.isActive == true
        val wasProUser = _subscriptionStatus.value.isProUser

        val activePlan = when {
            !isActive -> null
            entitlement?.productIdentifier?.contains("yearly", ignoreCase = true) == true -> SubscriptionPlan.YEARLY
            entitlement?.productIdentifier?.contains("weekly", ignoreCase = true) == true -> SubscriptionPlan.WEEKLY
            else -> SubscriptionPlan.WEEKLY
        }

        _subscriptionStatus.value = SubscriptionStatus(
            isProUser = isActive,
            activeSubscription = activePlan,
            expirationDate = entitlement?.expirationDate?.toString(),
            isLoading = false
        )

        Timber.d("Subscription status updated: isPro=$isActive, plan=$activePlan")

        // Emit premium status change event if status changed
        if (wasProUser != isActive) {
            _premiumStatusChanged.tryEmit(isActive)
            Timber.d("Premium status changed: $wasProUser -> $isActive")
        }

        // Sync premium status to server
        syncPremiumStatusToServer(isActive)
    }

    private fun syncPremiumStatusToServer(isPremium: Boolean) {
        scope.launch {
            try {
                val response = nearbyApiService.verifyPremiumStatus(
                    PremiumVerifyRequest(isPremium = isPremium)
                )
                if (response.success) {
                    Timber.d("Premium status synced to server: isPremium=$isPremium")
                } else {
                    Timber.w("Failed to sync premium status: ${response.error?.userFacing}")
                    crashReporter.recordHandledException(
                        throwable = IllegalStateException(response.error?.userFacing ?: "Premium verification failed"),
                        source = "SubscriptionManager.syncPremiumStatusToServer",
                        extras = mapOf("is_premium" to isPremium.toString())
                    )
                }
            } catch (e: Exception) {
                Timber.w(e, "Failed to sync premium status to server")
                crashReporter.recordHandledException(
                    throwable = e,
                    source = "SubscriptionManager.syncPremiumStatusToServer",
                    extras = mapOf("is_premium" to isPremium.toString())
                )
            }
        }
    }
}
