package com.mermela.nearby.ui.screens.chat.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R
import coil.compose.AsyncImage
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

private val curatedJson = Json { ignoreUnknownKeys = true }
private val CpTextPrimary = Color(0xFF1A1A2E)
private val CpTextMuted = Color(0xFF717171)
private val CpAccent = Color(0xFF4285F4)
private val CpStarColor = Color(0xFFF5A623)
private val CpThumbPlaceholder = Color(0xFFE3E3E8)
private val CpCardBg = Color.White
private val CpCaveatColor = Color(0xFFB7791F)

private data class CuratedItem(
    val placeId: String,
    val name: String,
    val rationale: String,
    val caveat: String?,
    val photoUrl: String?,
    val rating: Double?,
    val ratingCount: Int?,
)

private data class CuratedGroup(
    val title: String,
    val items: List<CuratedItem>,
)

@Composable
fun CuratedPicksCard(
    rawJson: String,
    onOpenDetail: (placeId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val groups = remember(rawJson) {
        runCatching { parseGroups(rawJson) }.getOrDefault(emptyList())
    }
    if (groups.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        groups.forEach { group ->
            CuratedGroupSection(group = group, onOpenDetail = onOpenDetail)
        }
    }
}

@Composable
private fun CuratedGroupSection(
    group: CuratedGroup,
    onOpenDetail: (placeId: String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(CpAccent),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = group.title,
                color = CpTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.curated_places_count, group.items.size),
                color = CpTextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items = group.items, key = { it.placeId }) { item ->
                PickItemCard(item = item, onOpen = { onOpenDetail(item.placeId) })
            }
        }
    }
}

@Composable
private fun PickItemCard(
    item: CuratedItem,
    onOpen: () -> Unit,
) {
    Surface(
        color = CpCardBg,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 3.dp,
        modifier = Modifier
            .width(180.dp)
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = Color.Black.copy(alpha = 0.16f),
                ambientColor = Color.Black.copy(alpha = 0.08f),
                clip = false,
            )
            .clickable(onClick = onOpen),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(CpThumbPlaceholder),
            ) {
                if (!item.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.photoUrl,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        CpAccent.copy(alpha = 0.15f),
                                        CpAccent.copy(alpha = 0.05f),
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Place,
                            contentDescription = null,
                            tint = CpAccent.copy(alpha = 0.45f),
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                    text = item.name,
                    color = CpTextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.rating != null) {
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = CpStarColor,
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = String.format("%.1f", item.rating),
                            color = CpTextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (item.ratingCount != null && item.ratingCount > 0) {
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "(${item.ratingCount})",
                                color = CpTextMuted,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
                if (item.rationale.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = item.rationale,
                        color = CpTextMuted,
                        fontSize = 11.5.sp,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 15.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!item.caveat.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = CpCaveatColor,
                            modifier = Modifier.size(11.dp).padding(top = 1.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = item.caveat,
                            color = CpCaveatColor,
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun parseGroups(rawJson: String): List<CuratedGroup> {
    val root = curatedJson.parseToJsonElement(rawJson).jsonObject
    val groupsArr = root["groups"] as? JsonArray ?: return emptyList()
    return groupsArr.mapNotNull { groupEl ->
        val obj = groupEl as? JsonObject ?: return@mapNotNull null
        val title = obj.str("title") ?: return@mapNotNull null
        val itemsArr = obj["items"] as? JsonArray ?: return@mapNotNull null
        val items = itemsArr.mapNotNull { itemEl ->
            val it = itemEl as? JsonObject ?: return@mapNotNull null
            val placeId = it.str("placeId") ?: return@mapNotNull null
            val name = it.str("name") ?: return@mapNotNull null
            CuratedItem(
                placeId = placeId,
                name = name,
                rationale = it.str("rationale").orEmpty(),
                caveat = it.str("caveat"),
                photoUrl = it.str("photoUrl"),
                rating = (it["rating"] as? JsonPrimitive)?.doubleOrNull,
                ratingCount = (it["ratingCount"] as? JsonPrimitive)?.intOrNull,
            )
        }
        if (items.isEmpty()) null else CuratedGroup(title, items)
    }
}

private fun JsonObject.str(key: String): String? {
    val prim = this[key] as? JsonPrimitive ?: return null
    if (!prim.isString) return null
    return prim.content.takeIf { it.isNotBlank() && it != "null" }
}
