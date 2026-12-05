package com.mermela.nearby.ui.screens.roam

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.plugin.animation.MapAnimationOptions
import com.mermela.nearby.R
import com.mermela.nearby.core.roam.RoamSessionService
import com.mermela.nearby.data.remote.dto.nearby.RoamDiscoveryDto
import com.mermela.nearby.domain.model.PlaceCategory
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val PageBg = Color(0xFFF7F7F7)
private val CardBg = Color.White
private val PrimaryBlue = Color(0xFF4285F4)
private val TextPrimary = Color(0xFF1A1A2E)
private val TextMuted = Color(0xFF717171)
private val Rausch = Color(0xFFFF385C)

@Composable
fun RoamLiveScreen(
    onNavigateBack: () -> Unit,
    onShowResult: (sessionId: String) -> Unit = {},
    onOpenPlace: (placeId: String) -> Unit = {},
    viewModel: RoamLiveViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val mapViewportState = rememberMapViewportState()
    var stopDialogVisible by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var infoOpen by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    val lastPoint = state.routePoints.lastOrNull()

    LaunchedEffect(lastPoint, state.discoveries.size) {
        val target = lastPoint ?: state.discoveries
            .firstOrNull { it.lat != null && it.lng != null }
            ?.let { Point.fromLngLat(it.lng!!, it.lat!!) }
        if (target != null) {
            mapViewportState.flyTo(
                CameraOptions.Builder().center(target).zoom(16.0).build(),
                MapAnimationOptions.Builder().duration(800L).build(),
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(PageBg)) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            RoamMap(
                viewportState = mapViewportState,
                routePoints = state.routePoints,
                discoveries = state.discoveries,
                userLocation = lastPoint,
                onMarkerTap = { onOpenPlace(it.placeId) },
                modifier = Modifier.fillMaxSize(),
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleIconButton(icon = Icons.AutoMirrored.Outlined.ArrowBack, onClick = onNavigateBack)
                Spacer(modifier = Modifier.width(10.dp))
                StatusCapsule()
                Spacer(modifier = Modifier.weight(1f))
                Box {
                    CircleIconButton(icon = Icons.Filled.MoreVert, onClick = { menuOpen = true })
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.roam_live_menu_privacy)) },
                            onClick = { menuOpen = false; infoOpen = true },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.roam_live_menu_stop), color = Rausch) },
                            onClick = { menuOpen = false; stopDialogVisible = true },
                        )
                    }
                }
            }

            if (lastPoint != null) {
                CircleIconButton(
                    icon = Icons.Outlined.MyLocation,
                    onClick = {
                        mapViewportState.flyTo(
                            CameraOptions.Builder().center(lastPoint).zoom(16.0).build(),
                            MapAnimationOptions.Builder().duration(500L).build(),
                        )
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                )
            }
        }

        LivePanel(
            endsAtIso = state.session?.endsAt,
            distanceMeters = state.totalDistanceMeters,
            discoveries = state.discoveries,
            categories = state.session?.categories.orEmpty(),
            expanded = expanded,
            onToggleExpand = { expanded = !expanded },
            onOpenPlace = onOpenPlace,
        )
    }

    if (infoOpen) {
        AlertDialog(
            onDismissRequest = { infoOpen = false },
            title = { Text(stringResource(R.string.roam_info_dialog_title), color = TextPrimary, fontWeight = FontWeight.SemiBold) },
            text = { Text(stringResource(R.string.roam_info_dialog_body), color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp) },
            confirmButton = {
                TextButton(onClick = { infoOpen = false }) {
                    Text(stringResource(R.string.roam_info_dialog_ok), color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = CardBg,
            shape = RoundedCornerShape(20.dp),
        )
    }

    if (stopDialogVisible) {
        AlertDialog(
            onDismissRequest = { stopDialogVisible = false },
            title = { Text(stringResource(R.string.roam_off_dialog_title), color = TextPrimary, fontWeight = FontWeight.SemiBold) },
            text = { Text(stringResource(R.string.roam_off_dialog_body), color = TextMuted, fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = {
                    stopDialogVisible = false
                    RoamSessionService.stop(context)
                    onShowResult(viewModel.sessionId)
                }) {
                    Text(stringResource(R.string.roam_off_dialog_confirm), color = Rausch, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { stopDialogVisible = false }) {
                    Text(stringResource(R.string.roam_off_dialog_cancel), color = TextMuted)
                }
            },
            containerColor = CardBg,
            shape = RoundedCornerShape(20.dp),
        )
    }
}

@Composable
private fun StatusCapsule() {
    val infinite = rememberInfiniteTransition(label = "roam-live-pulse")
    val alpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "roam-live-dot",
    )
    Surface(color = CardBg, shape = RoundedCornerShape(999.dp), shadowElevation = 3.dp) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(PrimaryBlue.copy(alpha = alpha)))
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = stringResource(R.string.roam_live_status_active),
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun CircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(color = CardBg, shape = CircleShape, shadowElevation = 3.dp, modifier = modifier) {
        IconButton(onClick = onClick) {
            Icon(imageVector = icon, contentDescription = null, tint = TextPrimary)
        }
    }
}

@Composable
private fun LivePanel(
    endsAtIso: String?,
    distanceMeters: Double,
    discoveries: List<RoamDiscoveryDto>,
    categories: List<String>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenPlace: (String) -> Unit,
) {
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(endsAtIso) {
        while (true) {
            nowMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000L)
        }
    }
    val countdown = remember(nowMs, endsAtIso) {
        if (endsAtIso == null) "--:--" else formatCountdown(endsAtIso, nowMs)
    }

    Surface(
        color = CardBg,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        shadowElevation = 14.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onToggleExpand).padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiveMetric(stringResource(R.string.roam_live_metric_remaining), countdown)
                Spacer(modifier = Modifier.width(28.dp))
                LiveMetric(stringResource(R.string.roam_live_metric_distance), formatDistance(distanceMeters))
                Spacer(modifier = Modifier.width(28.dp))
                LiveMetric(stringResource(R.string.roam_session_metric_discoveries), discoveries.size.toString())
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = TextMuted,
                )
            }

            if (discoveries.isEmpty()) {
                EmptyListeningState(categories)
                Spacer(modifier = Modifier.height(16.dp))
            } else {
                Text(
                    text = stringResource(R.string.roam_result_places_header),
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = if (expanded) 360.dp else 156.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    discoveries.forEach { d ->
                        LiveDiscoveryRow(d, onClick = { onOpenPlace(d.placeId) })
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun LiveMetric(label: String, value: String) {
    Column {
        Text(text = value, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        Text(text = label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyListeningState(categories: List<String>) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)) {
        Text(
            text = stringResource(R.string.roam_live_empty_title),
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.roam_live_empty_body),
            color = TextMuted,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 18.sp,
        )
        if (categories.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                categories.forEach { key ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(PrimaryBlue.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = roamCategoryLabel(key),
                            color = PrimaryBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveDiscoveryRow(d: RoamDiscoveryDto, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!d.photo.isNullOrBlank()) {
            AsyncImage(
                model = d.photo,
                contentDescription = null,
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(PrimaryBlue.copy(alpha = 0.10f)))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = d.name,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            val sub = buildString {
                if (!d.category.isNullOrBlank()) append(d.category)
                val time = formatDiscoveredTime(d.discoveredAt)
                if (time != null) {
                    if (isNotEmpty()) append(" · ")
                    append(stringResource(R.string.roam_live_discovered_at, time))
                }
                d.distanceM?.let {
                    if (isNotEmpty()) append(" · ")
                    append(formatDistance(it))
                }
            }
            Text(
                text = sub,
                color = TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun roamCategoryLabel(token: String): String {
    val placeCategory = runCatching { PlaceCategory.valueOf(token.uppercase()) }.getOrNull() ?: return token
    return stringResource(placeCategory.nameRes)
}

private fun formatDistance(meters: Double): String =
    if (meters >= 1000) "%.1f km".format(meters / 1000.0) else "%.0f m".format(meters)

private fun formatDiscoveredTime(iso: String): String? = runCatching {
    DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault()).format(Instant.parse(iso))
}.getOrNull()

private fun formatCountdown(endsAtIso: String, nowMs: Long): String {
    return runCatching {
        val ends = Instant.parse(endsAtIso).toEpochMilli()
        val remainingMs = (ends - nowMs).coerceAtLeast(0L)
        val h = remainingMs / 3_600_000L
        val m = (remainingMs % 3_600_000L) / 60_000L
        val s = (remainingMs % 60_000L) / 1000L
        if (h > 0) "%02d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }.getOrDefault("--:--")
}
