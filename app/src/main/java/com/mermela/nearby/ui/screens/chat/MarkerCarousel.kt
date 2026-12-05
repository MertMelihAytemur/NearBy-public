package com.mermela.nearby.ui.screens.chat

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mermela.nearby.R
import com.mermela.nearby.domain.MarkerState
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val CardBg = Color.White
private val CardBorder = Color(0xFFECECEC)
private val TextPrimary = Color(0xFF222222)
private val TextMuted = Color(0xFF717171)
private val ThumbPlaceholder = Color(0xFFEDEDED)
private val RatingYellow = Color(0xFFFFB400)
private val RankBadge = Color(0xFFE0832E)
private val Rausch = Color(0xFFFF385C)

private val PhotoSize = 64.dp

@Composable
fun MarkerResultList(
    markers: List<MarkerState>,
    onMarkerTap: (MarkerState) -> Unit,
    modifier: Modifier = Modifier,
    loadingMore: Boolean = false,
    targetTotal: Int? = null,
    savedPlaceIds: Set<String> = emptySet(),
    onToggleSaved: (MarkerState) -> Unit = {},
    userLatitude: Double? = null,
    userLongitude: Double? = null,
) {
    val shimmerCount = when {
        targetTotal != null -> (targetTotal - markers.size).coerceAtLeast(0)
        loadingMore -> 3
        else -> 0
    }
    if (markers.isEmpty() && shimmerCount == 0) return
    // Distance ref: user when near the cluster (near-me), else the centroid (remote city — user distance would be useless).
    val ref = remember(markers, userLatitude, userLongitude) {
        if (markers.isEmpty()) {
            null
        } else {
            val cLat = markers.map { it.latitude }.average()
            val cLng = markers.map { it.longitude }.average()
            val userNear = userLatitude != null && userLongitude != null &&
                haversineMeters(userLatitude, userLongitude, cLat, cLng) < 40_000.0
            if (userNear) DistanceRef(userLatitude!!, userLongitude!!, allowWalk = true)
            else DistanceRef(cLat, cLng, allowWalk = false)
        }
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        markers.forEachIndexed { index, marker ->
            MarkerRowCard(
                rank = index + 1,
                marker = marker,
                saved = marker.placeId in savedPlaceIds,
                proximity = proximityText(marker, ref),
                onClick = { onMarkerTap(marker) },
                onToggleSaved = { onToggleSaved(marker) },
            )
        }
        repeat(shimmerCount) { ShimmerRow() }
    }
}

private data class DistanceRef(val lat: Double, val lng: Double, val allowWalk: Boolean)

@Composable
private fun MarkerRowCard(
    rank: Int,
    marker: MarkerState,
    saved: Boolean,
    proximity: String?,
    onClick: () -> Unit,
    onToggleSaved: () -> Unit,
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        color = CardBg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().pressScale(interaction),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(modifier = Modifier.size(PhotoSize)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ThumbPlaceholder),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!marker.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = marker.photoUrl,
                            contentDescription = marker.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Place,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(RankBadge),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$rank",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = marker.name,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    marker.rating?.let { rating ->
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = RatingYellow,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatRating(rating),
                            color = TextMuted,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    val metaTail = listOfNotNull(
                        marker.area?.takeIf { it.isNotBlank() },
                        proximity,
                    ).joinToString("  ·  ")
                    if (metaTail.isNotBlank()) {
                        Text(
                            text = if (marker.rating != null) "  ·  $metaTail" else metaTail,
                            color = TextMuted,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                marker.rationale?.takeIf { it.isNotBlank() }?.let { rationale ->
                    Text(
                        text = rationale,
                        color = TextPrimary.copy(alpha = 0.72f),
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .bounceClick { onToggleSaved() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = null,
                    tint = if (saved) Rausch else TextMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ShimmerRow() {
    val infinite = rememberInfiniteTransition(label = "marker-shimmer")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "marker-shimmer-shift",
    )
    val gradient = Brush.linearGradient(
        colors = listOf(Color(0xFFEDEDED), Color(0xFFF7F7F7), Color(0xFFEDEDED)),
        start = Offset(x = -200f + shift * 700f, y = 0f),
        end = Offset(x = -50f + shift * 700f, y = 0f),
    )
    Surface(
        color = CardBg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(PhotoSize)
                    .clip(RoundedCornerShape(12.dp))
                    .background(gradient),
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f).padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.fillMaxWidth(0.6f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(gradient))
                Box(Modifier.fillMaxWidth(0.4f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(gradient))
                Box(Modifier.fillMaxWidth(0.85f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(gradient))
            }
        }
    }
}

private fun formatRating(value: Double): String = String.format("%.1f", value)

@Composable
private fun proximityText(marker: MarkerState, ref: DistanceRef?): String? {
    // Distance only makes sense for a near-me search. For a remote city the
    // area label carries the "where", not a meaningless centroid distance.
    if (ref == null || !ref.allowWalk) return null
    val meters = haversineMeters(ref.lat, ref.lng, marker.latitude, marker.longitude)
    if (meters < 30) return null
    return when {
        meters <= 1500 -> {
            val minutes = (meters / 80.0).roundToInt().coerceAtLeast(1)
            stringResource(R.string.assistant_walk_minutes, minutes)
        }
        meters < 10000 -> stringResource(R.string.assistant_distance_km, String.format("%.1f", meters / 1000.0))
        else -> stringResource(R.string.assistant_distance_km, (meters / 1000.0).roundToInt().toString())
    }
}

private fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLng / 2) * sin(dLng / 2)
    return r * 2 * atan2(sqrt(a), sqrt(1 - a))
}
