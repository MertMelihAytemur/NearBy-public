package com.mermela.nearby.ui.screens.travel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import com.mermela.nearby.ui.components.ShimmerBox
import com.mermela.nearby.ui.components.rememberShimmerAnimation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.mermela.nearby.R
import com.mermela.nearby.data.discoveries.DiscoveryListItemDto
import com.mermela.nearby.data.trips.TripBookingDto
import com.mermela.nearby.data.trips.TripListItemDto
import com.mermela.nearby.ui.components.LocalShellBottomPadding
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

@Composable
private fun TravelLibrarySkeleton(modifier: Modifier = Modifier) {
    val anim = rememberShimmerAnimation()
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        ShimmerBox(
            modifier = Modifier
                .padding(top = 4.dp)
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(14.dp),
            animationValue = anim,
        )
        ShimmerBox(
            modifier = Modifier
                .padding(top = 22.dp, bottom = 12.dp)
                .width(130.dp)
                .height(18.dp),
            shape = RoundedCornerShape(6.dp),
            animationValue = anim,
        )
        SkeletonPlanCard(anim, imageHeight = 128.dp)
        ShimmerBox(
            modifier = Modifier
                .padding(top = 22.dp, bottom = 12.dp)
                .width(160.dp)
                .height(18.dp),
            shape = RoundedCornerShape(6.dp),
            animationValue = anim,
        )
        repeat(2) {
            SkeletonPlanCard(anim, imageHeight = 104.dp)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SkeletonPlanCard(anim: Float, imageHeight: androidx.compose.ui.unit.Dp) {
    Surface(
        color = CardBg,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ShimmerBox(
                modifier = Modifier.size(width = 100.dp, height = imageHeight),
                shape = RoundedCornerShape(12.dp),
                animationValue = anim,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                ShimmerBox(
                    modifier = Modifier.fillMaxWidth(0.7f).height(16.dp),
                    shape = RoundedCornerShape(5.dp),
                    animationValue = anim,
                )
                Spacer(Modifier.height(8.dp))
                ShimmerBox(
                    modifier = Modifier.fillMaxWidth(0.5f).height(12.dp),
                    shape = RoundedCornerShape(5.dp),
                    animationValue = anim,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(3) {
                        ShimmerBox(
                            modifier = Modifier.width(48.dp).height(22.dp),
                            shape = RoundedCornerShape(8.dp),
                            animationValue = anim,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                ShimmerBox(
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    shape = RoundedCornerShape(3.dp),
                    animationValue = anim,
                )
            }
        }
    }
}

@Composable
private fun TravelNeedsList(
    bookings: List<TripBookingDto>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        bookings.sortedBy { if (it.type == "flight") 0 else 1 }.forEach { booking ->
            if (booking.type == "flight") {
                TravelNeedFlightCard(booking)
            } else {
                TravelNeedHotelCard(booking)
            }
        }
        tripBudgetLabel(bookings)?.let { total ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.trip_budget_estimate_total),
                    color = TextMuted,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    total,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

@Composable
private fun TravelNeedHeader(isFlight: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(CtaColor.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (isFlight) Icons.Outlined.Flight else Icons.Outlined.Hotel,
                contentDescription = null,
                tint = CtaColor,
                modifier = Modifier.size(15.dp),
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            stringResource(if (isFlight) R.string.travel_summary_flight else R.string.trip_needs_hotel_label),
            color = TextPrimary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(TripDoneGreen.copy(alpha = 0.12f))
                .padding(horizontal = 5.dp, vertical = 2.dp),
        ) {
            Text(
                stringResource(R.string.trip_booking_added),
                color = TripDoneGreen,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TravelNeedFlightCard(booking: TripBookingDto) {
    val uriHandler = LocalUriHandler.current
    val hasUrl = !booking.bookingUrl.isNullOrBlank()
    val payload = remember(booking.payloadJson) { travelNeedPayload(booking.payloadJson) }
    val fallback = booking.subtitle?.split("→")?.map { it.trim() }?.takeIf { it.size == 2 }
    val from = payload?.payloadStr("departureAirport") ?: fallback?.get(0)?.substringBefore(" ")
    val to = payload?.payloadStr("arrivalAirport") ?: fallback?.get(1)?.substringBefore(" ")
    val fromTime = payload?.payloadStr("departureTime")
        ?: fallback?.get(0)?.substringAfter(" ", "")?.takeIf { it.isNotBlank() }
    val toTime = payload?.payloadStr("arrivalTime")
        ?: fallback?.get(1)?.substringAfter(" ", "")?.takeIf { it.isNotBlank() }
    val durationMin = payload?.payloadInt("durationMinutes")
    val stops = payload?.payloadInt("stops")
    val durationLabel = durationMin?.let { m ->
        if (m >= 60) stringResource(R.string.flight_duration_hours_minutes, m / 60, m % 60)
        else stringResource(R.string.flight_duration_minutes, m)
    }
    val stopsLabel = stops?.let {
        if (it == 0) stringResource(R.string.flight_nonstop) else stringResource(R.string.flight_stops, it)
    }
    val routeNote = listOfNotNull(durationLabel, stopsLabel).joinToString(" · ").takeIf { it.isNotBlank() }
    val hasRoute = !from.isNullOrBlank() && !to.isNullOrBlank()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(NeedCardBg)
                .border(1.dp, NeedCardBorder, RoundedCornerShape(14.dp))
                .let { m -> if (hasUrl) m.clickable { runCatching { uriHandler.openUri(booking.bookingUrl!!) } } else m }
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TravelNeedHeader(isFlight = true)
            if (hasRoute) {
                Row(verticalAlignment = Alignment.Top) {
                    Column {
                        Text(from!!, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        fromTime?.let { TravelNeedMetaText(it) }
                    }
                    Column(
                        modifier = Modifier.weight(1f).padding(start = 10.dp, end = 10.dp, top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(Modifier.fillMaxWidth().height(18.dp)) {
                                drawLine(
                                    color = CtaColor.copy(alpha = 0.35f),
                                    start = Offset(0f, size.height / 2f),
                                    end = Offset(size.width, size.height / 2f),
                                    strokeWidth = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                                )
                            }
                            Box(
                                modifier = Modifier.size(18.dp).clip(CircleShape).background(NeedCardBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Outlined.Flight,
                                    contentDescription = null,
                                    tint = CtaColor,
                                    modifier = Modifier.size(13.dp).rotate(90f),
                                )
                            }
                        }
                        routeNote?.let {
                            Text(it, color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(to!!, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        toTime?.let { TravelNeedMetaText(it) }
                    }
                }
            } else {
                Text(
                    booking.title,
                    color = TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                payload?.payloadStr("airlineLogo")?.let { logo ->
                    AsyncImage(
                        model = logo,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.width(6.dp))
                }
                val meta = listOfNotNull(
                    booking.title.takeIf { hasRoute && it.isNotBlank() },
                    travelNeedDateLabel(booking.startDate, booking.endDate),
                    payload?.payloadStr("baggage"),
                ).joinToString(" · ")
                if (meta.isNotBlank()) TravelNeedMetaText(meta)
            }
            booking.priceText?.takeIf { it.isNotBlank() }?.let {
                Text(it, color = CtaColor, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
}

@Composable
private fun TravelNeedHotelCard(booking: TripBookingDto) {
    val uriHandler = LocalUriHandler.current
    val hasUrl = !booking.bookingUrl.isNullOrBlank()
    val payload = remember(booking.payloadJson) { travelNeedPayload(booking.payloadJson) }
    val imageUrl = payload?.payloadStr("imageUrl")
    val rating = payload?.payloadDouble("rating")
    val reviews = payload?.payloadInt("reviewsCount")
    val area = payload?.payloadStr("area") ?: booking.subtitle?.takeIf { it.isNotBlank() }
    val distanceMeters = payload?.payloadInt("distanceToCenterMeters")
    val nights = payload?.payloadInt("nights") ?: travelNeedNights(booking.startDate, booking.endDate)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(NeedCardBg)
                .border(1.dp, NeedCardBorder, RoundedCornerShape(14.dp))
                .let { m -> if (hasUrl) m.clickable { runCatching { uriHandler.openUri(booking.bookingUrl!!) } } else m }
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TravelNeedHeader(isFlight = false)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ThumbPlaceholder),
                    contentAlignment = Alignment.Center,
                ) {
                    if (imageUrl != null) {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Icon(
                            Icons.Outlined.Hotel,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        booking.title,
                        color = TextPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (rating != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = null,
                                tint = RatingYellow,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                String.format("%.1f", rating),
                                color = TextPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            reviews?.let {
                                Spacer(Modifier.width(3.dp))
                                Text("($it)", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    val locationLine = listOfNotNull(
                        area,
                        distanceMeters?.let {
                            stringResource(
                                R.string.hotel_to_center,
                                if (it < 1000) "$it m" else String.format("%.1f km", it / 1000.0),
                            )
                        },
                    ).joinToString(" · ")
                    if (locationLine.isNotBlank()) TravelNeedMetaText(locationLine)
                    val dates = travelNeedDateLabel(booking.startDate, booking.endDate)
                    val datesLine = when {
                        dates != null && nights != null -> dates + stringResource(R.string.travel_trip_nights_suffix, nights)
                        dates != null -> dates
                        nights != null -> stringResource(R.string.travel_trip_nights_suffix, nights).removePrefix(" · ")
                        else -> null
                    }
                    datesLine?.let { TravelNeedMetaText(it) }
                    booking.priceText?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            it,
                            color = CtaColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
}

@Composable
private fun TravelNeedMetaText(text: String) {
    Text(
        text,
        color = TextMuted,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun travelNeedPayload(raw: String?): JsonObject? =
    raw?.let { runCatching { Json.parseToJsonElement(it).jsonObject }.getOrNull() }

private fun bookingAmountText(b: TripBookingDto): String? {
    if (b.type == "hotel") {
        travelNeedPayload(b.payloadJson)?.payloadStr("totalPrice")?.let { return it }
    }
    return b.priceText?.takeIf { it.isNotBlank() }
}

private fun priceCurrencyToken(raw: String): String? = when {
    raw.contains('₺') || Regex("""\bTL\b|\bTRY\b""", RegexOption.IGNORE_CASE).containsMatchIn(raw) -> "₺"
    raw.contains('$') || Regex("""\bUSD\b""", RegexOption.IGNORE_CASE).containsMatchIn(raw) -> "$"
    raw.contains('€') || Regex("""\bEUR\b""", RegexOption.IGNORE_CASE).containsMatchIn(raw) -> "€"
    raw.contains('£') || Regex("""\bGBP\b""", RegexOption.IGNORE_CASE).containsMatchIn(raw) -> "£"
    else -> null
}

private fun priceAmount(raw: String): Double? {
    val match = Regex("""[0-9][0-9.,\s]*[0-9]|[0-9]""").find(raw) ?: return null
    var s = match.value.replace(" ", "")
    val lastDot = s.lastIndexOf('.')
    val lastComma = s.lastIndexOf(',')
    s = when {
        lastDot >= 0 && lastComma >= 0 ->
            if (lastDot > lastComma) s.replace(",", "") else s.replace(".", "").replace(",", ".")
        lastComma >= 0 -> if (s.length - lastComma - 1 == 2) s.replace(",", ".") else s.replace(",", "")
        lastDot >= 0 -> if (s.length - lastDot - 1 == 3) s.replace(".", "") else s
        else -> s
    }
    return s.toDoubleOrNull()
}

private fun tripBudgetLabel(bookings: List<TripBookingDto>): String? {
    if (bookings.isEmpty()) return null
    var sum = 0.0
    var currency: String? = null
    for (b in bookings) {
        val text = bookingAmountText(b) ?: return null
        val token = priceCurrencyToken(text) ?: return null
        val amount = priceAmount(text) ?: return null
        if (currency == null) currency = token else if (currency != token) return null
        sum += amount
    }
    val grouped = if (sum % 1.0 == 0.0) "%,d".format(sum.toLong()) else "%,.2f".format(sum)
    return when (currency) {
        "$" -> "\$$grouped"
        "£" -> "£$grouped"
        else -> "$grouped $currency"
    }
}

private fun JsonObject.payloadStr(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

private fun JsonObject.payloadInt(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull

private fun JsonObject.payloadDouble(key: String): Double? = (this[key] as? JsonPrimitive)?.doubleOrNull

private fun travelNeedNights(start: String?, end: String?): Int? {
    if (start == null || end == null) return null
    return runCatching {
        java.time.temporal.ChronoUnit.DAYS
            .between(java.time.LocalDate.parse(start), java.time.LocalDate.parse(end))
            .toInt()
    }.getOrNull()?.takeIf { it > 0 }
}

private fun travelNeedDateLabel(start: String?, end: String?): String? {
    val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMM")
    val s = start?.let { runCatching { java.time.LocalDate.parse(it).format(fmt) }.getOrNull() }
    val e = end?.let { runCatching { java.time.LocalDate.parse(it).format(fmt) }.getOrNull() }
    return when {
        s != null && e != null && s != e -> "$s - $e"
        s != null -> s
        else -> null
    }
}

private val PageBg = Color(0xFFF7F7F7)
private val CardBg = Color.White
private val TextPrimary = Color(0xFF1A1A2E)
private val TextMuted = Color(0xFF717171)
private val ThumbPlaceholder = Color(0xFFEDEDED)
private val CtaColor = Color(0xFF4285F4)
private val RatingYellow = Color(0xFFFFB400)
private val NeedCardBg = Color(0xFFF7F9FD)
private val NeedCardBorder = Color(0xFFE3EBF8)
private val DeleteRed = Color(0xFFD64545)
private val TripDoneGreen = Color(0xFF34A853)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelLibraryScreen(
    onOpenTrip: (String) -> Unit,
    onOpenDiscovery: (String) -> Unit,
    onStart: () -> Unit,
    onCreateTrip: () -> Unit,
    onOpenRoamSession: (String) -> Unit = {},
    onOpenRoamLive: (String) -> Unit = {},
    onOpenRoamHistory: () -> Unit = {},
    onStartRoam: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: TravelLibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val shellBottom = LocalShellBottomPadding.current
    var optionsTrip by remember { mutableStateOf<TripListItemDto?>(null) }
    var optionsDiscovery by remember { mutableStateOf<DiscoveryListItemDto?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load(silent = true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PageBg)
            .padding(bottom = shellBottom),
    ) {
        Text(
            text = stringResource(R.string.bottom_nav_travel),
            color = TextPrimary,
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 20.dp, top = 40.dp, bottom = 2.dp),
        )
        Text(
            text = stringResource(R.string.travel_hub_subtitle),
            color = TextMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(start = 20.dp, bottom = 14.dp),
        )

        when (val s = state) {
            is TravelLibraryUiState.Loading -> TravelLibrarySkeleton(Modifier.weight(1f))

            is TravelLibraryUiState.Error -> CenterBox(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.travel_library_load_error),
                    color = TextMuted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp),
                )
            }

            is TravelLibraryUiState.Loaded -> {
                run {
                    val pagerState = rememberPagerState(pageCount = { 2 })
                    val scope = rememberCoroutineScope()
                    TravelLensToggle(
                        selected = pagerState.currentPage,
                        onSelect = { target -> scope.launch { pagerState.animateScrollToPage(target) } },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) { page ->
                        val tripsEmpty = page == 0 && s.trips.isEmpty()
                        val discoveriesEmpty = page == 1 && s.activeRoam == null &&
                            s.roamSessions.isEmpty() && s.discoveries.isEmpty()
                        if (tripsEmpty) {
                            EmptyTrips(onStart = onStart, modifier = Modifier.fillMaxSize())
                        } else if (discoveriesEmpty) {
                            EmptyDiscoveries(onStart = onStart, modifier = Modifier.fillMaxSize())
                        } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Spacer(Modifier.height(8.dp))
                            if (page == 0) {
                            val active = s.trips.filter { it.status == "active" }
                            val upcomingAll = s.trips.filter { it.status == "planned" && it.startDate != null }
                            val planned = s.trips.filter { it.status == "planned" && it.startDate == null }
                            val completed = s.trips.filter { it.status == "completed" }

                            // Featured (big card): the active trip, else the soonest upcoming.
                            val featured = active.firstOrNull() ?: upcomingAll.firstOrNull()
                            if (featured != null) {
                                SectionHeader(
                                    text = stringResource(
                                        if (featured.status == "active") R.string.travel_active_trip
                                        else R.string.travel_upcoming_trip
                                    )
                                )
                                UpcomingTripCard(
                                    trip = featured,
                                    bookings = s.upcomingBookings,
                                    onOpen = { onOpenTrip(featured.id) },
                                    onLongClick = { optionsTrip = featured },
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                )
                            }
                            val upcomingRest = upcomingAll.filter { it.id != featured?.id }
                            if (upcomingRest.isNotEmpty()) {
                                SectionHeader(text = stringResource(R.string.travel_upcoming_trips))
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    upcomingRest.forEach { trip ->
                                        SavedPlanCard(
                                            trip = trip,
                                            onOpen = { onOpenTrip(trip.id) },
                                            onLongClick = { optionsTrip = trip },
                                        )
                                    }
                                }
                            }
                            if (planned.isNotEmpty()) {
                                SectionHeader(text = stringResource(R.string.travel_saved_plans))
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    planned.forEach { trip ->
                                        SavedPlanCard(
                                            trip = trip,
                                            onOpen = { onOpenTrip(trip.id) },
                                            onLongClick = { optionsTrip = trip },
                                        )
                                    }
                                }
                            }
                            if (completed.isNotEmpty()) {
                                SectionHeader(text = stringResource(R.string.travel_recent_plans))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(completed, key = { it.id }) { trip ->
                                        RecentPlanCard(
                                            trip = trip,
                                            onOpen = { onOpenTrip(trip.id) },
                                            onLongClick = { optionsTrip = trip },
                                        )
                                    }
                                }
                            }
                        } else {
                            s.activeRoam?.let { live ->
                                LiveRoamBanner(
                                    session = live,
                                    onResume = { onOpenRoamLive(live.id) },
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                )
                            }
                            val lastRoam = s.roamSessions.firstOrNull()
                            if (lastRoam != null) {
                                SectionHeader(text = stringResource(R.string.travel_last_roam))
                                LastRoamCard(
                                    ui = lastRoam,
                                    onOpen = { onOpenRoamSession(lastRoam.session.id) },
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                )
                            }
                            val history = s.roamSessions.drop(1)
                            if (history.isNotEmpty()) {
                                SectionHeaderRow(
                                    text = stringResource(R.string.travel_roam_history),
                                    onSeeAll = onOpenRoamHistory,
                                )
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    history.forEach { ui ->
                                        RoamHistoryRow(ui = ui, onOpen = { onOpenRoamSession(ui.session.id) })
                                    }
                                }
                            }
                            if (s.discoveries.isNotEmpty()) {
                                SectionHeader(text = stringResource(R.string.travel_assistant_discoveries))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(s.discoveries, key = { it.id }) { discovery ->
                                        DiscoveryMiniCard(
                                            discovery = discovery,
                                            onOpen = { onOpenDiscovery(discovery.id) },
                                            onLongClick = { optionsDiscovery = discovery },
                                        )
                                    }
                                }
                            }
                            StartDiscoveryBlock(
                                onStartRoam = onStartRoam,
                                onAskAssistant = onStart,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        }
                        }
                    }
                    if (pagerState.currentPage == 0 && s.trips.isNotEmpty()) {
                        CreateTripCta(onClick = onCreateTrip)
                    }
                }
            }
        }
    }

    optionsTrip?.let { trip ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { optionsTrip = null },
            sheetState = sheetState,
            containerColor = Color.White,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Text(
                    text = trip.title,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.deleteTrip(trip.id)
                            optionsTrip = null
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = DeleteRed, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.travel_trip_delete),
                        color = DeleteRed,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    optionsDiscovery?.let { discovery ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { optionsDiscovery = null },
            sheetState = sheetState,
            containerColor = Color.White,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Text(
                    text = discovery.title,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.deleteDiscovery(discovery.id)
                            optionsDiscovery = null
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = DeleteRed, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.travel_discovery_delete),
                        color = DeleteRed,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        color = TextPrimary,
        fontSize = 18.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(start = 20.dp),
    )
}

@Composable
private fun TravelLensToggle(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFEEF3FF))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LensTab(stringResource(R.string.travel_section_trips), Icons.Outlined.Map, selected == 0, Modifier.weight(1f)) { onSelect(0) }
        LensTab(stringResource(R.string.travel_section_discoveries), Icons.Outlined.Explore, selected == 1, Modifier.weight(1f)) { onSelect(1) }
    }
}

@Composable
private fun LensTab(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) CtaColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) Color.White else Color(0xFF5B6B8C),
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            color = if (selected) Color.White else Color(0xFF5B6B8C),
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UpcomingTripCard(
    trip: TripListItemDto,
    bookings: List<TripBookingDto>,
    onOpen: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val countdown = libraryTripCountdown(trip.startDate)
    val dateRange = tripDateRange(trip.startDate, trip.totalDays)
    var needsExpanded by rememberSaveable(trip.id) { mutableStateOf(false) }
    val chevronAngle by animateFloatAsState(if (needsExpanded) 180f else 0f, label = "needsChevron")
    Surface(
        color = CardBg,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(18.dp),
                spotColor = Color.Black.copy(alpha = 0.16f),
                ambientColor = Color.Black.copy(alpha = 0.08f),
                clip = false,
            )
            .combinedClickable(onClick = onOpen, onLongClick = onLongClick),
    ) {
        Column {
        Row(modifier = Modifier.padding(12.dp).height(IntrinsicSize.Min)) {
            Column(
                modifier = Modifier.width(104.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                DiscoveryCover(
                    photoUrls = trip.photoUrls,
                    cover = trip.coverPhotoUrl,
                    contentDescription = trip.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                if (countdown != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF4285F4), Color(0xFF2B63C9))))
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.CalendarMonth, null, tint = Color.White, modifier = Modifier.size(11.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            countdown,
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = trip.title.ifBlank { trip.destination },
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(5.dp))
                    if (dateRange != null) {
                        val withParty = trip.partySize?.let {
                            "$dateRange · ${stringResource(R.string.trip_party_count, it)}"
                        } ?: dateRange
                        IconMeta(Icons.Outlined.CalendarMonth, withParty)
                        Spacer(Modifier.height(3.dp))
                    }
                    IconMeta(Icons.Filled.Place, trip.destination)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CtaColor)
                        .clickable(onClick = onOpen)
                        .padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.trip_action_start),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(5.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }
        }
        if (bookings.isNotEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(1.dp)
                    .background(Color(0xFFEFF2F8)),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { needsExpanded = !needsExpanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.trip_needs_title),
                    color = TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "(${bookings.size})",
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.weight(1f))
                if (!needsExpanded) {
                    tripBudgetLabel(bookings)?.let { total ->
                        Text(
                            total,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                }
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(20.dp).rotate(chevronAngle),
                )
            }
            AnimatedVisibility(
                visible = needsExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                TravelNeedsList(
                    bookings = bookings,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                )
            }
        }
        }
    }
}

@Composable
private fun IconMeta(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = TextMuted, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun tripDateRange(startDate: String?, totalDays: Int): String? {
    if (startDate.isNullOrBlank()) return null
    val start = runCatching { java.time.LocalDate.parse(startDate) }.getOrNull() ?: return null
    val end = start.plusDays((totalDays - 1).coerceAtLeast(0).toLong())
    val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMM")
    return "${start.format(fmt)} - ${end.format(fmt)}"
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SavedPlanCard(
    trip: TripListItemDto,
    onOpen: () -> Unit,
    onLongClick: () -> Unit,
) {
    Surface(
        color = CardBg,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = Color.Black.copy(alpha = 0.12f),
                ambientColor = Color.Black.copy(alpha = 0.06f),
                clip = false,
            )
            .combinedClickable(onClick = onOpen, onLongClick = onLongClick),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                DiscoveryCover(
                    photoUrls = trip.photoUrls,
                    cover = trip.coverPhotoUrl,
                    contentDescription = trip.title,
                    modifier = Modifier
                        .size(width = 104.dp, height = 104.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .size(22.dp)
                        .shadow(2.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.BookmarkBorder, null, tint = CtaColor, modifier = Modifier.size(13.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = trip.title.ifBlank { trip.destination },
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                val meta = buildString {
                    append(stringResource(R.string.travel_trip_days_count, trip.totalDays))
                    trip.partySize?.let { append(" · ").append(stringResource(R.string.trip_party_count, it)) }
                    append(" · ").append(stringResource(R.string.travel_plan_stop_count, trip.spotCount))
                }
                Text(meta, color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    contentPadding = PaddingValues(end = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val bleed = 12.dp.roundToPx()
                            val placeable = measurable.measure(
                                constraints.copy(maxWidth = constraints.maxWidth + bleed),
                            )
                            layout(placeable.width - bleed, placeable.height) {
                                placeable.place(0, 0)
                            }
                        },
                ) {
                    items(trip.totalDays) { i ->
                        DayChip(
                            stringResource(R.string.trip_day_label, i + 1),
                            selected = trip.status == "completed" || i + 1 < trip.currentDay,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                when {
                    trip.status == "completed" -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, null, tint = TripDoneGreen, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            stringResource(R.string.trip_status_completed_badge),
                            color = TripDoneGreen,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    trip.spotCount > 0 -> Row(verticalAlignment = Alignment.CenterVertically) {
                        LinearProgressIndicator(
                            progress = { trip.visitedCount.toFloat() / trip.spotCount },
                            color = CtaColor,
                            trackColor = Color(0xFFE4ECFA),
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(
                                R.string.trip_pct_complete,
                                (trip.visitedCount * 100f / trip.spotCount).toInt(),
                            ),
                            color = TextMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayChip(label: String, selected: Boolean = false) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) CtaColor else Color(0xFFEEF3FF))
            .border(1.dp, if (selected) CtaColor else Color(0xFFC9DCFF), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            label,
            color = if (selected) Color.White else CtaColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun SectionHeaderRow(text: String, onSeeAll: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f),
        )
        if (onSeeAll != null) {
            Text(
                text = stringResource(R.string.travel_see_all),
                color = CtaColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSeeAll)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun LiveRoamBanner(
    session: com.mermela.nearby.data.remote.dto.nearby.RoamSessionDto,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val remaining = remember(session.id, session.endsAt) {
        runCatching {
            val ends = java.time.OffsetDateTime.parse(session.endsAt).toInstant()
            java.time.Duration.between(java.time.Instant.now(), ends).toMinutes().toInt().coerceAtLeast(0)
        }.getOrDefault(0)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(20.dp),
                spotColor = CtaColor.copy(alpha = 0.45f),
                ambientColor = CtaColor.copy(alpha = 0.25f),
                clip = false,
            )
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF4285F4), Color(0xFF2B63C9))))
            .clickable(onClick = onResume)
            .padding(16.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color.White.copy(alpha = 0.18f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    stringResource(R.string.travel_roam_live_badge),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.travel_roam_live_title),
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.roam_card_subtitle_on, remaining, session.discoveryCount),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .clickable(onClick = onResume)
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.travel_roam_resume),
                    color = CtaColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(5.dp))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = CtaColor, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun LastRoamCard(
    ui: RoamSessionUi,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = CardBg,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = Color.Black.copy(alpha = 0.12f),
                ambientColor = Color.Black.copy(alpha = 0.06f),
                clip = false,
            )
            .clickable(onClick = onOpen),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            DiscoveryCover(
                photoUrls = ui.session.thumbnailUrls,
                cover = null,
                contentDescription = null,
                modifier = Modifier
                    .size(width = 104.dp, height = 104.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ui.displayName ?: formatRoamSessionDate(ui.session.startedAt),
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                IconMeta(Icons.Outlined.Schedule, roamStatsLine(ui))
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFFEEF3FF))
                        .border(1.dp, Color(0xFFC9DCFF), RoundedCornerShape(11.dp))
                        .clickable(onClick = onOpen)
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        stringResource(R.string.travel_view_discovery),
                        color = CtaColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoamHistoryRow(ui: RoamSessionUi, onOpen: () -> Unit) {
    Surface(
        color = CardBg,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(14.dp),
                spotColor = Color.Black.copy(alpha = 0.10f),
                ambientColor = Color.Black.copy(alpha = 0.05f),
                clip = false,
            )
            .clickable(onClick = onOpen),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DiscoveryCover(
                photoUrls = ui.session.thumbnailUrls,
                cover = null,
                contentDescription = null,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ui.displayName ?: formatRoamSessionDate(ui.session.startedAt),
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    roamStatsLine(ui),
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextMuted.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun StartDiscoveryBlock(
    onStartRoam: () -> Unit,
    onAskAssistant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFFEEF3FF))
            .border(1.dp, Color(0xFFC9DCFF), RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Text(
            stringResource(R.string.travel_start_discovery_title),
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.travel_start_discovery_body),
            color = TextMuted,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Roam (Gezi Modu) start — disabled until Roam ships.
            /*
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CtaColor)
                    .clickable(onClick = onStartRoam)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.travel_start_roam_cta),
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
            */
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFC9DCFF), RoundedCornerShape(12.dp))
                    .clickable(onClick = onAskAssistant)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.travel_ask_assistant_cta),
                    color = CtaColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun RecentPlanCard(
    trip: TripListItemDto,
    onOpen: () -> Unit,
    onLongClick: () -> Unit,
) {
    Surface(
        color = CardBg,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 2.dp,
        modifier = Modifier
            .width(136.dp)
            .combinedClickable(onClick = onOpen, onLongClick = onLongClick),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ThumbPlaceholder),
            ) {
                if (!trip.coverPhotoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = trip.coverPhotoUrl,
                        contentDescription = trip.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Map, null, tint = CtaColor.copy(alpha = 0.4f), modifier = Modifier.size(22.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = trip.title.ifBlank { trip.destination },
                    color = TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp,
                    modifier = Modifier.weight(1f),
                )
                Icon(Icons.Outlined.BookmarkBorder, null, tint = CtaColor, modifier = Modifier.padding(top = 2.dp).size(14.dp))
            }
            Spacer(Modifier.height(3.dp))
            Text(
                stringResource(R.string.travel_trip_days_count, trip.totalDays),
                color = TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun roamStatsLine(ui: RoamSessionUi): String {
    val duration = if (ui.durationMinutes >= 60) {
        stringResource(R.string.roam_sheet_duration_value_hr, ui.durationMinutes / 60, ui.durationMinutes % 60)
    } else {
        stringResource(R.string.roam_sheet_duration_value, ui.durationMinutes)
    }
    val distance = when {
        ui.distanceMeters >= 1000 -> stringResource(R.string.roam_sheet_radius_value_km, ui.distanceMeters / 1000.0)
        ui.distanceMeters > 0 -> stringResource(R.string.trip_distance_m, ui.distanceMeters.toInt())
        else -> null
    }
    val discoveries = stringResource(R.string.travel_roam_discovery_count, ui.session.discoveryCount)
    return listOfNotNull(duration, distance, discoveries).joinToString(" · ")
}

private fun formatRoamSessionDate(iso: String): String =
    runCatching {
        java.time.OffsetDateTime.parse(iso).toLocalDate()
            .format(java.time.format.DateTimeFormatter.ofPattern("d MMMM"))
    }.getOrDefault(iso.take(10))

@Composable
private fun libraryTripCountdown(startDate: String?): String? {
    if (startDate.isNullOrBlank()) return null
    val start = runCatching { java.time.LocalDate.parse(startDate) }.getOrNull() ?: return null
    val days = java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(), start)
    return when {
        days > 0 -> stringResource(R.string.trip_countdown_days, days.toInt())
        days == 0L -> stringResource(R.string.trip_countdown_today)
        else -> null
    }
}

@Composable
private fun DiscoveryCover(
    photoUrls: List<String>,
    cover: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val pics = remember(photoUrls, cover) {
        photoUrls.filter { it.isNotBlank() }.ifEmpty { listOfNotNull(cover?.takeIf { it.isNotBlank() }) }
    }
    val gap = 2.dp
    when {
        pics.size >= 2 -> Column(modifier) {
            Row(Modifier.weight(1f).fillMaxWidth()) {
                CoverCell(pics.getOrNull(0), Modifier.weight(1f).fillMaxHeight())
                Spacer(Modifier.width(gap))
                CoverCell(pics.getOrNull(1), Modifier.weight(1f).fillMaxHeight())
            }
            Spacer(Modifier.height(gap))
            Row(Modifier.weight(1f).fillMaxWidth()) {
                CoverCell(pics.getOrNull(2) ?: pics.getOrNull(0), Modifier.weight(1f).fillMaxHeight())
                Spacer(Modifier.width(gap))
                CoverCell(pics.getOrNull(3) ?: pics.getOrNull(1), Modifier.weight(1f).fillMaxHeight())
            }
        }
        pics.size == 1 -> CoverCell(pics[0], modifier, contentDescription)
        else -> CoverPlaceholder(modifier)
    }
}

@Composable
private fun CoverCell(url: String?, modifier: Modifier, contentDescription: String? = null) {
    if (url != null) {
        AsyncImage(
            model = url,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        CoverPlaceholder(modifier)
    }
}

@Composable
private fun CoverPlaceholder(modifier: Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(CtaColor.copy(alpha = 0.18f), CtaColor.copy(alpha = 0.05f))),
        ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Map,
            contentDescription = null,
            tint = CtaColor.copy(alpha = 0.55f),
            modifier = Modifier.size(28.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DiscoveryMiniCard(
    discovery: DiscoveryListItemDto,
    onOpen: () -> Unit,
    onLongClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CardBg,
        shadowElevation = 5.dp,
        modifier = Modifier
            .width(210.dp)
            .height(260.dp)
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(18.dp),
                spotColor = Color.Black.copy(alpha = 0.18f),
                ambientColor = Color.Black.copy(alpha = 0.10f),
                clip = false,
            )
            .combinedClickable(onClick = onOpen, onLongClick = onLongClick),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            DiscoveryCover(
                photoUrls = discovery.photoUrls,
                cover = discovery.coverPhotoUrl,
                contentDescription = discovery.title,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.45f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.72f),
                        ),
                    ),
            )
            Surface(
                color = Color.White.copy(alpha = 0.92f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Place,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.guide_places_count, discovery.itemCount),
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Text(
                text = discovery.title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 18.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun CreateTripCta(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = CtaColor),
        shape = RoundedCornerShape(16.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .shadow(
                elevation = 20.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = CtaColor.copy(alpha = 0.55f),
                ambientColor = CtaColor.copy(alpha = 0.32f),
                clip = false,
            ),
    ) {
        Text(
            text = stringResource(R.string.travel_create_trip_cta),
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
}

@Composable
private fun EmptyTrips(onStart: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EmptyHero(accent = CtaColor)
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.travel_empty_trips_title),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.travel_empty_trips_body),
            color = TextMuted,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onStart,
            colors = ButtonDefaults.buttonColors(containerColor = CtaColor),
            shape = RoundedCornerShape(16.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(16.dp),
                    spotColor = CtaColor.copy(alpha = 0.5f),
                    ambientColor = CtaColor.copy(alpha = 0.32f),
                    clip = false,
                ),
        ) {
            Text(
                text = stringResource(R.string.travel_create_trip_cta),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun EmptyDiscoveries(onStart: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EmptyHero(accent = CtaColor, icon = Icons.Outlined.Explore)
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.travel_empty_discoveries_title),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.travel_empty_discoveries_body),
            color = TextMuted,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onStart,
            colors = ButtonDefaults.buttonColors(containerColor = CtaColor),
            shape = RoundedCornerShape(16.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(16.dp),
                    spotColor = CtaColor.copy(alpha = 0.5f),
                    ambientColor = CtaColor.copy(alpha = 0.32f),
                    clip = false,
                ),
        ) {
            Text(
                text = stringResource(R.string.travel_ask_assistant_cta),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun EmptyHero(accent: Color, icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Outlined.Map) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.16f), Color.Transparent),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .size(96.dp)
                .shadow(
                    elevation = 22.dp,
                    shape = CircleShape,
                    spotColor = accent.copy(alpha = 0.45f),
                    ambientColor = accent.copy(alpha = 0.28f),
                    clip = false,
                )
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color.White, accent.copy(alpha = 0.12f)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(40.dp),
            )
        }
    }
}

@Composable
private fun CenterBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}
