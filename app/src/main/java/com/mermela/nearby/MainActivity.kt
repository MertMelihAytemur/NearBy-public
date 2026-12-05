package com.mermela.nearby

import MainAppSwitcher
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.firebase.messaging.FirebaseMessaging
import com.mermela.nearby.core.analytics.AnalyticsEvent
import com.mermela.nearby.core.analytics.AnalyticsEvents
import com.mermela.nearby.core.analytics.AnalyticsManager
import com.mermela.nearby.core.analytics.AnalyticsParams
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.remote.dto.nearby.RegisterFcmTokenRequest
import com.mermela.nearby.core.language.LanguagePreferences
import com.mermela.nearby.core.language.normalizedAppLanguageCode
import com.mermela.nearby.core.language.resolvedAppCountryCode
import com.mermela.nearby.data.ads.RewardedAdManager
import com.mermela.nearby.data.remote.AppDialogManager
import com.mermela.nearby.data.subscription.EntitlementRepository
import com.mermela.nearby.data.subscription.SubscriptionManager
import com.mermela.nearby.ui.theme.NearByTheme
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import androidx.core.content.edit

/**
 * Main Activity - Single activity architecture.
 * Hosts the navigation graph and handles edge-to-edge display.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguagePreferences.applyLocale(newBase))
    }

    @Inject
    lateinit var subscriptionManager: SubscriptionManager

    @Inject
    lateinit var entitlementRepository: EntitlementRepository

    @Inject
    lateinit var apiService: NearbyApiService

    @Inject
    lateinit var rewardedAdManager: RewardedAdManager

    @Inject
    lateinit var appDialogManager: AppDialogManager

    @Inject
    lateinit var paywallTrigger: com.mermela.nearby.data.subscription.PaywallTrigger

    @Inject
    lateinit var analyticsManager: AnalyticsManager

    private val sharedUrlState = mutableStateOf<String?>(null)
    private val notificationDeepLinkState = mutableStateOf<String?>(null)

    override fun onResume() {
        super.onResume()
        // Central auto-restore: lightweight RevenueCat refresh (recovers Play
        // entitlements after reinstall / transfer) + re-pull server entitlements.
        subscriptionManager.refreshSubscriptionStatus()
        lifecycleScope.launch { entitlementRepository.refresh() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Install splash screen before calling super.onCreate
        installSplashScreen()
        
        super.onCreate(savedInstanceState)
        
        // Enable edge-to-edge display
        enableEdgeToEdge()

        val language = normalizedAppLanguageCode(LanguagePreferences.getAppLanguage(this))
        analyticsManager.setUserProperty(AnalyticsParams.APP_LANGUAGE, language)
        analyticsManager.setUserProperty(AnalyticsParams.COUNTRY, resolvedAppCountryCode(language))
        analyticsManager.logEvent(
            AnalyticsEvent(
                name = AnalyticsEvents.APP_OPEN,
                parameters = mapOf(
                    AnalyticsParams.APP_LANGUAGE to language,
                    AnalyticsParams.COUNTRY to resolvedAppCountryCode(language)
                )
            )
        )

        // Refresh subscription status & fetch offerings on launch
        subscriptionManager.refreshSubscriptionStatus()
        subscriptionManager.fetchOfferings()
        lifecycleScope.launch { entitlementRepository.refresh() }
        // When premium flips (purchase/restore/transfer), re-pull entitlements.
        lifecycleScope.launch {
            subscriptionManager.premiumStatusChanged.collect { entitlementRepository.refresh() }
        }

        // Sync FCM token with server
        syncFcmToken()

        // Extract shared URL from intent (e.g. Instagram/TikTok share)
        sharedUrlState.value = extractSharedUrl(intent)
        notificationDeepLinkState.value = extractNotificationDeepLink(intent)
        
        setContent {
            NearByTheme(dynamicColor = false) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainAppSwitcher(
                        subscriptionManager = subscriptionManager,
                        appDialogManager = appDialogManager,
                        paywallTrigger = paywallTrigger,
                        notificationDeepLink = notificationDeepLinkState.value,
                        onNotificationDeepLinkConsumed = {
                            notificationDeepLinkState.value = null
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Update shared URL state when app receives new intent while already running
        sharedUrlState.value = extractSharedUrl(intent)
        notificationDeepLinkState.value = extractNotificationDeepLink(intent)
    }

    private fun extractSharedUrl(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        if (intent.type != "text/plain") return null
        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return null
        // Extract URL from shared text (may contain extra text around the URL)
        val urlRegex = Regex("https?://\\S+")
        return urlRegex.find(text)?.value
    }

    private fun extractNotificationDeepLink(intent: Intent?): String? {
        val directData = intent?.dataString?.takeIf { it.startsWith("nearby://") }
        if (directData != null) {
            Timber.i("[deeplink] from intent data: %s", directData)
            return directData
        }
        val extra = intent?.getStringExtra("notification_deep_link")
            ?.takeIf { it.startsWith("nearby://") }
        if (extra != null) Timber.i("[deeplink] from extra: %s", extra)
        else Timber.d("[deeplink] none on intent action=%s data=%s", intent?.action, intent?.dataString)
        return extra
    }

    private fun syncFcmToken() {
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                Timber.w(task.exception, "FCM token fetch failed")
                return@addOnCompleteListener
            }
            val token = task.result
            Timber.d("FCM token: ${token.take(20)}...")

            // Store locally
            getSharedPreferences("fcm_prefs", MODE_PRIVATE)
                .edit {
                    putString("fcm_token", token)
                }

            // Register with server
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    apiService.registerFcmToken(
                        RegisterFcmTokenRequest(
                            token = token,
                            deviceName = "${Build.MANUFACTURER} ${Build.MODEL}",
                            platform = "android"
                        )
                    )
                    Timber.d("FCM token registered with server")
                } catch (e: Exception) {
                    Timber.e(e, "Failed to register FCM token")
                }
            }
        }
    }
}
