package com.mermela.nearby.ui.screens.chat.cards

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import coil.compose.AsyncImage
import com.mermela.nearby.R
import com.mermela.nearby.data.trips.AddBookingRequestDto
import com.mermela.nearby.ui.screens.chat.bounceClick
import com.mermela.nearby.ui.screens.chat.pressScale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

private val json = Json { ignoreUnknownKeys = true }
private val CardBg = Color.White
private val Hairline = Color(0xFFECECEC)
private val WarmOrange = Color(0xFFE0832E)
private val SelectGreen = Color(0xFF4C9A5A)
private val TextPrimary = Color(0xFF1A1A1A)
private val TextMuted = Color(0xFF717171)
private val LogoTrayBg = Color(0xFFF4F1EB)
private const val MAX_VISIBLE_FLIGHTS = 5

@Composable
fun FlightsCarouselCard(
    rawJson: String,
    modifier: Modifier = Modifier,
    onChangeDates: () -> Unit = {},
    addToTripId: String? = null,
) {
    val parsed = remember(rawJson) { parseFlightsPayload(rawJson) }
    if (parsed == null || parsed.flights.isEmpty()) return

    val context = LocalContext.current
    val visible = parsed.flights.take(MAX_VISIBLE_FLIGHTS)
    val hiddenCount = (parsed.flights.size - visible.size).coerceAtLeast(0)

    fun openBooking(url: String?) {
        url?.takeIf { it.isNotBlank() }?.let {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, it.toUri())) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FlightsHeader(parsed = parsed, onChangeDates = onChangeDates)
        visible.forEach { flight ->
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                FlightRowCard(flight = flight, onTap = { openBooking(flight.bookingUrl) })
                AddToTripRow(
                    draft = AddBookingRequestDto(
                        type = "flight",
                        title = flight.airline,
                        subtitle = "${flight.departureAirport} ${flight.departureTime} → ${flight.arrivalAirport} ${flight.arrivalTime}",
                        priceText = flight.price,
                        bookingUrl = flight.bookingUrl,
                        startDate = parsed.outbound.takeIf { it.isNotBlank() },
                        payloadJson = buildJsonObject {
                            put("departureAirport", flight.departureAirport)
                            put("arrivalAirport", flight.arrivalAirport)
                            put("departureTime", flight.departureTime)
                            put("arrivalTime", flight.arrivalTime)
                            put("durationMinutes", flight.durationMinutes)
                            put("stops", flight.stops)
                            flight.baggage.takeIf { it.isNotBlank() }?.let { put("baggage", it) }
                            flight.airlineLogo?.takeIf { it.isNotBlank() }?.let { put("airlineLogo", it) }
                        }.toString(),
                    ),
                    fixedTripId = addToTripId,
                )
            }
        }
        if (hiddenCount > 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardBg,
                border = BorderStroke(1.dp, Hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.flight_see_all),
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun FlightsHeader(parsed: FlightsPayload, onChangeDates: () -> Unit) {
    val context = LocalContext.current
    val title = if (parsed.origin.isNotBlank() && parsed.destination.isNotBlank()) {
        stringResource(R.string.flight_best_title, parsed.origin, parsed.destination)
    } else null
    val subtitle = remember(parsed) {
        buildList {
            if (parsed.outbound.isNotBlank()) add(parsed.outbound)
            parsed.passengers?.let { add(context.getString(R.string.flight_passengers, it)) }
            parsed.cabin?.let { add(cabinLabel(it, context)) }
        }.takeIf { it.isNotEmpty() }?.joinToString("  ·  ")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            title?.let {
                Text(
                    text = it,
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 23.sp,
                )
            }
            subtitle?.let {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = it,
                    color = TextMuted,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        val changeInteraction =
            remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CardBg,
            border = BorderStroke(1.dp, Hairline),
            onClick = onChangeDates,
            interactionSource = changeInteraction,
            modifier = Modifier.pressScale(changeInteraction),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.flight_change_dates),
                    color = TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun FlightRowCard(flight: FlightEntry, onTap: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBg,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, Hairline),
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onTap),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlightLogo(flight.airlineLogo)
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    flight.departureTime.shortTime(),
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(flight.departureAirport.ifBlank { "—" }, color = TextMuted, fontSize = 11.sp)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = formatDuration(flight.durationMinutes, LocalContext.current),
                    color = TextMuted,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(Hairline))
                    Icon(
                        imageVector = Icons.Outlined.Flight,
                        contentDescription = null,
                        tint = WarmOrange,
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(12.dp),
                    )
                    Box(modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(Hairline))
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (flight.stops == 0) stringResource(R.string.flight_nonstop) else stringResource(
                        R.string.flight_stops,
                        flight.stops
                    ),
                    color = if (flight.stops == 0) SelectGreen else TextMuted,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    flight.arrivalTime.shortTime(),
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(flight.arrivalAirport.ifBlank { "—" }, color = TextMuted, fontSize = 11.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (flight.baggage.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Luggage,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            flight.baggage,
                            color = TextMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = flight.price.ifBlank { "—" },
                    color = WarmOrange,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = Color(0xFFB4AA99),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun FlightLogo(logoUrl: String?) {
    if (!logoUrl.isNullOrBlank()) {
        AsyncImage(
            model = logoUrl,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(LogoTrayBg)
                .padding(6.dp),
        )
    } else {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(LogoTrayBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Flight,
                contentDescription = null,
                tint = WarmOrange,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun formatDuration(minutes: Int, context: android.content.Context): String {
    if (minutes <= 0) return ""
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) context.getString(
        R.string.flight_duration_hours_minutes,
        h,
        m
    ) else context.getString(R.string.flight_duration_minutes, m)
}

private fun String.shortTime(): String {
    if (isBlank()) return ""
    val trimmed = trim()
    val timePart = when {
        'T' in trimmed -> trimmed.substringAfter('T')
        ' ' in trimmed -> trimmed.substringAfterLast(' ')
        else -> trimmed
    }
    return timePart.take(5)
}

private data class FlightsPayload(
    val flights: List<FlightEntry>,
    val origin: String,
    val destination: String,
    val outbound: String,
    val passengers: Int?,
    val cabin: String?,
)

private data class FlightEntry(
    val airline: String,
    val departureTime: String,
    val arrivalTime: String,
    val departureAirport: String,
    val arrivalAirport: String,
    val durationMinutes: Int,
    val stops: Int,
    val price: String,
    val baggage: String,
    val airlineLogo: String?,
    val bookingUrl: String?,
)

private fun parseFlightsPayload(rawJson: String): FlightsPayload? {
    return try {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val arr = root["flights"] as? JsonArray ?: return null
        val origin = root.str("origin").orEmpty()
        val destination = root.str("destination").orEmpty()
        val outbound = root.str("outboundDate").orEmpty()
        val passengers =
            (root["passengers"] as? kotlinx.serialization.json.JsonPrimitive)?.intOrNull
        val cabin = root.str("cabinClass")

        val entries = arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val airline = obj.str("airline") ?: return@mapNotNull null
            FlightEntry(
                airline = airline,
                departureTime = obj.str("departureTime").orEmpty(),
                arrivalTime = obj.str("arrivalTime").orEmpty(),
                departureAirport = obj.str("departureAirport").orEmpty(),
                arrivalAirport = obj.str("arrivalAirport").orEmpty(),
                durationMinutes = (obj["durationMinutes"] as? kotlinx.serialization.json.JsonPrimitive)?.intOrNull
                    ?: 0,
                stops = (obj["stops"] as? kotlinx.serialization.json.JsonPrimitive)?.intOrNull ?: 0,
                price = obj.str("price").orEmpty(),
                baggage = obj.str("baggage").orEmpty(),
                airlineLogo = obj.str("airlineLogo"),
                bookingUrl = obj.str("bookingUrl"),
            )
        }
        FlightsPayload(
            flights = entries,
            origin = origin,
            destination = destination,
            outbound = outbound,
            passengers = passengers,
            cabin = cabin,
        )
    } catch (_: Throwable) {
        null
    }
}

private fun cabinLabel(raw: String, context: android.content.Context): String =
    when (raw.uppercase()) {
        "ECONOMY" -> context.getString(R.string.flight_cabin_economy)
        "PREMIUM_ECONOMY", "PREMIUM" -> context.getString(R.string.flight_cabin_premium)
        "BUSINESS" -> context.getString(R.string.flight_cabin_business)
        "FIRST" -> context.getString(R.string.flight_cabin_first)
        else -> raw
    }

private fun JsonObject.str(key: String): String? {
    val prim = this[key] as? kotlinx.serialization.json.JsonPrimitive ?: return null
    return prim.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }
}
