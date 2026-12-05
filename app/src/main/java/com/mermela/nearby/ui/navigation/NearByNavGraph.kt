package com.mermela.nearby.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import com.mermela.nearby.data.ClientEvent
import com.mermela.nearby.data.roam.RoamPrefs
import com.mermela.nearby.core.notifications.AssistantNotificationBanner
import com.mermela.nearby.core.notifications.rememberAssistantNotificationStore
import com.mermela.nearby.ui.screens.home.AssistantSurface
import com.mermela.nearby.ui.screens.home.AssistantViewModel
import com.mermela.nearby.ui.screens.profile.AssistantProfileScreen
import com.mermela.nearby.ui.screens.profile.AssistantSettingsScreen
import com.mermela.nearby.data.subscription.SubscriptionManager
import com.mermela.nearby.ui.components.BottomBarUiController
import com.mermela.nearby.ui.components.LocalBottomBarUiController
import com.mermela.nearby.ui.components.LocalShellBottomPadding
import com.mermela.nearby.ui.components.NearByBottomBar
import com.mermela.nearby.ui.components.nearByBottomNavItems
import com.mermela.nearby.ui.components.webview.WebViewScreen
import com.mermela.nearby.ui.screens.auth.LoginScreen
import com.mermela.nearby.ui.screens.auth.LoginWallSheet
import com.mermela.nearby.ui.screens.discover.DiscoverModesScreen
import com.mermela.nearby.ui.screens.favorites.AssistantPlaceListScreen
import com.mermela.nearby.ui.screens.favorites.CollectionType
import com.mermela.nearby.ui.screens.feedback.FeedbackScreen
import com.mermela.nearby.ui.screens.home.MapPickerViewModel
import com.mermela.nearby.ui.screens.home.components.MapPickerScreen
import com.mermela.nearby.ui.screens.onboarding.OnboardingScreen
import com.mermela.nearby.ui.screens.paywall.PaywallScreen
import com.mermela.nearby.ui.screens.photogallery.PhotoGalleryScreen
import com.mermela.nearby.ui.screens.placedetail.PlaceDetailScreen
import com.mermela.nearby.ui.screens.profile.components.LanguageSelectionScreen
import com.mermela.nearby.ui.screens.recommendations.RecommendationDetailScreen
import com.mermela.nearby.ui.screens.recommendations.RecommendationsListScreen
import com.mermela.nearby.ui.screens.roam.RoamHistoryMapScreen
import com.mermela.nearby.ui.screens.roam.RoamIntroScreen
import com.mermela.nearby.ui.screens.roam.RoamLiveScreen
import com.mermela.nearby.ui.screens.roam.RoamPreparationScreen
import com.mermela.nearby.ui.screens.roam.RoamResultScreen
import com.mermela.nearby.ui.screens.roam.RoamSessionDetailScreen
import com.mermela.nearby.ui.screens.roam.RoamSessionsListScreen
import com.mermela.nearby.ui.screens.roam.RoamSetupScreen
import com.mermela.nearby.ui.screens.splash.SplashScreen
import com.mermela.nearby.ui.screens.travel.AssistantDiscoveryDetailScreen
import com.mermela.nearby.ui.screens.travel.AssistantTripDetailScreen
import com.mermela.nearby.ui.screens.travel.TravelLibraryScreen
import com.mermela.nearby.ui.theme.AssistantTheme
import timber.log.Timber


/**
 * Main navigation graph for NearBy app.
 */
@Composable
fun NearByNavGraph(
    navController: NavHostController,
    subscriptionManager: SubscriptionManager,
    notificationDeepLink: String? = null,
    onNotificationDeepLinkConsumed: () -> Unit = {}
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isBottomNavVisible = currentDestination?.hierarchy?.any { dest ->
        nearByBottomNavItems.any { item ->
            dest.hasRoute(item.route::class)
        }
    } == true

    val isTabDestination: (NavDestination) -> Boolean = { dest ->
        dest.hierarchy.any { d -> nearByBottomNavItems.any { d.hasRoute(it.route::class) } }
    }
    val isEntryDestination: (NavDestination) -> Boolean = { dest ->
        dest.hierarchy.any { d ->
            d.hasRoute(Route.Splash::class) ||
                    d.hasRoute(Route.Login::class) ||
                    d.hasRoute(Route.Onboarding::class)
        }
    }
    val skipNavAnimation: (NavDestination, NavDestination) -> Boolean = { from, to ->
        val onboardingToLogin = from.hasRoute(Route.Onboarding::class) &&
                to.hasRoute(Route.Login::class)
        if (onboardingToLogin) {
            false
        } else {
            (isTabDestination(from) && isTabDestination(to)) ||
                    isEntryDestination(from) || isEntryDestination(to)
        }
    }

    val sharedAssistantViewModel: AssistantViewModel = hiltViewModel()

    // Show the paywall once per session for non-subscribers, once they're
    // inside the app (on a bottom-nav tab). rememberSaveable survives config
    // changes but resets on a fresh launch → exactly once per session.
    val subStatusForPaywall by subscriptionManager.subscriptionStatus.collectAsState()
    var sessionPaywallShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(
        isBottomNavVisible,
        subStatusForPaywall.isLoading,
        subStatusForPaywall.isProUser,
    ) {
        if (!sessionPaywallShown &&
            isBottomNavVisible &&
            !subStatusForPaywall.isLoading &&
            !subStatusForPaywall.isProUser
        ) {
            sessionPaywallShown = true
            navController.navigate(Route.Paywall())
        }
    }

    // Session ended server-side (refresh token rejected) → route to login with a
    // fully cleared back stack so Back exits the app instead of re-entering it.
    val sessionGate: SessionGateViewModel = hiltViewModel()
    LaunchedEffect(Unit) {
        sessionGate.expired.collect {
            val dest = navController.currentDestination
            if (dest == null || !isEntryDestination(dest)) {
                navController.navigate(Route.Login) {
                    popUpTo(Route.Splash) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    // Guest soft-wall: a guest tried a persistent action → offer sign-in.
    val guestWallContext = LocalContext.current
    var guestWallAction by remember {
        mutableStateOf<com.mermela.nearby.core.auth.GuestWallAction?>(null)
    }
    LaunchedEffect(Unit) {
        sessionGate.guestWallRequested.collect { guestWallAction = it }
    }
    guestWallAction?.let { action ->
        LoginWallSheet(
            action = action,
            onSignedIn = {
                guestWallAction = null
                com.mermela.nearby.core.util.restartApp(guestWallContext)
            },
            onDismiss = { guestWallAction = null },
        )
    }

    val assistantRecommendationScheme = "nearby://assistant/recommendation"
    val roamSessionScheme = "nearby://assistant/roam/session"
    val tripScheme = "nearby://assistant/trip"

    LaunchedEffect(notificationDeepLink, currentDestination) {
        val link = notificationDeepLink ?: return@LaunchedEffect
        if (!link.startsWith(tripScheme)) return@LaunchedEffect
        if (currentDestination == null) return@LaunchedEffect
        if (currentDestination.hasRoute(Route.Splash::class) ||
            currentDestination.hasRoute(Route.Login::class) ||
            currentDestination.hasRoute(Route.Onboarding::class)
        ) {
            return@LaunchedEffect
        }
        val tid = link.toUri().getQueryParameter("tid")
        if (tid.isNullOrBlank()) {
            onNotificationDeepLinkConsumed()
            return@LaunchedEffect
        }
        navController.navigate(Route.AssistantTripDetail(tid))
        onNotificationDeepLinkConsumed()
    }

    val notificationStore =
        rememberAssistantNotificationStore()
    LaunchedEffect(notificationDeepLink, currentDestination) {
        val link = notificationDeepLink ?: return@LaunchedEffect
        if (!link.startsWith(assistantRecommendationScheme)) return@LaunchedEffect
        if (currentDestination == null) return@LaunchedEffect

        // Wait until past the pre-auth screens.
        if (currentDestination.hasRoute(Route.Splash::class) ||
            currentDestination.hasRoute(Route.Login::class) ||
            currentDestination.hasRoute(Route.Onboarding::class)
        ) {
            // Stay parked — the splash/login flow will navigate to
            // AssistantRoute on success and re-trigger this effect
            // (key includes currentDestination).
            return@LaunchedEffect
        }

        val nid = link.toUri().getQueryParameter("nid")
        if (nid.isNullOrBlank()) {
            onNotificationDeepLinkConsumed()
            return@LaunchedEffect
        }

        // Ensure we're on the Assistant route — if user was on Profil
        // or any other tab when the notification was tapped, hop over.
        val onAssistant = currentDestination.hasRoute(
            AssistantRoute::class
        )
        if (!onAssistant) {
            navController.navigate(AssistantRoute) {
                popUpTo(AssistantRoute) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        notificationStore.requestExpand()
        notificationStore.fireClientEvent(
            ClientEvent(
                type = "notification_tap",
                notificationId = nid,
            )
        )
        onNotificationDeepLinkConsumed()
    }
    LaunchedEffect(notificationDeepLink, currentDestination) {
        val link = notificationDeepLink ?: return@LaunchedEffect
        Timber.d("[roam-deeplink] link=%s dest=%s", link, currentDestination?.route)
        if (!link.startsWith(roamSessionScheme)) return@LaunchedEffect
        if (currentDestination == null) {
            Timber.d("[roam-deeplink] destination null — waiting")
            return@LaunchedEffect
        }
        if (currentDestination.hasRoute(Route.Splash::class) ||
            currentDestination.hasRoute(Route.Login::class) ||
            currentDestination.hasRoute(Route.Onboarding::class)
        ) {
            Timber.d("[roam-deeplink] parked on pre-auth screen, waiting")
            return@LaunchedEffect
        }
        val sid = link.toUri().getQueryParameter("sid")
        if (sid.isNullOrBlank()) {
            Timber.w("[roam-deeplink] sid blank — consuming and dropping")
            onNotificationDeepLinkConsumed()
            return@LaunchedEffect
        }
        Timber.i("[roam-deeplink] navigating to RoamSessionDetail sid=%s", sid)
        navController.navigate(Route.RoamSessionDetail(sid))
        onNotificationDeepLinkConsumed()
    }
    val bottomBarController = remember { BottomBarUiController() }

    Scaffold(
        modifier = Modifier.fillMaxSize().animateContentSize(),
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            // Bar slides/fades down in step with the horizontal screen
            // push so it reads as part of the outgoing screen rather than
            // popping out; the Scaffold animates the content inset with it
            // (no padding jump).
            val shouldShowBar = isBottomNavVisible && !bottomBarController.hidden
            AnimatedVisibility(
                visible = shouldShowBar,
                enter = slideInVertically(animationSpec = tween(300)) { it } + fadeIn(tween(300)),
                exit = slideOutVertically(animationSpec = tween(300)) { it } + fadeOut(tween(300)),
            ) {
                NearByBottomBar(navController = navController)
            }
        },
        containerColor = Color(0xFFF7F7F7)
    ) { paddingValues ->
        CompositionLocalProvider(
            LocalShellBottomPadding provides paddingValues.calculateBottomPadding(),
            LocalBottomBarUiController provides bottomBarController,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                var hasMountedAssistant by rememberSaveable { mutableStateOf(false) }
                if (isBottomNavVisible) {
                    SideEffect { hasMountedAssistant = true }
                }

                val onAssistantRoute = currentDestination?.hierarchy?.any {
                    it.hasRoute(AssistantRoute::class)
                } == true

                if (hasMountedAssistant) {
                    AssistantTheme {
                        AssistantSurface(
                            viewModel = sharedAssistantViewModel,
                            onNavigateToMapPicker = { lat, lng ->
                                navController.navigate(
                                    Route.MapPicker(
                                        initialLatitude = lat,
                                        initialLongitude = lng,
                                    )
                                )
                            },
                            onNavigateToPlaceDetail = { placeId ->
                                navController.navigate(Route.PlaceDetail(placeId))
                            },
                            onNavigateToTripDetail = { tripId ->
                                navController.navigate(Route.AssistantTripDetail(tripId))
                            },
                            isOnAssistantRoute = onAssistantRoute,
                        )
                    }
                }

                // Opaque, input-absorbing layer over the persistent assistant surface while any other route is on top — stops transparency bleed-through and stray touches reaching it.
                if (hasMountedAssistant && !onAssistantRoute) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White)
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitPointerEvent().changes.forEach { it.consume() }
                                    }
                                }
                            },
                    )
                }

                NavHost(
                    navController = navController,
                    startDestination = Route.Splash,
                    enterTransition = {
                        if (skipNavAnimation(initialState.destination, targetState.destination)) {
                            EnterTransition.None
                        } else {
                            slideInHorizontally(animationSpec = tween(300)) { it } + fadeIn(
                                tween(
                                    300
                                )
                            )
                        }
                    },
                    exitTransition = {
                        if (skipNavAnimation(initialState.destination, targetState.destination)) {
                            ExitTransition.None
                        } else {
                            slideOutHorizontally(animationSpec = tween(300)) { -it / 4 } + fadeOut(
                                tween(300)
                            )
                        }
                    },
                    popEnterTransition = {
                        if (skipNavAnimation(initialState.destination, targetState.destination)) {
                            EnterTransition.None
                        } else {
                            slideInHorizontally(animationSpec = tween(300)) { -it / 4 } + fadeIn(
                                tween(300)
                            )
                        }
                    },
                    popExitTransition = {
                        if (skipNavAnimation(initialState.destination, targetState.destination)) {
                            ExitTransition.None
                        } else {
                            slideOutHorizontally(animationSpec = tween(300)) { it } + fadeOut(
                                tween(
                                    300
                                )
                            )
                        }
                    },
                ) {
                    assistantDestination(
                        sharedAssistantViewModel = sharedAssistantViewModel,
                    )

                    composable<Route.TravelLibrary> {
                        TravelLibraryScreen(
                            onOpenTrip = { tripId ->
                                navController.navigate(Route.AssistantTripDetail(tripId))
                            },
                            onOpenDiscovery = { discoveryId ->
                                navController.navigate(Route.AssistantDiscoveryDetail(discoveryId))
                            },
                            onStart = {
                                notificationStore.requestExpand()
                                navController.navigate(AssistantRoute) {
                                    popUpTo(AssistantRoute) {
                                        saveState = true
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onCreateTrip = {
                                notificationStore.requestExpand()
                                navController.navigate(AssistantRoute) {
                                    popUpTo(AssistantRoute) {
                                        saveState = true
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenRoamSession = { sid ->
                                navController.navigate(Route.RoamSessionDetail(sid))
                            },
                            onOpenRoamLive = { sid ->
                                navController.navigate(Route.RoamLive(sid))
                            },
                            onOpenRoamHistory = {
                                navController.navigate(Route.RoamSessionsList)
                            },
                            onStartRoam = {
                                navController.navigate(Route.RoamIntro)
                            },
                        )
                    }

                    composable<Route.AssistantTripDetail> { backStackEntry ->
                        val args = backStackEntry.toRoute<Route.AssistantTripDetail>()
                        AssistantTripDetailScreen(
                            tripId = args.tripId,
                            onBack = { navController.popBackStack() },
                            onOpenPlace = { placeId ->
                                navController.navigate(Route.PlaceDetail(placeId))
                            },
                        )
                    }

                    composable<Route.AssistantDiscoveryDetail> { backStackEntry ->
                        val args = backStackEntry.toRoute<Route.AssistantDiscoveryDetail>()
                        AssistantDiscoveryDetailScreen(
                            discoveryId = args.discoveryId,
                            onBack = { navController.popBackStack() },
                            onOpenPlace = { placeId ->
                                navController.navigate(Route.PlaceDetail(placeId))
                            },
                            onOpenTrip = { tripId ->
                                navController.navigate(Route.AssistantTripDetail(tripId))
                            },
                        )
                    }

                    composable<Route.Splash> {
                        SplashScreen(
                            onNavigateToMain = {
                                navController.navigate(AssistantRoute) {
                                    popUpTo(Route.Splash) {
                                        inclusive = true
                                    }
                                }
                            },
                            onNavigateToOnboarding = {
                                if (notificationDeepLink != null) onNotificationDeepLinkConsumed()
                                navController.navigate(Route.Onboarding) {
                                    popUpTo(Route.Splash) {
                                        inclusive = true
                                    }
                                }
                            },
                            onNavigateToLogin = {
                                if (notificationDeepLink != null) onNotificationDeepLinkConsumed()
                                navController.navigate(Route.Login) {
                                    popUpTo(Route.Splash) {
                                        inclusive = true
                                    }
                                }
                            }
                        )
                    }

                    composable<Route.Onboarding> {
                        OnboardingScreen(
                            onOnboardingComplete = {
                                navController.navigate(Route.Login) {
                                    popUpTo(Route.Onboarding) {
                                        inclusive = true
                                    }
                                }
                            }
                        )
                    }

                    composable<Route.Discover> {
                        DiscoverModesScreen(
                            modifier = Modifier.padding(paddingValues),
                            onModeAction = { index ->
                                if (index == 0) navController.navigate(Route.RoamSessionsList)
                            },
                        )
                    }

                    composable<Route.RoamIntro> {
                        val ctx = LocalContext.current
                        RoamIntroScreen(
                            modifier = Modifier.padding(paddingValues),
                            onBack = { navController.popBackStack() },
                            onSetup = {
                                RoamPrefs.setIntroSeen(ctx)
                                navController.navigate(Route.RoamSetup) {
                                    popUpTo<Route.RoamIntro> { inclusive = true }
                                }
                            },
                        )
                    }

                    composable<Route.RoamSetup> {
                        RoamSetupScreen(
                            modifier = Modifier.padding(paddingValues),
                            onBack = { navController.popBackStack() },
                            onContinue = { categories, radiusM, durationMin, notifyEnabled ->
                                navController.navigate(
                                    Route.RoamPreparation(
                                        categoriesCsv = categories.joinToString(","),
                                        radiusM = radiusM,
                                        durationMin = durationMin,
                                        notifyEnabled = notifyEnabled,
                                    )
                                )
                            },
                        )
                    }

                    composable<Route.RoamPreparation> { backStackEntry ->
                        val args = backStackEntry.toRoute<Route.RoamPreparation>()
                        RoamPreparationScreen(
                            modifier = Modifier.padding(paddingValues),
                            categories = args.categoriesCsv.split(",").filter { it.isNotBlank() },
                            radiusM = args.radiusM,
                            durationMin = args.durationMin,
                            notifyEnabled = args.notifyEnabled,
                            onBack = { navController.popBackStack() },
                            onStarted = { sessionId ->
                                navController.navigate(Route.RoamLive(sessionId)) {
                                    popUpTo(Route.Discover) { inclusive = false }
                                }
                            },
                        )
                    }

                    composable<Route.AssistantPlaceList> { backStackEntry ->
                        val args = backStackEntry.toRoute<Route.AssistantPlaceList>()
                        val type = runCatching {
                            CollectionType.valueOf(args.collectionType) }
                            .getOrDefault(CollectionType.SAVED)
                        AssistantPlaceListScreen(
                            modifier = Modifier.padding(bottom = paddingValues.calculateBottomPadding()),
                            type = type,
                            title = args.title,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenPlace = { placeId ->
                                navController.navigate(Route.PlaceDetail(placeId))
                            },
                            onNavigateToDiscover = {
                                navController.navigate(AssistantRoute) {
                                    popUpTo(AssistantRoute) {
                                        saveState = true
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                        )
                    }

                    composable<Route.RecommendationsList> {
                        RecommendationsListScreen(
                            onBack = { navController.popBackStack() },
                            onItemClick = { rec ->
                                navController.navigate(
                                    Route.RecommendationDetail(recommendationId = rec.id)
                                )
                            },
                        )
                    }

                    composable<Route.RecommendationDetail> {
                        RecommendationDetailScreen(
                            onBack = { navController.popBackStack() },
                            onPlaceClick = { placeId ->
                                navController.navigate(Route.PlaceDetail(placeId))
                            },
                        )
                    }

                    composable<Route.Profile> {
                        val savedTitleProfile = stringResource(CollectionType.SAVED.titleRes)
                        val chatHistoryTitleProfile =
                            stringResource(CollectionType.CHAT_HISTORY.titleRes)
                        val recentlyViewedTitleProfile =
                            stringResource(CollectionType.RECENTLY_VIEWED.titleRes)
                        val subscriptionStatus by subscriptionManager.subscriptionStatus.collectAsState()
                        AssistantProfileScreen(
                            modifier = Modifier.padding(paddingValues),
                            isPro = subscriptionStatus.isProUser,
                            onUpgrade = { navController.navigate(Route.Paywall()) },
                            onNavigateToSettings = {
                                navController.navigate(Route.ProfileSettings)
                            },
                            onNavigateToLogin = {
                                navController.navigate(Route.Login) {
                                    popUpTo(Route.Splash) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onOpenCollection = { type ->
                                val title = when (type) {
                                    CollectionType.SAVED -> savedTitleProfile
                                    CollectionType.CHAT_HISTORY -> chatHistoryTitleProfile
                                    CollectionType.RECENTLY_VIEWED -> recentlyViewedTitleProfile
                                }
                                navController.navigate(
                                    Route.AssistantPlaceList(
                                        collectionType = type.name,
                                        title = title,
                                    )
                                )
                            },
                            onOpenRecommendations = {
                                navController.navigate(Route.RecommendationsList)
                            },
                            onOpenRoamLive = { sessionId ->
                                navController.navigate(Route.RoamLive(sessionId))
                            },
                        )
                    }

                    composable<Route.ProfileSettings> {
                        AssistantSettingsScreen(
                            modifier = Modifier.padding(paddingValues),
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToLogin = {
                                navController.navigate(Route.Login) {
                                    popUpTo(Route.Splash) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onNavigateToFeedback = { navController.navigate(Route.Feedback) },
                            onNavigateToWebView = { url, title ->
                                navController.navigate(Route.WebView(url = url, title = title))
                            },
                            onNavigateToLanguageSelection = {
                                navController.navigate(Route.LanguageSelection)
                            },
                            onOpenRoamHistory = {
                                navController.navigate(Route.RoamSessionsList)
                            },
                            subscriptionManager = subscriptionManager,
                        )
                    }
                    composable<Route.RoamHistoryMap> {
                        RoamHistoryMapScreen(
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }
                    composable<Route.RoamSessionsList> {
                        val ctx = LocalContext.current
                        RoamSessionsListScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onOpenSession = { sessionId ->
                                navController.navigate(Route.RoamSessionDetail(sessionId))
                            },
                            onStartNew = {
                                if (RoamPrefs.hasSeenIntro(
                                        ctx
                                    )
                                ) {
                                    navController.navigate(Route.RoamSetup)
                                } else {
                                    navController.navigate(Route.RoamIntro)
                                }
                            },
                        )
                    }
                    composable<Route.RoamSessionDetail> {
                        RoamSessionDetailScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onOpenLive = { sessionId ->
                                navController.navigate(Route.RoamLive(sessionId))
                            },
                        )
                    }
                    composable<Route.RoamLive> {
                        RoamLiveScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onShowResult = { sessionId ->
                                navController.navigate(Route.RoamResult(sessionId)) {
                                    popUpTo<Route.RoamLive> { inclusive = true }
                                }
                            },
                            onOpenPlace = { placeId ->
                                navController.navigate(Route.PlaceDetail(placeId))
                            },
                        )
                    }
                    composable<Route.RoamResult> {
                        RoamResultScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onOpenPlace = { placeId ->
                                navController.navigate(Route.PlaceDetail(placeId))
                            },
                            onRestart = { categories, radiusM, durationMin, notifyEnabled ->
                                navController.navigate(
                                    Route.RoamPreparation(
                                        categoriesCsv = categories.joinToString(","),
                                        radiusM = radiusM,
                                        durationMin = durationMin,
                                        notifyEnabled = notifyEnabled,
                                    )
                                ) {
                                    popUpTo(Route.Discover) { inclusive = false }
                                }
                            },
                            onOpenTrip = { tripId ->
                                navController.navigate(Route.AssistantTripDetail(tripId))
                            },
                        )
                    }
                    composable<Route.Login> {
                        LoginScreen(
                            onSignInSuccess = {
                                // Post-login destination is the assistant v2 surface
                                // (was Route.Home). Lock: docs/assistant-v2-client-design.md §3 row 15.
                                navController.navigate(AssistantRoute) {
                                    popUpTo(Route.Login) {
                                        inclusive = true
                                    }
                                }
                            }
                        )
                    }
                    composable<Route.PlaceDetail> { backStackEntry ->
                        val args = backStackEntry.toRoute<Route.PlaceDetail>()
                        PlaceDetailScreen(
                            placeId = args.placeId,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenGallery = { photoUrls, placeName, initialPage ->
                                navController.navigate(
                                    Route.PhotoGallery(
                                        photoUrls = photoUrls.joinToString("|||"),
                                        placeName = placeName,
                                        initialPage = initialPage,
                                    )
                                )
                            },
                        )
                    }
                    composable<Route.Paywall>(
                        enterTransition = {
                            slideInVertically(
                                initialOffsetY = { fullHeight -> fullHeight },
                                animationSpec = tween(400)
                            )
                        },
                        exitTransition = {
                            slideOutVertically(
                                targetOffsetY = { fullHeight -> fullHeight },
                                animationSpec = tween(400)
                            )
                        },
                        popEnterTransition = {
                            slideInVertically(
                                initialOffsetY = { fullHeight -> fullHeight },
                                animationSpec = tween(400)
                            )
                        },
                        popExitTransition = {
                            slideOutVertically(
                                targetOffsetY = { fullHeight -> fullHeight },
                                animationSpec = tween(400)
                            )
                        }
                    ) { backStackEntry ->
                        val args = backStackEntry.toRoute<Route.Paywall>()
                        PaywallScreen(
                            onNavigateBack = {
                                navController.popBackStack()
                            },
                            onPurchaseSuccess = {
                                navController.popBackStack()
                                when (args.pendingAction) {
                                    PaywallPendingAction.REFRESH_SCREEN, PaywallPendingAction.NONE -> {
                                        // Just pop back, the screen will refresh via premiumStatusChanged event
                                    }
                                }
                            }
                        )
                    }

                    composable<Route.PhotoGallery>(
                        enterTransition = {
                            fadeIn(animationSpec = tween(300))
                        },
                        exitTransition = {
                            fadeOut(animationSpec = tween(300))
                        },
                        popEnterTransition = {
                            fadeIn(animationSpec = tween(300))
                        },
                        popExitTransition = {
                            fadeOut(animationSpec = tween(300))
                        }
                    ) { backStackEntry ->
                        val args = backStackEntry.toRoute<Route.PhotoGallery>()
                        val photoUrlsList = args.photoUrls.split("|||").filter { it.isNotBlank() }
                        PhotoGalleryScreen(
                            photoUrls = photoUrlsList,
                            placeName = args.placeName,
                            initialPage = args.initialPage,
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable<Route.MapPicker>(
                        enterTransition = {
                            slideInVertically(
                                initialOffsetY = { fullHeight -> fullHeight },
                                animationSpec = tween(400)
                            )
                        },
                        exitTransition = {
                            slideOutVertically(
                                targetOffsetY = { fullHeight -> fullHeight },
                                animationSpec = tween(400)
                            )
                        },
                        popEnterTransition = {
                            slideInVertically(
                                initialOffsetY = { fullHeight -> fullHeight },
                                animationSpec = tween(400)
                            )
                        },
                        popExitTransition = {
                            slideOutVertically(
                                targetOffsetY = { fullHeight -> fullHeight },
                                animationSpec = tween(400)
                            )
                        }
                    ) { backStackEntry ->
                        val args = backStackEntry.toRoute<Route.MapPicker>()
                        val mapPickerViewModel: MapPickerViewModel = hiltViewModel()
                        MapPickerScreen(
                            viewModel = mapPickerViewModel,
                            initialLatitude = args.initialLatitude,
                            initialLongitude = args.initialLongitude,
                            onConfirm = { lat, lng, locationName ->
                                navController.previousBackStackEntry
                                    ?.savedStateHandle
                                    ?.apply {
                                        set("map_lat", lat)
                                        set("map_lng", lng)
                                        set("map_location_name", locationName)
                                    }
                                navController.popBackStack()
                            },
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable<Route.WebView> { backStackEntry ->
                        val args = backStackEntry.toRoute<Route.WebView>()
                        WebViewScreen(
                            url = args.url,
                            title = args.title,
                            onBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable<Route.LanguageSelection> {
                        LanguageSelectionScreen(
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable<Route.Feedback> {
                        FeedbackScreen(
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                }

                AssistantNotificationBanner(
                    navController = navController,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

}
