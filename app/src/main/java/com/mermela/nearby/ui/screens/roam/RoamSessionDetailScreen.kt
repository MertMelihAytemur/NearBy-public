package com.mermela.nearby.ui.screens.roam

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.plugin.animation.MapAnimationOptions
import com.mermela.nearby.R
import com.mermela.nearby.data.remote.dto.nearby.RoamSessionDto
import com.mermela.nearby.domain.model.PlaceCategory
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private val CardBg = Color.White
private val Hairline = Color(0xFFEBEBEB)
private val PrimaryBlue = Color(0xFF4285F4)
private val TextPrimary = Color(0xFF1A1A2E)
private val TextMuted = Color(0xFF717171)
private val Rausch = Color(0xFFFF385C)
private val LiveGreen = Color(0xFF34A853)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoamSessionDetailScreen(
    onNavigateBack: () -> Unit,
    onOpenLive: (sessionId: String) -> Unit = {},
    viewModel: RoamSessionDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var deleteDialogVisible by remember { mutableStateOf(false) }
    var optionsSheetVisible by remember { mutableStateOf(false) }
    var renameDialogVisible by remember { mutableStateOf(false) }
    val mapViewportState = rememberMapViewportState()
    val scaffoldState = rememberBottomSheetScaffoldState()

    LaunchedEffect(state.routePoints.size, state.discoveries.size) {
        val pts = buildList {
            addAll(state.routePoints)
            state.discoveries.forEach { d ->
                val la = d.lat; val ln = d.lng
                if (la != null && ln != null) add(Point.fromLngLat(ln, la))
            }
        }
        runCatching {
            if (pts.size == 1) {
                mapViewportState.flyTo(
                    CameraOptions.Builder().center(pts.first()).zoom(15.0).build(),
                    MapAnimationOptions.Builder().duration(300L).build(),
                )
            } else if (pts.size > 1) {
                val cam = mapViewportState.cameraForCoordinates(
                    pts, CameraOptions.Builder().build(),
                    EdgeInsets(80.0, 80.0, 380.0, 80.0), null, null,
                )
                mapViewportState.flyTo(cam, MapAnimationOptions.Builder().duration(300L).build())
            }
        }
    }

    val session = state.session

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = 320.dp,
        sheetContainerColor = CardBg,
        sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        sheetContent = {
            if (session == null) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(color = PrimaryBlue, strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = stringResource(R.string.roam_session_load_error),
                            color = TextMuted,
                            fontSize = 14.sp,
                        )
                    }
                }
            } else {
                SheetContent(
                    session = session,
                    name = state.name,
                    discoveries = state.discoveries,
                    walkedMeters = totalDistanceMeters(state.routePoints),
                    onOpenLive = { onOpenLive(session.id) },
                )
            }
        },
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Hairline)) {
            RoamMap(
                viewportState = mapViewportState,
                routePoints = state.routePoints,
                discoveries = state.discoveries,
                logoBottomPadding = 332.dp,
                modifier = Modifier.fillMaxSize(),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CircleControl(icon = Icons.AutoMirrored.Outlined.ArrowBack, tint = TextPrimary, onClick = onNavigateBack)
                if (session != null && !state.isDeleting) {
                    CircleControl(icon = Icons.Outlined.MoreVert, tint = TextPrimary, onClick = { optionsSheetVisible = true })
                }
            }
        }
    }

    if (deleteDialogVisible) {
        AlertDialog(
            onDismissRequest = { if (!state.isDeleting) deleteDialogVisible = false },
            title = {
                Text(
                    text = stringResource(R.string.roam_session_delete_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.roam_session_delete_body),
                    color = TextMuted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSession { ok ->
                            deleteDialogVisible = false
                            if (ok) onNavigateBack()
                        }
                    },
                    enabled = !state.isDeleting,
                    colors = ButtonDefaults.buttonColors(containerColor = Rausch),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (state.isDeleting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(text = stringResource(R.string.roam_session_delete_confirm), fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            dismissButton = {
                if (!state.isDeleting) {
                    TextButton(onClick = { deleteDialogVisible = false }) {
                        Text(stringResource(R.string.cancel), color = TextMuted)
                    }
                }
            },
            containerColor = CardBg,
            shape = RoundedCornerShape(20.dp),
        )
    }

    if (optionsSheetVisible && session != null) {
        ModalBottomSheet(
            onDismissRequest = { optionsSheetVisible = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = CardBg,
        ) {
            OptionRow(icon = Icons.Outlined.Edit, label = stringResource(R.string.roam_session_rename), tint = TextPrimary) {
                optionsSheetVisible = false
                renameDialogVisible = true
            }
            OptionRow(icon = Icons.Outlined.DeleteOutline, label = stringResource(R.string.roam_session_delete_confirm), tint = Rausch) {
                optionsSheetVisible = false
                deleteDialogVisible = true
            }
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }

    if (renameDialogVisible && session != null) {
        var text by remember { mutableStateOf(state.name.orEmpty()) }
        AlertDialog(
            onDismissRequest = { renameDialogVisible = false },
            title = {
                Text(
                    text = stringResource(R.string.roam_session_rename),
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.roam_session_rename_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.rename(text)
                    renameDialogVisible = false
                }) {
                    Text(
                        text = stringResource(R.string.roam_session_rename_save),
                        color = PrimaryBlue,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { renameDialogVisible = false }) {
                    Text(stringResource(R.string.cancel), color = TextMuted)
                }
            },
            containerColor = CardBg,
            shape = RoundedCornerShape(20.dp),
        )
    }
}

@Composable
private fun OptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = label, color = tint, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CircleControl(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    Surface(shape = CircleShape, color = CardBg, shadowElevation = 4.dp, modifier = Modifier.size(40.dp)) {
        IconButton(onClick = onClick) {
            Icon(imageVector = icon, contentDescription = null, tint = tint)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SheetContent(
    session: RoamSessionDto,
    name: String?,
    discoveries: List<com.mermela.nearby.data.remote.dto.nearby.RoamDiscoveryDto>,
    walkedMeters: Double,
    onOpenLive: () -> Unit,
) {
    val isActive = session.status.equals("active", ignoreCase = true)
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            if (isActive) {
                ActiveHeader(endsAtIso = session.endsAt, onOpenLive = onOpenLive)
            } else {
                PassiveHeader(session, name)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricCell(stringResource(R.string.roam_session_metric_duration), formatDuration(session.plannedDurationMin))
                MetricCell(stringResource(R.string.roam_live_metric_distance), formatDistance(walkedMeters))
                MetricCell(stringResource(R.string.roam_session_metric_discoveries), discoveries.size.toString())
            }

            if (session.categories.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    session.categories.forEach { CategoryChip(it) }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Hairline))
        }

        if (discoveries.isNotEmpty()) {
            Text(
                text = stringResource(R.string.roam_result_places_header),
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp),
            )
            discoveries.forEach { RoamPlaceRow(it) }
        } else {
            Text(
                text = stringResource(R.string.roam_session_no_discoveries),
                color = TextMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(20.dp),
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
private fun ActiveHeader(endsAtIso: String, onOpenLive: () -> Unit) {
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(endsAtIso) {
        while (true) {
            nowMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000L)
        }
    }
    val countdown = remember(nowMs, endsAtIso) { formatCountdown(endsAtIso, nowMs) }

    val infinite = rememberInfiniteTransition(label = "live-pulse")
    val alpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "live-dot",
    )

    Column {
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(LiveGreen.copy(alpha = alpha)))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.roam_detail_discovering),
                color = LiveGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(text = countdown, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onOpenLive,
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(imageVector = Icons.Outlined.Explore, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.roam_detail_open_live),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun PassiveHeader(session: RoamSessionDto, name: String?) {
    Column {
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(PrimaryBlue.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = Icons.Outlined.Explore, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name ?: formatInstant(session.startedAt), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.roam_session_detail_window,
                        formatTime(session.startedAt),
                        formatTime(session.endsAt),
                    ),
                    color = TextMuted,
                    fontSize = 12.sp,
                )
            }
            StatusBadge(session.status)
        }
    }
}

@Composable
private fun MetricCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(text = value, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        Text(text = label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CategoryChip(token: String) {
    val placeCategory = runCatching { PlaceCategory.valueOf(token.uppercase()) }.getOrNull()
    val label = placeCategory?.let { stringResource(it.nameRes) } ?: token
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(PrimaryBlue.copy(alpha = 0.10f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text = label, color = PrimaryBlue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StatusBadge(status: String) {
    val (label, color) = when (status.lowercase()) {
        "active" -> stringResource(R.string.roam_history_status_active) to LiveGreen
        "completed" -> stringResource(R.string.roam_history_status_completed) to PrimaryBlue
        "cancelled" -> stringResource(R.string.roam_history_status_cancelled) to Color(0xFF9CA3AF)
        "expired" -> stringResource(R.string.roam_history_status_expired) to Color(0xFFF4B400)
        else -> status to Color(0xFF9CA3AF)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text = label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

private val INFO_TIME_FORMAT = DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm")

private fun formatInstant(iso: String): String =
    runCatching { Instant.parse(iso).atZone(ZoneId.systemDefault()).format(INFO_TIME_FORMAT) }.getOrDefault(iso)

private fun formatTime(iso: String): String =
    runCatching { Instant.parse(iso).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm")) }.getOrDefault(iso)

private fun formatDuration(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "${h}sa ${m}dk"
        h > 0 -> "${h}sa"
        else -> "${m}dk"
    }
}

private fun formatDistance(meters: Double): String =
    if (meters >= 1000) "%.1f km".format(meters / 1000.0) else "%.0f m".format(meters)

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

private fun totalDistanceMeters(points: List<Point>): Double {
    if (points.size < 2) return 0.0
    var sum = 0.0
    for (i in 1 until points.size) {
        sum += haversine(points[i - 1].latitude(), points[i - 1].longitude(), points[i].latitude(), points[i].longitude())
    }
    return sum
}

private fun haversine(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2.0) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2.0)
    return 2 * r * atan2(sqrt(a), sqrt(1 - a))
}
