package com.mermela.nearby.ui.screens.roam

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.mermela.nearby.ui.components.ShimmerBox
import com.mermela.nearby.ui.components.rememberShimmerAnimation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.mermela.nearby.domain.model.PlaceCategory
import com.mermela.nearby.data.trips.TripCurationQuestionDto
import com.mermela.nearby.ui.screens.travel.ConvertState
import com.mermela.nearby.ui.screens.travel.ConvertToTripSheet
import com.mermela.nearby.ui.screens.travel.TripCurationSheet
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
private fun RoamResultSkeleton() {
    val anim = rememberShimmerAnimation()
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFE9EAEE)),
        )
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(3) {
                ShimmerBox(Modifier.weight(1f).height(48.dp), RoundedCornerShape(10.dp), anim)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) {
                ShimmerBox(Modifier.width(70.dp).height(24.dp), RoundedCornerShape(12.dp), anim)
            }
        }
        Spacer(Modifier.height(20.dp))
        repeat(3) {
            Row(modifier = Modifier.fillMaxWidth()) {
                ShimmerBox(Modifier.size(52.dp), RoundedCornerShape(10.dp), anim)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f).padding(top = 4.dp)) {
                    ShimmerBox(Modifier.width(150.dp).height(15.dp), RoundedCornerShape(6.dp), anim)
                    Spacer(Modifier.height(8.dp))
                    ShimmerBox(Modifier.fillMaxWidth().height(12.dp), RoundedCornerShape(6.dp), anim)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

private val PageBg = Color(0xFFF7F7F7)
private val CardBg = Color.White
private val Hairline = Color(0xFFEBEBEB)
private val PrimaryBlue = Color(0xFF4285F4)
private val TextPrimary = Color(0xFF1A1A2E)
private val TextMuted = Color(0xFF717171)

@Composable
fun RoamResultScreen(
    onNavigateBack: () -> Unit,
    onOpenPlace: (placeId: String) -> Unit = {},
    onRestart: (categories: List<String>, radiusM: Int, durationMin: Int, notifyEnabled: Boolean) -> Unit = { _, _, _, _ -> },
    onOpenTrip: (tripId: String) -> Unit = {},
    viewModel: RoamResultViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val convert by viewModel.convert.collectAsState()
    val mapViewportState = rememberMapViewportState()
    var showConvert by remember { mutableStateOf(false) }
    var inCuration by remember { mutableStateOf(false) }
    var curationQs by remember { mutableStateOf<List<TripCurationQuestionDto>>(emptyList()) }
    val roamTripTitle = stringResource(R.string.convert_roam_default_title)

    LaunchedEffect(convert) {
        when (val c = convert) {
            is ConvertState.NeedsCuration -> {
                curationQs = c.questions
                showConvert = false
                inCuration = true
            }
            is ConvertState.Done -> {
                showConvert = false
                inCuration = false
                viewModel.resetConvert()
                onOpenTrip(c.tripId)
            }
            is ConvertState.Idle -> inCuration = false
            else -> Unit
        }
    }

    if (showConvert && !inCuration) {
        ConvertToTripSheet(
            seedCount = state.discoveries.size,
            isCreating = convert is ConvertState.Converting,
            errorMessage = (convert as? ConvertState.Failed)?.let { it.message ?: "" },
            onDismiss = {
                if (convert !is ConvertState.Converting) {
                    showConvert = false
                    viewModel.resetConvert()
                }
            },
            onCreate = { d, p, date -> viewModel.convertToTrip(roamTripTitle, d, p, date) },
        )
    }
    if (inCuration) {
        TripCurationSheet(
            questions = curationQs,
            isResolving = convert is ConvertState.Converting,
            onAddDay = { viewModel.resolveByAddingDay() },
            onDrop = { viewModel.resolveByDropping() },
            onDismiss = {
                if (convert !is ConvertState.Converting) {
                    inCuration = false
                    viewModel.resetConvert()
                }
            },
        )
    }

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
                    EdgeInsets(60.0, 60.0, 60.0, 60.0), null, null,
                )
                mapViewportState.flyTo(cam, MapAnimationOptions.Builder().duration(300L).build())
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(PageBg)) {
        TopBar(onBack = onNavigateBack)

        if (state.isLoading && state.session == null) {
            RoamResultSkeleton()
            return@Column
        }

        Box(modifier = Modifier.weight(1f)) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(260.dp).background(Hairline),
                ) {
                    RoamMap(
                        viewportState = mapViewportState,
                        routePoints = state.routePoints,
                        discoveries = state.discoveries,
                        interactive = false,
                        onMarkerTap = { onOpenPlace(it.placeId) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                val windowText = sessionWindow(state.session?.startedAt, state.session?.endsAt)
                if (windowText != null) {
                    Text(
                        text = windowText,
                        color = TextMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp),
                    )
                }

                StatsCard(
                    distanceMeters = state.totalDistanceMeters,
                    durationMin = state.activeDurationMin,
                    discoveries = state.discoveries.size,
                )

                CategoryDistribution(state.discoveries.mapNotNull { it.category })

                if (state.discoveries.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.roam_result_places_header),
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp),
                    )
                    state.discoveries.forEach { d ->
                        Box(modifier = Modifier.clickable { onOpenPlace(d.placeId) }) {
                            RoamPlaceRow(d)
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.roam_session_no_discoveries),
                        color = TextMuted,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(20.dp),
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        Surface(color = CardBg, shadowElevation = 12.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 14.dp),
            ) {
                if (state.discoveries.isNotEmpty()) {
                    FilledAction(
                        label = stringResource(R.string.convert_to_trip_cta),
                        onClick = { showConvert = true },
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onNavigateBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.roam_result_inspect),
                            color = PrimaryBlue,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                } else {
                    FilledAction(
                        label = stringResource(R.string.roam_result_inspect),
                        onClick = onNavigateBack,
                    )
                }
                val session = state.session
                if (session != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onRestart(
                                    session.categories,
                                    session.maxRadiusM,
                                    session.plannedDurationMin,
                                    session.notifyEnabled,
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.roam_result_restart),
                            color = PrimaryBlue,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilledAction(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(PrimaryBlue)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TopBar(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().background(CardBg).statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = null,
                    tint = TextPrimary,
                )
            }
            Text(
                text = stringResource(R.string.roam_result_title),
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Hairline))
    }
}

@Composable
private fun StatsCard(distanceMeters: Double, durationMin: Int, discoveries: Int) {
    val durationLabel = if (durationMin >= 60) {
        stringResource(R.string.roam_sheet_duration_value_hr, durationMin / 60, durationMin % 60)
    } else {
        stringResource(R.string.roam_sheet_duration_value, durationMin)
    }
    Surface(color = CardBg, shadowElevation = 0.dp) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Metric(stringResource(R.string.roam_live_metric_distance), formatDistance(distanceMeters))
                Metric(stringResource(R.string.roam_session_metric_duration), durationLabel)
                Metric(stringResource(R.string.roam_session_metric_discoveries), discoveries.toString())
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Hairline))
        }
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(text = value, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        Text(text = label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryDistribution(categories: List<String>) {
    if (categories.isEmpty()) return
    val counts = categories.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        counts.forEach { entry ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(PrimaryBlue.copy(alpha = 0.10f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "${resultCategoryLabel(entry.key)} ${entry.value}",
                    color = PrimaryBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun resultCategoryLabel(token: String): String {
    val placeCategory = runCatching { PlaceCategory.valueOf(token.uppercase()) }.getOrNull() ?: return token
    return stringResource(placeCategory.nameRes)
}

private fun sessionWindow(startedAt: String?, endsAt: String?): String? {
    if (startedAt == null) return null
    return runCatching {
        val dateFmt = DateTimeFormatter.ofPattern("d MMM").withZone(ZoneId.systemDefault())
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
        val start = Instant.parse(startedAt)
        val date = dateFmt.format(start)
        val startTime = timeFmt.format(start)
        val endTime = endsAt?.let { timeFmt.format(Instant.parse(it)) }
        if (endTime != null) "$date · $startTime – $endTime" else "$date · $startTime"
    }.getOrNull()
}

private fun formatDistance(meters: Double): String =
    if (meters >= 1000) "%.1f km".format(meters / 1000.0) else "%.0f m".format(meters)
