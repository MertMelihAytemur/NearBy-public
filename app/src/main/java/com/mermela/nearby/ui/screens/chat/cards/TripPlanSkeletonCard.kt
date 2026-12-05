package com.mermela.nearby.ui.screens.chat.cards

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.mermela.nearby.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

private val skeletonJson = Json { ignoreUnknownKeys = true }
private val SkPrimary = Color(0xFF4285F4)
private val SkTextPrimary = Color(0xFF1A1A2E)
private val SkTextMuted = Color(0xFF717171)
private val SkHairline = Color(0xFFEBEBEB)
private val SkShimmerA = Color(0xFFF2F2F4)
private val SkShimmerB = Color(0xFFE7E7EB)

@Composable
fun TripPlanSkeletonCard(
    rawJson: String,
    modifier: Modifier = Modifier,
) {
    val parsed = remember(rawJson) {
        runCatching { skeletonJson.parseToJsonElement(rawJson).jsonObject }.getOrNull()
    }
    val destination = parsed.str("destination").orEmpty()
    val totalDays = (parsed.int("totalDays") ?: 3).coerceIn(1, 14)
    val title = if (destination.isBlank()) {
        stringResource(R.string.trip_skeleton_title_empty)
    } else {
        stringResource(R.string.trip_skeleton_title_with_destination, destination)
    }
    val subtitle = stringResource(R.string.trip_skeleton_subtitle)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(SkPrimary.copy(alpha = 0.10f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Map, null, tint = SkPrimary, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = SkTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, color = SkTextMuted, fontSize = 12.sp)
                }
                PulsingDot()
            }
            Spacer(Modifier.height(14.dp))

            repeat(totalDays) { idx ->
                if (idx > 0) {
                    HorizontalDivider(thickness = 1.dp, color = SkHairline, modifier = Modifier.padding(vertical = 6.dp))
                }
                DaySkeletonRow(dayIdx = idx + 1)
            }
        }
    }
}

@Composable
private fun DaySkeletonRow(dayIdx: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(SkPrimary.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "$dayIdx",
                color = SkPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ShimmerBar(widthFraction = 0.55f, heightDp = 12)
            ShimmerBar(widthFraction = 0.86f, heightDp = 11)
            ShimmerBar(widthFraction = 0.74f, heightDp = 11)
            ShimmerBar(widthFraction = 0.62f, heightDp = 11)
        }
    }
}

@Composable
private fun ShimmerBar(widthFraction: Float, heightDp: Int) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 1400, easing = LinearEasing)),
        label = "skeleton-shift",
    )
    Box(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(heightDp.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(SkShimmerA, SkShimmerB, SkShimmerA),
                    start = Offset(shift - 600f, 0f),
                    end = Offset(shift, 200f),
                ),
            ),
    )
}

@Composable
private fun PulsingDot() {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 900, easing = LinearEasing), repeatMode = androidx.compose.animation.core.RepeatMode.Reverse),
        label = "pulse-alpha",
    )
    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(SkPrimary.copy(alpha = alpha)),
    )
}

private fun JsonObject?.str(key: String): String? {
    val prim = this?.get(key) as? JsonPrimitive ?: return null
    if (!prim.isString) return null
    return prim.content.takeIf { it.isNotBlank() && it != "null" }
}

private fun JsonObject?.int(key: String): Int? =
    (this?.get(key) as? JsonPrimitive)?.intOrNull
