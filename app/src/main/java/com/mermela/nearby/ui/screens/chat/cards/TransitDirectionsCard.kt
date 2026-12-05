package com.mermela.nearby.ui.screens.chat.cards

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DirectionsBoat
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsSubway
import androidx.compose.material.icons.outlined.DirectionsTransit
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.outlined.Tram
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.mermela.nearby.R
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

private val json = Json { ignoreUnknownKeys = true }
private val PrimaryBlue = Color(0xFF4285F4)
private val TextPrimary = Color(0xFF1A1A2E)
private val TextSecondary = Color(0xFF444452)
private val TextMuted = Color(0xFF717171)
private val RailColor = Color(0xFFD9E1F2)
private val FareBg = Color(0xFFE6F4EA)
private val FareText = Color(0xFF137333)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransitDirectionsCard(
    rawJson: String,
    modifier: Modifier = Modifier,
) {
    val parsed = remember(rawJson) { parseTransitPayload(rawJson) }
    if (parsed == null || parsed.options.isEmpty()) return
    val best = parsed.options.first()

    val context = LocalContext.current
    var sheetVisible by remember { mutableStateOf(false) }
    var selectedOption by remember { mutableStateOf(0) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable { sheetVisible = true },
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            TransitHeader(best)
            Spacer(modifier = Modifier.height(10.dp))
            RouteChips(best)
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (parsed.options.size > 1) stringResource(R.string.transit_options_count, parsed.options.size) else stringResource(R.string.transit_steps_count, best.legs.size),
                    color = TextMuted,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.view_details),
                    color = PrimaryBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    if (sheetVisible) {
        ModalBottomSheet(
            onDismissRequest = { sheetVisible = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White,
        ) {
            // Fixed-height sheet: steps scroll on their own (inner scroll
            // doesn't drag the sheet) and the "open in maps" CTA stays pinned
            // at the bottom — same pattern as the roam-detail sheet.
            val keepScrollInBody = remember {
                object : NestedScrollConnection {
                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource,
                    ): Offset = Offset(0f, available.y)

                    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                        Velocity(0f, available.y)
                }
            }
            Column(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.85f)) {
                if (parsed.options.size > 1) {
                    OptionTabs(
                        options = parsed.options,
                        selected = selectedOption,
                        onSelect = { selectedOption = it },
                    )
                }
                val option = parsed.options.getOrElse(selectedOption) { best }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nestedScroll(keepScrollInBody)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                ) {
                    TransitHeader(option)
                    Spacer(modifier = Modifier.height(16.dp))
                    option.legs.forEachIndexed { index, step ->
                        StepRow(step = step, isLast = index == option.legs.lastIndex, compact = false)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
                val mapsUrl = parsed.mapsUrl()
                if (mapsUrl != null) {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, mapsUrl.toUri()))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Map,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.transit_open_in_maps),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptionTabs(options: List<TransitOption>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { i, opt ->
            val isSel = i == selected
            Surface(
                onClick = { onSelect(i) },
                color = if (isSel) PrimaryBlue else Color(0xFFF1F1F4),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(
                    text = opt.totalDuration ?: "—",
                    color = if (isSel) Color.White else TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RouteChips(option: TransitOption) {
    val transitLegs = option.legs.filter { it.type == "transit" }
    if (transitLegs.isEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.DirectionsWalk,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = stringResource(R.string.transit_walking_route), color = TextMuted, fontSize = 13.sp)
        }
        return
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        transitLegs.forEach { step ->
            val bg = step.color.toColorOr(PrimaryBlue)
            val fg = step.textColor.toColorOr(Color.White)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(bg)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Icon(
                    imageVector = step.icon(),
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp),
                )
                if (!step.line.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = step.line, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TransitHeader(option: TransitOption) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.DirectionsTransit,
                contentDescription = null,
                tint = PrimaryBlue,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = option.totalDuration ?: "",
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            if (!option.totalDistance.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "· ${option.totalDistance}",
                    color = TextMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            if (!option.fare.isNullOrBlank()) {
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(FareBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(text = option.fare, color = FareText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (!option.departureTime.isNullOrBlank() && !option.arrivalTime.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${option.departureTime} – ${option.arrivalTime}",
                color = TextMuted,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun StepRow(step: TransitStep, isLast: Boolean, compact: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlue.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = step.icon(),
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(if (compact) 28.dp else 36.dp)
                        .background(RailColor),
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(bottom = if (isLast) 0.dp else 12.dp)) {
            if (step.type == "transit") {
                val chipBg = step.color.toColorOr(PrimaryBlue)
                val chipText = step.textColor.toColorOr(Color.White)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!step.line.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(chipBg)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(text = step.line, color = chipText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (!step.vehicleName.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = step.vehicleName, color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    } else if (!step.headsign.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = step.headsign,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = if (compact) 1 else Int.MAX_VALUE,
                            overflow = if (compact) TextOverflow.Ellipsis else TextOverflow.Clip,
                        )
                    }
                }
                if (!compact && !step.lineName.isNullOrBlank() && step.lineName != step.line) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = step.lineName, color = TextSecondary, fontSize = 12.sp)
                }
                if (!step.from.isNullOrBlank() || !step.to.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = endpointsText(step, compact),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = if (compact) 2 else Int.MAX_VALUE,
                        overflow = if (compact) TextOverflow.Ellipsis else TextOverflow.Clip,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = transitMeta(step, LocalContext.current), color = TextMuted, fontSize = 12.sp)
                if (!compact && !step.agency.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(text = step.agency, color = TextMuted, fontSize = 11.sp)
                }
            } else {
                Text(
                    text = step.duration?.let { stringResource(R.string.transit_walk_duration, it) } ?: stringResource(R.string.transit_walk),
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                val sub = listOfNotNull(step.distance, step.instruction).joinToString(" · ")
                if (sub.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = sub,
                        color = TextMuted,
                        fontSize = 12.sp,
                        maxLines = if (compact) 2 else Int.MAX_VALUE,
                        overflow = if (compact) TextOverflow.Ellipsis else TextOverflow.Clip,
                    )
                }
            }
        }
        if (step.type == "transit" && !step.departureTime.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(text = step.departureTime, color = TextMuted, fontSize = 11.sp)
            }
        }
    }
}

private fun endpointsText(step: TransitStep, compact: Boolean): String {
    if (compact) return listOfNotNull(step.from, step.to).joinToString("  →  ")
    val from = step.from?.let { f -> step.departureTime?.let { "$f ($it)" } ?: f }
    val to = step.to?.let { t -> step.arrivalTime?.let { "$t ($it)" } ?: t }
    return listOfNotNull(from, to).joinToString("  →  ")
}

private fun transitMeta(step: TransitStep, context: android.content.Context): String {
    val parts = mutableListOf<String>()
    step.numStops?.let { parts.add(context.getString(R.string.transit_stops, it)) }
    step.duration?.let { parts.add(it) }
    return parts.joinToString(" · ").ifBlank { context.getString(R.string.transit_public_transport) }
}

private fun TransitStep.icon(): ImageVector {
    if (type != "transit") return Icons.Outlined.DirectionsWalk
    val v = vehicle?.uppercase() ?: return Icons.Outlined.DirectionsTransit
    return when {
        v.contains("SUBWAY") || v.contains("METRO") -> Icons.Outlined.DirectionsSubway
        v.contains("TRAM") -> Icons.Outlined.Tram
        v.contains("RAIL") || v.contains("TRAIN") -> Icons.Outlined.Train
        v.contains("FERRY") || v.contains("BOAT") -> Icons.Outlined.DirectionsBoat
        v.contains("BUS") || v.contains("TROLLEY") -> Icons.Outlined.DirectionsBus
        else -> Icons.Outlined.DirectionsTransit
    }
}

private fun String?.toColorOr(fallback: Color): Color {
    if (this.isNullOrBlank()) return fallback
    return runCatching { Color(android.graphics.Color.parseColor(this)) }.getOrDefault(fallback)
}

private data class TransitPayload(
    val originLat: Double?,
    val originLng: Double?,
    val destinationLat: Double?,
    val destinationLng: Double?,
    val options: List<TransitOption>,
)

private data class TransitOption(
    val totalDuration: String?,
    val totalDistance: String?,
    val fare: String?,
    val departureTime: String?,
    val arrivalTime: String?,
    val legs: List<TransitStep>,
)

private fun TransitPayload.mapsUrl(): String? {
    if (originLat == null || originLng == null || destinationLat == null || destinationLng == null) return null
    return "https://www.google.com/maps/dir/?api=1&origin=$originLat,$originLng" +
        "&destination=$destinationLat,$destinationLng&travelmode=transit"
}

private data class TransitStep(
    val type: String,
    val duration: String?,
    val distance: String?,
    val instruction: String?,
    val vehicle: String?,
    val vehicleName: String?,
    val line: String?,
    val lineName: String?,
    val color: String?,
    val textColor: String?,
    val agency: String?,
    val headsign: String?,
    val from: String?,
    val to: String?,
    val departureTime: String?,
    val arrivalTime: String?,
    val numStops: Int?,
)

private fun parseTransitPayload(rawJson: String): TransitPayload? {
    return try {
        val root = json.parseToJsonElement(rawJson).jsonObject
        // New shape: options[]. Back-compat: an old single-route payload had
        // legs + totals at the root — treat the root itself as one option.
        val optionEls: List<JsonElement> = (root["options"] as? JsonArray)
            ?: (root["legs"] as? JsonArray)?.let { listOf(root) }
            ?: return null
        val options = optionEls.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val legsArr = o["legs"] as? JsonArray ?: return@mapNotNull null
            val legs = legsArr.mapNotNull { parseStep(it) }
            if (legs.isEmpty()) return@mapNotNull null
            TransitOption(
                totalDuration = o.str("totalDuration"),
                totalDistance = o.str("totalDistance"),
                fare = o.str("fare"),
                departureTime = o.str("departureTime"),
                arrivalTime = o.str("arrivalTime"),
                legs = legs,
            )
        }
        if (options.isEmpty()) return null
        TransitPayload(
            originLat = num(root, "originLat"),
            originLng = num(root, "originLng"),
            destinationLat = num(root, "destinationLat"),
            destinationLng = num(root, "destinationLng"),
            options = options,
        )
    } catch (_: Throwable) {
        null
    }
}

private fun parseStep(el: JsonElement): TransitStep? {
    val o = el as? JsonObject ?: return null
    val type = o.str("type") ?: return null
    return TransitStep(
        type = type,
        duration = o.str("duration"),
        distance = o.str("distance"),
        instruction = o.str("instruction"),
        vehicle = o.str("vehicle"),
        vehicleName = o.str("vehicleName"),
        line = o.str("line"),
        lineName = o.str("lineName"),
        color = o.str("color"),
        textColor = o.str("textColor"),
        agency = o.str("agency"),
        headsign = o.str("headsign"),
        from = o.str("from"),
        to = o.str("to"),
        departureTime = o.str("departureTime"),
        arrivalTime = o.str("arrivalTime"),
        numStops = (o["numStops"] as? JsonPrimitive)?.intOrNull,
    )
}

private fun num(root: JsonObject, key: String): Double? =
    (root[key] as? JsonPrimitive)?.doubleOrNull

private fun JsonObject.str(key: String): String? {
    val prim = this[key] as? JsonPrimitive ?: return null
    return prim.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }
}
