package com.mermela.nearby.ui.screens.travel.recap

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import coil.compose.AsyncImage
import com.mermela.nearby.R
import com.mermela.nearby.data.trips.AssistantTripDto
import com.mermela.nearby.ui.screens.travel.INTEREST_LABEL
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Primary = Color(0xFF4285F4)
private val TextPrimary = Color(0xFF1A1A2E)
private val TextMuted = Color(0xFF717171)
private val ScreenBg = Color(0xFFF4F6FB)
private val Green = Color(0xFF34A853)

@Composable
fun TripRecapOverlay(
    trip: AssistantTripDto,
    onClose: () -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val dialogView = LocalView.current
        androidx.compose.runtime.SideEffect {
            (dialogView.parent as? DialogWindowProvider)?.window?.let { w ->
                w.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
                w.statusBarColor = android.graphics.Color.TRANSPARENT
                w.navigationBarColor = android.graphics.Color.TRANSPARENT
            }
        }

        val visitedStops = remember(trip) { trip.days.flatMap { it.stops }.filter { it.visited } }
        val placesCount = visitedStops.size
        val walkMeters = remember(trip) { trip.days.sumOf { it.walkingMeters ?: 0 } }
        val heroStops = remember(visitedStops) { visitedStops.filter { it.isHero && !it.photoUrl.isNullOrBlank() } }
        val categories = remember(visitedStops) {
            val counter = linkedMapOf<String, Int>()
            visitedStops.forEach { s -> s.matchedInterests.distinct().forEach { k -> counter[k] = (counter[k] ?: 0) + 1 } }
            counter.entries.sortedByDescending { it.value }.take(6).map { it.key to it.value }
        }
        val heroPhoto = trip.coverPhotoUrl?.takeIf { it.isNotBlank() }
            ?: heroStops.firstOrNull()?.photoUrl
            ?: visitedStops.firstOrNull { !it.photoUrl.isNullOrBlank() }?.photoUrl
        val dateRange = remember(trip) { recapDateRange(trip.startDate, trip.totalDays) }

        Box(modifier = Modifier.fillMaxSize().background(ScreenBg)) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                RecapHero(
                    photoUrl = heroPhoto,
                    title = trip.title.ifBlank { trip.destination },
                    destination = trip.destination,
                    dateRange = dateRange,
                    partySize = trip.partySize,
                    onClose = onClose,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RecapStat(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.CalendarMonth,
                        value = trip.totalDays.toString(),
                        label = stringResource(R.string.trip_recap_stat_days),
                    )
                    RecapStat(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.Place,
                        value = placesCount.toString(),
                        label = stringResource(R.string.trip_recap_stat_places),
                    )
                    if (walkMeters > 0) {
                        RecapStat(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.DirectionsWalk,
                            value = distanceValue(walkMeters),
                            label = stringResource(R.string.trip_recap_stat_distance),
                        )
                    }
                }

                if (categories.isNotEmpty()) {
                    RecapCategories(categories)
                }

                if (heroStops.isNotEmpty()) {
                    RecapHighlights(heroStops)
                }

                Spacer(Modifier.height(40.dp))
            }
        }
    }
}

@Composable
private fun RecapHero(
    photoUrl: String?,
    title: String,
    destination: String,
    dateRange: String?,
    partySize: Int?,
    onClose: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth().height(340.dp)) {
        if (photoUrl != null) {
            AsyncImage(
                model = photoUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Primary, Color(0xFF1A2A52))),
                ),
            )
        }
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.30f),
                    0.45f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.82f),
                ),
            ),
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 8.dp, end = 16.dp)
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.40f))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Close,
                contentDescription = stringResource(R.string.trip_recap_close),
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }

        Column(modifier = Modifier.align(Alignment.BottomStart).padding(start = 20.dp, end = 20.dp, bottom = 22.dp)) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Green.copy(alpha = 0.92f))
                    .padding(horizontal = 11.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    stringResource(R.string.trip_status_completed_badge),
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                title,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                recapMetaLine(destination, dateRange, partySize),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RecapStat(
    modifier: Modifier,
    icon: ImageVector,
    value: String,
    label: String,
) {
    Column(
        modifier = modifier
            .shadow(3.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = Primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(8.dp))
        Text(value, color = TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(2.dp))
        Text(label, color = TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun RecapCategories(categories: List<Pair<String, Int>>) {
    val maxCount = categories.maxOf { it.second }.coerceAtLeast(1)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp)
            .shadow(3.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(18.dp),
    ) {
        Text(
            stringResource(R.string.trip_recap_categories_title),
            color = TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(14.dp))
        categories.forEachIndexed { index, (key, count) ->
            if (index > 0) Spacer(Modifier.height(11.dp))
            val label = INTEREST_LABEL[key]?.let { stringResource(it) } ?: key
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(96.dp),
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Primary.copy(alpha = 0.10f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(count.toFloat() / maxCount)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Primary),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(count.toString(), color = Primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RecapHighlights(stops: List<com.mermela.nearby.data.trips.TripStopDto>) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp)) {
        Text(
            stringResource(R.string.trip_recap_highlights_title),
            color = TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 20.dp),
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            stops.forEach { stop ->
                Box(
                    modifier = Modifier
                        .width(132.dp)
                        .height(168.dp)
                        .shadow(3.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White),
                ) {
                    AsyncImage(
                        model = stop.photoUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                0.45f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.78f),
                            ),
                        ),
                    )
                    Text(
                        stop.name,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun recapMetaLine(destination: String, dateRange: String?, partySize: Int?): String {
    val parts = buildList {
        if (destination.isNotBlank()) add(destination)
        if (dateRange != null) add(dateRange)
        if (partySize != null) add(stringResource(R.string.trip_party_count, partySize))
    }
    return parts.joinToString("  ·  ")
}

private fun distanceValue(meters: Int): String =
    if (meters >= 1000) String.format(Locale.getDefault(), "%.1f km", meters / 1000.0)
    else "$meters m"

private fun recapDateRange(startDate: String?, totalDays: Int): String? {
    if (startDate.isNullOrBlank()) return null
    val start = runCatching { LocalDate.parse(startDate) }.getOrNull() ?: return null
    val end = start.plusDays((totalDays - 1).coerceAtLeast(0).toLong())
    val fmt = DateTimeFormatter.ofPattern("d MMM")
    return "${start.format(fmt)} - ${end.format(fmt)}"
}
