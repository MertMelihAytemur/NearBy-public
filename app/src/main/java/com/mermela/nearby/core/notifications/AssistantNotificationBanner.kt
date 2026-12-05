package com.mermela.nearby.core.notifications

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.mermela.nearby.R
import com.mermela.nearby.ui.navigation.AssistantRoute
import com.mermela.nearby.ui.theme.BrandIconBackgroundBrush
import kotlinx.coroutines.launch

@Composable
fun AssistantNotificationBanner(
    navController: NavController,
    modifier: Modifier = Modifier,
) {
    val store = rememberAssistantNotificationStore()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val onAssistantRoute = currentDestination?.hierarchy?.any {
        it.hasRoute(AssistantRoute::class)
    } == true

    var visibleBanner by remember { mutableStateOf<BannerEvent?>(null) }
    val latestOnAssistantRoute by rememberUpdatedState(onAssistantRoute)
    LaunchedEffect(store) {
        store.bannerEvents.collect { event ->
            if (!latestOnAssistantRoute) visibleBanner = event
        }
    }

    LaunchedEffect(onAssistantRoute) {
        if (onAssistantRoute) visibleBanner = null
    }

    // Two-layer overlay:
    //   - scrim (full-screen, dark alpha, tap dismisses)
    //   - banner (TopCenter, slides in from top)
    //
    // Both fade in together so the banner feels "in focus" — same
    // treatment as the Discover search bar focus state. Without the
    // scrim the banner felt like it floated on top of equal-attention
    // chrome; with it, the rest of the UI clearly recedes.
    Box(modifier = modifier) {
        val isVisible = visibleBanner != null && !onAssistantRoute
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { visibleBanner = null },
                    ),
            )
        }

        AnimatedVisibility(
            visible = isVisible,
            enter = slideInVertically(tween(260)) { -it } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(220)) { -it } + fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            visibleBanner?.let { banner ->
                BannerContent(
                    preview = banner.preview,
                    onTap = {
                        visibleBanner = null
                        store.requestExpand()
                        navController.navigate(AssistantRoute) {
                            popUpTo(AssistantRoute) {
                                inclusive = false
                                saveState = false
                            }
                            launchSingleTop = true
                            restoreState = false
                        }
                    },
                    onDismiss = { visibleBanner = null },
                )
            }
        }
    }
}

private val AirbnbRausch = Color(0xFFFF385C)

@Composable
private fun BannerContent(
    preview: String,
    onTap: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var isExpanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(200),
        label = "banner-chevron",
    )
    // Swipe-up-to-dismiss state. Track the banner's measured height so
    // we can animate it fully off-screen at the top, and a draggable
    // Y offset clamped to negative values (only upward drag matters —
    // dragging down would push the card into the status bar). At drag
    // end: if past 40% of the banner's height, finish the animation
    // off-screen and call onDismiss; otherwise spring back.
    var bannerHeightPx by remember { mutableStateOf(0) }
    val offsetY = remember { Animatable(0f) }

    val bannerShape = RoundedCornerShape(16.dp)
    // Modifier.shadow(clip = false) — default `clip = true` was
    // producing the rectangular shadow halo Mert flagged behind the
    // rounded corners. With clip disabled the shadow follows the
    // shape's outline only, no rectangular bound bleed.
    Surface(
        modifier = Modifier
            .statusBarsPadding()
            .offset { IntOffset(0, offsetY.value.toInt()) }
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .fillMaxWidth()
            .onSizeChanged { bannerHeightPx = it.height }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val next = (offsetY.value + dragAmount).coerceAtMost(0f)
                        scope.launch { offsetY.snapTo(next) }
                    },
                    onDragEnd = {
                        val dismissThreshold = -bannerHeightPx * 0.4f
                        scope.launch {
                            if (offsetY.value <= dismissThreshold && bannerHeightPx > 0) {
                                offsetY.animateTo(
                                    targetValue = -bannerHeightPx.toFloat() - with(density) { 24.dp.toPx() },
                                    animationSpec = tween(220),
                                )
                                onDismiss()
                                offsetY.snapTo(0f)
                            } else {
                                offsetY.animateTo(0f, tween(220))
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { offsetY.animateTo(0f, tween(220)) }
                    },
                )
            }
            .animateContentSize(animationSpec = tween(220))
            .shadow(
                elevation = 22.dp,
                shape = bannerShape,
                clip = false,
                spotColor = Color.Black.copy(alpha = 0.35f),
                ambientColor = Color.Black.copy(alpha = 0.14f),
            ),
        shape = bannerShape,
        color = Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        onClick = onTap,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(R.mipmap.ic_launcher_round)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(BrandIconBackgroundBrush, CircleShape),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.assistant_brand_name),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF222222),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(R.string.assistant_banner_subtitle),
                        fontSize = 13.sp,
                        color = Color(0xFF717171),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                IconButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(
                            if (isExpanded) R.string.assistant_sheet_collapse
                            else R.string.assistant_sheet_expand
                        ),
                        tint = Color(0xFF717171),
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(chevronRotation),
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(AirbnbRausch, CircleShape),
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(140)),
            ) {
                Text(
                    text = preview,
                    fontSize = 13.sp,
                    color = Color(0xFF444444),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 10.dp, start = 52.dp),
                )
            }
        }
    }
}
