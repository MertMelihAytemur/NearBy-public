package com.mermela.nearby.ui.screens.chat.cards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Place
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mermela.nearby.ui.screens.chat.bounceClick
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject

private val guideJson = Json { ignoreUnknownKeys = true }
private val CardBg = Color.White
private val CardBorder = Color(0xFFECECEC)
private val TitleColor = Color(0xFF1A1A1A)
private val TextMuted = Color(0xFF717171)
private val ThumbPlaceholder = Color(0xFFEDEDED)
private val RatingGold = Color(0xFFFFB400)
private val Chevron = Color(0xFFB4AA99)
private val PhotoSize = 64.dp

@Composable
fun TravelGuideCard(
    rawJson: String,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val guide = remember(rawJson) { parseGuidePayload(rawJson) }
    if (guide == null || guide.items.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column {
            Text(
                guide.title,
                color = TitleColor,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 22.sp
            )
            guide.intro?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(3.dp))
                Text(
                    it,
                    color = TextMuted,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        guide.items.forEach { item ->
            GuideRowCard(
                item = item,
                onTap = { onOpenDetail(item.placeId) },
            )
        }
    }
}

@Composable
private fun GuideRowCard(item: GuideItem, onTap: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBg,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onTap),
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(PhotoSize)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ThumbPlaceholder),
                contentAlignment = Alignment.Center,
            ) {
                if (!item.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        Icons.Outlined.Place,
                        null,
                        tint = TextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    item.name,
                    color = TitleColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    item.rating?.let { rating ->
                        Icon(
                            Icons.Filled.Star,
                            null,
                            tint = RatingGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            formatRating(rating),
                            color = TextMuted,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    val tail = item.area?.takeIf { it.isNotBlank() }.orEmpty()
                    if (tail.isNotBlank()) {
                        Text(
                            text = if (item.rating != null) "  ·  $tail" else tail,
                            color = TextMuted,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                item.blurb.takeIf { it.isNotBlank() }?.let {
                    Text(
                        it,
                        color = TitleColor.copy(alpha = 0.72f),
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Outlined.ChevronRight, null, tint = Chevron, modifier = Modifier.size(16.dp))
        }
    }
}

private data class GuideData(
    val title: String,
    val intro: String?,
    val items: List<GuideItem>,
)

private data class GuideItem(
    val placeId: String,
    val name: String,
    val blurb: String,
    val thumbnailUrl: String?,
    val rating: Double?,
    val area: String?,
    val latitude: Double?,
    val longitude: Double?,
)

private fun parseGuidePayload(rawJson: String): GuideData? {
    val root =
        runCatching { guideJson.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return null
    val title = root.str("title") ?: return null
    val items = (root["items"] as? JsonArray).orEmptyArray().mapIndexedNotNull { index, el ->
        val obj = el as? JsonObject ?: return@mapIndexedNotNull null
        val name = obj.str("name") ?: return@mapIndexedNotNull null
        GuideItem(
            placeId = obj.str("placeId") ?: "guide-item-$index",
            name = name,
            blurb = obj.str("blurb").orEmpty(),
            thumbnailUrl = obj.str("thumbnailUrl"),
            rating = (obj["rating"] as? JsonPrimitive)?.doubleOrNull,
            area = obj.str("area"),
            latitude = (obj["latitude"] as? JsonPrimitive)?.doubleOrNull,
            longitude = (obj["longitude"] as? JsonPrimitive)?.doubleOrNull,
        )
    }
    if (items.isEmpty()) return null
    return GuideData(title = title, intro = root.str("intro"), items = items)
}

private fun JsonArray?.orEmptyArray(): JsonArray = this ?: JsonArray(emptyList())

private fun JsonObject.str(key: String): String? {
    val prim = this[key] as? JsonPrimitive ?: return null
    if (!prim.isString) return null
    return prim.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }
}

private fun formatRating(value: Double): String {
    val rounded = (Math.round(value * 10.0) / 10.0)
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
}
