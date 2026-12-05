package com.mermela.nearby.ui.screens.splash

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mapbox.geojson.Point
import com.mapbox.maps.AnnotatedFeature
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.ViewAnnotationOptions
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.ViewAnnotation
import com.mapbox.maps.extension.compose.style.standard.MapboxStandardStyle
import com.mapbox.maps.plugin.animation.MapAnimationOptions
import com.mapbox.maps.plugin.gestures.gestures
import com.mermela.nearby.R
import com.mermela.nearby.ui.screens.map.DEFAULT_ZOOM
import com.mermela.nearby.ui.screens.map.ISTANBUL_DEFAULT
import com.mermela.nearby.ui.theme.BrandIconBackgroundBrush
import com.mermela.nearby.ui.theme.NunitoSansFontFamily
import com.mermela.nearby.ui.theme.PrimaryBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

private val SplashTextPrimary = Color(0xFF1A1A2E)
private val SplashTextMuted = Color(0xFF717171)
private val GlobeSpace = Color(0xFF0B1026)

private enum class SplashDestination { Main, Login, Onboarding }

/**
 * Splash dispatcher. Auth/onboarding state resolves from cache almost
 * instantly; once known we pick the UI:
 *   - logged in + onboarded → the Mapbox globe (locate → zoom into home)
 *   - otherwise → the classic brand-logo splash (the globe's "find your
 *     location" story is meaningless for a fresh login / onboarding).
 * A [Crossfade] smooths the brief undetermined hold into the chosen UI.
 */
@Composable
fun SplashScreen(
    onNavigateToMain: () -> Unit,
    onNavigateToOnboarding: () -> Unit,
    onNavigateToLogin: () -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val hasSession by viewModel.hasSession.collectAsState()
    val hasCompletedOnboarding by viewModel.hasCompletedOnboarding.collectAsState()

    LaunchedEffect(hasSession) {
        if (hasSession == true) viewModel.checkLanding()
    }

    val destination: SplashDestination? = when {
        hasSession == null || hasCompletedOnboarding == null -> null
        hasSession == true -> SplashDestination.Main
        hasCompletedOnboarding == false -> SplashDestination.Onboarding
        else -> SplashDestination.Login
    }

    Crossfade(targetState = destination, label = "splash", animationSpec = tween(300)) { dest ->
        when (dest) {
            null -> BrandHold()
            SplashDestination.Main -> GlobeSplash(viewModel = viewModel, onDone = onNavigateToMain)
            SplashDestination.Login -> LogoSplash(onDone = onNavigateToLogin)
            SplashDestination.Onboarding -> LogoSplash(onDone = onNavigateToOnboarding)
        }
    }
}

/** Neutral hold while auth resolves — the classic brand frame, so a
 *  login/onboarding hand-off is seamless. */
@Composable
private fun BrandHold() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        BrandMark(iconSize = 112.dp)
    }
}

@Composable
private fun BrandMark(iconSize: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(iconSize)
            .clip(RoundedCornerShape(iconSize / 2))
            .background(brush = BrandIconBackgroundBrush),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.mipmap.ic_launcher_foreground),
            contentDescription = stringResource(R.string.splash_logo_description),
            modifier = Modifier.size(iconSize),
        )
    }
}

// ===================== Globe splash (returning user → home) =====================

@Composable
private fun GlobeSplash(
    viewModel: SplashViewModel,
    onDone: () -> Unit,
) {
    val landingChecked by viewModel.landingChecked.collectAsState()
    val resolvedLocation by viewModel.resolvedLocation.collectAsState()
    val seed = remember {
        viewModel.lastLocation?.let { Point.fromLngLat(it.longitude, it.latitude) }
            ?: ISTANBUL_DEFAULT
    }

    val mapViewportState = rememberMapViewportState {
        setCameraOptions {
            center(Point.fromLngLat(seed.longitude() - 70.0, 22.0))
            // Start fully zoomed out — the whole globe in space.
            zoom(0.2)
        }
    }

    var chromeVisible by remember { mutableStateOf(true) }
    var showPin by remember { mutableStateOf(false) }
    var pinTarget by remember { mutableStateOf(seed) }
    val showLocating = true
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(showPin) { if (showPin) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }

    // Edge-to-edge: drop the default light nav-bar scrim over the dark globe.
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        val window = (view.context as? android.app.Activity)?.window
        val controller =
            window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        val prevContrast =
            if (window != null && android.os.Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced else null
        val prevLightNav = controller?.isAppearanceLightNavigationBars
        val prevNavColor = window?.navigationBarColor
        if (window != null) {
            if (android.os.Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced =
                false
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
        }
        controller?.isAppearanceLightNavigationBars = false
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (window != null) {
                if (android.os.Build.VERSION.SDK_INT >= 29 && prevContrast != null) window.isNavigationBarContrastEnforced =
                    prevContrast
                if (prevNavColor != null) window.navigationBarColor = prevNavColor
            }
            if (prevLightNav != null) controller?.isAppearanceLightNavigationBars = prevLightNav
        }
    }

    LaunchedEffect(Unit) {
        viewModel.resolveLocation()
        // Scan: a slow pan across the globe, "looking" for the user.
        mapViewportState.easeTo(
            CameraOptions.Builder().center(Point.fromLngLat(seed.longitude() + 20.0, 28.0))
                .zoom(0.55).build(),
            MapAnimationOptions.Builder().duration(2600L).build(),
        )
        delay(1900)
        // Never block the splash more than ~5s on the landing call; proceed
        // with whatever location we have (last/default) if it's slow.
        withTimeoutOrNull(5_000) { while (!landingChecked) delay(100) }
        // Found → pin + cinematic zoom into the home camera.
        val resolved = resolvedLocation
        val dest = resolved?.let { Point.fromLngLat(it.longitude, it.latitude) } ?: seed
        pinTarget = dest
        showPin = resolved != null
        chromeVisible = false
        mapViewportState.flyTo(
            CameraOptions.Builder().center(dest).zoom(DEFAULT_ZOOM).build(),
            MapAnimationOptions.Builder().duration(2800L).build(),
        )
        delay(2500)
        onDone()
    }

    val chromeAlpha by animateFloatAsState(
        targetValue = if (chromeVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "chromeAlpha",
    )

    Box(modifier = Modifier
        .fillMaxSize()
        .background(GlobeSpace)) {
        MapboxMap(
            modifier = Modifier.fillMaxSize(),
            mapViewportState = mapViewportState,
            style = { MapboxStandardStyle() },
            compass = {},
            scaleBar = {},
        ) {
            // Splash globe is display-only — no pan/zoom/rotate/tap.
            MapEffect(Unit) { mapView ->
                mapView.gestures.updateSettings {
                    scrollEnabled = false
                    pinchToZoomEnabled = false
                    rotateEnabled = false
                    pitchEnabled = false
                    doubleTapToZoomInEnabled = false
                    doubleTouchToZoomOutEnabled = false
                    quickZoomEnabled = false
                }
            }
            if (showPin) {
                ViewAnnotation(
                    options = ViewAnnotationOptions.Builder()
                        .annotatedFeature(AnnotatedFeature(pinTarget))
                        .allowOverlap(true)
                        .build(),
                ) {
                    SplashPin()
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(chromeAlpha)
                .background(Color.Black.copy(alpha = 0.28f)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BrandMark(iconSize = 96.dp)
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = TextStyle(
                        fontFamily = NunitoSansFontFamily,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = 0.5.sp,
                    ),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.splash_tagline),
                    style = TextStyle(
                        fontFamily = NunitoSansFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.85f),
                    ),
                )
            }
            if (showLocating) {
                LocatingHint(
                    text = stringResource(R.string.splash_locating),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 64.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial)
                                .changes.forEach { it.consume() }
                        }
                    }
                },
        )
    }
}

@Composable
private fun LocatingHint(text: String, modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "locating")
    Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = NunitoSansFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.9f),
            ),
        )
        repeat(3) { i ->
            val dotAlpha by infinite.animateFloat(
                initialValue = 0.2f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 500,
                        delayMillis = i * 180,
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "locatingDot$i",
            )
            Text(
                text = ".",
                style = TextStyle(
                    fontFamily = NunitoSansFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = dotAlpha),
                ),
            )
        }
    }
}

@Composable
private fun SplashPin() {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(50))
                .background(PrimaryBlue),
        )
    }
}

// ===================== Logo splash (login / onboarding) =====================

@Composable
private fun LogoSplash(onDone: () -> Unit) {
    var iconVisible by remember { mutableStateOf(false) }
    var wordmarkVisible by remember { mutableStateOf(false) }
    var taglineVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        iconVisible = true
        delay(250)
        wordmarkVisible = true
        delay(250)
        taglineVisible = true
        delay(1400)
        onDone()
    }

    val iconAlpha by animateFloatAsState(
        if (iconVisible) 1f else 0f,
        tween(600, easing = FastOutSlowInEasing),
        label = "iconAlpha"
    )
    val iconScale by animateFloatAsState(
        if (iconVisible) 1f else 0.86f,
        tween(700, easing = FastOutSlowInEasing),
        label = "iconScale"
    )
    val wordmarkAlpha by animateFloatAsState(
        if (wordmarkVisible) 1f else 0f,
        tween(600, easing = FastOutSlowInEasing),
        label = "wordmarkAlpha"
    )
    val wordmarkLetterSpacing by animateFloatAsState(
        if (wordmarkVisible) 0.5f else 8f,
        tween(800, easing = FastOutSlowInEasing),
        label = "wordmarkLetterSpacing"
    )
    val taglineAlpha by animateFloatAsState(
        if (taglineVisible) 1f else 0f,
        tween(700, easing = FastOutSlowInEasing),
        label = "taglineAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize(),
        ) {
            Spacer(modifier = Modifier.weight(1f))
            Box(modifier = Modifier
                .alpha(iconAlpha)
                .scale(iconScale)) {
                BrandMark(iconSize = 112.dp)
            }
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = TextStyle(
                    fontFamily = NunitoSansFontFamily,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SplashTextPrimary,
                    letterSpacing = wordmarkLetterSpacing.sp,
                ),
                modifier = Modifier.alpha(wordmarkAlpha),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.splash_tagline),
                style = TextStyle(
                    fontFamily = NunitoSansFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = SplashTextMuted,
                    letterSpacing = 0.4.sp,
                ),
                modifier = Modifier.alpha(taglineAlpha),
            )
            Spacer(modifier = Modifier.weight(1f))
            LogoLoadingDots(modifier = Modifier
                .padding(bottom = 72.dp)
                .alpha(0.85f))
        }
    }
}

@Composable
private fun LogoLoadingDots(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "loading")
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 560,
                        delayMillis = index * 180,
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "dot$index",
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .alpha(alpha)
                    .background(color = SplashTextPrimary.copy(alpha = 0.55f), shape = CircleShape),
            )
        }
    }
}
