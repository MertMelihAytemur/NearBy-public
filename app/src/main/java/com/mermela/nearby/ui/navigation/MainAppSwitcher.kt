import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.compose.rememberNavController
import com.mermela.nearby.data.remote.AppDialogManager
import com.mermela.nearby.data.subscription.PaywallTrigger
import com.mermela.nearby.data.subscription.SubscriptionManager
import com.mermela.nearby.ui.components.GlobalDialogHost
import com.mermela.nearby.ui.navigation.NearByNavGraph
import com.mermela.nearby.ui.navigation.Route

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun MainAppSwitcher(
    subscriptionManager: SubscriptionManager,
    appDialogManager: AppDialogManager,
    paywallTrigger: PaywallTrigger,
    notificationDeepLink: String? = null,
    onNotificationDeepLinkConsumed: () -> Unit = {}
) {
    val discoverNavController = rememberNavController()

    // Open the paywall from anywhere when the server gates a premium action.
    LaunchedEffect(Unit) {
        paywallTrigger.events.collect {
            val current = discoverNavController.currentDestination?.route
            if (current == null || !current.contains("Paywall")) {
                discoverNavController.navigate(Route.Paywall())
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.White
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            NearByNavGraph(
                navController = discoverNavController,
                subscriptionManager = subscriptionManager,
                notificationDeepLink = notificationDeepLink,
                onNotificationDeepLinkConsumed = onNotificationDeepLinkConsumed
            )

            GlobalDialogHost(appDialogManager = appDialogManager)

            com.mermela.nearby.core.dialog.ui.AppDialogConfigHost()
        }
    }
}

private tailrec fun android.content.Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
