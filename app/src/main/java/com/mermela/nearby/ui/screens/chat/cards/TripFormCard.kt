package com.mermela.nearby.ui.screens.chat.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

private val tripFormJson = Json { ignoreUnknownKeys = true }
private val TfPrimary = Color(0xFF4285F4)
private val TfPrimaryDeep = Color(0xFF3367D6)
private val TfTextPrimary = Color(0xFF1A1A2E)
private val TfTextMuted = Color(0xFF717171)
private val TfFieldBg = Color(0xFFF6F7F9)
private val TfHairline = Color(0xFFEEEEEE)

private enum class TripParty(
    @StringRes val displayResId: Int,
    val promptToken: String,
    val icon: ImageVector,
) {
    SOLO(R.string.trip_form_party_solo, "solo", Icons.Outlined.Person),
    COUPLE(R.string.trip_form_party_couple, "couple", Icons.Outlined.Favorite),
    FAMILY(R.string.trip_form_party_family, "family", Icons.Outlined.FamilyRestroom),
    FRIENDS(R.string.trip_form_party_friends, "friends", Icons.Outlined.Groups),
}

private enum class TripPace(@StringRes val displayResId: Int, val promptToken: String) {
    RELAXED(R.string.trip_form_pace_relaxed, "relaxed"),
    BALANCED(R.string.trip_form_pace_balanced, "balanced"),
    PACKED(R.string.trip_form_pace_packed, "packed"),
}

private data class Interest(
    val key: String,
    @StringRes val displayResId: Int,
    val promptToken: String,
    val icon: ImageVector,
)

private val interestOptions = listOf(
    Interest("food", R.string.trip_form_interest_food, "food", Icons.Outlined.Restaurant),
    Interest("history", R.string.trip_form_interest_history, "history", Icons.Outlined.AccountBalance),
    Interest("art", R.string.trip_form_interest_art, "art & museums", Icons.Outlined.Palette),
    Interest("nature", R.string.trip_form_interest_nature, "nature", Icons.Outlined.Park),
    Interest("nightlife", R.string.trip_form_interest_nightlife, "nightlife", Icons.Outlined.NightlightRound),
    Interest("beach", R.string.trip_form_interest_beach, "beach", Icons.Outlined.BeachAccess),
    Interest("shopping", R.string.trip_form_interest_shopping, "shopping", Icons.Outlined.ShoppingBag),
)

private data class BudgetTier(@StringRes val displayResId: Int, val level: Int, val sub: String)

private val budgetTiers = listOf(
    BudgetTier(R.string.trip_form_budget_economy, 1, "₺"),
    BudgetTier(R.string.trip_form_budget_balanced, 2, "₺₺"),
    BudgetTier(R.string.trip_form_budget_premium, 3, "₺₺₺"),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TripFormCard(
    rawJson: String,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefill = remember(rawJson) {
        runCatching { tripFormJson.parseToJsonElement(rawJson).jsonObject }.getOrNull()
    }
    var destination by remember { mutableStateOf(prefill.str("destination").orEmpty()) }
    var days by remember { mutableIntStateOf(prefill.int("durationDays")?.coerceIn(1, 14) ?: 3) }
    var party by remember { mutableStateOf(partyFromPrefill(prefill.str("party"))) }
    var partyCount by remember { mutableIntStateOf(if (party == TripParty.SOLO) 1 else 2) }
    var pace by remember { mutableStateOf(TripPace.BALANCED) }
    val selectedInterests = remember {
        androidx.compose.runtime.mutableStateMapOf<String, Boolean>().apply {
            preselectInterests(prefill).forEach { put(it, true) }
        }
    }
    var budget by remember { mutableIntStateOf(budgetFromPrefill(prefill.str("budget"))) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HeroHeader(destination = destination.trim())

            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it },
                    label = { Text(stringResource(R.string.trip_form_destination_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TfPrimary,
                        focusedLabelColor = TfPrimary,
                        unfocusedBorderColor = TfHairline,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                SectionLabel(stringResource(R.string.trip_form_section_duration))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TfStepper(Icons.Filled.Remove, enabled = days > 1) { days-- }
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = stringResource(R.string.trip_form_days_label, days),
                        color = TfTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.width(14.dp))
                    TfStepper(Icons.Filled.Add, enabled = days < 14) { days++ }
                }

                SectionLabel(stringResource(R.string.trip_form_section_party))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TripParty.entries.forEach { p ->
                        IconChip(
                            label = stringResource(p.displayResId),
                            icon = p.icon,
                            selected = party == p,
                        ) {
                            party = p
                            if (p == TripParty.SOLO) partyCount = 1 else if (partyCount < 2) partyCount = 2
                        }
                    }
                }
                if (party != TripParty.SOLO) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TfFieldBg, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.trip_form_party_count_label), color = TfTextMuted, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        TfStepper(Icons.Filled.Remove, enabled = partyCount > 2) { partyCount-- }
                        Text("$partyCount", color = TfTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp))
                        TfStepper(Icons.Filled.Add, enabled = partyCount < 9) { partyCount++ }
                    }
                }

                SectionLabel(stringResource(R.string.trip_form_section_pace))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TripPace.entries.forEach { p ->
                        SegmentChip(stringResource(p.displayResId), selected = pace == p, modifier = Modifier.weight(1f)) { pace = p }
                    }
                }

                SectionLabel(stringResource(R.string.trip_form_section_interests))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    interestOptions.forEach { opt ->
                        val on = selectedInterests[opt.key] == true
                        IconChip(label = stringResource(opt.displayResId), icon = opt.icon, selected = on) {
                            selectedInterests[opt.key] = !on
                        }
                    }
                }

                SectionLabel(stringResource(R.string.trip_form_section_budget))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    budgetTiers.forEach { tier ->
                        BudgetChip(
                            tier = tier,
                            selected = budget == tier.level,
                            modifier = Modifier.weight(1f),
                        ) { budget = tier.level }
                    }
                }

                Spacer(Modifier.height(18.dp))
                SummaryStrip(
                    destination = destination,
                    days = days,
                    party = party,
                    partyCount = partyCount,
                    pace = pace,
                    interestCount = selectedInterests.count { it.value },
                    budget = budget,
                )
                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = {
                        val interests = interestOptions
                            .filter { selectedInterests[it.key] == true }
                            .map { it.promptToken }
                        val prompt = buildString {
                            append("Plan a trip: ")
                            append(destination.trim())
                            append(", "); append(days); append(" days")
                            append(", "); append(party.promptToken)
                            if (party != TripParty.SOLO) append(" ($partyCount people)")
                            append(", "); append(pace.promptToken); append(" pace")
                            if (interests.isNotEmpty()) {
                                append(". My interests: "); append(interests.joinToString(", "))
                            }
                            append(". Budget: "); append(budgetWord(budget))
                            append(".")
                        }
                        onSubmit(prompt)
                    },
                    enabled = destination.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        disabledContainerColor = Color(0xFFCBD5E1),
                    ),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(),
                    shape = RoundedCornerShape(14.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = if (destination.isNotBlank()) 16.dp else 0.dp,
                            shape = RoundedCornerShape(14.dp),
                            spotColor = TfPrimary.copy(alpha = 0.45f),
                            ambientColor = TfPrimary.copy(alpha = 0.25f),
                            clip = false,
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (destination.isNotBlank()) {
                                    Brush.horizontalGradient(listOf(TfPrimary, TfPrimaryDeep))
                                } else {
                                    Brush.horizontalGradient(listOf(Color(0xFFCBD5E1), Color(0xFFCBD5E1)))
                                },
                            )
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(R.string.trip_form_cta),
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroHeader(destination: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .background(
                Brush.linearGradient(
                    colors = listOf(TfPrimary, TfPrimaryDeep),
                ),
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(Color.White.copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Map, null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = if (destination.isBlank()) {
                        stringResource(R.string.trip_form_hero_title_empty)
                    } else {
                        stringResource(R.string.trip_form_hero_title_with_destination, destination)
                    },
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.trip_form_hero_subtitle),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Spacer(Modifier.height(18.dp))
    Text(
        text = text.uppercase(),
        color = TfTextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        modifier = Modifier.padding(bottom = 10.dp),
    )
}

@Composable
private fun SegmentChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) TfPrimary else TfFieldBg,
        shape = RoundedCornerShape(12.dp),
        onClick = onClick,
        modifier = modifier,
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else TfTextMuted,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 10.dp),
        )
    }
}

@Composable
private fun IconChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) TfPrimary else TfFieldBg,
        shape = RoundedCornerShape(12.dp),
        onClick = onClick,
        shadowElevation = if (selected) 3.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else TfPrimary,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = if (selected) Color.White else TfTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun BudgetChip(
    tier: BudgetTier,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) TfPrimary else TfFieldBg,
        shape = RoundedCornerShape(12.dp),
        onClick = onClick,
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp),
        ) {
            Text(
                text = stringResource(tier.displayResId),
                color = if (selected) Color.White else TfTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = tier.sub,
                color = if (selected) Color.White.copy(alpha = 0.85f) else TfTextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun TfStepper(
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .background(if (enabled) TfPrimary.copy(alpha = 0.10f) else TfFieldBg, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            null,
            tint = if (enabled) TfPrimary else Color(0xFFCFCFCF),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SummaryStrip(
    destination: String,
    days: Int,
    party: TripParty,
    partyCount: Int,
    pace: TripPace,
    interestCount: Int,
    budget: Int,
) {
    val daysLabel = stringResource(R.string.trip_form_days_label, days)
    val partyLabel = stringResource(party.displayResId).lowercase()
    val partyWithCount = if (party == TripParty.SOLO) {
        partyLabel
    } else {
        stringResource(R.string.trip_form_party_count_format, partyLabel, partyCount)
    }
    val paceSummary = stringResource(R.string.trip_form_pace_summary, stringResource(pace.displayResId).lowercase())
    val interestSummary = if (interestCount > 0) stringResource(R.string.trip_form_interest_count_summary, interestCount) else null
    val budgetSub = budgetTiers.first { it.level == budget }.sub

    val parts = buildList {
        add(if (destination.isNotBlank()) "$daysLabel · ${destination.trim()}" else daysLabel)
        add(partyWithCount)
        add(paceSummary)
        interestSummary?.let { add(it) }
        add(budgetSub)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(TfFieldBg, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(TfPrimary),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = parts.joinToString(" · "),
            color = TfTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun budgetWord(level: Int): String = when (level) {
    1 -> "economy"
    3 -> "luxury"
    else -> "mid-range"
}

private fun partyFromPrefill(raw: String?): TripParty {
    val v = raw?.lowercase().orEmpty()
    return when {
        v.contains("solo") || v.contains("yalnız") || v.contains("single") -> TripParty.SOLO
        v.contains("famil") || v.contains("aile") || v.contains("child") || v.contains("kid") -> TripParty.FAMILY
        v.contains("friend") || v.contains("arkadaş") || v.contains("group") -> TripParty.FRIENDS
        v.contains("couple") || v.contains("çift") || v.contains("partner") -> TripParty.COUPLE
        else -> TripParty.COUPLE
    }
}

private fun budgetFromPrefill(raw: String?): Int {
    val v = raw?.lowercase().orEmpty()
    return when {
        v.contains("low") || v.contains("budget") || v.contains("ucuz") || v.contains("eko") || v == "1" || v == "$" -> 1
        v.contains("high") || v.contains("lux") || v.contains("premium") || v.contains("lüks") || v == "3" || v == "$$$" -> 3
        else -> 2
    }
}

private fun preselectInterests(prefill: JsonObject?): Set<String> {
    val arr = prefill?.get("interests") as? JsonArray ?: return emptySet()
    val raw = arr.mapNotNull { (it as? JsonPrimitive)?.contentOrNullSafe()?.lowercase() }
    val out = mutableSetOf<String>()
    raw.forEach { r ->
        when {
            r.contains("food") || r.contains("restaurant") || r.contains("coffee") || r.contains("yemek") -> out += "food"
            r.contains("museum") || r.contains("art") || r.contains("gallery") || r.contains("sanat") -> out += "art"
            r.contains("history") || r.contains("landmark") || r.contains("monument") || r.contains("tarih") -> out += "history"
            r.contains("night") || r.contains("bar") || r.contains("gece") -> out += "nightlife"
            r.contains("beach") || r.contains("sea") || r.contains("waterfront") || r.contains("plaj") || r.contains("sahil") -> out += "beach"
            r.contains("park") || r.contains("nature") || r.contains("doga") || r.contains("doğa") -> out += "nature"
            r.contains("shop") || r.contains("market") || r.contains("alışveriş") -> out += "shopping"
        }
    }
    return out
}

private fun JsonPrimitive.contentOrNullSafe(): String? =
    if (isString) content.takeIf { it.isNotBlank() && it != "null" } else content

private fun JsonObject?.str(key: String): String? {
    val prim = this?.get(key) as? JsonPrimitive ?: return null
    if (!prim.isString) return null
    return prim.content.takeIf { it.isNotBlank() && it != "null" }
}

private fun JsonObject?.int(key: String): Int? =
    (this?.get(key) as? JsonPrimitive)?.intOrNull
