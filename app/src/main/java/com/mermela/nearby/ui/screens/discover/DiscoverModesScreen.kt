package com.mermela.nearby.ui.screens.discover

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R

private val TextPrimary = Color(0xFF1C1C1E)
private val TextMuted = Color(0xFF5B5B62)
private val DotInactive = Color(0xFFCFD3DA)
private const val DISCOVER_MODES_ENABLED = false

private data class DiscoverMode(
    val titleRes: Int,
    val descRes: Int,
    val actionRes: Int,
    @DrawableRes val illustration: Int,
    val illustrationScale: Float,
    val accent: Color,
    val gradientTop: Color,
    val gradientBottom: Color,
)

private val discoverModes = listOf(
    DiscoverMode(
        titleRes = R.string.discover_mode_roam_title,
        descRes = R.string.discover_mode_roam_desc,
        actionRes = R.string.discover_mode_roam_action,
        illustration = R.drawable.ill_discovery_travel_mode,
        illustrationScale = 1.4f,
        accent = Color(0xFF2E78EC),
        gradientTop = Color(0xFFE6F0FD),
        gradientBottom = Color(0xFFF4F9FF),
    ),
    DiscoverMode(
        titleRes = R.string.discover_mode_reminder_title,
        descRes = R.string.discover_mode_reminder_desc,
        actionRes = R.string.discover_mode_reminder_action,
        illustration = R.drawable.ill_discovery_saved_reminder,
        illustrationScale = 1f,
        accent = Color(0xFFF2A516),
        gradientTop = Color(0xFFFDF3D9),
        gradientBottom = Color(0xFFFFFBF1),
    ),
    DiscoverMode(
        titleRes = R.string.discover_mode_group_title,
        descRes = R.string.discover_mode_group_desc,
        actionRes = R.string.discover_mode_group_action,
        illustration = R.drawable.ill_discovery_group_trip,
        illustrationScale = 1.85f,
        accent = Color(0xFFE9664D),
        gradientTop = Color(0xFFFDE4DE),
        gradientBottom = Color(0xFFFFF4F1),
    ),
    DiscoverMode(
        titleRes = R.string.discover_mode_personal_title,
        descRes = R.string.discover_mode_personal_desc,
        actionRes = R.string.discover_mode_personal_action,
        illustration = R.drawable.ill_discovery_personalized,
        illustrationScale = 1.4f,
        accent = Color(0xFF8B63CF),
        gradientTop = Color(0xFFEDE3FA),
        gradientBottom = Color(0xFFF9F5FF),
    ),
)

@Composable
fun DiscoverModesScreen(
    onModeAction: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { discoverModes.size },
    )

    val targetMode = discoverModes[pagerState.currentPage]

    val bgTop by animateColorAsState(
        targetValue = targetMode.gradientTop,
        animationSpec = tween(durationMillis = 700),
        label = "bgTop",
    )

    val bgBottom by animateColorAsState(
        targetValue = targetMode.gradientBottom,
        animationSpec = tween(durationMillis = 700),
        label = "bgBottom",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(bgTop, bgBottom),
                ),
            ),
    ) {
        Text(
            text = stringResource(R.string.discover_modes_title),
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .statusBarsPadding()
                .padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = 12.dp,
                ),
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { page ->
            ModePage(
                mode = discoverModes[page],
                number = page + 1,
                onAction = {
                    onModeAction(page)
                },
            )
        }

        PageDots(
            count = discoverModes.size,
            active = pagerState.currentPage,
            activeColor = discoverModes[pagerState.currentPage].accent,
            modifier = Modifier.padding(vertical = 24.dp),
        )
    }
}

@Composable
private fun ModePage(
    mode: DiscoverMode,
    number: Int,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.85f)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.10f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )

            Image(
                painter = painterResource(mode.illustration),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(mode.illustrationScale),
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        ModeChip(
            number = number,
            label = stringResource(mode.titleRes),
            accent = mode.accent,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(mode.titleRes),
            color = TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(mode.descRes),
            color = TextMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 20.sp,
        )

        Spacer(modifier = Modifier.height(20.dp))

        ActionButton(
            label = if (DISCOVER_MODES_ENABLED) stringResource(mode.actionRes)
            else stringResource(R.string.discover_mode_coming_soon),
            accent = mode.accent,
            enabled = DISCOVER_MODES_ENABLED,
            onClick = onAction,
        )
    }
}

@Composable
private fun ModeChip(number: Int, label: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.75f),
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ActionButton(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                if (enabled) Brush.verticalGradient(listOf(lerp(accent, Color.White, 0.16f), accent))
                else Brush.verticalGradient(listOf(Color(0xFFC2C6CF), Color(0xFFA4AAB6))),
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (enabled) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun PageDots(
    count: Int,
    active: Int,
    activeColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val isActive = index == active
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .height(8.dp)
                    .width(if (isActive) 22.dp else 8.dp)
                    .clip(CircleShape)
                    .background(if (isActive) activeColor else DotInactive),
            )
        }
    }
}