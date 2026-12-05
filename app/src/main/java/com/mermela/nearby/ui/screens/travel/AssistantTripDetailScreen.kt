package com.mermela.nearby.ui.screens.travel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Map
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.mermela.nearby.R
import com.mermela.nearby.ui.components.ShimmerBox
import com.mermela.nearby.ui.components.rememberShimmerAnimation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.mapbox.geojson.Point
import com.mapbox.maps.AnnotatedFeature
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.ViewAnnotationOptions
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.ViewAnnotation
import com.mapbox.maps.extension.compose.annotation.generated.PolylineAnnotation
import com.mapbox.maps.extension.compose.style.standard.MapboxStandardStyle
import com.mapbox.maps.plugin.animation.MapAnimationOptions
import com.mermela.nearby.data.trips.AssistantTripDto
import com.mermela.nearby.data.trips.TripStopDto
import com.mermela.nearby.data.trips.TripStopNoteDto

private val Primary = Color(0xFF4285F4)
private val TextPrimary = Color(0xFF1A1A2E)
private val TextMuted = Color(0xFF717171)
private val ThumbBg = Color(0xFFEDEDED)
private val ChipBg = Color(0xFFF1F1F4)
private const val EXPLORE_3D_ENABLED = false

@Composable
fun AssistantTripDetailScreen(
    tripId: String,
    onBack: () -> Unit,
    onOpenPlace: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TripDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(tripId) { viewModel.load(tripId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val search by viewModel.search.collectAsStateWithLifecycle()
    val startConfirm by viewModel.startConfirm.collectAsStateWithLifecycle()

    when (val s = state) {
        is TripDetailUiState.Loading -> TripDetailSkeleton()
        is TripDetailUiState.Error -> LoadingOrError(onBack) {
            Text(stringResource(R.string.trip_detail_load_error), color = TextMuted, fontSize = 14.sp)
        }
        is TripDetailUiState.Loaded -> TripMapDetail(
            trip = s.trip,
            selectedStopIndex = s.selectedStopIndex,
            highlightFlash = s.highlightFlash,
            dayRoutes = s.dayRoutes,
            onBack = onBack,
            onOpenPlace = onOpenPlace,
            onSelectStop = { index -> viewModel.selectStop(index) },
            onStartTrip = viewModel::requestStartTrip,
            onStopTrip = viewModel::stopTrip,
            onSetStartDate = viewModel::setStartDate,
            onToggleVisited = viewModel::toggleStopVisited,
            onDeleteBooking = viewModel::deleteBooking,
            search = search,
            onSearchFlights = viewModel::searchFlights,
            onSearchHotels = viewModel::searchHotels,
            onDismissSearch = viewModel::dismissSearch,
            onSearchFlightsWith = viewModel::searchFlightsWith,
            airportsFor = viewModel::airportsFor,
            modifier = modifier,
        )
    }

    startConfirm?.let { activeTitle ->
        StartConfirmDialog(
            activeTripTitle = activeTitle,
            onConfirm = viewModel::confirmStartTrip,
            onDismiss = viewModel::dismissStartConfirm,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripMapDetail(
    trip: AssistantTripDto,
    selectedStopIndex: Int?,
    highlightFlash: Int,
    dayRoutes: Map<Int, List<com.mermela.nearby.domain.model.LatLng>>,
    onBack: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onSelectStop: (Int?) -> Unit,
    onStartTrip: () -> Unit,
    onStopTrip: () -> Unit,
    onSetStartDate: (String) -> Unit,
    onToggleVisited: (dayIndex: Int, stopIndex: Int) -> Unit,
    onDeleteBooking: (String) -> Unit,
    search: TripSearchState,
    onSearchFlights: () -> Unit,
    onSearchHotels: () -> Unit,
    onDismissSearch: () -> Unit,
    onSearchFlightsWith: (String, String) -> Unit,
    airportsFor: suspend (String) -> List<com.mermela.nearby.data.trips.AirportOptionDto>,
    modifier: Modifier,
) {
    var selectedDay by remember { mutableIntStateOf(0) }
    var showPreview by remember { mutableStateOf(false) }
    var showRecap by remember { mutableStateOf(false) }
    var prevStatus by remember { mutableStateOf(trip.status) }
    LaunchedEffect(trip.status) {
        if (trip.status == "completed" && prevStatus != "completed") showRecap = true
        prevStatus = trip.status
    }
    val mapViewportState = rememberMapViewportState {
        val firstStop = trip.days
            .firstOrNull { d -> d.stops.any { it.latitude != null && it.longitude != null } }
            ?.stops?.firstOrNull { it.latitude != null && it.longitude != null }
        setCameraOptions {
            center(Point.fromLngLat(firstStop?.longitude ?: 28.9784, firstStop?.latitude ?: 41.0082))
            zoom(12.0)
        }
    }

    val perDayColored: List<Pair<Int, List<Pair<TripStopDto, Point>>>> = remember(trip) {
        trip.days.mapIndexed { idx, day ->
            idx to day.stops.mapNotNull { s ->
                val la = s.latitude; val ln = s.longitude
                if (la != null && ln != null) s to Point.fromLngLat(ln, la) else null
            }
        }
    }
    val dayPalette = remember {
        listOf(
            Color(0xFF4285F4),
            Color(0xFFF5A623),
            Color(0xFF34A853),
            Color(0xFFAB47BC),
            Color(0xFFE53935),
            Color(0xFF26A69A),
            Color(0xFFFB8C00),
        )
    }

    val visibleStops: List<Pair<TripStopDto, Point>> = remember(trip, selectedDay) {
        perDayColored.getOrNull(selectedDay)?.second.orEmpty()
    }
    val activeColor = dayPalette[selectedDay % dayPalette.size]

    val flyTarget: com.mermela.nearby.core.map.flythrough.FlythroughTarget? =
        remember(selectedDay, dayRoutes, visibleStops) {
            val route = dayRoutes[selectedDay]?.takeIf { it.size >= 2 }
            val firstStop = visibleStops.firstOrNull()?.first?.let { s ->
                val la = s.latitude; val ln = s.longitude
                if (la != null && ln != null) com.mermela.nearby.domain.model.LatLng(la, ln) else null
            }
            when {
                route != null && com.mermela.nearby.core.map.flythrough.FlythroughGeo.routeLengthMeters(route) >= 300.0 ->
                    com.mermela.nearby.core.map.flythrough.FlythroughTarget.Route(route)
                firstStop != null -> com.mermela.nearby.core.map.flythrough.FlythroughTarget.Poi(firstStop)
                else -> null
            }
        }

    LaunchedEffect(selectedDay, trip.id) {
        val pts = visibleStops.map { it.second }
        if (pts.isNotEmpty()) {
            runCatching {
                if (pts.size == 1) {
                    mapViewportState.flyTo(
                        CameraOptions.Builder().center(pts.first()).zoom(14.0).build(),
                        MapAnimationOptions.Builder().duration(600L).build(),
                    )
                } else {
                    val cam = mapViewportState.cameraForCoordinates(
                        pts, CameraOptions.Builder().build(),
                        EdgeInsets(160.0, 100.0, 560.0, 100.0), null, null,
                    )
                    mapViewportState.flyTo(cam, MapAnimationOptions.Builder().duration(600L).build())
                }
            }
        }
    }

    val scaffoldState = rememberBottomSheetScaffoldState()
    BottomSheetScaffold(
        modifier = modifier,
        scaffoldState = scaffoldState,
        sheetPeekHeight = 420.dp,
        sheetContainerColor = Color.White,
        sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        sheetDragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFFD8D8DC)),
                )
            }
        },
        sheetSwipeEnabled = true,
        sheetContent = {
            TripSheet(
                trip = trip,
                onStopTrip = onStopTrip,
                selectedDay = selectedDay,
                selectedStopIndex = if (selectedDay >= 0) selectedStopIndex else null,
                highlightFlash = highlightFlash,
                onSelectDay = { selectedDay = it },
                onOpenPlace = onOpenPlace,
                onStartTrip = onStartTrip,
                onSetStartDate = onSetStartDate,
                onToggleVisited = onToggleVisited,
                onDeleteBooking = onDeleteBooking,
                search = search,
                onSearchFlights = onSearchFlights,
                onSearchHotels = onSearchHotels,
                onDismissSearch = onDismissSearch,
                onSearchFlightsWith = onSearchFlightsWith,
                airportsFor = airportsFor,
                onExplore3D = { showPreview = true },
                onShowRecap = { showRecap = true },
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize().background(ChipBg)) {
            MapboxMap(
                modifier = Modifier.fillMaxSize(),
                mapViewportState = mapViewportState,
                style = { MapboxStandardStyle() },
                compass = {},
                scaleBar = {},
                logo = { Logo(contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 8.dp, bottom = 352.dp)) },
                attribution = { Attribution(contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 8.dp, bottom = 352.dp)) },
            ) {
                val routeLine: List<Point> = remember(selectedDay, dayRoutes, visibleStops) {
                    if (selectedDay >= 0) {
                        dayRoutes[selectedDay]?.map { Point.fromLngLat(it.longitude, it.latitude) }
                            ?: visibleStops.map { it.second }
                    } else {
                        visibleStops.map { it.second }
                    }
                }
                if (routeLine.size >= 2) {
                    PolylineAnnotation(points = routeLine) {
                        lineColor = activeColor
                        lineWidth = 6.0
                    }
                }
                androidx.compose.runtime.key(selectedDay) {
                    visibleStops.forEachIndexed { index, (stop, pt) ->
                        val isSelected = selectedStopIndex == index
                        androidx.compose.runtime.key("day-$selectedDay-stop-$index") {
                            ViewAnnotation(
                                options = ViewAnnotationOptions.Builder()
                                    .annotatedFeature(AnnotatedFeature(pt))
                                    .allowOverlap(true)
                                    .build(),
                            ) {
                                Box(modifier = Modifier.clickable { onSelectStop(index) }) {
                                    PillMarkerPin(
                                        index = index + 1,
                                        accent = activeColor,
                                        isHero = stop.isHero,
                                        isSelected = isSelected,
                                        label = stop.name,
                                        timeHint = stop.timeHint,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(3.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.travel_cd_back), tint = TextPrimary, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    trip.days.forEachIndexed { i, _ ->
                        FloatingDayChip(
                            label = stringResource(R.string.trip_day_label, i + 1),
                            accent = dayPalette[i % dayPalette.size],
                            selected = selectedDay == i,
                            onClick = { selectedDay = i },
                        )
                    }
                }
            }
        }
    }

    if (showPreview && flyTarget != null) {
        val previewStops = remember(selectedDay, visibleStops) {
            visibleStops.mapNotNull { (s, _) ->
                val la = s.latitude; val ln = s.longitude
                if (la != null && ln != null) {
                    com.mermela.nearby.ui.screens.travel.explore3d.PreviewStop(
                        s.name, com.mermela.nearby.domain.model.LatLng(la, ln),
                    )
                } else null
            }
        }
        com.mermela.nearby.ui.screens.travel.explore3d.Explore3DOverlay(
            title = stringResource(R.string.trip_day_label, selectedDay + 1),
            subtitle = trip.title.ifBlank { trip.destination },
            stops = previewStops,
            routePoints = dayRoutes[selectedDay].orEmpty(),
            onClose = { showPreview = false },
        )
    }

    if (showRecap) {
        com.mermela.nearby.ui.screens.travel.recap.TripRecapOverlay(
            trip = trip,
            onClose = { showRecap = false },
        )
    }
}

@Composable
private fun FloatingDayChip(
    label: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) accent else Color.White
    val fg = if (selected) Color.White else TextPrimary
    Box(
        modifier = Modifier
            .shadow(3.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PillMarkerPin(
    index: Int,
    accent: Color,
    isHero: Boolean,
    isSelected: Boolean,
    label: String,
    timeHint: String?,
) {
    // Selected pin inverts: white fill, accent text/border. Unselected pin uses
    // a black fill (works against any basemap) with white text so the index +
    // time pop. Hero stops carry a small gold corner badge to mark the day's
    // anchor visit. Pattern lifted from the assistant tab's AssistantMarkerPin.
    val PillBlack = Color(0xFF1A1A1A)
    val HeroGold = Color(0xFFFFC107)
    val bg = if (isSelected) Color.White else PillBlack
    val fg = if (isSelected) PillBlack else Color.White
    val borderColor = if (isSelected) accent else Color.White
    val borderWidth = if (isSelected) 2.dp else 1.5.dp
    val shape = RoundedCornerShape(50)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            Row(
                modifier = Modifier
                    .shadow(if (isSelected) 6.dp else 3.dp, shape)
                    .clip(shape)
                    .background(bg)
                    .border(BorderStroke(borderWidth, borderColor), shape)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 22.dp else 18.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) accent else Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$index",
                        color = if (isSelected) Color.White else fg,
                        fontSize = if (isSelected) 12.sp else 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                if (!timeHint.isNullOrBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = timeHint,
                        color = fg,
                        fontSize = if (isSelected) 13.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (isHero) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(12.dp)
                        .shadow(2.dp, CircleShape)
                        .clip(CircleShape)
                        .background(HeroGold),
                )
            }
        }
        if (isSelected) {
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .shadow(2.dp, RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = label,
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 140.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripSheet(
    trip: AssistantTripDto,
    selectedDay: Int,
    selectedStopIndex: Int?,
    highlightFlash: Int,
    onSelectDay: (Int) -> Unit,
    onOpenPlace: (String) -> Unit,
    onStartTrip: () -> Unit,
    onStopTrip: () -> Unit,
    onSetStartDate: (String) -> Unit,
    onToggleVisited: (dayIndex: Int, stopIndex: Int) -> Unit,
    onDeleteBooking: (String) -> Unit,
    search: TripSearchState,
    onSearchFlights: () -> Unit,
    onSearchHotels: () -> Unit,
    onDismissSearch: () -> Unit,
    onSearchFlightsWith: (String, String) -> Unit,
    airportsFor: suspend (String) -> List<com.mermela.nearby.data.trips.AirportOptionDto>,
    onExplore3D: () -> Unit,
    onShowRecap: () -> Unit,
) {
    // Cap the sheet below the status bar: drag handle (~28dp) + a breathing
    // gap are reserved so the expanded sheet never slides under the system bar.
    val sheetMaxHeight = LocalConfiguration.current.screenHeightDp.dp -
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() - 56.dp
    Column(modifier = Modifier.fillMaxWidth().heightIn(max = sheetMaxHeight)) {
        Text(
            text = trip.title.ifBlank { trip.destination },
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp),
        )
        Text(
            text = stringResource(
                R.string.trip_detail_summary,
                trip.destination,
                trip.totalDays,
                trip.spotCount,
            ),
            color = TextMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(start = 20.dp, top = 2.dp, bottom = 10.dp),
        )

        run {
            val canExplore = trip.days.getOrNull(selectedDay)?.stops
                ?.any { it.latitude != null && it.longitude != null } == true
            if (canExplore) {
                val cardBase = Modifier
                    .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF4285F4), Color(0xFF2B63C9))),
                    )
                Row(
                    modifier = (if (EXPLORE_3D_ENABLED) cardBase.clickable(onClick = onExplore3D) else cardBase)
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.Map,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.trip_explore_3d_title),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            stringResource(R.string.trip_explore_3d_subtitle, selectedDay + 1),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    if (EXPLORE_3D_ENABLED) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.22f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                stringResource(R.string.trip_explore_3d_coming_soon),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        var showDatePicker by remember { mutableStateOf(false) }
        LaunchedEffect(search) {
            if (search is TripSearchState.NeedsDate) {
                showDatePicker = true
                onDismissSearch()
            }
        }
        TripLifecycleBand(
            onStopTrip = onStopTrip,
            trip = trip,
            onStartTrip = onStartTrip,
            onPickDate = { showDatePicker = true },
            onShowRecap = onShowRecap,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
        )
        if (search is TripSearchState.Ready) {
            val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
            androidx.compose.material3.ModalBottomSheet(
                onDismissRequest = onDismissSearch,
                sheetState = sheetState,
                containerColor = Color(0xFFF7F7F7),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = LocalConfiguration.current.screenHeightDp.dp * 0.78f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp),
                ) {
                    if (search.type == "flight") {
                        com.mermela.nearby.ui.screens.chat.cards.FlightsCarouselCard(
                            rawJson = search.rawJson,
                            addToTripId = trip.id,
                        )
                    } else {
                        com.mermela.nearby.ui.screens.chat.cards.HotelsCarouselCard(
                            rawJson = search.rawJson,
                            addToTripId = trip.id,
                        )
                    }
                }
            }
        }
        if (search is TripSearchState.FlightPicker) {
            val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
            androidx.compose.material3.ModalBottomSheet(
                onDismissRequest = onDismissSearch,
                sheetState = sheetState,
                containerColor = Color.White,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = LocalConfiguration.current.screenHeightDp.dp * 0.82f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                ) {
                    FlightAirportPickerContent(
                        prefill = search.prefill,
                        airportsFor = airportsFor,
                        onSearch = { origin, dest -> onSearchFlightsWith(origin, dest) },
                    )
                }
            }
        }
        if (showDatePicker) {
            TripDatePickerDialog(
                initial = trip.startDate,
                onDismiss = { showDatePicker = false },
                onPick = { showDatePicker = false; onSetStartDate(it) },
            )
        }

        // Interest breakdown — counts how many stops across the trip satisfy
        // each interest the user picked in the wizard, so the user sees the
        // shipping link without having to open a single stop.
        val interestCounts = remember(trip) {
            val counter = linkedMapOf<String, Int>()
            trip.days.forEach { d ->
                d.stops.forEach { s ->
                    s.matchedInterests.distinct().forEach { key ->
                        counter[key] = (counter[key] ?: 0) + 1
                    }
                }
            }
            counter
        }
        if (interestCounts.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                interestCounts.forEach { (key, count) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Primary.copy(alpha = 0.08f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            "${INTEREST_LABEL[key]?.let { stringResource(it) } ?: key} · $count",
                            color = Primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        val lazyState = rememberLazyListState()
        var flashOnIndex by remember { mutableStateOf<Int?>(null) }
        LaunchedEffect(highlightFlash) {
            val idx = selectedStopIndex
            if (idx != null && selectedDay >= 0) {
                val day = trip.days.getOrNull(selectedDay)
                val offset = if ((day?.walkingMeters ?: 0) > 0) 1 else 0
                runCatching { lazyState.animateScrollToItem(idx + offset) }
                flashOnIndex = idx
                kotlinx.coroutines.delay(1000)
                flashOnIndex = null
            }
        }

        // Swallow vertical scroll deltas so the LazyColumn never bubbles
        // them up to the BottomSheetScaffold's anchored drag — only the
        // sticky drag handle at the top of the sheet moves the sheet.
        // Same pattern the assistant tab's MapSheet uses.
        val keepScrollInBody = remember {
            object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                override fun onPostScroll(
                    consumed: androidx.compose.ui.geometry.Offset,
                    available: androidx.compose.ui.geometry.Offset,
                    source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
                ): androidx.compose.ui.geometry.Offset =
                    androidx.compose.ui.geometry.Offset(0f, available.y)
                override suspend fun onPostFling(
                    consumed: androidx.compose.ui.unit.Velocity,
                    available: androidx.compose.ui.unit.Velocity,
                ): androidx.compose.ui.unit.Velocity =
                    androidx.compose.ui.unit.Velocity(0f, available.y)
            }
        }
        LazyColumn(
            state = lazyState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(min = 200.dp)
                .nestedScroll(keepScrollInBody)
                .padding(horizontal = 20.dp),
        ) {
            val day = trip.days.getOrNull(selectedDay)
            if (day != null) {
                val di = selectedDay
                val routeLine = listOfNotNull(
                    day.routeSummary?.takeIf { it.isNotBlank() },
                    day.driveTime?.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                if (routeLine.isNotBlank()) {
                    item(key = "route-$di") {
                        Text(
                            text = routeLine,
                            color = TextMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
                day.walkingMeters?.takeIf { it > 0 }?.let { meters ->
                    val km = meters / 1000.0
                    item(key = "walking-$di") {
                        val label = if (km >= 1.0) {
                            stringResource(R.string.trip_distance_km, km)
                        } else {
                            stringResource(R.string.trip_distance_m, meters)
                        }
                        Text(
                            text = stringResource(R.string.trip_walking_distance, label),
                            color = TextMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
                itemsIndexed(
                    items = day.stops,
                    key = { i, stop -> "${di}-${i}-${stop.placeId}" },
                ) { i, stop ->
                    Column {
                        StopRow(
                            stop = stop,
                            index = i + 1,
                            highlighted = (flashOnIndex == i),
                            onClick = { onOpenPlace(stop.placeId) },
                            onToggleVisited = { onToggleVisited(di, i) },
                        )
                        stop.nextLegMinutes?.takeIf { it > 0 && i < day.stops.lastIndex }?.let { mins ->
                            TransitLeg(minutes = mins, mode = stop.legMode)
                        }
                    }
                }
            }
            item(key = "bookings-header") {
                Text(
                    text = stringResource(R.string.trip_needs_title),
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(top = 18.dp, bottom = 8.dp),
                )
            }
            itemsIndexed(
                items = trip.bookings,
                key = { _, b -> "booking-${b.id}" },
            ) { _, booking ->
                BookingRow(
                    booking = booking,
                    onDelete = { onDeleteBooking(booking.id) },
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            item(key = "bookings-actions") {
                val loadingType = (search as? TripSearchState.Loading)?.type
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 2.dp)) {
                    BookingSearchButton(
                        icon = Icons.Outlined.Flight,
                        label = stringResource(R.string.trip_add_flight),
                        loading = loadingType == "flight",
                        enabled = loadingType == null,
                        onClick = onSearchFlights,
                        modifier = Modifier.weight(1f),
                    )
                    BookingSearchButton(
                        icon = Icons.Outlined.Hotel,
                        label = stringResource(R.string.trip_add_hotel),
                        loading = loadingType == "hotel",
                        enabled = loadingType == null,
                        onClick = onSearchHotels,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (search is TripSearchState.Failed) {
                    Text(
                        stringResource(R.string.trip_search_failed),
                        color = Color(0xFFC5221F),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
            item(key = "bottom-spacer") {
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BookingSearchButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFEEF5FF))
            .border(BorderStroke(1.dp, Color(0xFFC9DCFF)), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            androidx.compose.material3.CircularProgressIndicator(
                color = Primary,
                strokeWidth = 1.8.dp,
                modifier = Modifier.size(14.dp),
            )
        } else {
            Icon(icon, null, tint = Primary, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            color = Primary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BookingRow(
    booking: com.mermela.nearby.data.trips.TripBookingDto,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val green = Color(0xFF34A853)
    val hasUrl = !booking.bookingUrl.isNullOrBlank()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF7F9FD))
            .border(BorderStroke(1.dp, Color(0xFFE3EBF8)), RoundedCornerShape(14.dp))
            .let { m ->
                if (hasUrl) m.clickable { runCatching { uriHandler.openUri(booking.bookingUrl!!) } } else m
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (booking.type == "flight") Icons.Outlined.Flight else Icons.Outlined.Hotel,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    booking.title,
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(green.copy(alpha = 0.12f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        stringResource(R.string.trip_booking_added),
                        color = green,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
            val sub = listOfNotNull(
                booking.subtitle?.takeIf { it.isNotBlank() },
                bookingDateLabel(booking.startDate, booking.endDate),
                booking.priceText?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (sub.isNotBlank()) {
                Text(
                    sub,
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Close,
                contentDescription = stringResource(R.string.trip_booking_remove_cd),
                tint = TextMuted,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

private fun bookingDateLabel(start: String?, end: String?): String? {
    val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMM")
    val s = start?.let { runCatching { java.time.LocalDate.parse(it).format(fmt) }.getOrNull() }
    val e = end?.let { runCatching { java.time.LocalDate.parse(it).format(fmt) }.getOrNull() }
    return when {
        s != null && e != null && s != e -> "$s - $e"
        s != null -> s
        else -> null
    }
}

@Composable
private fun TransitLeg(minutes: Int, mode: String?) {
    val drive = mode == "drive"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 13.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 1.5.dp, height = 14.dp)
                .background(Primary.copy(alpha = 0.35f)),
        )
        Spacer(Modifier.width(10.dp))
        Icon(
            imageVector = if (drive) Icons.Outlined.DirectionsCar else Icons.Outlined.DirectionsWalk,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(
                if (drive) R.string.trip_transit_drive_min else R.string.trip_transit_walk_min,
                minutes,
            ),
            color = TextMuted,
            fontSize = 11.sp,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StopRow(
    stop: TripStopDto,
    index: Int,
    highlighted: Boolean = false,
    onClick: () -> Unit = {},
    onToggleVisited: () -> Unit = {},
) {
    val heroAccent = Color(0xFFF5A623)
    val visitedGreen = Color(0xFF34A853)
    val caveatColor = Color(0xFFB7791F)
    val highlightBg = if (highlighted) Primary.copy(alpha = 0.12f) else Color.Transparent
    val highlightBorder = if (highlighted) Primary else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(highlightBg)
            .border(BorderStroke(if (highlighted) 1.5.dp else 0.dp, highlightBorder), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(modifier = Modifier.size(56.dp)) {
            if (!stop.photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = stop.photoUrl,
                    contentDescription = stop.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ThumbBg),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (stop.isHero) heroAccent.copy(alpha = 0.16f) else Primary.copy(alpha = 0.12f)),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (stop.isHero) heroAccent else Primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$index",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stop.name,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = if (stop.isHero) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 19.sp,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp),
            ) {
                stop.timeHint?.takeIf { it.isNotBlank() }?.let { time ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(Primary.copy(alpha = 0.10f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Schedule, null, tint = Primary, modifier = Modifier.size(11.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(time, color = Primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Spacer(Modifier.width(6.dp))
                }
                if (stop.isHero) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(heroAccent.copy(alpha = 0.16f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            stringResource(R.string.trip_stop_day_peak),
                            color = heroAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
            if (!stop.rationale.isNullOrBlank()) {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = TextPrimary)) {
                            append(stringResource(R.string.trip_stop_why_label))
                            append(": ")
                        }
                        append(stop.rationale)
                    },
                    color = TextPrimary.copy(alpha = 0.78f),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
            if (!stop.caveat.isNullOrBlank()) {
                Text(
                    "⚠ ${stop.caveat}",
                    color = caveatColor,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (stop.notes.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                stop.notes.forEach { n -> StopNoteRow(n) }
            }
            if (stop.matchedInterests.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    stop.matchedInterests.forEach { key ->
                        InterestChip(key)
                    }
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(if (stop.visited) visitedGreen else Color.Transparent)
                .border(
                    BorderStroke(if (stop.visited) 0.dp else 1.5.dp, if (stop.visited) Color.Transparent else Color(0xFFCDCDD2)),
                    CircleShape,
                )
                .clickable(onClick = onToggleVisited),
            contentAlignment = Alignment.Center,
        ) {
            if (stop.visited) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = stringResource(R.string.trip_visited_cd),
                    tint = Color.White,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
private fun TripLifecycleBand(
    trip: AssistantTripDto,
    onStartTrip: () -> Unit,
    onStopTrip: () -> Unit,
    onPickDate: () -> Unit,
    onShowRecap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val green = Color(0xFF34A853)
    val spot = trip.spotCount
    val visited = trip.visitedCount
    val progress = if (spot > 0) visited.toFloat() / spot else 0f
    val pct = (progress * 100).toInt()
    val dateLabel = tripDateLabel(trip.startDate)
    val completed = trip.status == "completed"
    val active = trip.status == "active"

    Column(modifier = modifier.fillMaxWidth()) {
        // Status pill + tappable date chip.
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            val (pillBg, pillFg, pillText) = when {
                completed -> Triple(green.copy(alpha = 0.14f), green, stringResource(R.string.trip_status_completed_badge))
                active -> Triple(green.copy(alpha = 0.14f), green, stringResource(R.string.trip_status_active_badge))
                else -> Triple(Primary.copy(alpha = 0.12f), Primary, stringResource(R.string.trip_status_planned_badge))
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(pillBg)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (completed) {
                    Icon(Icons.Filled.Check, null, tint = pillFg, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                } else {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(pillFg))
                    Spacer(Modifier.width(6.dp))
                }
                Text(pillText, color = pillFg, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ChipBg)
                    .clickable(onClick = onPickDate)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.CalendarMonth, null, tint = TextMuted, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    dateLabel ?: stringResource(R.string.trip_add_date),
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        if (trip.partySize != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.trip_party_count, trip.partySize),
                color = TextMuted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        // Progress — completed banner, or bar when active / any visited.
        if (completed) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(green.copy(alpha = 0.12f))
                    .clickable(onClick = onShowRecap)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Check, null, tint = green, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.trip_completed_banner, pct, visited, spot),
                    color = green,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.trip_recap_open),
                    color = green,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = green, modifier = Modifier.size(16.dp))
            }
        } else if (spot > 0 && (active || visited > 0)) {
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.trip_progress_label, visited, spot),
                color = TextPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = green,
                trackColor = Color(0xFFE9E7E2),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }

        // Start CTA only while planned; completion happens automatically once
        // every stop is checked off, so there is no manual complete button.
        if (!completed && !active) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onStartTrip,
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp),
            ) {
                Text(
                    stringResource(R.string.trip_action_start),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else if (active) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.trip_auto_complete_hint),
                color = TextMuted,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.trip_action_stop),
                color = Color(0xFFD23F31),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onStopTrip)
                    .padding(vertical = 6.dp, horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun tripDateLabel(startDate: String?): String? {
    if (startDate.isNullOrBlank()) return null
    val start = runCatching { java.time.LocalDate.parse(startDate) }.getOrNull() ?: return null
    val today = java.time.LocalDate.now()
    val days = java.time.temporal.ChronoUnit.DAYS.between(today, start)
    return when {
        days > 0 -> stringResource(R.string.trip_countdown_days, days.toInt())
        days == 0L -> stringResource(R.string.trip_countdown_today)
        else -> start.format(java.time.format.DateTimeFormatter.ofPattern("d MMM"))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripDatePickerDialog(
    initial: String?,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val initialMillis = remember(initial) {
        runCatching {
            java.time.LocalDate.parse(initial)
                .atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull()
    }
    val todayUtcMillis = remember {
        java.time.LocalDate.now()
            .atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        selectableDates = object : androidx.compose.material3.SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis >= todayUtcMillis
            override fun isSelectableYear(year: Int): Boolean =
                year >= java.time.LocalDate.now().year
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = pickerState.selectedDateMillis
                if (millis != null) {
                    val date = java.time.Instant.ofEpochMilli(millis)
                        .atZone(java.time.ZoneOffset.UTC).toLocalDate()
                    onPick(date.toString())
                } else onDismiss()
            }) { Text(stringResource(R.string.trip_date_confirm), color = Primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.trip_date_cancel), color = TextMuted)
            }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

@Composable
private fun StartConfirmDialog(
    activeTripTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.trip_start_confirm_title),
                fontWeight = FontWeight.Bold,
            )
        },
        text = { Text(stringResource(R.string.trip_start_confirm_message, activeTripTitle)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    stringResource(R.string.trip_start_confirm_action),
                    color = Color(0xFFD23F31),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.trip_date_cancel), color = TextMuted)
            }
        },
    )
}

private data class NoteVisual(val icon: String, val accent: Color, val label: Int?)

private fun noteVisual(type: String): NoteVisual = when (type.lowercase()) {
    "tip" -> NoteVisual("💡", Color(0xFF1976D2), R.string.trip_note_type_tip)
    "caveat" -> NoteVisual("⚠️", Color(0xFFB7791F), R.string.trip_note_type_caveat)
    "highlight" -> NoteVisual("⭐", Color(0xFFD4A017), R.string.trip_note_type_highlight)
    "context" -> NoteVisual("🏛️", Color(0xFF6B4226), R.string.trip_note_type_context)
    "timing" -> NoteVisual("🕐", Color(0xFF388E3C), R.string.trip_note_type_timing)
    else -> NoteVisual("•", TextMuted, null)
}

@Composable
private fun sourceLabel(source: String): String = when (source.lowercase()) {
    "reviews" -> stringResource(R.string.trip_plan_source_reviews)
    "wikipedia" -> "Wikipedia"
    "web" -> stringResource(R.string.trip_plan_source_web)
    "hours" -> stringResource(R.string.trip_plan_source_hours)
    else -> source
}

@Composable
private fun StopNoteRow(n: TripStopNoteDto) {
    val vis = remember(n.type) { noteVisual(n.type) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(vis.accent.copy(alpha = 0.08f))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(vis.icon, fontSize = 12.sp)
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(n.text, color = TextPrimary.copy(alpha = 0.88f), fontSize = 12.sp, lineHeight = 16.sp)
            Text(
                text = sourceLabel(n.source),
                color = vis.accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

internal val INTEREST_LABEL: Map<String, Int> = mapOf(
    "first_time" to R.string.trip_wizard_interest_first_time,
    "local" to R.string.trip_wizard_interest_local_like,
    "hidden" to R.string.trip_wizard_interest_hidden_gems,
    "food" to R.string.trip_wizard_interest_food_route,
    "photo" to R.string.trip_wizard_interest_photo_reels,
    "romantic" to R.string.trip_wizard_interest_romantic,
    "family" to R.string.trip_wizard_interest_family,
    "nature" to R.string.trip_wizard_interest_nature,
    "history_culture" to R.string.trip_wizard_interest_history_culture,
    "quiet" to R.string.trip_wizard_interest_chill,
    "budget" to R.string.trip_wizard_interest_budget,
    "short" to R.string.trip_wizard_interest_short_time,
    "art" to R.string.trip_interest_art,
    "nightlife" to R.string.trip_interest_nightlife,
    "beach" to R.string.trip_interest_beach,
    "shopping" to R.string.trip_interest_shopping,
    "architecture" to R.string.trip_interest_architecture,
)

@Composable
private fun InterestChip(key: String) {
    val label = INTEREST_LABEL[key]?.let { stringResource(it) } ?: key
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Primary.copy(alpha = 0.10f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(stringResource(R.string.trip_plan_your_choice, label), color = Primary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TripDetailSkeleton() {
    val anim = rememberShimmerAnimation()
    Box(modifier = Modifier.fillMaxSize().background(ChipBg)) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(360.dp)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(Color.White)
                .padding(horizontal = 20.dp),
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 16.dp)
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFD8D8DC)),
            )
            ShimmerBox(Modifier.width(200.dp).height(22.dp), RoundedCornerShape(6.dp), anim)
            Spacer(Modifier.height(8.dp))
            ShimmerBox(Modifier.width(140.dp).height(13.dp), RoundedCornerShape(6.dp), anim)
            Spacer(Modifier.height(20.dp))
            repeat(4) {
                TripStopSkeleton(anim)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TripStopSkeleton(anim: Float) {
    Row(modifier = Modifier.fillMaxWidth()) {
        ShimmerBox(Modifier.size(56.dp), RoundedCornerShape(12.dp), anim)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(top = 4.dp)) {
            ShimmerBox(Modifier.width(150.dp).height(15.dp), RoundedCornerShape(6.dp), anim)
            Spacer(Modifier.height(8.dp))
            ShimmerBox(Modifier.fillMaxWidth().height(12.dp), RoundedCornerShape(6.dp), anim)
            Spacer(Modifier.height(6.dp))
            ShimmerBox(Modifier.width(180.dp).height(12.dp), RoundedCornerShape(6.dp), anim)
        }
    }
}

@Composable
private fun LoadingOrError(onBack: () -> Unit, content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
        Box(
            modifier = Modifier
                .padding(start = 12.dp, top = 44.dp)
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.travel_cd_back), tint = TextPrimary, modifier = Modifier.size(22.dp))
        }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}
