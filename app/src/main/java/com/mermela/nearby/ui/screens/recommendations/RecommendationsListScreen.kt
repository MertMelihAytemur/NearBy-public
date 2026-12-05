package com.mermela.nearby.ui.screens.recommendations

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mermela.nearby.R
import com.mermela.nearby.data.remote.dto.nearby.RecommendationDto

private val PageBg = Color(0xFFF7F7F7)
private val CardBg = Color.White
private val Hairline = Color(0xFFEBEBEB)
private val PrimaryBlue = Color(0xFF4285F4)
private val UnreadDot = Color(0xFF4285F4)
private val TextPrimary = Color(0xFF1A1A2E)
private val TextSecondary = Color(0xFF444452)
private val TextMuted = Color(0xFF717171)

@Composable
fun RecommendationsListScreen(
    onBack: () -> Unit,
    onItemClick: (RecommendationDto) -> Unit,
    viewModel: RecommendationsListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val permissionGate = rememberNotificationPermissionGate()

    RecommendationsPermissionDialog(
        visible = permissionGate.visible,
        onDismiss = { permissionGate.onDismiss() },
    )

    Scaffold(
        topBar = {
            ListTopBar(
                unreadCount = state.unreadCount,
                onBack = onBack,
            )
        },
        containerColor = PageBg,
    ) { innerPad ->
        when {
            state.isLoading && state.items.isEmpty() -> LoadingState(innerPad)
            state.items.isEmpty() && state.errorKey == null -> EmptyState(innerPad)
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPad),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.items, key = { it.id }) { rec ->
                    RecommendationRow(
                        rec = rec,
                        onClick = {
                            viewModel.markRead(rec.id)
                            onItemClick(rec)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ListTopBar(unreadCount: Int, onBack: () -> Unit) {
    Surface(color = PageBg, shadowElevation = 0.dp) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.rec_detail_back),
                        tint = TextPrimary,
                    )
                }
                Text(
                    text = stringResource(R.string.rec_list_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (unreadCount > 0) {
                    UnreadCountChip(unreadCount)
                }
            }
            HorizontalDivider(thickness = 1.dp, color = Hairline)
        }
    }
}

@Composable
private fun UnreadCountChip(count: Int) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(PrimaryBlue.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(
            text = stringResource(R.string.rec_list_unread_label, count),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = PrimaryBlue,
        )
    }
}

@Composable
private fun LoadingState(padding: PaddingValues) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(6) { ShimmerRecommendationRow() }
    }
}

@Composable
private fun ShimmerRecommendationRow() {
    val brush = rememberRecommendationShimmerBrush()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBg,
        shadowElevation = 3.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, Hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(brush),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(brush),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(brush),
            )
        }
    }
}

@Composable
private fun rememberRecommendationShimmerBrush(): androidx.compose.ui.graphics.Brush {
    val infinite = androidx.compose.animation.core.rememberInfiniteTransition(label = "rec-shimmer")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(
                durationMillis = 1400,
                easing = androidx.compose.animation.core.LinearEasing
            ),
        ),
        label = "rec-shimmer-shift",
    )
    return androidx.compose.ui.graphics.Brush.linearGradient(
        colors = listOf(
            Color(0xFFF2F2F4),
            Color(0xFFE7E7EB),
            Color(0xFFF2F2F4),
        ),
        start = androidx.compose.ui.geometry.Offset(shift - 600f, 0f),
        end = androidx.compose.ui.geometry.Offset(shift, 200f),
    )
}

@Composable
private fun EmptyState(padding: PaddingValues) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Outlined.NotificationsNone,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(56.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.rec_list_empty_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.rec_list_empty_body),
                fontSize = 13.sp,
                color = TextMuted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun RecommendationRow(
    rec: RecommendationDto,
    onClick: () -> Unit,
) {
    val isUnread = rec.status in setOf("pending", "delivered")
    val title = resolveTitle(rec).let { stringResource(it.resId, *it.args) }
    val subtitle = resolveSubtitle(rec)?.let { stringResource(it.resId, *it.args) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBg,
        shadowElevation = 3.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, Hairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isUnread) TextPrimary else TextSecondary,
                    maxLines = 2,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = TextMuted,
                        maxLines = 1,
                    )
                }
            }
            if (isUnread) {
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(UnreadDot),
                )
            }
        }
    }
}
