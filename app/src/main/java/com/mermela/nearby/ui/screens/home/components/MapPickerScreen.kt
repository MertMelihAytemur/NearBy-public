package com.mermela.nearby.ui.screens.home.components

import android.location.Geocoder
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.maps.android.compose.CameraMoveStartedReason
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState
import com.mermela.nearby.R
import com.mermela.nearby.domain.model.AppDefaultLocation
import com.mermela.nearby.domain.model.LatLng
import com.mermela.nearby.ui.screens.home.MapPickerEffect
import com.mermela.nearby.ui.screens.home.MapPickerViewModel
import com.mermela.nearby.ui.theme.PrimaryBlue
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

private val MarkerBlue = Color(0xFF4285F4)
private val MarkerBlueDark = Color(0xFF3367D6)
private val ShadowColor = Color(0x40000000)

@Composable
fun MapPickerScreen(
    viewModel: MapPickerViewModel,
    onConfirm: (latitude: Double, longitude: Double, locationName: String) -> Unit,
    onNavigateBack: () -> Unit,
    initialLatitude: Double = AppDefaultLocation.LATITUDE,
    initialLongitude: Double = AppDefaultLocation.LONGITUDE
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // State
    var isDragging by remember { mutableStateOf(false) }
    var isGeocoding by remember { mutableStateOf(false) }
    var locationName by remember { mutableStateOf<String?>(null) }
    var locationSubtitle by remember { mutableStateOf<String?>(null) }
    var showInfoCard by remember { mutableStateOf(false) }
    var centerLat by remember { mutableDoubleStateOf(initialLatitude) }
    var centerLng by remember { mutableDoubleStateOf(initialLongitude) }
    var geocodeJob by remember { mutableStateOf<Job?>(null) }

    // 3D marker animation values
    val markerElevation = remember { Animatable(0f) }
    val markerScale = remember { Animatable(1f) }
    val shadowScale = remember { Animatable(1f) }
    val shadowAlpha = remember { Animatable(0.3f) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            com.google.android.gms.maps.model.LatLng(initialLatitude, initialLongitude),
            12f
        )
    }

    BackHandler {
        onNavigateBack()
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is MapPickerEffect.MoveCameraToLocation -> {
                    showInfoCard = false
                    isGeocoding = true
                    centerLat = effect.latitude
                    centerLng = effect.longitude
                    locationName = effect.locationName
                    locationSubtitle = effect.locationSubtitle
                    cameraPositionState.animate(
                        CameraUpdateFactory.newLatLngZoom(
                            com.google.android.gms.maps.model.LatLng(effect.latitude, effect.longitude),
                            15f
                        ),
                        700
                    )
                    val result = reverseGeocode(context, effect.latitude, effect.longitude)
                    locationName = result.first ?: effect.locationName
                    locationSubtitle = result.second ?: effect.locationSubtitle
                    isGeocoding = false
                    showInfoCard = true
                }

                is MapPickerEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    // Observe camera movement
    LaunchedEffect(cameraPositionState.isMoving) {
        if (cameraPositionState.isMoving &&
            cameraPositionState.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE
        ) {
            // Drag started
            isDragging = true
            showInfoCard = false
            geocodeJob?.cancel()
            viewModel.clearSuggestions()

            // Lift marker up (3D effect)
            launch { markerElevation.animateTo(-24f, tween(200)) }
            launch { markerScale.animateTo(1.15f, tween(200)) }
            launch { shadowScale.animateTo(1.4f, tween(200)) }
            launch { shadowAlpha.animateTo(0.15f, tween(200)) }
        } else if (!cameraPositionState.isMoving && isDragging) {
            // Drag ended
            isDragging = false

            // Drop marker down (bounce)
            launch {
                markerElevation.animateTo(
                    0f,
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                )
            }
            launch {
                markerScale.animateTo(
                    1f,
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                )
            }
            launch { shadowScale.animateTo(1f, tween(300)) }
            launch { shadowAlpha.animateTo(0.3f, tween(300)) }

            // Update center coordinates
            val target = cameraPositionState.position.target
            centerLat = target.latitude
            centerLng = target.longitude

            // Start reverse geocoding
            isGeocoding = true
            geocodeJob = scope.launch {
                delay(150) // small debounce
                val result = reverseGeocode(context, target.latitude, target.longitude)
                locationName = result.first
                locationSubtitle = result.second
                isGeocoding = false
                showInfoCard = true
            }
        }
    }

    // Initial geocode
    LaunchedEffect(Unit) {
        val result = reverseGeocode(context, initialLatitude, initialLongitude)
        locationName = result.first
        locationSubtitle = result.second
        showInfoCard = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Google Map (fullscreen)
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                mapType = MapType.NORMAL,
                isMyLocationEnabled = false
            ),
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                myLocationButtonEnabled = false,
                mapToolbarEnabled = false,
                compassEnabled = false,
                rotationGesturesEnabled = false,
                tiltGesturesEnabled = false
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                bottom = 100.dp
            )
        )

        // Back button (top-left)
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 16.dp, top = 12.dp)
                .zIndex(10f)
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .shadow(4.dp, CircleShape)
                    .background(Color.White, CircleShape)
                    .size(44.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.DarkGray,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = showInfoCard && !isDragging,
            enter = fadeIn(animationSpec = tween(220)),
            exit = fadeOut(animationSpec = tween(180)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 68.dp, start = 24.dp, end = 24.dp)
                .zIndex(6f)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ManualBuilderSearchBar(
                    placeholder = stringResource(R.string.location_selector_search_placeholder),
                    suggestions = uiState.locationSuggestions,
                    isLoading = uiState.isLoadingLocationSuggestions,
                    onQueryChanged = { query ->
                        viewModel.onQueryChanged(
                            query = query,
                            biasLocation = LatLng(centerLat, centerLng)
                        )
                    },
                    onSuggestionSelected = { prediction ->
                        viewModel.onSuggestionSelected(prediction)
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (locationName != null) {
                    LocationInfoCard(
                        locationName = locationName ?: "",
                        locationSubtitle = locationSubtitle,
                        onConfirm = {
                            onConfirm(centerLat, centerLng, locationName ?: "")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // ====== CENTER MARKER (3D EFFECT) ======
        Box(
            modifier = Modifier.align(Alignment.Center),
            contentAlignment = Alignment.Center
        ) {
            // Shadow ellipse (on ground)
            Box(
                modifier = Modifier
                    .offset(y = 20.dp)
                    .graphicsLayer {
                        scaleX = shadowScale.value
                        scaleY = shadowScale.value * 0.5f
                        alpha = shadowAlpha.value
                    }
                    .size(32.dp, 10.dp)
                    .drawBehind {
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ShadowColor,
                                    Color.Transparent
                                ),
                                center = Offset(size.width / 2, size.height / 2),
                                radius = size.width / 2
                            ),
                            topLeft = Offset.Zero,
                            size = size
                        )
                    }
            )

            // Marker pin body
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(0, markerElevation.value.roundToInt())
                    }
                    .graphicsLayer {
                        scaleX = markerScale.value
                        scaleY = markerScale.value
                    },
                contentAlignment = Alignment.BottomCenter
            ) {
                // Pin shape: circle on top of a pointed bottom
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Main pin circle
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(
                                elevation = if (isDragging) 12.dp else 6.dp,
                                shape = CircleShape,
                                ambientColor = MarkerBlue.copy(alpha = 0.3f),
                                spotColor = MarkerBlue.copy(alpha = 0.3f)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(MarkerBlue, MarkerBlueDark)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDragging || isGeocoding) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    // Pin pointer (triangle)
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(10.dp)
                            .offset(y = (-2).dp)
                            .drawBehind {
                                val path = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(0f, 0f)
                                    lineTo(size.width, 0f)
                                    lineTo(size.width / 2, size.height)
                                    close()
                                }
                                drawPath(
                                    path = path,
                                    brush = Brush.verticalGradient(
                                        listOf(MarkerBlueDark, MarkerBlueDark)
                                    )
                                )
                            }
                    )
                }
            }
        }

        // ====== BOTTOM CONFIRM BUTTON (animated in/out) ======
        AnimatedVisibility(
            visible = !isDragging && !isGeocoding,
            enter = fadeIn(animationSpec = tween(220)),
            exit = fadeOut(animationSpec = tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.95f), Color.White)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .navigationBarsPadding()
            ) {
                val unknownLocationFallback = stringResource(R.string.map_picker_unknown_location)
                Button(
                    onClick = {
                        val name = locationName ?: unknownLocationFallback
                        onConfirm(centerLat, centerLng, name)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(8.dp, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue
                    )
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.map_picker_confirm),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .zIndex(7f)
        )
    }
}

@Composable
private fun LocationInfoCard(
    locationName: String,
    locationSubtitle: String?,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Location icon
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlue.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Text info
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = locationName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = Color(0xFF1A1A2E)
                )
                if (locationSubtitle != null) {
                    Text(
                        text = locationSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Confirm chip
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                contentPadding = ButtonDefaults.ContentPadding,
                modifier = Modifier.height(36.dp)
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.location_selector_confirm),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

    }
}

@Suppress("deprecation")
private suspend fun reverseGeocode(
    context: android.content.Context,
    latitude: Double,
    longitude: Double
): Pair<String?, String?> = withContext(Dispatchers.IO) {
    try {
        val geocoder = Geocoder(context, Locale.getDefault())
        val addresses = geocoder.getFromLocation(latitude, longitude, 1)
        if (!addresses.isNullOrEmpty()) {
            val address = addresses[0]
            val city = address.locality
                ?: address.subAdminArea
                ?: address.adminArea
            val country = address.countryName
            val subtitle = buildString {
                address.adminArea?.let { if (it != city) append("$it, ") }
                address.countryName?.let { append(it) }
            }
            Pair(city ?: country ?: address.getAddressLine(0), subtitle.ifBlank { null })
        } else {
            Pair(null, null)
        }
    } catch (e: Exception) {
        timber.log.Timber.e(e, "Reverse geocoding failed")
        Pair(null, null)
    }
}
