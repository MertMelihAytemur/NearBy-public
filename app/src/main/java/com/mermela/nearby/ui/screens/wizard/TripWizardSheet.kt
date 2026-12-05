package com.mermela.nearby.ui.screens.wizard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R
import com.mermela.nearby.data.trips.TripIntentSubmitRequest
import com.mermela.nearby.ui.screens.chat.pressScale
import kotlinx.coroutines.launch

private val Primary = Color(0xFFE0832E)
private val PrimaryDeep = Color(0xFFC96F22)
private val TextPrimary = Color(0xFF1A1A1A)
private val TextMuted = Color(0xFF717171)
private val FieldBg = Color(0xFFF6F2EA)
private val SectionBg = Color(0xFFFAF7F1)
private val ChipBorder = Color(0xFFEBE3D4)
private val ChipShadowGlow = Color(0x22E0832E)
private val GradientSoftStart = Color(0xFFFBF6EF)
private val GradientSoftEnd = Color(0xFFFFFFFF)

data class TripWizardPrefill(
    val destination: String = "",
    val durationDays: Int? = null,
    val startDate: String? = null,
    val party: String? = null,
    val budget: String? = null,
    val diet: String? = null,
    val interests: List<String> = emptyList(),
    val conversationId: String? = null,
)

private enum class Party(val key: String, val labelRes: Int) {
    SOLO("solo", R.string.trip_wizard_party_solo),
    COUPLE("couple", R.string.trip_wizard_party_couple),
    FAMILY("family", R.string.trip_wizard_party_family),
    FRIENDS("friends", R.string.trip_wizard_party_friends),
}

private enum class Budget(val key: String, val labelRes: Int, val symbol: String) {
    ECONOMY("economy", R.string.trip_wizard_budget_economy, "₺"),
    BALANCED("balanced", R.string.trip_wizard_budget_balanced, "₺₺"),
    PREMIUM("premium", R.string.trip_wizard_budget_premium, "₺₺₺"),
}

private enum class Pace(val key: String, val labelRes: Int) {
    RELAXED("relaxed", R.string.trip_wizard_pace_relaxed),
    BALANCED("balanced", R.string.trip_wizard_pace_balanced),
    PACKED("packed", R.string.trip_wizard_pace_packed),
}

private enum class Diet(val key: String, val labelRes: Int) {
    NONE("none", R.string.trip_wizard_diet_none),
    VEGAN("vegan", R.string.trip_wizard_diet_vegan),
    VEGETARIAN("vegetarian", R.string.trip_wizard_diet_vegetarian),
    GLUTEN_FREE("gluten_free", R.string.trip_wizard_diet_gluten_free),
}

private data class InterestOption(val key: String, val labelRes: Int)

private val interestOptions = listOf(
    InterestOption("first_time", R.string.trip_wizard_interest_first_time),
    InterestOption("local", R.string.trip_wizard_interest_local_like),
    InterestOption("hidden", R.string.trip_wizard_interest_hidden_gems),
    InterestOption("food", R.string.trip_wizard_interest_food_route),
    InterestOption("photo", R.string.trip_wizard_interest_photo_reels),
    InterestOption("romantic", R.string.trip_wizard_interest_romantic),
    InterestOption("family", R.string.trip_wizard_interest_family),
    InterestOption("nature", R.string.trip_wizard_interest_nature),
    InterestOption("history_culture", R.string.trip_wizard_interest_history_culture),
    InterestOption("quiet", R.string.trip_wizard_interest_chill),
    InterestOption("budget", R.string.trip_wizard_interest_budget),
    InterestOption("short", R.string.trip_wizard_interest_short_time),
)

private const val STEP_COUNT = 4

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TripWizardSheet(
    prefill: TripWizardPrefill,
    onCancel: () -> Unit,
    onSubmit: (TripIntentSubmitRequest) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val appLanguage = com.mermela.nearby.core.language.LanguagePreferences.getAppLanguage(context)
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden },
    )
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

    var step by remember { mutableIntStateOf(1) }
    var destination by remember { mutableStateOf(prefill.destination) }
    var days by remember { mutableIntStateOf((prefill.durationDays ?: 3).coerceIn(1, 14)) }
    var startDate by remember { mutableStateOf(prefill.startDate.orEmpty()) }
    var flexibleDates by remember { mutableStateOf(prefill.startDate.isNullOrBlank()) }
    var party by remember {
        mutableStateOf(prefill.party?.let { p ->
            Party.values().firstOrNull { it.key == p }
        } ?: Party.COUPLE)
    }
    var partySize by remember { mutableIntStateOf(2) }
    var budget by remember {
        mutableStateOf(prefill.budget?.let { b ->
            Budget.values().firstOrNull { it.key == b }
        } ?: Budget.BALANCED)
    }
    var selectedInterests by remember {
        mutableStateOf(
            prefill.interests.toMutableSet()
                .also { if (it.isEmpty()) it += setOf("first_time", "history_culture") })
    }
    var pace by remember { mutableStateOf(Pace.BALANCED) }
    var diet by remember {
        mutableStateOf(prefill.diet?.let { d ->
            Diet.values().firstOrNull { it.key == d }
        } ?: Diet.NONE)
    }
    var showCancelConfirm by remember { mutableStateOf(false) }

    val nextLabel =
        if (step == STEP_COUNT) stringResource(R.string.trip_wizard_create) else stringResource(R.string.trip_wizard_next)
    val canContinue = when (step) {
        1 -> destination.isNotBlank()
        else -> true
    }

    fun dismissAndCancel() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch { sheetState.hide() }
            .invokeOnCompletion { onCancel() }
    }

    fun dismissAndSubmit(req: TripIntentSubmitRequest) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch { sheetState.hide() }
            .invokeOnCompletion { onSubmit(req) }
    }

    ModalBottomSheet(
        onDismissRequest = {

        },
        sheetState = sheetState,
        containerColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
        ) {

            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NoRippleBox(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showCancelConfirm = true
                        },
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            stringResource(R.string.trip_wizard_close),
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.trip_wizard_title),
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(
                                R.string.trip_wizard_step_format,
                                step,
                                STEP_COUNT
                            ),
                            color = TextMuted,
                            fontSize = 12.sp,
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { step.toFloat() / STEP_COUNT },
                    color = Primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .height(4.dp),
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(keepScrollInBody)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState > initialState
                        val dir = if (forward) 1 else -1
                        (slideInHorizontally(tween(280)) { (it * 0.25f * dir).toInt() } + fadeIn(tween(280)))
                            .togetherWith(
                                slideOutHorizontally(tween(280)) { (-it * 0.25f * dir).toInt() } + fadeOut(tween(220))
                            )
                    },
                    label = "wizard-step",
                ) { current ->
                    Column {
                        when (current) {
                            1 -> {
                                StepDestination(destination)
                                Spacer(Modifier.height(24.dp))
                                StepDates(
                                    haptic = haptic,
                                    days = days,
                                    flexible = flexibleDates,
                                    startDate = startDate,
                                    onDaysChange = { days = it },
                                    onFlexibleChange = { flexibleDates = it },
                                    onStartDateChange = { startDate = it },
                                )
                            }

                            2 -> {
                                StepParty(
                                    haptic = haptic,
                                    party = party,
                                    size = partySize,
                                    onPartyChange = { party = it },
                                    onSizeChange = { partySize = it },
                                )
                                Spacer(Modifier.height(24.dp))
                                StepBudget(haptic = haptic, budget = budget, onChange = { budget = it })
                            }

                            3 -> StepInterests(
                                haptic = haptic,
                                selected = selectedInterests,
                                onToggle = {
                                    selectedInterests = selectedInterests.toMutableSet().apply {
                                        if (contains(it)) remove(it) else add(it)
                                    }
                                },
                            )

                            4 -> StepPaceDiet(
                                haptic = haptic,
                                pace = pace,
                                diet = diet,
                                onPaceChange = { pace = it },
                                onDietChange = { diet = it },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 1) {
                    NoRippleBox(
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            step -= 1
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.trip_wizard_back),
                            color = TextMuted,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                val nextInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (step < STEP_COUNT) {
                            step += 1
                        } else {
                            dismissAndSubmit(
                                TripIntentSubmitRequest(
                                    conversationId = prefill.conversationId,
                                    destination = destination.trim(),
                                    durationDays = days,
                                    startDate = if (flexibleDates) null else startDate.takeIf { it.isNotBlank() },
                                    party = party.key,
                                    partySize = partySize,
                                    budget = budget.key,
                                    interests = selectedInterests.toList(),
                                    pace = pace.key,
                                    diet = diet.key.takeIf { it != "none" },
                                    language = appLanguage,
                                )
                            )
                        }
                    },
                    enabled = canContinue,
                    interactionSource = nextInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Primary,
                        disabledContainerColor = Primary.copy(alpha = 0.35f),
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.pressScale(nextInteraction),
                ) {
                    Text(nextLabel, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text(stringResource(R.string.trip_wizard_cancel_dialog_title)) },
            text = { Text(stringResource(R.string.trip_wizard_cancel_dialog_body)) },
            confirmButton = {
                TextButton(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showCancelConfirm = false
                    dismissAndCancel()
                }) {
                    Text(
                        stringResource(R.string.trip_wizard_cancel_dialog_confirm),
                        color = Primary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showCancelConfirm = false
                }) {
                    Text(
                        stringResource(R.string.trip_wizard_cancel_dialog_dismiss),
                        color = TextMuted
                    )
                }
            },
            containerColor = Color.White,
        )
    }
}

@Composable
private fun NoRippleBox(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .pressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun StepDestination(value: String) {
    SectionTitle(stringResource(R.string.trip_wizard_step_destination_title))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(GradientSoftStart, FieldBg)))
            .border(BorderStroke(1.dp, ChipBorder), RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.Place,
            null,
            tint = Primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun StepDates(
    haptic: HapticFeedback,
    days: Int,
    flexible: Boolean,
    startDate: String,
    onDaysChange: (Int) -> Unit,
    onFlexibleChange: (Boolean) -> Unit,
    onStartDateChange: (String) -> Unit,
) {
    SectionTitle(stringResource(R.string.trip_wizard_step_dates_title))
    Counter(
        haptic = haptic,
        label = stringResource(R.string.trip_wizard_step_dates_days_label),
        value = days, min = 1, max = 14, onChange = onDaysChange,
    )
    Spacer(Modifier.height(20.dp))
    SectionTitle(stringResource(R.string.trip_wizard_step_dates_when_label))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip(
            haptic = haptic,
            label = stringResource(R.string.trip_wizard_step_dates_flexible),
            selected = flexible,
            onClick = { onFlexibleChange(true) })
        Chip(
            haptic = haptic,
            label = stringResource(R.string.trip_wizard_step_dates_fixed),
            selected = !flexible,
            onClick = { onFlexibleChange(false) })
    }
    if (!flexible) {
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = startDate,
            onValueChange = onStartDateChange,
            placeholder = { Text(stringResource(R.string.trip_wizard_step_dates_date_hint)) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = FieldBg,
                unfocusedContainerColor = FieldBg,
                focusedBorderColor = Primary,
                unfocusedBorderColor = Color.Transparent,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepParty(
    haptic: HapticFeedback,
    party: Party,
    size: Int,
    onPartyChange: (Party) -> Unit,
    onSizeChange: (Int) -> Unit,
) {
    SectionTitle(stringResource(R.string.trip_wizard_step_party_title))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Party.values().forEach { p ->
            Chip(
                haptic = haptic,
                label = stringResource(p.labelRes),
                selected = p == party,
                onClick = { onPartyChange(p) })
        }
    }
    Spacer(Modifier.height(20.dp))
    Counter(
        haptic = haptic,
        label = stringResource(R.string.trip_wizard_step_party_size_label),
        value = size, min = 1, max = 12, onChange = onSizeChange,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepBudget(haptic: HapticFeedback, budget: Budget, onChange: (Budget) -> Unit) {
    SectionTitle(stringResource(R.string.trip_wizard_step_budget_title))
    Text(
        text = stringResource(R.string.trip_wizard_step_budget_subtitle),
        color = TextMuted,
        fontSize = 13.sp,
        modifier = Modifier.padding(bottom = 12.dp),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Budget.values().forEach { b ->
            Chip(
                haptic = haptic,
                label = "${stringResource(b.labelRes)} ${b.symbol}",
                selected = b == budget,
                onClick = { onChange(b) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepInterests(
    haptic: HapticFeedback,
    selected: Set<String>,
    onToggle: (String) -> Unit
) {
    SectionTitle(stringResource(R.string.trip_wizard_step_interests_title))
    Text(
        text = stringResource(R.string.trip_wizard_step_interests_subtitle),
        color = TextMuted,
        fontSize = 13.sp,
        modifier = Modifier.padding(bottom = 12.dp),
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        interestOptions.forEach { opt ->
            Chip(
                haptic = haptic,
                label = stringResource(opt.labelRes),
                selected = selected.contains(opt.key),
                onClick = { onToggle(opt.key) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepPaceDiet(
    haptic: HapticFeedback,
    pace: Pace,
    diet: Diet,
    onPaceChange: (Pace) -> Unit,
    onDietChange: (Diet) -> Unit,
) {
    SectionTitle(stringResource(R.string.trip_wizard_step_pace_title))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pace.values().forEach { p ->
            Chip(
                haptic = haptic,
                label = stringResource(p.labelRes),
                selected = p == pace,
                onClick = { onPaceChange(p) })
        }
    }
    Spacer(Modifier.height(20.dp))
    SectionTitle(stringResource(R.string.trip_wizard_step_diet_title))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Diet.values().forEach { d ->
            Chip(
                haptic = haptic,
                label = stringResource(d.labelRes),
                selected = d == diet,
                onClick = { onDietChange(d) })
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = TextPrimary,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 12.dp),
    )
}

@Composable
private fun Chip(haptic: HapticFeedback, label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    val bgBrush = if (selected) Brush.linearGradient(listOf(Primary, PrimaryDeep))
    else Brush.linearGradient(listOf(Color.White, Color.White))
    val fg = if (selected) Color.White else TextPrimary
    val border =
        if (selected) BorderStroke(0.dp, Color.Transparent) else BorderStroke(1.dp, ChipBorder)
    val elevation = if (selected) 4.dp else 1.dp
    val glow = if (selected) ChipShadowGlow else Color.Transparent
    NoRippleBox(
        modifier = Modifier
            .shadow(elevation, shape, ambientColor = glow, spotColor = glow)
            .clip(shape)
            .background(bgBrush)
            .border(border, shape),
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            if (selected) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                color = fg,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun Counter(
    haptic: HapticFeedback,
    label: String,
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        CounterButton(haptic = haptic, icon = Icons.Filled.Remove, enabled = value > min) {
            if (value > min) onChange(value - 1)
        }
        Text(
            text = value.toString(),
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        CounterButton(haptic = haptic, icon = Icons.Filled.Add, enabled = value < max) {
            if (value < max) onChange(value + 1)
        }
    }
}

@Composable
private fun CounterButton(
    haptic: HapticFeedback,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = CircleShape
    Box(
        modifier = Modifier
            .size(42.dp)
            .shadow(
                if (enabled) 3.dp else 0.dp,
                shape,
                ambientColor = ChipShadowGlow,
                spotColor = ChipShadowGlow
            )
            .clip(shape)
            .background(
                if (enabled) Brush.linearGradient(listOf(Color.White, GradientSoftStart))
                else Brush.linearGradient(listOf(FieldBg, FieldBg)),
            )
            .border(
                BorderStroke(1.dp, if (enabled) Primary.copy(alpha = 0.35f) else ChipBorder),
                shape
            )
            .pressScale(interactionSource)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            null,
            tint = if (enabled) Primary else TextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

