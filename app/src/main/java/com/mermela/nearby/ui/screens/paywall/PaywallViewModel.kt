package com.mermela.nearby.ui.screens.paywall

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mermela.nearby.R
import com.mermela.nearby.data.subscription.SubscriptionManager
import com.mermela.nearby.domain.model.SubscriptionStatus
import com.revenuecat.purchases.Package
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import javax.inject.Inject

data class PaywallUiState(
    val isLoading: Boolean = true,
    val isPurchasing: Boolean = false,
    // 0 = weekly (free-trial plan, default), 1 = yearly (best value)
    val selectedPlanIndex: Int = 0,
    val weeklyPackage: Package? = null,
    val yearlyPackage: Package? = null,
    val subscriptionStatus: SubscriptionStatus = SubscriptionStatus(),
    val errorMessage: String? = null,
    val purchaseSuccess: Boolean = false
)

@HiltViewModel
class PaywallViewModel @Inject constructor(
    application: Application,
    private val subscriptionManager: SubscriptionManager
) : AndroidViewModel(application) {

    private val ctx get() = getApplication<Application>()

    private val _uiState = MutableStateFlow(PaywallUiState())
    val uiState: StateFlow<PaywallUiState> = _uiState.asStateFlow()

    init {
        loadOfferings()
        observeSubscriptionStatus()
    }

    private fun loadOfferings() {
        _uiState.value = _uiState.value.copy(isLoading = true)
        subscriptionManager.fetchOfferings()

        // Observe packages after fetch
        val packages = subscriptionManager.availablePackages.value
        if (packages.isNotEmpty()) {
            updatePackages(packages)
        }
    }

    private fun observeSubscriptionStatus() {
        subscriptionManager.refreshSubscriptionStatus()
    }

    fun refreshPackages() {
        val packages = subscriptionManager.availablePackages.value
        if (packages.isNotEmpty()) {
            updatePackages(packages)
        } else {
            // Retry fetching
            subscriptionManager.fetchOfferings()
        }
    }

    private fun updatePackages(packages: List<Package>) {
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            weeklyPackage = subscriptionManager.getWeeklyPackage(),
            yearlyPackage = subscriptionManager.getYearlyPackage()
        )
    }

    fun selectPlan(index: Int) {
        _uiState.value = _uiState.value.copy(selectedPlanIndex = index)
    }

    fun purchase(activity: Activity) {
        val state = _uiState.value
        val selectedPackage = if (state.selectedPlanIndex == 0) state.weeklyPackage else state.yearlyPackage

        if (selectedPackage == null) {
            _uiState.value = state.copy(errorMessage = ctx.getString(R.string.paywall_error_package_not_found))
            return
        }

        _uiState.value = state.copy(isPurchasing = true, errorMessage = null)

        subscriptionManager.purchase(
            activity = activity,
            pkg = selectedPackage,
            onSuccess = { customerInfo ->
                _uiState.value = _uiState.value.copy(
                    isPurchasing = false,
                    purchaseSuccess = true
                )
                Timber.d("Purchase completed successfully")
            },
            onError = { error, userCancelled ->
                _uiState.value = _uiState.value.copy(
                    isPurchasing = false,
                    errorMessage = if (userCancelled) null else ctx.getString(R.string.paywall_error_purchase, error.message ?: "")
                )
            }
        )
    }

    fun restorePurchases() {
        _uiState.value = _uiState.value.copy(isPurchasing = true, errorMessage = null)

        subscriptionManager.restorePurchases(
            onSuccess = { customerInfo ->
                val isPro = subscriptionManager.isProUser()
                _uiState.value = _uiState.value.copy(
                    isPurchasing = false,
                    purchaseSuccess = isPro,
                    errorMessage = if (!isPro) ctx.getString(R.string.paywall_error_no_subscription) else null
                )
            },
            onError = { error ->
                _uiState.value = _uiState.value.copy(
                    isPurchasing = false,
                    errorMessage = ctx.getString(R.string.paywall_error_restore, error.message ?: "")
                )
            }
        )
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}
