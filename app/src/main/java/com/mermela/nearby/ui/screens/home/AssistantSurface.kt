package com.mermela.nearby.ui.screens.home

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.plugin.animation.MapAnimationOptions
import com.mermela.nearby.ui.components.LocalBottomBarUiController
import com.mermela.nearby.ui.components.LocalShellBottomPadding
import com.mermela.nearby.ui.components.LocationPrimerDialog
import com.mermela.nearby.ui.components.topbar.AssistantCategoryBar
import com.mermela.nearby.ui.components.topbar.AssistantTopBar
import com.mermela.nearby.ui.screens.chat.ChatSheet
import com.mermela.nearby.ui.screens.home.components.LocationSelectorSheet
import com.mermela.nearby.ui.screens.map.AssistantMap
import com.mermela.nearby.ui.screens.map.DEFAULT_ZOOM
import com.mermela.nearby.ui.screens.map.ISTANBUL_DEFAULT
import com.mermela.nearby.ui.screens.markersheet.MarkerCarousel
import com.mermela.nearby.ui.screens.placedetail.PlaceDetailSheet
import com.mermela.nearby.ui.screens.sheet.MapSheet
import com.mermela.nearby.ui.screens.sheet.MapSheetValue
import com.mermela.nearby.ui.screens.sheet.rememberMapSheetState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Root composable for the assistant v2 client surface. Four layers:
 *
 *   1. AssistantMap — full-screen backdrop
 *   2. AssistantTopBar — floating Airbnb-style overlay at the top
 *      (saved-filter chip · "Asistana sor…" pill · avatar)
 *   3. MapSheet — three-snap (Closed / Half / Full) bottom sheet
 *      hosting the chat
 *   4. Future overlays (plan modal, marker info sheet) stack inside
 *      the same Box
 *
 * Snap-on-action rules (per design lock + Mert 2026-05-16):
 *   - Initial state                 → Half
 *   - Input focused                 → Full (keyboard up; one taller chat)
 *   - Keyboard dismissed            → Half (if currently at Full)
 *   - User sends a message          → Half (keyboard collapses, map peeks)
 *   - Header arrow / row tap        → toggle one step
 *                                     (Closed↔Half, Full→Half)
 *   - Assistant returns markers     → Closed + camera animates to bbox
 *   - User pans/zooms the map       → Closed (sheet gets out of the way)
 *   - Manual drag                   → all three anchors honored
 */
@OptIn(ExperimentalPermissionsApi::class, ExperimentalLayoutApi::class)
@Composable
fun AssistantSurface(
    modifier: Modifier = Modifier,
    onNavigateToMapPicker: (latitude: Double, longitude: Double) -> Unit = { _, _ -> },
    onNavigateToPlaceDetail: (placeId: String) -> Unit = { _ -> },
    onNavigateToTripDetail: (tripId: String) -> Unit = { _ -> },
    viewModel: AssistantViewModel = hiltViewModel(),
    isOnAssistantRoute: Boolean = true,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
    val cityName by viewModel.cityName.collectAsStateWithLifecycle()
    val selectedMarker by viewModel.selectedMarker.collectAsStateWithLifecycle()
    val hasUnread by viewModel.unread.collectAsStateWithLifecycle()
    val recentCategoryLabels by viewModel.recentCategoryLabels.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchSuggestions by viewModel.searchSuggestions.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val showLocationSheet by viewModel.showLocationSheet.collectAsStateWithLifecycle()
    val availableCountries by viewModel.availableCountries.collectAsStateWithLifecycle()
    val selectedCountry by viewModel.selectedCountry.collectAsStateWithLifecycle()
    val availableCities by viewModel.availableCities.collectAsStateWithLifecycle()
    val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
    val isLoadingCities by viewModel.isLoadingCities.collectAsStateWithLifecycle()
    val savedPlaceIds by viewModel.savedPlaceIds.collectAsStateWithLifecycle()
    val entitlements by viewModel.entitlements.collectAsStateWithLifecycle()

    // Hoisted so the surface can render a focus-time scrim that dims
    // map + chat sheet while keeping the search field + dropdown
    // clear. AssistantTopBar pushes focus changes through onSearchFocusChange.
    var isSearchFocused by remember { mutableStateOf(false) }
    val shellBottomPadding = LocalShellBottomPadding.current
    val density = LocalDensity.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val locationPermissions = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ),
    )
    val hasLocationPermission = locationPermissions.permissions.any { it.status.isGranted }

    val locationPrimerPrefs = remember(context) {
        context.getSharedPreferences("location_primer_state", Context.MODE_PRIVATE)
    }
    var primerShownOnce by remember {
        mutableStateOf(locationPrimerPrefs.getBoolean("primer_shown", false))
    }
    var locationPrimerVisible by remember {
        mutableStateOf(!hasLocationPermission && !primerShownOnce)
    }

    LaunchedEffect(hasLocationPermission) {
        // Perms granted → pull a fresh fix AND recenter the camera so the
        // home view lands on where the user actually is, not on the cached
        // seed. Perms missing → leave the camera on the cached seed.
        if (hasLocationPermission) {
            viewModel.refreshUserLocation(recenterAfter = true)
        }
    }

    if (locationPrimerVisible) {
        LocationPrimerDialog(
            onUseLocation = {
                locationPrimerPrefs.edit { putBoolean("primer_shown", true) }
                primerShownOnce = true
                locationPrimerVisible = false
                locationPermissions.launchMultiplePermissionRequest()
            },
            onUseDefault = {
                locationPrimerPrefs.edit {
                    putBoolean("primer_shown", true)
                        .putBoolean("chose_default", true)
                }
                primerShownOnce = true
                locationPrimerVisible = false
            },
        )
    }

    var isLocationServicesEnabled by remember {
        mutableStateOf(isLocationServicesEnabled(context))
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent?.action == LocationManager.PROVIDERS_CHANGED_ACTION) {
                    isLocationServicesEnabled = isLocationServicesEnabled(context)
                }
            }
        }
        val filter = IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION)
        // RECEIVER_NOT_EXPORTED required on Android 14+ for unexported
        // receivers; the helper picks the right path per API level.
        registerReceiverCompat(context, receiver, filter)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    // "Pending location intent" — when the FAB is tapped while
    // permission OR services are missing, we ask the user to fix the
    // gap. Once they grant/enable, this flag lets us automatically
    // continue with the fetch+recenter without a second tap. Cleared
    // after dispatch or on permanent denial.
    var pendingLocationIntent by remember { mutableStateOf(false) }

    // System "enable location services" dialog launcher. Returns
    // RESULT_OK when the user accepts the in-app prompt; the
    // PROVIDERS_CHANGED broadcast also updates our state in parallel.
    val locationSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            // services on; LaunchedEffect below picks it up via state
        }
        // RESULT_CANCELED: leave pendingLocationIntent true — next FAB
        // tap will re-prompt. User explicitly said "tekrar tekrar
        // bastıkça çıkaralım".
    }

    fun requestEnableLocationServices() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L).build()
        val settingsRequest = LocationSettingsRequest.Builder()
            .addLocationRequest(request)
            .setAlwaysShow(true)
            .build()
        LocationServices.getSettingsClient(context)
            .checkLocationSettings(settingsRequest)
            .addOnSuccessListener {
                // Already on — state flips via broadcast or we trip
                // the LaunchedEffect below by toggling the flag.
                isLocationServicesEnabled = true
            }
            .addOnFailureListener { e ->
                if (e is ResolvableApiException) {
                    runCatching {
                        locationSettingsLauncher.launch(
                            IntentSenderRequest.Builder(e.resolution).build(),
                        )
                    }
                }
            }
    }

    val locationPermPrefs = remember(context) {
        context.getSharedPreferences("location_permission_state", Context.MODE_PRIVATE)
    }
    var hasAskedPermissionBefore by remember {
        mutableStateOf(locationPermPrefs.getBoolean("has_asked", false))
    }

    fun openAppDetailsSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }

    LaunchedEffect(hasLocationPermission, isLocationServicesEnabled, pendingLocationIntent) {
        if (!pendingLocationIntent) return@LaunchedEffect
        when {
            hasLocationPermission && isLocationServicesEnabled -> {
                pendingLocationIntent = false
                viewModel.refreshUserLocation(
                    recenterAfter = true,
                    recenterZoom = LOCATION_FAB_ZOOM,
                    force = true,
                )
            }

            hasLocationPermission && !isLocationServicesEnabled -> {
                requestEnableLocationServices()
            }

            else -> Unit
        }
    }

    fun handleLocationFabTap() {
        pendingLocationIntent = true
        when {
            !hasLocationPermission -> {
                val shouldShowRationale = locationPermissions.shouldShowRationale
                val canStillAsk = !hasAskedPermissionBefore || shouldShowRationale
                if (canStillAsk) {
                    hasAskedPermissionBefore = true
                    locationPermPrefs.edit { putBoolean("has_asked", true) }
                    locationPermissions.launchMultiplePermissionRequest()
                } else {
                    openAppDetailsSettings()
                }
            }

            !isLocationServicesEnabled ->
                requestEnableLocationServices()

            else -> {
                // Both gates open — LaunchedEffect picks it up.
            }
        }
    }

    val statusBarTop = WindowInsets.statusBars
        .asPaddingValues()
        .calculateTopPadding()
    val sheetTopReserve = statusBarTop + 56.dp

    val sheetState = rememberMapSheetState(
        initialValue = MapSheetValue.Closed,
        peekHeight = CHAT_SHEET_CLOSED_HEIGHT,
        fullTopReserve = sheetTopReserve,
    )

    var isMapLoaded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(6_000)
        if (!isMapLoaded) {
            isMapLoaded = true
        }
    }

    val mapViewportState = rememberMapViewportState {
        val seed = userLocation?.let { Point.fromLngLat(it.longitude, it.latitude) }
            ?: ISTANBUL_DEFAULT
        setCameraOptions {
            center(seed)
            zoom(DEFAULT_ZOOM)
        }
    }
    val scope = rememberCoroutineScope()
    val inputFocusRequester = remember { FocusRequester() }
    val haptic = LocalHapticFeedback.current
    var detailPlaceId by remember { mutableStateOf<String?>(null) }

    fun snapTo(target: MapSheetValue) {
        scope.launch { sheetState.animateTo(target) }
    }

    fun toggleSheet() {
        val target = when (sheetState.currentValue) {
            MapSheetValue.Closed -> MapSheetValue.Full
            MapSheetValue.Full -> MapSheetValue.Closed
        }
        snapTo(target)
    }

    BackHandler(enabled = isOnAssistantRoute) {
        when (sheetState.currentValue) {
            MapSheetValue.Full -> snapTo(MapSheetValue.Closed)
            MapSheetValue.Closed -> (context as? Activity)?.moveTaskToBack(true)
        }
    }

    BackHandler(enabled = isSearchFocused) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val bottomBarController = LocalBottomBarUiController.current
    val view = LocalView.current

    // Bottom nav bar stays visible across all sheet states (Mert
    // 2026-05-17). Previously this LaunchedEffect flipped the
    // controller's `hidden` flag in sync with sheet open/close —
    // dropped here so the bar is always present.

    // System bars stay visible across all sheet states now (Mert
    // 2026-05-17). The top reserve on the sheet container keeps the
    // Full snap below the top toolbar so the chat doesn't fight the
    // status bar / location pill.
    DisposableEffect(view) {
        val window = view.context.findActivityOrNull()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (window != null) WindowCompat.setDecorFitsSystemWindows(window, false)
        controller?.show(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    DisposableEffect(bottomBarController) {
        onDispose { bottomBarController.hidden = false }
    }

    var didAutoOpenSheet by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isMapLoaded) {
        if (!isMapLoaded || didAutoOpenSheet) return@LaunchedEffect
        delay(1000)
        didAutoOpenSheet = true
        if (sheetState.currentValue == MapSheetValue.Closed) {
            snapTo(MapSheetValue.Full)
        }
    }

    fun onUserMapGesture() {
        if (sheetState.currentValue != MapSheetValue.Closed) {
            snapTo(MapSheetValue.Closed)
        }
    }

    LaunchedEffect(sheetState.targetValue) {
        if (sheetState.targetValue != MapSheetValue.Full) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    LaunchedEffect(sheetState.currentValue) {
        if (sheetState.currentValue != MapSheetValue.Closed && selectedMarker != null) {
            viewModel.dismissMarkerSheet()
        }
    }

    LaunchedEffect(sheetState.currentValue, hasUnread, isOnAssistantRoute) {
        if (sheetState.currentValue == MapSheetValue.Full && hasUnread && isOnAssistantRoute) {
            viewModel.markSheetVisible()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.pendingExpand.collect {
            snapTo(MapSheetValue.Full)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.recenterEvents.collect { req ->
            runCatching {
                mapViewportState.flyTo(
                    CameraOptions.Builder()
                        .center(Point.fromLngLat(req.latLng.longitude, req.latLng.latitude))
                        .zoom(req.zoom.toDouble())
                        .build(),
                    MapAnimationOptions.Builder().duration(1200L).build(),
                )
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.markerPanEvents.collect { latLng ->
            runCatching {
                mapViewportState.flyTo(
                    CameraOptions.Builder()
                        .center(Point.fromLngLat(latLng.longitude, latLng.latitude))
                        .build(),
                    MapAnimationOptions.Builder().duration(600L).build(),
                )
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {

        MapSheet(
            state = sheetState,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = shellBottomPadding)
                .consumeWindowInsets(PaddingValues(bottom = shellBottomPadding)),
            sheetContent = {
                ChatSheet(
                    sheetValue = sheetState.currentValue,
                    sheetTargetValue = sheetState.targetValue,
                    messages = state.messages,
                    activeTool = state.activeTool,
                    activitySteps = state.activitySteps,
                    isStreaming = state.isStreaming,
                    markers = state.markers,
                    hasUnread = hasUnread,
                    inputFocusRequester = inputFocusRequester,
                    quickActions = viewModel.quickActions.collectAsStateWithLifecycle().value,
                    scrollToBottomSignal = viewModel.scrollToBottomEvents,
                    chatLimitReached = entitlements.chatReached && !entitlements.isPremium,
                    onUpgradeTap = { viewModel.onChatUpgradeTap() },
                    onSendMessage = { text ->
                        viewModel.sendMessage(text)
                    },
                    onSubmitTripIntent = { req ->
                        viewModel.submitTripIntent(req)
                    },
                    onCancelTripIntent = { conversationId ->
                        viewModel.cancelTripIntent(conversationId)
                    },
                    onConsumeCard = { cardId ->
                        viewModel.consumeCard(cardId)
                    },
                    onShowOnMap = { layer ->
                        val targets = state.markers.filter { it.layer == layer }
                        if (targets.isNotEmpty()) {
                            val padPx = with(density) { 96.dp.toPx() }.toDouble()
                            scope.launch {
                                runCatching {
                                    // Cinematic globe → location: a long flyTo
                                    // from the far-zoom globe arcs across the
                                    // sphere and slowly zooms into the target.
                                    val anim = MapAnimationOptions.Builder().duration(3000L).build()
                                    if (targets.size == 1) {
                                        val m = targets.first()
                                        mapViewportState.flyTo(
                                            CameraOptions.Builder()
                                                .center(Point.fromLngLat(m.longitude, m.latitude))
                                                .zoom(15.0)
                                                .build(),
                                            anim,
                                        )
                                    } else {
                                        val pts = targets.map {
                                            Point.fromLngLat(
                                                it.longitude,
                                                it.latitude
                                            )
                                        }
                                        val cam = mapViewportState.cameraForCoordinates(
                                            pts,
                                            CameraOptions.Builder().build(),
                                            EdgeInsets(padPx, padPx, padPx, padPx),
                                            null,
                                            null,
                                        )
                                        mapViewportState.flyTo(cam, anim)
                                    }
                                }
                            }
                        }
                        snapTo(MapSheetValue.Closed)
                    },
                    onMarkerTap = { marker -> viewModel.selectMarker(marker) },
                    onCardOpenDetail = { placeId ->
                        val marker = state.markers.firstOrNull { it.placeId == placeId }
                        if (marker != null) {
                            viewModel.selectMarker(marker)
                            scope.launch {
                                runCatching {
                                    mapViewportState.flyTo(
                                        CameraOptions.Builder()
                                            .center(
                                                Point.fromLngLat(
                                                    marker.longitude,
                                                    marker.latitude
                                                )
                                            )
                                            .zoom(16.0)
                                            .build(),
                                        MapAnimationOptions.Builder().duration(1400L).build(),
                                    )
                                }
                            }
                            snapTo(MapSheetValue.Closed)
                        } else {
                            onNavigateToPlaceDetail(placeId)
                        }
                    },
                    onOpenTripDetail = { tripId -> onNavigateToTripDetail(tripId) },
                    onSaveDayPlan = { rawJson, onResult -> viewModel.saveDayPlan(rawJson, onResult) },
                    onLoadMoreMarkers = { messageId, layer ->
                        viewModel.requestMoreMarkers(messageId, layer)
                    },
                    savedPlaceIds = savedPlaceIds,
                    onToggleSaved = { marker -> viewModel.toggleSavedFor(marker) },
                    userLatitude = userLocation?.latitude,
                    userLongitude = userLocation?.longitude,
                    onCardChipTap = { cardId, label ->
                        viewModel.consumeCard(cardId)
                        viewModel.sendMessage(label)
                    },
                    onInputFocused = { snapTo(MapSheetValue.Full) },
                    onToggleSheet = { toggleSheet() },
                    onClearChat = { viewModel.resetForFreshUser() },
                    onStarterTap = { prompt -> viewModel.sendMessage(prompt) },
                    welcomeStarterKeys = viewModel.welcomeStarterKeys.collectAsStateWithLifecycle().value,
                )
            },
            content = {
                val displayMarkers = remember(state.markers, selectedMarker?.placeId) {
                    val selectedId = selectedMarker?.placeId
                    state.markers.map { m ->
                        if (selectedId != null && m.placeId == selectedId) {
                            m.copy(highlighted = true)
                        } else if (m.highlighted && m.placeId != selectedId) {
                            if (selectedId != null) m.copy(highlighted = false) else m
                        } else {
                            m
                        }
                    }
                }
                AssistantMap(
                    mapViewportState = mapViewportState,
                    markers = displayMarkers,
                    hasLocationPermission = hasLocationPermission,
                    isLocationServicesEnabled = isLocationServicesEnabled,
                    userLocation = userLocation?.let {
                        Point.fromLngLat(it.longitude, it.latitude)
                    },
                    onMarkerTap = { marker ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.selectMarker(marker)
                    },
                    onLocationFabTap = { handleLocationFabTap() },
                    onUserMapGesture = { onUserMapGesture() },
                    onMapLoaded = {
                        isMapLoaded = true
                    },
                    modifier = Modifier.fillMaxSize(),
                    bottomFabPadding = CHAT_SHEET_CLOSED_HEIGHT + 16.dp,
                )

                MarkerCarousel(
                    markers = state.markers,
                    selected = selectedMarker,
                    savedPlaceIds = savedPlaceIds,
                    onPageFocused = { marker -> viewModel.selectMarker(marker) },
                    onBookmarkToggle = { viewModel.toggleSelectedMarkerSaved() },
                    onOpenDetail = { placeId -> detailPlaceId = placeId },
                    onDismiss = { viewModel.dismissMarkerSheet() },
                    userLatitude = userLocation?.latitude,
                    userLongitude = userLocation?.longitude,
                    bottomPadding = CHAT_SHEET_CLOSED_HEIGHT + 16.dp,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            },
        )

        detailPlaceId?.let { pid ->
            PlaceDetailSheet(
                placeId = pid,
                saved = savedPlaceIds.contains(pid),
                onToggleSave = { viewModel.toggleSelectedMarkerSaved() },
                onDismiss = { detailPlaceId = null },
            )
        }

        AnimatedVisibility(
            visible = isSearchFocused,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                        },
                    ),
            )
        }

        AnimatedVisibility(
            visible = isOnAssistantRoute && sheetState.targetValue != MapSheetValue.Full,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color(0xFFF7F7F7),
                                0.85f to Color(0xFFF7F7F7),
                                1.00f to Color(0xFFF7F7F7).copy(alpha = 0f),
                            )
                        )
                    )
                    .padding(bottom = 12.dp),
            ) {
                AssistantTopBar(
                    cityName = cityName,
                    onLocationTap = { viewModel.openLocationSelector() },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                    suggestions = searchSuggestions,
                    searchHistory = searchHistory,
                    isSearching = isSearching,
                    isFocused = isSearchFocused,
                    onSearchFocusChange = { isSearchFocused = it },
                    onSuggestionSelected = { prediction ->
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        viewModel.selectPrediction(prediction)
                    },
                    onClearSearch = { viewModel.clearSearch() },
                )

                val assistantChips by viewModel.assistantChips.collectAsStateWithLifecycle()
                AssistantCategoryBar(
                    chips = assistantChips,
                    recentLabels = recentCategoryLabels,
                    onChipTap = { chip ->
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        viewModel.recordCategoryTap(chip.labelRes)
                        viewModel.sendMessage(context.getString(chip.promptRes))
                        snapTo(MapSheetValue.Full)
                    },
                )
            }
        }

        LocationSelectorSheet(
            isVisible = showLocationSheet,
            countries = availableCountries,
            selectedCountry = selectedCountry,
            cities = availableCities,
            isLoadingCities = isLoadingCities,
            selectedCity = selectedCity,
            onDismiss = { viewModel.closeLocationSelector() },
            onUseCurrentLocation = { viewModel.useCurrentLocationFromSheet() },
            onSelectOnMap = {
                viewModel.closeLocationSelector()
                onNavigateToMapPicker(
                    userLocation?.latitude ?: ISTANBUL_DEFAULT.latitude(),
                    userLocation?.longitude ?: ISTANBUL_DEFAULT.longitude(),
                )
            },
            onSelectCountry = { viewModel.selectCountry(it) },
            onSelectCity = { viewModel.selectCity(it) },
            onConfirm = { viewModel.confirmLocationSelection() },
        )

        AnimatedVisibility(
            visible = !isMapLoaded,
            enter = EnterTransition.None,
            exit = fadeOut(tween(260)),
            modifier = Modifier.fillMaxSize(),
        ) {
            SurfaceShimmer(modifier = Modifier.fillMaxSize())
        }
    }
}


@Composable
private fun SurfaceShimmer(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "surface-shimmer")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "surface-shimmer-shift",
    )
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFEDEDED),
                    Color(0xFFF7F7F7),
                    Color(0xFFEDEDED),
                ),
                start = Offset(x = -400f + shift * 2400f, y = 0f),
                end = Offset(x = -100f + shift * 2400f, y = 0f),
            ),
        ),
    )
}

private val CHAT_SHEET_CLOSED_HEIGHT = 104.dp

private const val LOCATION_FAB_ZOOM = 16f

private fun isLocationServicesEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return runCatching {
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }.getOrDefault(false)
}

private fun registerReceiverCompat(
    context: Context,
    receiver: BroadcastReceiver,
    filter: IntentFilter,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
    } else {
        context.registerReceiver(receiver, filter)
    }
}

private tailrec fun Context.findActivityOrNull(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivityOrNull()
        else -> null
    }
