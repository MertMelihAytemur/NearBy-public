package com.mermela.nearby.ui.screens.chat.cards

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

private val CardCornerRadius = 18.dp
private val CardHeight = 260.dp
private val OverlayGradient = Brush.verticalGradient(
    colors = listOf(
        Color.Transparent,
        Color.Black.copy(alpha = 0.35f),
        Color.Black.copy(alpha = 0.78f),
    ),
)

private val json = Json { ignoreUnknownKeys = true }

@Composable
fun EventsCarouselCard(
    rawJson: String,
    modifier: Modifier = Modifier,
) {
    val parsed = remember(rawJson) { parseEventsPayload(rawJson) }
    if (parsed == null || parsed.events.isEmpty()) return

    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { parsed.events.size })

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 12.dp),
            pageSpacing = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(CardHeight),
        ) { page ->
            val event = parsed.events[page]
            EventCard(
                event = event,
                onTap = {
                    val url = event.ticketUrl ?: event.link
                    if (!url.isNullOrBlank()) {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, url.toUri())
                            )
                        }
                    }
                },
            )
        }
        if (parsed.events.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(parsed.events.size) { i ->
                    val active = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (active) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) Color(0xFFFF385C)
                                else Color(0xFFD9D9D9)
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun EventCard(
    event: EventEntry,
    onTap: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(CardCornerRadius),
        shadowElevation = 4.dp,
        color = Color(0xFFEFEFEF),
        onClick = onTap,
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = event.imageUrl,
                contentDescription = event.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(OverlayGradient),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = event.title,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 21.sp,
                )
                event.whenText?.takeIf { it.isNotBlank() }?.let {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = it,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                val venueLine = listOfNotNull(event.venueName, event.address)
                    .joinToString(" · ")
                    .takeIf { it.isNotBlank() }
                if (venueLine != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = venueLine,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!event.ticketUrl.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onTap,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = event.ticketSource
                                    ?: stringResource(R.string.assistant_event_ticket_default),
                                color = Color(0xFF222222),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = Color(0xFF222222),
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class EventsPayload(
    val city: String?,
    val events: List<EventEntry>,
)

private data class EventEntry(
    val title: String,
    val whenText: String?,
    val venueName: String?,
    val address: String?,
    val imageUrl: String,
    val link: String?,
    val ticketSource: String?,
    val ticketUrl: String?,
)

private fun parseEventsPayload(raw: String): EventsPayload? = runCatching {
    val root = json.parseToJsonElement(raw) as? JsonObject ?: return@runCatching null
    val city = (root["city"] as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull
    val arr = root["events"] as? JsonArray ?: return@runCatching null
    val events = arr.mapNotNull { el ->
        val obj = el as? JsonObject ?: return@mapNotNull null
        val title = obj["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        val imageUrl = obj["imageUrl"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        EventEntry(
            title = title,
            whenText = obj["when"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
            venueName = obj["venueName"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
            address = obj["address"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
            imageUrl = imageUrl,
            link = obj["link"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
            ticketSource = obj["ticketSource"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
            ticketUrl = obj["ticketUrl"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
        )
    }
    EventsPayload(city = city, events = events)
}.getOrNull()
