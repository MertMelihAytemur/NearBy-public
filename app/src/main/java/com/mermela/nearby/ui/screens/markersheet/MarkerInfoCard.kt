package com.mermela.nearby.ui.screens.markersheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import com.mermela.nearby.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mermela.nearby.domain.MarkerState

private val Rausch = Color(0xFFFF385C)
private val TextPrimary = Color(0xFF222222)
private val TextMuted = Color(0xFF717171)
private val ThumbPlaceholder = Color(0xFFEDEDED)
private val RatingYellow = Color(0xFFFFB400)

@Composable
fun MarkerCarousel(
    markers: List<MarkerState>,
    selected: MarkerState?,
    savedPlaceIds: Set<String>,
    onPageFocused: (MarkerState) -> Unit,
    onBookmarkToggle: () -> Unit,
    onOpenDetail: (placeId: String) -> Unit,
    onDismiss: () -> Unit,
    bottomPadding: Dp,
    userLatitude: Double? = null,
    userLongitude: Double? = null,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = selected != null && markers.isNotEmpty(),
        enter = slideInVertically(animationSpec = tween(220)) { it } + fadeIn(tween(180)),
        exit = slideOutVertically(animationSpec = tween(180)) { it } + fadeOut(tween(140)),
        modifier = modifier,
    ) {
        if (markers.isEmpty()) return@AnimatedVisibility
        // Distance ref: user when near the cluster (near-me), else the centroid (remote city — user distance would read "1704 km").
        val (refLat, refLng) = remember(markers, userLatitude, userLongitude) {
            val cLat = markers.map { it.latitude }.average()
            val cLng = markers.map { it.longitude }.average()
            val near = userLatitude != null && userLongitude != null &&
                haversineKm(userLatitude, userLongitude, cLat, cLng) < 40.0
            if (near) (userLatitude!! to userLongitude!!) else (cLat to cLng)
        }
        val selId = selected?.placeId
        val realCount = markers.size
        // Infinite loop: page through a large virtual range and map back
        // with `% realCount`, so reaching the end wraps to the start. A
        // single marker has nothing to loop, so it stays a 1-page strip.
        val loop = realCount > 1
        val virtualCount = if (loop) realCount * 1000 else realCount
        val initial = remember(markers) {
            val selIdx = markers.indexOfFirst { it.placeId == selId }.coerceAtLeast(0)
            if (loop) {
                val mid = virtualCount / 2
                mid - (mid % realCount) + selIdx
            } else {
                selIdx
            }
        }
        val pagerState = rememberPagerState(initialPage = initial, pageCount = { virtualCount })

        // External selection (marker tapped on the map) → scroll to the
        // nearest page congruent to that marker so the strip doesn't jump
        // across the whole virtual range.
        LaunchedEffect(selId, realCount) {
            val selIdx = markers.indexOfFirst { it.placeId == selId }
            if (selIdx < 0) return@LaunchedEffect
            val cur = pagerState.currentPage
            if (!loop) {
                if (selIdx != cur) pagerState.animateScrollToPage(selIdx)
                return@LaunchedEffect
            }
            if (cur % realCount == selIdx) return@LaunchedEffect
            var target = (cur - cur % realCount) + selIdx
            if (target - cur > realCount / 2) target -= realCount
            else if (cur - target > realCount / 2) target += realCount
            pagerState.animateScrollToPage(target.coerceIn(0, virtualCount - 1))
        }
        // User swipe → focus that marker (pan + highlight).
        LaunchedEffect(pagerState, markers) {
            snapshotFlow { pagerState.settledPage }.collect { page ->
                markers.getOrNull(page % realCount)?.let { m ->
                    if (m.placeId != selId) onPageFocused(m)
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth().padding(bottom = bottomPadding)) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(end = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Surface(color = Color.White, shape = CircleShape, shadowElevation = 4.dp, modifier = Modifier.size(30.dp)) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.marker_cd_close),
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 20.dp),
                pageSpacing = 8.dp,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                val m = markers[page % realCount]
                MarkerCard(
                    marker = m,
                    saved = m.placeId in savedPlaceIds,
                    onClick = { onOpenDetail(m.placeId) },
                    onBookmarkToggle = onBookmarkToggle,
                    userLatitude = refLat,
                    userLongitude = refLng,
                )
            }
        }
    }
}

@Composable
private fun MarkerCard(
    marker: MarkerState,
    saved: Boolean,
    onClick: () -> Unit,
    onBookmarkToggle: () -> Unit,
    userLatitude: Double?,
    userLongitude: Double?,
) {
    val cardShape = RoundedCornerShape(20.dp)
    val distance = remember(
        marker.placeId, userLatitude, userLongitude,
        marker.anchorLat, marker.anchorLng, marker.anchorName, marker.isAnchor,
    ) {
        val anchorLat = marker.anchorLat
        val anchorLng = marker.anchorLng
        when {
            anchorLat != null && anchorLng != null && !marker.isAnchor -> DistanceLabel(
                km = haversineKm(anchorLat, anchorLng, marker.latitude, marker.longitude),
                suffix = marker.anchorName,
            )
            userLatitude != null && userLongitude != null -> DistanceLabel(
                km = haversineKm(userLatitude, userLongitude, marker.latitude, marker.longitude),
                suffix = null,
            )
            else -> null
        }
    }
    Surface(
        onClick = onClick,
        color = Color.White,
        shape = cardShape,
        shadowElevation = 6.dp,
        // Fixed height so every card in the strip is identical — a 1-line
        // vs 2-line name no longer makes neighbours taller/shorter.
        modifier = Modifier.fillMaxWidth().height(96.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Thumbnail(url = marker.photoUrl)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = marker.name,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                marker.address?.takeIf { it.isNotBlank() }?.let { addr ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = addr,
                        color = TextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    marker.rating?.let { r ->
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = RatingYellow,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(formatRating(r), color = TextMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        marker.ratingCount?.takeIf { it > 0 }?.let { rc ->
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("(${formatRatingCount(rc)})", color = TextMuted, fontSize = 12.sp)
                        }
                    }
                    distance?.let { (km, _) ->
                        if (marker.rating != null) {
                            Text("  ·  ", color = TextMuted, fontSize = 12.sp)
                        }
                        Text(formatDistance(km), color = TextMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            IconButton(onClick = onBookmarkToggle) {
                Icon(
                    imageVector = if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(
                        if (saved) R.string.assistant_action_saved else R.string.assistant_action_save
                    ),
                    tint = if (saved) Rausch else TextMuted,
                )
            }
        }
    }
}

@Composable
private fun Thumbnail(url: String?) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ThumbPlaceholder),
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private data class DistanceLabel(val km: Double, val suffix: String?)

private fun formatRating(value: Double): String = String.format("%.1f", value)

private fun formatRatingCount(count: Int): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format("%.1fk", count / 1_000.0)
    else -> count.toString()
}

private fun formatDistance(km: Double): String = when {
    km < 1.0 -> String.format("%d m", (km * 1000).toInt())
    km < 10.0 -> String.format("%.1f km", km)
    else -> String.format("%d km", km.toInt())
}

/**
 * Great-circle distance in km. Standard haversine. Earth radius
 * mean = 6371 km. Inputs are degrees, output is kilometers.
 */
private fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = kotlin.math.sin(dLat / 2).let { it * it } +
        kotlin.math.cos(Math.toRadians(lat1)) *
        kotlin.math.cos(Math.toRadians(lat2)) *
        kotlin.math.sin(dLng / 2).let { it * it }
    val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    return r * c
}
