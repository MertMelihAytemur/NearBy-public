package com.mermela.nearby.ui.screens.onboarding

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.google.android.play.core.review.ReviewManagerFactory
import com.mermela.nearby.R
import com.mermela.nearby.ui.theme.PrimaryBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.core.net.toUri

@Composable
private fun rememberOnboardingHaptic(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    return remember(haptics) {
        { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    }
}

private val OnboardingInk = Color(0xFF0F172A)
private val OnboardingMuted = Color(0xFF64748B)
private val OnboardingLine = Color(0xFFDCE8F7)
private val OnboardingTeal = Color(0xFF00BFA5)
private val OnboardingCoral = Color(0xFFFF6B5C)
private val OnboardingYellow = Color(0xFFF6B93B)
private val OnboardingDeepBlue = Color(0xFF3367D6)

@Composable
fun NearbyInteractiveOnboarding(
    onComplete: () -> Unit,
    onNotificationDecision: (Boolean) -> Unit = {},
    onProfileCaptured: (themes: Set<String>, diet: String?, budget: String?, party: String?) -> Unit =
        { _, _, _, _ -> },
) {
    var locationRequested by rememberSaveable { mutableStateOf(false) }
    var notificationRequested by rememberSaveable { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { 5 })
    val scope = rememberCoroutineScope()

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        locationRequested = true
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationRequested = true
        onNotificationDecision(granted)
    }

    fun launchLocation() {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    fun launchNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onNotificationDecision(true)
            onComplete()
        }
    }

    fun goToPage(page: Int) {
        scope.launch { pagerState.animateScrollToPage(page) }
    }

    HorizontalPager(
        state = pagerState,
        userScrollEnabled = false,
        modifier = Modifier.fillMaxSize()
    ) { page ->
        when (page) {
            0 -> AssistantHubScreen(
                stepIndex = 0,
                totalSteps = 5,
                onNext = { goToPage(1) }
            )

            1 -> TripCommandScreen(
                stepIndex = 1,
                totalSteps = 5,
                onNext = { goToPage(2) }
            )

            2 -> PlacesDemoScreen(
                stepIndex = 2,
                totalSteps = 5,
                onNext = { goToPage(3) }
            )

            3 -> PersonalizationScreen(
                stepIndex = 3,
                totalSteps = 5,
                onNext = { themes, diet, budget, party ->
                    onProfileCaptured(themes, diet, budget, party)
                    goToPage(4)
                }
            )

            4 -> ReadyScreen(
                stepIndex = 4,
                totalSteps = 5,
                locationRequested = locationRequested,
                notificationRequested = notificationRequested,
                onLocationClick = { launchLocation() },
                onNotificationClick = { launchNotification() },
                onComplete = onComplete
            )
        }
    }
}

@Composable
private fun AssistantHubScreen(
    stepIndex: Int,
    totalSteps: Int,
    onNext: () -> Unit
) {
    DemoShell(
        stepIndex = stepIndex,
        totalSteps = totalSteps,
        title = stringResource(R.string.onboarding_interactive_hub_title),
        subtitle = stringResource(R.string.onboarding_interactive_hub_subtitle),
        buttonText = stringResource(R.string.onboarding_interactive_hub_button),
        onNext = onNext,
        hero = {
            AssistantHubHero()
        }
    ) {
        AssistantIntroPanel()
    }
}

@Composable
private fun TripCommandScreen(
    stepIndex: Int,
    totalSteps: Int,
    onNext: () -> Unit
) {
    DemoShell(
        stepIndex = stepIndex,
        totalSteps = totalSteps,
        title = stringResource(R.string.onboarding_interactive_trip_title),
        subtitle = stringResource(R.string.onboarding_interactive_trip_subtitle),
        buttonText = stringResource(R.string.onboarding_continue),
        onNext = onNext,
        hero = { FloatingPlaneHero() }
    ) {
        TripCommandPanel()
    }
}

@Composable
private fun PlacesDemoScreen(
    stepIndex: Int,
    totalSteps: Int,
    onNext: () -> Unit
) {
    DemoShell(
        stepIndex = stepIndex,
        totalSteps = totalSteps,
        title = stringResource(R.string.onboarding_interactive_places_title),
        subtitle = stringResource(R.string.onboarding_interactive_places_subtitle),
        buttonText = stringResource(R.string.onboarding_continue),
        onNext = onNext,
        hero = { PlacesIslandHero() }
    ) {
        PlacesPanel()
    }
}

@Composable
private fun PersonalizationScreen(
    stepIndex: Int,
    totalSteps: Int,
    onNext: (themes: Set<String>, diet: String?, budget: String?, party: String?) -> Unit
) {
    val selectedThemes =
        remember { mutableStateListOf("food", "nature", "history_culture", "quiet") }
    var selectedDiet by remember { mutableStateOf<String?>(null) }
    var selectedBudget by remember { mutableStateOf("MID") }
    var selectedParty by remember { mutableStateOf("COUPLE") }

    DemoShell(
        stepIndex = stepIndex,
        totalSteps = totalSteps,
        title = stringResource(R.string.onboarding_interactive_personalize_title),
        subtitle = stringResource(R.string.onboarding_interactive_personalize_subtitle),
        buttonText = stringResource(R.string.onboarding_continue),
        onNext = {
            onNext(selectedThemes.toSet(), selectedDiet, selectedBudget, selectedParty)
        },
        hero = { PersonalizationHero() }
    ) {
        PersonalizationPanel(
            selectedThemes = selectedThemes,
            selectedDiet = selectedDiet,
            selectedBudget = selectedBudget,
            selectedParty = selectedParty,
            onThemeToggle = { key ->
                if (key in selectedThemes) selectedThemes.remove(key) else selectedThemes.add(key)
            },
            onDietSelected = { selectedDiet = it },
            onBudgetSelected = { selectedBudget = it },
            onPartySelected = { selectedParty = it }
        )
    }
}

@Composable
private fun ReadyScreen(
    stepIndex: Int,
    totalSteps: Int,
    locationRequested: Boolean,
    notificationRequested: Boolean,
    onLocationClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var highlightPermissions by rememberSaveable { mutableStateOf(true) }
    var rateRequested by rememberSaveable { mutableStateOf(false) }
    var containerOrigin by remember { mutableStateOf(Offset.Zero) }
    var cardBounds by remember { mutableStateOf<Rect?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { containerOrigin = it.positionInRoot() }
    ) {
        DemoShell(
            stepIndex = stepIndex,
            totalSteps = totalSteps,
            title = stringResource(R.string.onboarding_interactive_ready_title),
            subtitle = stringResource(R.string.onboarding_interactive_ready_subtitle),
            buttonText = stringResource(R.string.onboarding_interactive_ready_button),
            onNext = {
                if (rateRequested) {
                    onComplete()
                } else {
                    rateRequested = true
                    requestReview(
                        context = context,
                        onUnavailable = onComplete,
                        onDialogFinished = onComplete
                    )
                }
            },
            hero = { ReadyHero() }
        ) {
            ReadyContent(
                locationRequested = locationRequested,
                notificationRequested = notificationRequested,
                onLocationClick = onLocationClick,
                onNotificationClick = onNotificationClick,
                onRateClick = {
                    rateRequested = true
                    requestReview(
                        context = context,
                        onUnavailable = { openPlayStoreReview(context) },
                        onDialogFinished = {}
                    )
                },
                modifier = Modifier.onGloballyPositioned {
                    cardBounds = it.boundsInRoot()
                }
            )
        }

        if (highlightPermissions) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { highlightPermissions = false }
            )
            cardBounds?.let { bounds ->
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (bounds.left - containerOrigin.x).roundToInt(),
                                (bounds.top - containerOrigin.y).roundToInt()
                            )
                        }
                        .width(with(density) { bounds.width.toDp() })
                ) {
                    PermissionCard(
                        locationRequested = locationRequested,
                        notificationRequested = notificationRequested,
                        onLocationClick = {
                            highlightPermissions = false
                            onLocationClick()
                        },
                        onNotificationClick = {
                            highlightPermissions = false
                            onNotificationClick()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadyContent(
    locationRequested: Boolean,
    notificationRequested: Boolean,
    onLocationClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onRateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PermissionCard(
            locationRequested = locationRequested,
            notificationRequested = notificationRequested,
            onLocationClick = onLocationClick,
            onNotificationClick = onNotificationClick,
            modifier = modifier
        )
        RateUsCard(onRateClick = onRateClick)
    }
}

@Composable
private fun PermissionCard(
    locationRequested: Boolean,
    notificationRequested: Boolean,
    onLocationClick: () -> Unit,
    onNotificationClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.96f),
        shadowElevation = 7.dp,
        border = BorderStroke(1.dp, OnboardingLine)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PermissionRow(
                iconTint = PrimaryBlue,
                title = stringResource(R.string.onboarding_interactive_perm_location_title),
                subtitle = if (locationRequested) stringResource(R.string.onboarding_interactive_perm_location_done) else stringResource(
                    R.string.onboarding_interactive_perm_location_desc
                ),
                checked = locationRequested,
                onClick = onLocationClick
            )
            PermissionRow(
                iconTint = OnboardingCoral,
                title = stringResource(R.string.onboarding_interactive_perm_notification_title),
                subtitle = if (notificationRequested) stringResource(R.string.onboarding_interactive_perm_notification_done) else stringResource(
                    R.string.onboarding_interactive_perm_notification_desc
                ),
                checked = notificationRequested,
                onClick = onNotificationClick
            )
        }
    }
}

@Composable
private fun RateUsCard(onRateClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.96f),
        shadowElevation = 7.dp,
        border = BorderStroke(1.dp, OnboardingLine)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.onboarding_interactive_rate_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = OnboardingInk
            )
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(5) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = OnboardingYellow,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.onboarding_interactive_rate_desc),
                style = MaterialTheme.typography.labelSmall,
                color = OnboardingMuted,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRateClick,
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnboardingYellow,
                    contentColor = Color(0xFF2A1A00)
                )
            ) {
                Text(
                    stringResource(R.string.onboarding_interactive_rate_button),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

private fun openPlayStoreReview(context: android.content.Context) {
    val pkg = context.packageName
    val marketIntent = Intent(Intent.ACTION_VIEW, "market://details?id=$pkg".toUri()).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(marketIntent) }.onFailure {
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            "https://play.google.com/store/apps/details?id=$pkg".toUri()
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { context.startActivity(webIntent) }
    }
}

private fun requestReview(
    context: android.content.Context,
    onUnavailable: () -> Unit,
    onDialogFinished: () -> Unit
) {
    val activity = context.findActivity()
    if (activity == null) {
        onUnavailable()
        return
    }
    val manager = ReviewManagerFactory.create(context)
    manager.requestReviewFlow().addOnCompleteListener { request ->
        if (request.isSuccessful) {
            manager.launchReviewFlow(activity, request.result)
                .addOnCompleteListener { onDialogFinished() }
        } else {
            onUnavailable()
        }
    }
}

private fun android.content.Context.findActivity(): android.app.Activity? {
    var current = this
    while (current is android.content.ContextWrapper) {
        if (current is android.app.Activity) return current
        current = current.baseContext
    }
    return null
}

@Composable
private fun DemoShell(
    stepIndex: Int,
    totalSteps: Int,
    title: String,
    subtitle: String,
    buttonText: String,
    onNext: () -> Unit,
    hero: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    val performHaptic = rememberOnboardingHaptic()
    var componentsVisible by remember { mutableStateOf(false) }

    LaunchedEffect(stepIndex) {
        componentsVisible = false
        delay(40)
        componentsVisible = true
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF087DFF), Color(0xFF12BBD0), Color(0xFFF8FBFF))
                )
            )
    ) {
        val availableHeight = maxHeight
        val contentScale = when {
            availableHeight < 700.dp -> 0.84f
            availableHeight < 760.dp -> 0.88f
            availableHeight < 820.dp -> 0.93f
            else -> 1f
        }
        val heroWeight = when {
            availableHeight < 700.dp -> 0.23f
            availableHeight < 760.dp -> 0.25f
            else -> 0.28f
        }
        val textWeight = if (availableHeight < 760.dp) 0.12f else 0.13f
        val contentWeight = 1f - heroWeight - textWeight - 0.14f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            AnimatedVisibility(
                visible = componentsVisible,
                enter = fadeIn(tween(durationMillis = 260)) +
                        slideInVertically(
                            animationSpec = tween(durationMillis = 260),
                            initialOffsetY = { -it / 3 }
                        )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    StepIndicator(
                        stepIndex = stepIndex,
                        totalSteps = totalSteps,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.onboarding_interactive_skip),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                performHaptic()
                                onNext()
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(heroWeight, fill = true),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = componentsVisible,
                    enter = fadeIn(tween(durationMillis = 320, delayMillis = 70)) +
                            scaleIn(
                                animationSpec = spring(dampingRatio = 0.74f, stiffness = 180f),
                                initialScale = 0.94f
                            )
                ) {
                    BreathingHero {
                        hero()
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(textWeight, fill = true),
                contentAlignment = Alignment.CenterStart
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = componentsVisible,
                    enter = fadeIn(tween(durationMillis = 260, delayMillis = 130)) +
                            slideInVertically(
                                animationSpec = tween(durationMillis = 280, delayMillis = 130),
                                initialOffsetY = { it / 4 }
                            )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f),
                            lineHeight = MaterialTheme.typography.bodySmall.lineHeight
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(contentWeight, fill = true)
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = componentsVisible,
                    enter = fadeIn(tween(durationMillis = 300, delayMillis = 190)) +
                            slideInVertically(
                                animationSpec = tween(durationMillis = 300, delayMillis = 190),
                                initialOffsetY = { it / 5 }
                            )
                ) {
                    ScaledOnboardingContent(scale = contentScale) {
                        content()
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.14f, fill = true),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = componentsVisible,
                    enter = fadeIn(tween(durationMillis = 260, delayMillis = 250)) +
                            slideInVertically(
                                animationSpec = tween(durationMillis = 280, delayMillis = 250),
                                initialOffsetY = { it / 2 }
                            )
                ) {
                    Button(
                        onClick = {
                            performHaptic()
                            onNext()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(vertical = if (contentScale < 0.9f) 11.dp else 13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = buttonText,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScaledOnboardingContent(
    scale: Float,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                },
            contentAlignment = Alignment.TopCenter
        ) {
            content()
        }
    }
}

@Composable
private fun BreathingHero(content: @Composable () -> Unit) {
    val transition = rememberInfiniteTransition(label = "onboarding_hero_breath")
    val scale by transition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "onboarding_hero_breath_scale"
    )
    val offsetY by transition.animateFloat(
        initialValue = 0f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "onboarding_hero_breath_offset"
    )

    Box(
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = offsetY
        },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun AssistantHubHero() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        OrbitRing(size = 168, color = PrimaryBlue.copy(alpha = 0.10f))
        OnboardingHeroAsset(
            resId = R.drawable.onboarding_asset_assistant_hub,
            modifier = Modifier.size(204.dp)
        )
    }
}

@Composable
private fun FloatingPlaneHero() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        OrbitRing(size = 164, color = OnboardingDeepBlue.copy(alpha = 0.08f))
        OnboardingHeroAsset(
            resId = R.drawable.onboarding_asset_trip_command,
            modifier = Modifier.size(208.dp)
        )
    }
}

@Composable
private fun PlacesIslandHero() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        OrbitRing(size = 166, color = OnboardingTeal.copy(alpha = 0.10f))
        OnboardingHeroAsset(
            resId = R.drawable.onboarding_asset_places,
            modifier = Modifier.size(214.dp)
        )
    }
}

@Composable
private fun ReadyHero() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        OrbitRing(size = 166, color = PrimaryBlue.copy(alpha = 0.10f))
        OnboardingHeroAsset(
            resId = R.drawable.onboarding_asset_ready,
            modifier = Modifier.size(212.dp)
        )
    }
}

@Composable
private fun PersonalizationHero() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        OrbitRing(size = 164, color = PrimaryBlue.copy(alpha = 0.09f))
        OnboardingHeroAsset(
            resId = R.drawable.onboarding_asset_personalization,
            modifier = Modifier.size(210.dp)
        )
    }
}

@Composable
private fun OnboardingHeroAsset(
    resId: Int,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(resId),
        contentDescription = null,
        modifier = modifier
    )
}

@Composable
private fun OrbitRing(size: Int, color: Color) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .border(10.dp, color, CircleShape)
    )
}

@Composable
private fun AssistantIntroPanel() {
    DemoChatCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            OnboardingHeroAsset(
                resId = R.drawable.onboarding_asset_assistant_hub,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
            )
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFEFF7FF),
                border = BorderStroke(1.dp, Color(0xFFD8E9FF))
            ) {
                Text(
                    text = stringResource(R.string.onboarding_interactive_assistant_greeting),
                    modifier = Modifier.padding(11.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnboardingInk,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        AssistantCapabilityGrid()
        AssistantInputBar()
    }
}

@Composable
private fun AssistantInputBar() {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White,
        border = BorderStroke(1.dp, OnboardingLine),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "+",
                style = MaterialTheme.typography.titleLarge,
                color = PrimaryBlue,
                fontWeight = FontWeight.Light
            )
            Text(
                text = stringResource(R.string.onboarding_chat_placeholder),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF9AA8B8),
                fontWeight = FontWeight.Medium
            )
            Icon(
                Icons.Filled.Notifications,
                contentDescription = null,
                tint = PrimaryBlue,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun TripCommandPanel() {
    DemoChatCard {
        ChatLine(
            text = stringResource(R.string.onboarding_interactive_trip_prompt),
            fromUser = true
        )
        TravelFeatureCard(
            accent = PrimaryBlue,
            icon = Icons.Outlined.Flight,
            label = stringResource(R.string.onboarding_interactive_cap_flight),
            title = stringResource(R.string.onboarding_interactive_trip_flight_route),
            subtitle = stringResource(R.string.onboarding_interactive_trip_flight_detail),
            trailing = stringResource(R.string.onboarding_interactive_badge_ready),
            assetResId = R.drawable.onboarding_asset_detail_plane
        )
        TravelFeatureCard(
            accent = Color(0xFF8B63CF),
            icon = Icons.Outlined.Hotel,
            label = stringResource(R.string.onboarding_interactive_cap_hotel),
            title = stringResource(R.string.onboarding_interactive_trip_hotel_name),
            subtitle = stringResource(R.string.onboarding_interactive_trip_hotel_detail),
            trailing = stringResource(R.string.onboarding_interactive_trip_hotel_rating),
            assetResId = R.drawable.onboarding_asset_detail_hotel
        )
        RouteDayStrip()
    }
}

@Composable
private fun TravelFeatureCard(
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    title: String,
    subtitle: String,
    trailing: String,
    assetResId: Int? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(31.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
                Text(
                    title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnboardingInk
                )
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = OnboardingMuted)
            }
            assetResId?.let { resId ->
                OnboardingHeroAsset(
                    resId = resId,
                    modifier = Modifier.size(width = 52.dp, height = 38.dp)
                )
            }
            Surface(shape = RoundedCornerShape(999.dp), color = Color.White.copy(alpha = 0.82f)) {
                Text(
                    text = trailing,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun RouteDayStrip() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OnboardingTeal.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, OnboardingTeal.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Outlined.Route,
                    contentDescription = null,
                    tint = OnboardingTeal,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    stringResource(R.string.onboarding_interactive_cap_route),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnboardingTeal
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RouteDayCard(
                    stringResource(R.string.onboarding_interactive_day_format, 1),
                    stringResource(R.string.onboarding_interactive_route_day1_desc),
                    Modifier.weight(1f)
                )
                RouteDayCard(
                    stringResource(R.string.onboarding_interactive_day_format, 2),
                    stringResource(R.string.onboarding_interactive_route_day2_desc),
                    Modifier.weight(1f)
                )
                RouteDayCard(
                    stringResource(R.string.onboarding_interactive_day_format, 3),
                    stringResource(R.string.onboarding_interactive_route_day3_desc),
                    Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RouteDayCard(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, OnboardingLine)
    ) {
        Column(modifier = Modifier.padding(7.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = OnboardingTeal
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = OnboardingInk,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun PlacesPanel() {
    DemoChatCard {
        ChatLine(
            text = stringResource(R.string.onboarding_interactive_places_prompt),
            fromUser = true
        )
        ChatLine(
            text = stringResource(R.string.onboarding_interactive_places_reply),
            fromUser = false
        )
        PlaceRecommendationCard(
            title = stringResource(R.string.onboarding_interactive_place1_name),
            meta = stringResource(R.string.onboarding_interactive_place1_meta),
            rating = stringResource(R.string.onboarding_interactive_place1_rating),
            accent = PrimaryBlue,
            imageResId = R.drawable.onboarding_place_cafe_terrace
        )
        PlaceRecommendationCard(
            title = stringResource(R.string.onboarding_interactive_place2_name),
            meta = stringResource(R.string.onboarding_interactive_place2_meta),
            rating = stringResource(R.string.onboarding_interactive_place2_rating),
            accent = OnboardingTeal,
            imageResId = R.drawable.onboarding_place_cafe_window
        )
    }
}

@Composable
private fun PlaceRecommendationCard(
    title: String,
    meta: String,
    rating: String,
    accent: Color,
    imageResId: Int
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF9FBFF),
        border = BorderStroke(1.dp, OnboardingLine),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier.padding(7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 76.dp, height = 58.dp)
                    .clip(RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(imageResId),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnboardingInk
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = OnboardingYellow,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        rating,
                        style = MaterialTheme.typography.labelSmall,
                        color = OnboardingMuted
                    )
                }
                Text(meta, style = MaterialTheme.typography.labelSmall, color = OnboardingMuted)
                OpenNowPill()
            }
        }
    }
}

@Composable
private fun OpenNowPill() {
    Surface(shape = RoundedCornerShape(999.dp), color = OnboardingTeal.copy(alpha = 0.12f)) {
        Text(
            stringResource(R.string.onboarding_story_detail_status_open),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF15906D)
        )
    }
}

@Composable
private fun PersonalizationPanel(
    selectedThemes: List<String>,
    selectedDiet: String?,
    selectedBudget: String,
    selectedParty: String,
    onThemeToggle: (String) -> Unit,
    onDietSelected: (String?) -> Unit,
    onBudgetSelected: (String) -> Unit,
    onPartySelected: (String) -> Unit
) {
    DemoChatCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OnboardingHeroAsset(
                resId = R.drawable.onboarding_asset_personalization,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
            )
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, OnboardingLine),
                shadowElevation = 2.dp
            ) {
                Text(
                    stringResource(R.string.onboarding_interactive_personalize_prompt),
                    modifier = Modifier.padding(11.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnboardingInk
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PreferenceOptionCard(
                "food",
                stringResource(R.string.onboarding_interactive_interest_food),
                Icons.Outlined.Restaurant,
                selectedThemes,
                OnboardingCoral,
                Modifier.weight(1f),
                onThemeToggle
            )
            PreferenceOptionCard(
                "nature",
                stringResource(R.string.onboarding_interactive_interest_nature),
                Icons.Outlined.MyLocation,
                selectedThemes,
                OnboardingTeal,
                Modifier.weight(1f),
                onThemeToggle
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PreferenceOptionCard(
                "history_culture",
                stringResource(R.string.onboarding_interactive_interest_history),
                Icons.Outlined.Map,
                selectedThemes,
                OnboardingYellow,
                Modifier.weight(1f),
                onThemeToggle
            )
            PreferenceOptionCard(
                "photo",
                stringResource(R.string.onboarding_interactive_interest_photo),
                Icons.Outlined.Place,
                selectedThemes,
                PrimaryBlue,
                Modifier.weight(1f),
                onThemeToggle
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PreferenceOptionCard(
                "romantic",
                stringResource(R.string.onboarding_interactive_interest_romantic),
                Icons.Outlined.Bookmark,
                selectedThemes,
                OnboardingCoral,
                Modifier.weight(1f),
                onThemeToggle
            )
            PreferenceOptionCard(
                "quiet",
                stringResource(R.string.onboarding_interactive_interest_quiet),
                Icons.Outlined.Coffee,
                selectedThemes,
                PrimaryBlue,
                Modifier.weight(1f),
                onThemeToggle
            )
        }
        CompactPreferenceSummary(
            selectedDiet = selectedDiet,
            selectedBudget = selectedBudget,
            selectedParty = selectedParty,
            onDietSelected = onDietSelected,
            onBudgetSelected = onBudgetSelected,
            onPartySelected = onPartySelected
        )
    }
}

@Composable
private fun PreferenceOptionCard(
    key: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selectedThemes: List<String>,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (String) -> Unit
) {
    val selected = key in selectedThemes
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick(key) },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) color else Color.White,
        border = BorderStroke(1.5.dp, if (selected) color else OnboardingLine),
        shadowElevation = if (selected) 4.dp else 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) Color.White else color,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) Color.White else OnboardingInk
            )
            Box(
                modifier = Modifier
                    .size(19.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color.White else Color.Transparent)
                    .border(1.5.dp, if (selected) Color.White else Color(0xFFC8D4E4), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactPreferenceSummary(
    selectedDiet: String?,
    selectedBudget: String,
    selectedParty: String,
    onDietSelected: (String?) -> Unit,
    onBudgetSelected: (String) -> Unit,
    onPartySelected: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SmallChoicePill(
            label = stringResource(if (selectedDiet == null) R.string.onboarding_interactive_diet_any else R.string.onboarding_interactive_diet_vegetarian),
            selected = true,
            modifier = Modifier.weight(1f),
            onClick = { onDietSelected(if (selectedDiet == null) "VEGETARIAN" else null) }
        )
        SmallChoicePill(
            label = stringResource(if (selectedBudget == "MID") R.string.onboarding_interactive_budget_mid else R.string.onboarding_interactive_budget_premium),
            selected = true,
            modifier = Modifier.weight(1f),
            onClick = { onBudgetSelected(if (selectedBudget == "MID") "PREMIUM" else "MID") }
        )
        SmallChoicePill(
            label = stringResource(if (selectedParty == "COUPLE") R.string.onboarding_interactive_party_couple else R.string.onboarding_interactive_party_family),
            selected = true,
            modifier = Modifier.weight(1f),
            onClick = { onPartySelected(if (selectedParty == "COUPLE") "FAMILY" else "COUPLE") }
        )
    }
}

@Composable
private fun SmallChoicePill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) Color(0xFFEFF7FF) else Color.White,
        border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.20f))
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 7.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = PrimaryBlue
        )
    }
}

@Composable
private fun DemoChatCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.94f),
        shadowElevation = 7.dp,
        border = BorderStroke(1.dp, OnboardingLine)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
private fun ChatLine(text: String, fromUser: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 15.dp,
                topEnd = 15.dp,
                bottomStart = if (fromUser) 15.dp else 5.dp,
                bottomEnd = if (fromUser) 5.dp else 15.dp
            ),
            color = if (fromUser) PrimaryBlue else Color(0xFFF7FBFF),
            border = if (fromUser) null else BorderStroke(1.dp, OnboardingLine)
        ) {
            Text(
                text = text,
                modifier = Modifier
                    .widthIn(max = 268.dp)
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelMedium,
                color = if (fromUser) Color.White else Color(0xFF1E293B),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun AssistantCapabilityGrid() {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CapabilityPill(
            stringResource(R.string.onboarding_interactive_cap_place),
            Icons.Outlined.Place,
            OnboardingCoral
        )
        CapabilityPill(
            stringResource(R.string.onboarding_interactive_cap_trip),
            Icons.Outlined.Luggage,
            PrimaryBlue
        )
        CapabilityPill(
            stringResource(R.string.onboarding_interactive_cap_flight),
            Icons.Outlined.Flight,
            OnboardingDeepBlue
        )
        CapabilityPill(
            stringResource(R.string.onboarding_interactive_cap_hotel),
            Icons.Outlined.Hotel,
            Color(0xFF8B63CF)
        )
        CapabilityPill(
            stringResource(R.string.onboarding_interactive_cap_transit),
            Icons.Outlined.Directions,
            OnboardingYellow
        )
        CapabilityPill(
            stringResource(R.string.onboarding_interactive_cap_route),
            Icons.Outlined.Map,
            OnboardingTeal
        )
    }
}

@Composable
private fun CapabilityPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = OnboardingInk
            )
        }
    }
}

@Composable
private fun PermissionRow(
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .background(iconTint.copy(alpha = 0.08f))
            .border(1.dp, iconTint.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (checked) Icons.Filled.Check else Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = OnboardingInk
            )
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = OnboardingMuted)
        }
        PermissionSwitch(checked = checked, color = iconTint)
    }
}

@Composable
private fun PermissionSwitch(
    checked: Boolean,
    color: Color
) {
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (checked) color else Color(0xFFD7E1EE))
            .border(
                width = 1.dp,
                color = if (checked) color.copy(alpha = 0.35f) else Color(0xFFC8D4E4),
                shape = RoundedCornerShape(999.dp)
            )
            .padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
private fun StepIndicator(
    stepIndex: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalSteps) { index ->
            val isDone = index < stepIndex
            val isActive = index == stepIndex
            Box(
                modifier = Modifier
                    .padding(horizontal = 5.dp)
                    .size(if (isActive) 18.dp else 14.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isDone -> Color.White
                            isActive -> Color.White
                            else -> Color.White.copy(alpha = 0.35f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isDone) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}
