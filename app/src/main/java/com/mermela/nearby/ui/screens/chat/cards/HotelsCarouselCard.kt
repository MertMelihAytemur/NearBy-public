package com.mermela.nearby.ui.screens.chat.cards

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Hotel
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import coil.compose.AsyncImage
import com.mermela.nearby.R
import com.mermela.nearby.data.trips.AddBookingRequestDto
import com.mermela.nearby.ui.screens.chat.bounceClick
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

private val json = Json { ignoreUnknownKeys = true }
private val CardBg = Color.White
private val CardBorder = Color(0xFFECECEC)
private val WarmOrange = Color(0xFFE0832E)
private val RatingYellow = Color(0xFFFFB400)
private val TextPrimary = Color(0xFF1A1A1A)
private val TextMuted = Color(0xFF717171)
private val ThumbPlaceholder = Color(0xFFEDEDED)
private val PhotoSize = 76.dp

@Composable
fun HotelsCarouselCard(
    rawJson: String,
    modifier: Modifier = Modifier,
    addToTripId: String? = null,
) {
    val parsed = remember(rawJson) { parseHotelsPayload(rawJson) }
    if (parsed == null || parsed.hotels.isEmpty()) return

    val context = LocalContext.current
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
        if (parsed.destination.isNotBlank()) {
            Text(
                text = stringResource(
                    R.string.hotel_count_header,
                    parsed.hotels.size,
                    parsed.destination
                ),
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 2.dp),
            )
        }
        parsed.hotels.forEach { hotel ->
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                HotelRowCard(hotel = hotel, onTap = { openBooking(hotel.bookingUrl) })
                AddToTripRow(
                    draft = AddBookingRequestDto(
                        type = "hotel",
                        title = hotel.name,
                        subtitle = hotel.area?.takeIf { it.isNotBlank() },
                        priceText = hotel.totalPrice ?: hotel.pricePerNight,
                        bookingUrl = hotel.bookingUrl,
                        payloadJson = buildJsonObject {
                            hotel.imageUrl?.takeIf { it.isNotBlank() }?.let { put("imageUrl", it) }
                            hotel.rating?.let { put("rating", it) }
                            if (hotel.reviewsCount > 0) put("reviewsCount", hotel.reviewsCount)
                            hotel.area?.takeIf { it.isNotBlank() }?.let { put("area", it) }
                            hotel.distanceToCenterMeters?.let { put("distanceToCenterMeters", it) }
                            hotel.nights?.let { put("nights", it) }
                            put("pricePerNight", hotel.pricePerNight)
                            hotel.totalPrice?.takeIf { it.isNotBlank() }?.let { put("totalPrice", it) }
                        }.toString(),
                    ),
                    fixedTripId = addToTripId,
                )
            }
        }
    }
}

@Composable
private fun HotelRowCard(hotel: HotelEntry, onTap: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBg,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onTap),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(PhotoSize)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ThumbPlaceholder),
                contentAlignment = Alignment.Center,
            ) {
                if (!hotel.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = hotel.imageUrl,
                        contentDescription = hotel.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Hotel,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = hotel.name,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                HotelMetaRow(hotel)
                hotel.rationale?.takeIf { it.isNotBlank() }?.let { rationale ->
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
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = hotel.pricePerNight.ifBlank { "—" },
                    color = WarmOrange,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = stringResource(R.string.hotel_per_night),
                    color = TextMuted,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun HotelMetaRow(hotel: HotelEntry) {
    val parts = buildList {
        hotel.area?.takeIf { it.isNotBlank() }?.let { add(it) }
        hotel.distanceToCenterMeters?.let {
            add(
                stringResource(
                    R.string.hotel_to_center,
                    formatDistance(it)
                )
            )
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        hotel.rating?.let { rating ->
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = RatingYellow,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = String.format("%.1f", rating),
                color = TextMuted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
            )
            if (hotel.reviewsCount > 0) {
                Text(
                    text = " (${hotel.reviewsCount})",
                    color = TextMuted,
                    fontSize = 11.sp,
                )
            }
        }
        if (parts.isNotEmpty()) {
            Text(
                text = "  ·  " + parts.joinToString("  ·  "),
                color = TextMuted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun formatDistance(meters: Int): String =
    if (meters < 1000) "$meters m" else String.format("%.1f km", meters / 1000.0)

private data class HotelsPayload(
    val hotels: List<HotelEntry>,
    val destination: String,
)

private data class HotelEntry(
    val propertyId: String,
    val name: String,
    val pricePerNight: String,
    val totalPrice: String?,
    val nights: Int?,
    val rating: Double?,
    val reviewsCount: Int,
    val area: String?,
    val distanceToCenterMeters: Int?,
    val rationale: String?,
    val imageUrl: String?,
    val bookingUrl: String?,
)

private fun parseHotelsPayload(rawJson: String): HotelsPayload? {
    return try {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val arr = root["hotels"] as? JsonArray ?: return null
        val cardNights = (root["nights"] as? JsonPrimitive)?.intOrNull
        val destination = root.str("destination").orEmpty()
        val entries = arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val name = obj.str("name") ?: return@mapNotNull null
            HotelEntry(
                propertyId = obj.str("propertyId").orEmpty(),
                name = name,
                pricePerNight = obj.str("pricePerNight").orEmpty(),
                totalPrice = obj.str("totalPrice"),
                nights = (obj["nights"] as? JsonPrimitive)?.intOrNull ?: cardNights,
                rating = (obj["rating"] as? JsonPrimitive)?.doubleOrNull,
                reviewsCount = (obj["reviewsCount"] as? JsonPrimitive)?.intOrNull ?: 0,
                area = obj.str("area"),
                distanceToCenterMeters = (obj["distanceToCenterMeters"] as? JsonPrimitive)?.intOrNull,
                rationale = obj.str("rationale"),
                imageUrl = obj.str("imageUrl"),
                bookingUrl = obj.str("bookingUrl"),
            )
        }
        HotelsPayload(hotels = entries, destination = destination)
    } catch (_: Throwable) {
        null
    }
}

private fun JsonObject.str(key: String): String? {
    val prim = this[key] as? JsonPrimitive ?: return null
    return prim.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }
}
