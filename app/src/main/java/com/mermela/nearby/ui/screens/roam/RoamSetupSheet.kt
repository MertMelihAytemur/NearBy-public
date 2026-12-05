package com.mermela.nearby.ui.screens.roam

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.mermela.nearby.R
import com.mermela.nearby.domain.model.PlaceCategory
import kotlinx.coroutines.launch

private val SheetBg = Color.White
private val PrimaryBlue = Color(0xFF4285F4)
private val PrimaryBlueDeep = Color(0xFF3367D6)
private val Hairline = Color(0xFFEBEBEB)
private val ChipUnselectedBg = Color(0xFFF4F4F7)
private val ChipSelectedBg = PrimaryBlue.copy(alpha = 0.12f)
private val TextPrimary = Color(0xFF222222)
private val TextSecondary = Color(0xFF444452)
private val TextMuted = Color(0xFF717171)
private val DragHandleColor = Color(0xFFDADADA)

private data class CategoryOption(val key: String, val labelRes: Int)

// Wire contract with server: send PlaceCategory enum names (locale-
// independent). Server (RoamCategory.parse) accepts the legacy Turkish
// labels too, so this swap is forward-compatible even if some users
// stay on the older client during a session.
private val CATEGORY_OPTIONS = listOf(
    CategoryOption("COFFEE", PlaceCategory.COFFEE.nameRes),
    CategoryOption("RESTAURANT", PlaceCategory.RESTAURANT.nameRes),
    CategoryOption("MUSEUM", PlaceCategory.MUSEUM.nameRes),
    CategoryOption("PARK", PlaceCategory.PARK.nameRes),
    CategoryOption("ATTRACTION", PlaceCategory.ATTRACTION.nameRes),
    CategoryOption("BEACH", PlaceCategory.BEACH.nameRes),
    CategoryOption("BAKERY", PlaceCategory.BAKERY.nameRes),
    CategoryOption("SHOPPING", PlaceCategory.SHOPPING.nameRes),
    CategoryOption("NIGHTLIFE", PlaceCategory.NIGHTLIFE.nameRes),
    CategoryOption("ART_GALLERY", PlaceCategory.ART_GALLERY.nameRes),
    CategoryOption("LIBRARY", PlaceCategory.LIBRARY.nameRes),
    CategoryOption("BOOK_STORE", PlaceCategory.BOOK_STORE.nameRes),
    CategoryOption("RELIGIOUS_PLACES", PlaceCategory.RELIGIOUS_PLACES.nameRes),
    CategoryOption("SPA", PlaceCategory.SPA.nameRes),
    CategoryOption("CAMPING", PlaceCategory.CAMPING.nameRes),
    CategoryOption("CINEMA", PlaceCategory.CINEMA.nameRes),
)

private const val MAX_CATEGORIES = 3
private const val CHIPS_COLLAPSED_COUNT = 6
private val DURATION_PRESETS_MIN = listOf(60, 180, 300, 480)
private const val DEFAULT_DURATION_MIN = 180

private enum class TravelMode(
    val defaultM: Int,
    val minM: Int,
    val maxM: Int,
    val stepM: Int,
) {
    WALKING(defaultM = 1500, minM = 100, maxM = 3000, stepM = 100),
    DRIVING(defaultM = 3000, minM = 1000, maxM = 7000, stepM = 500),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoamSetupSheet(
    isStarting: Boolean,
    onDismiss: () -> Unit,
    onStart: (categories: List<String>, radiusM: Int, durationMin: Int, notifyEnabled: Boolean) -> Unit,
) {
    var allowDismiss by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            target != SheetValue.Hidden || allowDismiss
        },
    )
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val fixedSheetHeight = (configuration.screenHeightDp * 0.85f).dp

    // Eats every scroll/fling event so the sheet's outer drag machinery
    // never sees leftover delta from the inner scrollable content. Drag
    // only registers on the handle row, not on content scrolling.
    val blockSheetDrag = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset = available

            override suspend fun onPreFling(available: Velocity): Velocity = available
            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity = available
        }
    }

    val selected: SnapshotStateList<String> = rememberSaveable(
        saver = androidx.compose.runtime.saveable.listSaver(
            save = { it.toList() },
            restore = { it.toMutableStateList() },
        ),
    ) { mutableListOf<String>().toMutableStateList() }
    var travelMode by rememberSaveable { mutableStateOf(TravelMode.WALKING) }
    var radiusM by rememberSaveable { mutableIntStateOf(TravelMode.WALKING.defaultM) }
    var durationMin by rememberSaveable { mutableIntStateOf(DEFAULT_DURATION_MIN) }
    var notifyEnabled by rememberSaveable { mutableStateOf(true) }
    var chipsExpanded by rememberSaveable { mutableStateOf(false) }
    var radiusInfoVisible by rememberSaveable { mutableStateOf(false) }
    var durationInfoVisible by rememberSaveable { mutableStateOf(false) }

    fun animatedDismiss() {
        allowDismiss = true
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetBg,
        contentWindowInsets = { WindowInsets.statusBars },
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = { AssistantStyleDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(fixedSheetHeight),
        ) {
            SheetHeader(
                title = stringResource(R.string.roam_sheet_title),
                onClose = { animatedDismiss() },
            )
            HorizontalDivider(thickness = 1.dp, color = Hairline)

            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .nestedScroll(blockSheetDrag)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                CategoriesField(
                    selected = selected,
                    expanded = chipsExpanded,
                    onToggleExpand = { chipsExpanded = !chipsExpanded },
                )

                Spacer(modifier = Modifier.height(20.dp))
                FieldSection(
                    label = stringResource(R.string.roam_sheet_radius_label),
                    valueText = formatRadius(radiusM),
                    onInfoClick = { radiusInfoVisible = true },
                ) {
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 8.dp),
                        ) {
                            ModeChip(
                                label = stringResource(R.string.roam_sheet_mode_walking),
                                selected = travelMode == TravelMode.WALKING,
                                onClick = {
                                    if (travelMode != TravelMode.WALKING) {
                                        travelMode = TravelMode.WALKING
                                        radiusM = TravelMode.WALKING.defaultM
                                    }
                                },
                            )
                            ModeChip(
                                label = stringResource(R.string.roam_sheet_mode_driving),
                                selected = travelMode == TravelMode.DRIVING,
                                onClick = {
                                    if (travelMode != TravelMode.DRIVING) {
                                        travelMode = TravelMode.DRIVING
                                        radiusM = TravelMode.DRIVING.defaultM
                                    }
                                },
                            )
                        }
                        RadiusSlider(
                            mode = travelMode,
                            valueM = radiusM,
                            onChange = { radiusM = it },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                FieldSection(
                    label = stringResource(R.string.roam_sheet_duration_label),
                    valueText = formatDuration(durationMin),
                    onInfoClick = { durationInfoVisible = true },
                ) {
                    DurationChips(minutes = durationMin, onChange = { durationMin = it })
                }

                Spacer(modifier = Modifier.height(20.dp))
                NotifyRow(
                    checked = notifyEnabled,
                    onToggle = { notifyEnabled = it },
                )

                Spacer(modifier = Modifier.height(16.dp))
                InfoTextWithLearnMore()
            }

            HorizontalDivider(thickness = 1.dp, color = Hairline)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SheetBg)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                StartButton(
                    enabled = selected.isNotEmpty() && !isStarting,
                    onClick = { onStart(selected.toList(), radiusM, durationMin, notifyEnabled) },
                )
            }
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }

    if (radiusInfoVisible) {
        InfoDialog(
            titleRes = R.string.roam_sheet_info_radius_title,
            bodyRes = R.string.roam_sheet_info_radius_body,
            onDismiss = { radiusInfoVisible = false },
        )
    }
    if (durationInfoVisible) {
        InfoDialog(
            titleRes = R.string.roam_sheet_info_duration_title,
            bodyRes = R.string.roam_sheet_info_duration_body,
            onDismiss = { durationInfoVisible = false },
        )
    }
}

@Composable
private fun AssistantStyleDragHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 4.dp)
                .clip(CircleShape)
                .background(DragHandleColor),
        )
    }
}

@Composable
private fun SheetHeader(title: String, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(start = 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = null,
                tint = TextMuted,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoriesField(
    selected: SnapshotStateList<String>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.roam_sheet_categories_label),
            color = TextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(modifier = Modifier.height(10.dp))
        val visibleChips =
            if (expanded) CATEGORY_OPTIONS
            else CATEGORY_OPTIONS.take(CHIPS_COLLAPSED_COUNT)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            visibleChips.forEach { opt ->
                val isSelected = opt.key in selected
                CategoryChip(
                    label = stringResource(opt.labelRes),
                    selected = isSelected,
                    enabled = isSelected || selected.size < MAX_CATEGORIES,
                    onToggle = {
                        if (isSelected) selected.remove(opt.key)
                        else if (selected.size < MAX_CATEGORIES) selected.add(opt.key)
                    },
                )
            }
            if (CATEGORY_OPTIONS.size > CHIPS_COLLAPSED_COUNT) {
                ToggleChip(
                    label = stringResource(
                        if (expanded) R.string.roam_sheet_show_less
                        else R.string.roam_sheet_show_more
                    ),
                    onClick = onToggleExpand,
                )
            }
        }
    }
}

@Composable
private fun FieldSection(
    label: String,
    valueText: String,
    onInfoClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                IconButton(
                    onClick = onInfoClick,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = valueText,
                color = PrimaryBlue,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        content()
    }
}

@Composable
private fun NotifyRow(checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.roam_sheet_notify_label),
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PrimaryBlue,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFD9D9D9),
                uncheckedBorderColor = Color(0xFFD9D9D9),
            ),
        )
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    val bg = if (selected) ChipSelectedBg else ChipUnselectedBg
    val border = if (selected) PrimaryBlue else Color.Transparent
    val textColor = when {
        selected -> PrimaryBlue
        !enabled -> TextMuted
        else -> TextSecondary
    }
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(width = 1.dp, color = border, shape = CircleShape)
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun ToggleChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.Transparent)
            .border(width = 1.dp, color = Hairline, shape = CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = PrimaryBlue,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun RadiusSlider(mode: TravelMode, valueM: Int, onChange: (Int) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val steps = (mode.maxM - mode.minM) / mode.stepM - 1
    Slider(
        value = valueM.toFloat(),
        onValueChange = { raw ->
            val snapped = ((raw / mode.stepM).toInt() * mode.stepM)
                .coerceIn(mode.minM, mode.maxM)
            if (snapped != valueM) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onChange(snapped)
            }
        },
        valueRange = mode.minM.toFloat()..mode.maxM.toFloat(),
        steps = steps,
        colors = SliderDefaults.colors(
            thumbColor = PrimaryBlue,
            activeTrackColor = PrimaryBlue,
            inactiveTrackColor = Hairline,
        ),
    )
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val bg = if (selected) ChipSelectedBg else ChipUnselectedBg
    val border = if (selected) PrimaryBlue else Color.Transparent
    val textColor = if (selected) PrimaryBlue else TextSecondary
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(width = 1.dp, color = border, shape = CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationChips(minutes: Int, onChange: (Int) -> Unit) {
    val haptic = LocalHapticFeedback.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DURATION_PRESETS_MIN.forEach { preset ->
            val selected = preset == minutes
            val label = if (preset >= 60 && preset % 60 == 0) {
                stringResource(R.string.roam_sheet_duration_chip_hr, preset / 60)
            } else {
                stringResource(R.string.roam_sheet_duration_chip_min, preset)
            }
            ModeChip(
                label = label,
                selected = selected,
                onClick = {
                    if (preset != minutes) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onChange(preset)
                    }
                },
            )
        }
    }
}

@Composable
private fun StartButton(enabled: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(PrimaryBlue, PrimaryBlueDeep))
    } else {
        Brush.horizontalGradient(listOf(Hairline, Hairline))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(brush)
            .clickable(enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.roam_sheet_start_button),
            color = if (enabled) Color.White else TextMuted,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private const val PRIVACY_POLICY_URL = "https://nearbyplaces.tech/privacy-policy/"

@Composable
private fun InfoTextWithLearnMore() {
    val context = LocalContext.current
    val infoBody = stringResource(R.string.roam_sheet_info)
    val learnMore = stringResource(R.string.roam_sheet_info_learn_more)
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = TextMuted)) { append(infoBody) }
        append(' ')
        val linkStart = length
        append(learnMore)
        addLink(
            LinkAnnotation.Url(
                url = PRIVACY_POLICY_URL,
                styles = TextLinkStyles(
                    style = SpanStyle(
                        color = PrimaryBlue,
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline,
                    ),
                ),
                linkInteractionListener = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, PRIVACY_POLICY_URL.toUri())
                        )
                    }
                },
            ),
            start = linkStart,
            end = length,
        )
    }
    Text(
        text = text,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = TextMuted,
    )
}

@Composable
private fun InfoDialog(titleRes: Int, bodyRes: Int, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(titleRes),
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Text(
                text = stringResource(bodyRes),
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.roam_sheet_info_ok),
                    color = PrimaryBlue,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
    )
}

@Composable
private fun formatRadius(valueM: Int): String =
    if (valueM >= 1000) stringResource(R.string.roam_sheet_radius_value_km, valueM / 1000.0)
    else stringResource(R.string.roam_sheet_radius_value, valueM)

@Composable
private fun formatDuration(minutes: Int): String =
    if (minutes >= 60) stringResource(
        R.string.roam_sheet_duration_value_hr,
        minutes / 60,
        minutes % 60
    )
    else stringResource(R.string.roam_sheet_duration_value, minutes)
