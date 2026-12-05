package com.mermela.nearby.ui.screens.travel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.BottomSheetScaffold
import com.mermela.nearby.ui.components.ShimmerBox
import com.mermela.nearby.ui.components.rememberShimmerAnimation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.mapbox.geojson.Point
import com.mapbox.maps.AnnotatedFeature
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.ViewAnnotationOptions
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.ViewAnnotation
import com.mapbox.maps.extension.compose.style.standard.MapboxStandardStyle
import com.mapbox.maps.plugin.animation.MapAnimationOptions
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.mermela.nearby.R
import com.mermela.nearby.data.discoveries.AssistantDiscoveryDto
import com.mermela.nearby.domain.model.PlaceCategory
import androidx.compose.ui.platform.LocalUriHandler
import com.mermela.nearby.data.discoveries.DiscoveryItemDto
import com.mermela.nearby.data.discoveries.DiscoveryReferenceDto
import com.mermela.nearby.data.trips.TripCurationQuestionDto
import com.mermela.nearby.ui.screens.favorites.ClusterMarker
import com.mermela.nearby.ui.screens.favorites.MapMarkerItem
import com.mermela.nearby.ui.screens.favorites.PhotoMarker
import com.mermela.nearby.ui.screens.favorites.clusterMarkers
import com.mermela.nearby.ui.screens.favorites.rememberKeepScrollInBody
import kotlinx.coroutines.launch

private val Primary = Color(0xFF4285F4)
private val TextPrimary = Color(0xFF1A1A2E)
private val TextMuted = Color(0xFF717171)
private val ThumbBg = Color(0xFFEDEDED)
private val ChipBg = Color(0xFFF1F1F4)
private val StarColor = Color(0xFFF5A623)

@Composable
fun AssistantDiscoveryDetailScreen(
    discoveryId: String,
    onBack: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onOpenTrip: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiscoveryDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(discoveryId) { viewModel.load(discoveryId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val convert by viewModel.convert.collectAsStateWithLifecycle()
    var showConvert by remember { mutableStateOf(false) }
    var inCuration by remember { mutableStateOf(false) }
    var curationQs by remember { mutableStateOf<List<TripCurationQuestionDto>>(emptyList()) }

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

    when (val s = state) {
        is DiscoveryDetailUiState.Loading -> DiscoveryDetailSkeleton()
        is DiscoveryDetailUiState.Error -> LoadingOrError(onBack) {
            Text(stringResource(R.string.discovery_detail_load_error), color = TextMuted, fontSize = 14.sp)
        }
        is DiscoveryDetailUiState.Loaded -> {
            DiscoveryMapDetail(
                discovery = s.discovery,
                onBack = onBack,
                onOpenPlace = onOpenPlace,
                onConvertClick = { showConvert = true },
                modifier = modifier,
            )
            if (showConvert && !inCuration) {
                ConvertToTripSheet(
                    seedCount = s.discovery.items.size,
                    isCreating = convert is ConvertState.Converting,
                    errorMessage = (convert as? ConvertState.Failed)?.let { it.message ?: "" },
                    onDismiss = {
                        if (convert !is ConvertState.Converting) {
                            showConvert = false
                            viewModel.resetConvert()
                        }
                    },
                    onCreate = { d, p, date -> viewModel.convertToTrip(d, p, date) },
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
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiscoveryMapDetail(
    discovery: AssistantDiscoveryDto,
    onBack: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onConvertClick: () -> Unit,
    modifier: Modifier,
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val scaffoldState = rememberBottomSheetScaffoldState()
    var highlightedId by remember { mutableStateOf<String?>(null) }
    var zoomBucket by remember { mutableIntStateOf(11) }

    val pins = remember(discovery) {
        discovery.items.mapIndexedNotNull { index, item ->
            val la = item.latitude; val ln = item.longitude
            if (la != null && ln != null) MapMarkerItem(
                id = "i$index",
                lat = la,
                lng = ln,
                thumbnailUrl = item.photoUrl
            ) else null
        }
    }
    val clusters = remember(pins, zoomBucket) { clusterMarkers(pins, zoomBucket.toDouble()) }

    val mapViewportState = rememberMapViewportState {
        val first = pins.firstOrNull()
        setCameraOptions {
            center(Point.fromLngLat(first?.lng ?: 28.9784, first?.lat ?: 41.0082))
            zoom(11.0)
        }
    }

    LaunchedEffect(pins.map { it.id }) {
        val pts = pins.map { Point.fromLngLat(it.lng, it.lat) }
        if (pts.isNotEmpty()) {
            runCatching {
                if (pts.size == 1) {
                    mapViewportState.flyTo(CameraOptions.Builder().center(pts.first()).zoom(13.0).build(), MapAnimationOptions.Builder().duration(700L).build())
                } else {
                    val cam = mapViewportState.cameraForCoordinates(pts, CameraOptions.Builder().build(), EdgeInsets(160.0, 90.0, 560.0, 90.0), null, null)
                    mapViewportState.flyTo(cam, MapAnimationOptions.Builder().duration(800L).build())
                }
            }
        }
    }

    LaunchedEffect(highlightedId) {
        if (highlightedId != null) {
            kotlinx.coroutines.delay(2400)
            highlightedId = null
        }
    }

    BottomSheetScaffold(
        modifier = modifier,
        scaffoldState = scaffoldState,
        sheetPeekHeight = 420.dp,
        sheetContainerColor = Color.White,
        sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        sheetDragHandle = { DiscoveryDragHandle() },
        sheetSwipeEnabled = true,
        sheetContent = {
            DiscoverySheet(
                discovery = discovery,
                listState = listState,
                highlightedId = highlightedId,
                onOpenPlace = onOpenPlace,
                onConvertClick = onConvertClick,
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
                logo = { Logo(contentPadding = PaddingValues(start = 8.dp, bottom = 352.dp)) },
                attribution = { Attribution(contentPadding = PaddingValues(start = 8.dp, bottom = 352.dp)) },
            ) {
                MapEffect(Unit) { mapView ->
                    mapView.mapboxMap.subscribeCameraChanged {
                        val b = mapView.mapboxMap.cameraState.zoom.toInt()
                        if (b != zoomBucket) zoomBucket = b
                    }
                }
                clusters.forEach { cluster ->
                    key(cluster.members.first().id, cluster.members.size) {
                        ViewAnnotation(
                            options = ViewAnnotationOptions.Builder()
                                .annotatedFeature(AnnotatedFeature(Point.fromLngLat(cluster.lng, cluster.lat)))
                                .allowOverlap(true)
                                .build(),
                        ) {
                            if (cluster.members.size == 1) {
                                val m = cluster.members.first()
                                PhotoMarker(
                                    thumbnailUrl = m.thumbnailUrl,
                                    highlighted = highlightedId == m.id,
                                    onTap = {
                                        highlightedId = m.id
                                        val idx = m.id.removePrefix("i").toIntOrNull()
                                        scope.launch {
                                            scaffoldState.bottomSheetState.expand()
                                            if (idx != null) listState.animateScrollToItem(idx)
                                        }
                                    },
                                )
                            } else {
                                ClusterMarker(
                                    thumbnails = cluster.members.mapNotNull { it.thumbnailUrl }.take(3),
                                    count = cluster.members.size,
                                    onTap = {
                                        val pts = cluster.members.map { Point.fromLngLat(it.lng, it.lat) }
                                        scope.launch {
                                            runCatching {
                                                val cam = mapViewportState.cameraForCoordinates(pts, CameraOptions.Builder().build(), EdgeInsets(220.0, 120.0, 560.0, 120.0), null, null)
                                                mapViewportState.flyTo(cam, MapAnimationOptions.Builder().duration(600L).build())
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .padding(start = 12.dp, top = 44.dp)
                    .size(40.dp)
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.travel_cd_back), tint = TextPrimary, modifier = Modifier.size(22.dp))
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 12.dp, top = 48.dp)
                    .shadow(2.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(R.string.discovery_estimated_route),
                    color = TextMuted,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun DiscoveryDragHandle() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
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
}

@Composable
private fun DiscoverySheet(
    discovery: AssistantDiscoveryDto,
    listState: androidx.compose.foundation.lazy.LazyListState,
    highlightedId: String?,
    onOpenPlace: (String) -> Unit,
    onConvertClick: () -> Unit,
) {
    val keepScrollInBody = rememberKeepScrollInBody()
    val sheetMaxHeight = LocalConfiguration.current.screenHeightDp.dp -
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() - 56.dp
    Column(modifier = Modifier.fillMaxWidth().heightIn(max = sheetMaxHeight)) {
        Text(
            text = discovery.title,
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 25.sp,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp),
        )
        Text(
            text = stringResource(R.string.guide_places_count, discovery.items.size),
            color = TextMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(start = 20.dp, top = 2.dp, bottom = 10.dp),
        )

        if (!discovery.intro.isNullOrBlank()) {
            Text(
                text = discovery.intro,
                color = TextMuted,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(6.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Primary)
                .clickable(onClick = onConvertClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.convert_to_trip_cta),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(6.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(min = 200.dp)
                .nestedScroll(keepScrollInBody)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(
                bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            ),
        ) {
            itemsIndexed(discovery.items, key = { i, _ -> "row-$i" }) { index, item ->
                DiscoveryRow(
                    item = item,
                    index = index + 1,
                    highlighted = highlightedId == "i$index",
                    onOpen = { item.placeId?.takeIf { it.isNotBlank() }?.let(onOpenPlace) },
                )
            }
            if (discovery.references.isNotEmpty()) {
                item(key = "sources") { DiscoverySources(discovery.references) }
            }
        }
    }
}

@Composable
private fun DiscoverySources(references: List<DiscoveryReferenceDto>) {
    val uriHandler = LocalUriHandler.current
    Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Text(
            text = stringResource(R.string.place_detail_sources_title),
            color = TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        references.forEach { ref ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { runCatching { uriHandler.openUri(ref.url) } }
                    .padding(vertical = 7.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.OpenInNew,
                    contentDescription = null,
                    tint = Primary,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = ref.title ?: ref.source ?: ref.url,
                    color = Primary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                ref.source?.takeIf { it.isNotBlank() && ref.title != null }?.let {
                    Spacer(Modifier.width(8.dp))
                    Text(text = it, color = TextMuted, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DiscoveryRow(item: DiscoveryItemDto, index: Int, highlighted: Boolean, onOpen: () -> Unit) {
    val clickable = !item.placeId.isNullOrBlank()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(12.dp))
            .then(if (highlighted) Modifier.background(Primary.copy(alpha = 0.08f)) else Modifier)
            .then(if (highlighted) Modifier.border(1.5.dp, Primary, RoundedCornerShape(12.dp)) else Modifier)
            .let { if (clickable) it.clickable(onClick = onOpen) else it }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(modifier = Modifier.size(60.dp)) {
            if (!item.photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.photoUrl,
                    contentDescription = item.name,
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
                        .background(Primary.copy(alpha = 0.10f)),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Primary),
                contentAlignment = Alignment.Center,
            ) {
                Text("$index", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                item.name,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 19.sp,
            )
            val rating = item.rating
            val categoryLabel = item.category?.takeIf { it.isNotBlank() }?.let { discoveryCategoryLabel(it) }
            if (rating != null || categoryLabel != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 3.dp),
                ) {
                    if (rating != null) {
                        Icon(
                            imageVector = Icons.Outlined.Star,
                            contentDescription = null,
                            tint = StarColor,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            String.format("%.1f", rating),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (categoryLabel != null) {
                        if (rating != null) {
                            Spacer(Modifier.width(6.dp))
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(Primary.copy(alpha = 0.10f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                categoryLabel,
                                color = Primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            if (item.blurb.isNotBlank()) {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = TextPrimary)) {
                            append(stringResource(R.string.trip_stop_why_label))
                            append(": ")
                        }
                        append(item.blurb)
                    },
                    color = TextMuted,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun discoveryCategoryLabel(raw: String): String {
    val match = PlaceCategory.entries.firstOrNull {
        it.name.equals(raw, ignoreCase = true) || it.googlePlaceType.equals(raw, ignoreCase = true)
    }
    if (match != null) return stringResource(match.nameRes)
    return raw.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}

@Composable
private fun DiscoveryDetailSkeleton() {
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
                Row(modifier = Modifier.fillMaxWidth()) {
                    ShimmerBox(Modifier.size(24.dp), RoundedCornerShape(percent = 50), anim)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f).padding(top = 2.dp)) {
                        ShimmerBox(Modifier.width(150.dp).height(15.dp), RoundedCornerShape(6.dp), anim)
                        Spacer(Modifier.height(8.dp))
                        ShimmerBox(Modifier.fillMaxWidth().height(12.dp), RoundedCornerShape(6.dp), anim)
                    }
                    Spacer(Modifier.width(12.dp))
                    ShimmerBox(Modifier.size(52.dp), RoundedCornerShape(10.dp), anim)
                }
                Spacer(Modifier.height(16.dp))
            }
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
