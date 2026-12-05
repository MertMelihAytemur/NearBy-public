package com.mermela.nearby.ui.screens.chat.cards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mermela.nearby.R
import com.mermela.nearby.ui.screens.chat.bounceClick
import com.mermela.nearby.ui.screens.chat.pressScale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

private val planJson = Json { ignoreUnknownKeys = true }
private val WarmOrange = Color(0xFFE0832E)
private val CardBorder = Color(0xFFECECEC)
private val ChipIdleBg = Color(0xFFF4F1EB)
private val TpTextPrimary = Color(0xFF1A1A1A)
private val TpTextMuted = Color(0xFF717171)
private val TpThumbBg = Color(0xFFEDEDED)

@Composable
fun TripPlanCard(
    rawJson: String,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val plan = remember(rawJson) { parsePlan(rawJson) }
    if (plan == null || plan.days.isEmpty()) return
    PlanCard(plan = plan, onOpenDetail = onOpenDetail, modifier = modifier)
}

/**
 * Single-day itinerary card. The `plan_day` tool emits a `day_plan` card
 * whose payload carries `stops` directly (no `days` wrapper); render it with
 * the same row/footer chrome as [TripPlanCard], minus the day chips.
 */
@Composable
fun DayPlanCard(
    rawJson: String,
    onOpenDetail: (String) -> Unit,
    onSave: (rawJson: String, onResult: (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val plan = remember(rawJson) { parseDayPlan(rawJson) }
    if (plan == null || plan.days.isEmpty()) return
    PlanCard(
        plan = plan,
        onOpenDetail = onOpenDetail,
        modifier = modifier,
        footer = { DayPlanSaveButton(rawJson = rawJson, onSave = onSave) },
    )
}

@Composable
private fun PlanCard(
    plan: PlanData,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable ColumnScope.() -> Unit = {},
) {
    var selectedIdx by remember(plan) { mutableIntStateOf(0) }
    val day = plan.days.getOrElse(selectedIdx) { plan.days.first() }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, CardBorder),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            val title = if (plan.destination.isNotBlank()) {
                stringResource(R.string.trip_plan_ready_title, plan.destination, plan.totalDays)
            } else {
                plan.title
            }
            Text(
                title,
                color = TpTextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 22.sp
            )

            Spacer(Modifier.height(12.dp))

            // Day chips
            if (plan.days.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    plan.days.forEachIndexed { i, d ->
                        DayChip(
                            label = stringResource(R.string.trip_plan_day_chip, d.dayIndex),
                            selected = i == selectedIdx,
                            onTap = { selectedIdx = i },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // Stops for the selected day
            day.stops.forEachIndexed { i, stop ->
                StopRow(stop = stop, number = i + 1)
                if (i != day.stops.lastIndex) Spacer(Modifier.height(8.dp))
            }

            // Footer totals
            Spacer(Modifier.height(12.dp))
            FooterTotals(day = day)

            // View plan button
            if (plan.tripId != null) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WarmOrange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick { onOpenDetail(plan.tripId) },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.trip_plan_view_plan),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            footer()
        }
    }
}

private enum class SaveState { Idle, Saving, Saved }

@Composable
private fun ColumnScope.DayPlanSaveButton(
    rawJson: String,
    onSave: (rawJson: String, onResult: (Boolean) -> Unit) -> Unit,
) {
    var saveState by remember(rawJson) { mutableStateOf(SaveState.Idle) }
    val saved = saveState == SaveState.Saved
    Spacer(Modifier.height(12.dp))
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (saved) Color(0xFFEAF6EC) else ChipIdleBg,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (saveState == SaveState.Idle) {
                    Modifier.bounceClick {
                        saveState = SaveState.Saving
                        onSave(rawJson) { ok -> saveState = if (ok) SaveState.Saved else SaveState.Idle }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (saveState) {
                SaveState.Saving -> CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = TpTextMuted,
                )
                else -> Icon(
                    imageVector = if (saved) Icons.Outlined.Check else Icons.Outlined.BookmarkBorder,
                    contentDescription = null,
                    tint = if (saved) Color(0xFF2E7D32) else TpTextPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(if (saved) R.string.day_plan_saved else R.string.day_plan_save),
                color = if (saved) Color(0xFF2E7D32) else TpTextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun DayChip(label: String, selected: Boolean, onTap: () -> Unit) {
    val interaction =
        remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) WarmOrange else ChipIdleBg,
        onClick = onTap,
        interactionSource = interaction,
        modifier = Modifier.pressScale(interaction),
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else TpTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun StopRow(stop: PlanStop, number: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(WarmOrange),
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(TpThumbBg),
            contentAlignment = Alignment.Center,
        ) {
            if (!stop.photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = stop.photoUrl,
                    contentDescription = stop.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    Icons.Outlined.Place,
                    null,
                    tint = TpTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stop.name,
                color = TpTextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            stop.rationale?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    color = TpTextMuted,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        val time = stop.timeRange()
        if (time != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                time,
                color = TpTextMuted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
        Icon(
            Icons.Outlined.ChevronRight,
            null,
            tint = Color(0xFFB4AA99),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun FooterTotals(day: PlanDay) {
    val parts = buildList {
        day.walkingMeters?.takeIf { it > 0 }?.let {
            add(stringResource(R.string.trip_plan_total_walk, formatKm(it)))
            add(stringResource(R.string.trip_plan_steps, formatSteps(it)))
        }
        add(stringResource(R.string.trip_plan_stops_count, day.stops.size))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ChipIdleBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.DirectionsWalk,
            null,
            tint = WarmOrange,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = parts.joinToString("   ·   "),
            color = TpTextPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun formatKm(meters: Int): String = String.format("%.1f km", meters / 1000.0)
private fun formatSteps(meters: Int): String = String.format("%,d", (meters / 0.75).toInt())

private data class PlanData(
    val tripId: String?,
    val title: String,
    val destination: String,
    val totalDays: Int,
    val days: List<PlanDay>,
)

private data class PlanDay(
    val dayIndex: Int,
    val dayLabel: String,
    val walkingMeters: Int?,
    val stops: List<PlanStop>,
)

private data class PlanStop(
    val name: String,
    val timeHint: String?,
    val timeEnd: String?,
    val photoUrl: String?,
    val rationale: String?,
) {
    fun timeRange(): String? {
        val start = timeHint?.shortTime()?.takeIf { it.isNotBlank() } ?: return null
        val end = timeEnd?.shortTime()?.takeIf { it.isNotBlank() }
        return if (end != null) "$start – $end" else start
    }
}

private fun String.shortTime(): String {
    val t = trim()
    val part = when {
        'T' in t -> t.substringAfter('T')
        ' ' in t -> t.substringAfterLast(' ')
        else -> t
    }
    return part.take(5)
}

private fun parsePlan(rawJson: String): PlanData? = runCatching {
    val root = planJson.parseToJsonElement(rawJson).jsonObject
    val title = root.str("title") ?: return@runCatching null
    val daysArr = root["days"] as? JsonArray ?: return@runCatching null
    val days = daysArr.mapIndexedNotNull { idx, el ->
        val o = el as? JsonObject ?: return@mapIndexedNotNull null
        val dayIndex = (o["dayIndex"] as? JsonPrimitive)?.content?.toIntOrNull() ?: (idx + 1)
        val walkingMeters = (o["walkingMeters"] as? JsonPrimitive)?.content?.toIntOrNull()
        val stops = (o["stops"] as? JsonArray).orEmpty2().mapNotNull { sEl ->
            val so = sEl as? JsonObject ?: return@mapNotNull null
            val name = so.str("name") ?: return@mapNotNull null
            PlanStop(
                name = name,
                timeHint = so.str("timeHint"),
                timeEnd = so.str("timeEnd"),
                photoUrl = so.str("photoUrl"),
                rationale = so.str("rationale"),
            )
        }
        PlanDay(dayIndex, o.str("dayLabel").orEmpty(), walkingMeters, stops)
    }
    if (days.isEmpty()) return@runCatching null
    PlanData(
        tripId = root.str("tripId"),
        title = title,
        destination = root.str("destination") ?: "",
        totalDays = (root["totalDays"] as? JsonPrimitive)?.content?.toIntOrNull() ?: days.size,
        days = days,
    )
}.getOrNull()

private fun parseDayPlan(rawJson: String): PlanData? = runCatching {
    val root = planJson.parseToJsonElement(rawJson).jsonObject
    val title = root.str("title") ?: return@runCatching null
    val stopsArr = root["stops"] as? JsonArray ?: return@runCatching null
    val stops = stopsArr.mapNotNull { sEl ->
        val so = sEl as? JsonObject ?: return@mapNotNull null
        val name = so.str("name") ?: return@mapNotNull null
        PlanStop(
            name = name,
            timeHint = so.str("timeHint"),
            timeEnd = so.str("timeEnd"),
            photoUrl = so.str("photoUrl"),
            rationale = so.str("rationale") ?: so.str("note"),
        )
    }
    if (stops.isEmpty()) return@runCatching null
    PlanData(
        tripId = null,
        title = title,
        destination = "",
        totalDays = 1,
        days = listOf(
            PlanDay(
                dayIndex = 1,
                dayLabel = root.str("dateLabel").orEmpty(),
                walkingMeters = null,
                stops = stops,
            ),
        ),
    )
}.getOrNull()

private fun JsonArray?.orEmpty2(): JsonArray = this ?: JsonArray(emptyList())

private fun JsonObject.str(key: String): String? {
    val prim = this[key] as? JsonPrimitive ?: return null
    if (!prim.isString) return null
    return prim.content.takeIf { it.isNotBlank() && it != "null" }
}
