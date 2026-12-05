package com.mermela.nearby.ui.screens.roam

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R
import com.mermela.nearby.domain.model.PlaceCategory
import com.mermela.nearby.ui.theme.PrimaryBlue

private object RsColors {
    val Primary = PrimaryBlue
    val InkNavy = Color(0xFF0F3B73)
    val SurfaceBlue = Color(0xFFEEF5FF)
    val BorderBlue = Color(0xFFC9DCFF)
    val Screen = Color(0xFFF5F8FE)
    val Card = Color.White
    val TextPrimary = Color(0xFF13294B)
    val TextSecondary = Color(0xFF45556E)
    val TextMuted = Color(0xFF8492A8)
    val TrackInactive = Color(0xFFD7E4FB)
}

private val RS_CATEGORIES = listOf(
    PlaceCategory.COFFEE,
    PlaceCategory.RESTAURANT,
    PlaceCategory.MUSEUM,
    PlaceCategory.PARK,
    PlaceCategory.ATTRACTION,
    PlaceCategory.BEACH,
    PlaceCategory.BAKERY,
    PlaceCategory.SHOPPING,
    PlaceCategory.NIGHTLIFE,
    PlaceCategory.ART_GALLERY,
    PlaceCategory.LIBRARY,
    PlaceCategory.BOOK_STORE,
    PlaceCategory.RELIGIOUS_PLACES,
    PlaceCategory.SPA,
    PlaceCategory.CAMPING,
    PlaceCategory.CINEMA,
)

private const val RS_MAX_CATEGORIES = 3
private val RS_DURATION_PRESETS = listOf(60, 180, 300, 480)
private const val RS_DEFAULT_DURATION = 180
private const val RS_PRIVACY_URL = "https://nearbyplaces.tech/privacy-policy/"

private const val RS_RADIUS_MIN = 100
private const val RS_RADIUS_MAX = 3000
private const val RS_RADIUS_STEP = 100
private const val RS_RADIUS_DEFAULT = 1500

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoamSetupScreen(
    onBack: () -> Unit,
    onContinue: (categories: List<String>, radiusM: Int, durationMin: Int, notifyEnabled: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val selected: SnapshotStateList<String> = rememberSaveable(
        saver = listSaver(save = { it.toList() }, restore = { it.toMutableStateList() }),
    ) { mutableListOf<String>().toMutableStateList() }
    var radiusM by rememberSaveable { mutableIntStateOf(RS_RADIUS_DEFAULT) }
    var durationMin by rememberSaveable { mutableIntStateOf(RS_DEFAULT_DURATION) }
    var notifyEnabled by rememberSaveable { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RsColors.Screen)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = RsColors.Primary,
                )
            }
            Text(
                text = stringResource(R.string.roam_setup_title),
                color = RsColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SettingsSectionCard {
                SectionHeader(
                    title = stringResource(R.string.roam_sheet_categories_label),
                    trailing = stringResource(R.string.roam_setup_categories_counter, selected.size),
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RS_CATEGORIES.forEach { category ->
                        val isSelected = category.name in selected
                        CategoryChip(
                            category = category,
                            selected = isSelected,
                            enabled = isSelected || selected.size < RS_MAX_CATEGORIES,
                            onClick = {
                                if (isSelected) selected.remove(category.name)
                                else if (selected.size < RS_MAX_CATEGORIES) selected.add(category.name)
                            },
                        )
                    }
                }
            }

            SettingsSectionCard {
                SectionHeader(
                    title = stringResource(R.string.roam_sheet_radius_label),
                    trailing = rsFormatRadius(radiusM),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.roam_setup_radius_desc, rsFormatRadius(radiusM)),
                    color = RsColors.TextMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                RadiusSlider(valueM = radiusM, onChange = { radiusM = it })
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = rsFormatRadius(RS_RADIUS_MIN),
                        color = RsColors.TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = rsFormatRadius(RS_RADIUS_MAX),
                        color = RsColors.TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            SettingsSectionCard {
                SectionHeader(
                    title = stringResource(R.string.roam_sheet_duration_label),
                    trailing = rsFormatDuration(durationMin),
                )
                Spacer(Modifier.height(12.dp))
                DurationSelector(selected = durationMin, onSelect = { durationMin = it })
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.roam_setup_end_time, rsEndTimeLabel(durationMin)),
                    color = RsColors.TextMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            SettingsSectionCard {
                NotificationSetting(
                    checked = notifyEnabled,
                    onCheckedChange = { notifyEnabled = it },
                    onPrivacyClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RS_PRIVACY_URL)))
                        }
                    },
                )
            }
        }

        StickySummaryBar(
            summary = rsSummaryLine(radiusM, durationMin),
            endTime = stringResource(R.string.roam_setup_end_time, rsEndTimeLabel(durationMin)),
            enabled = selected.isNotEmpty(),
            onContinue = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onContinue(selected.toList(), radiusM, durationMin, notifyEnabled)
            },
        )
    }
}

@Composable
private fun SettingsSectionCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(22.dp),
                spotColor = RsColors.Primary.copy(alpha = 0.12f),
                ambientColor = RsColors.Primary.copy(alpha = 0.08f),
            )
            .clip(RoundedCornerShape(22.dp))
            .background(RsColors.Card)
            .border(1.dp, RsColors.BorderBlue.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
            .padding(20.dp),
        content = content,
    )
}

@Composable
private fun SectionHeader(title: String, trailing: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = title, color = RsColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        if (trailing != null) {
            Text(text = trailing, color = RsColors.Primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CategoryChip(
    category: PlaceCategory,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    SoftPill(
        label = stringResource(category.nameRes),
        leadingIcon = category.markerIcon,
        selected = selected,
        enabled = enabled,
        onClick = onClick,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationSelector(selected: Int, onSelect: (Int) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RS_DURATION_PRESETS.forEach { preset ->
            val label =
                if (preset >= 60 && preset % 60 == 0)
                    stringResource(R.string.roam_sheet_duration_chip_hr, preset / 60)
                else stringResource(R.string.roam_sheet_duration_chip_min, preset)
            SoftPill(
                label = label,
                leadingIcon = null,
                selected = preset == selected,
                enabled = true,
                onClick = { onSelect(preset) },
            )
        }
    }
}

@Composable
private fun SoftPill(
    label: String,
    leadingIcon: ImageVector?,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) RsColors.SurfaceBlue else RsColors.Card
    val border = if (selected) RsColors.Primary else RsColors.BorderBlue
    val content = when {
        selected -> RsColors.Primary
        !enabled -> RsColors.TextMuted
        else -> RsColors.Primary
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(if (selected) 1.5.dp else 1.dp, border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = content,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
        if (selected) {
            Spacer(Modifier.width(5.dp))
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = RsColors.Primary, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun RadiusSlider(valueM: Int, onChange: (Int) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val steps = (RS_RADIUS_MAX - RS_RADIUS_MIN) / RS_RADIUS_STEP - 1
    Slider(
        value = valueM.toFloat(),
        onValueChange = { raw ->
            val snapped = ((raw / RS_RADIUS_STEP).toInt() * RS_RADIUS_STEP).coerceIn(RS_RADIUS_MIN, RS_RADIUS_MAX)
            if (snapped != valueM) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onChange(snapped)
            }
        },
        valueRange = RS_RADIUS_MIN.toFloat()..RS_RADIUS_MAX.toFloat(),
        steps = steps,
        colors = SliderDefaults.colors(
            thumbColor = RsColors.Primary,
            activeTrackColor = RsColors.Primary,
            inactiveTrackColor = RsColors.TrackInactive,
            activeTickColor = Color.White.copy(alpha = 0.7f),
            inactiveTickColor = RsColors.Primary.copy(alpha = 0.35f),
        ),
    )
}

@Composable
private fun NotificationSetting(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onPrivacyClick: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(RsColors.SurfaceBlue),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Notifications,
                contentDescription = null,
                tint = RsColors.Primary,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.roam_sheet_notify_label),
            color = RsColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = RsColors.Primary,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = RsColors.TrackInactive,
                uncheckedBorderColor = RsColors.BorderBlue,
            ),
        )
    }
    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.roam_sheet_info),
        color = RsColors.TextSecondary,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        modifier = Modifier.clickable(onClick = onPrivacyClick),
    )
}

@Composable
private fun StickySummaryBar(
    summary: String,
    endTime: String,
    enabled: Boolean,
    onContinue: () -> Unit,
) {
    Surface(color = RsColors.Card, shadowElevation = 12.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(RsColors.SurfaceBlue),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, tint = RsColors.Primary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = summary, color = RsColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(text = endTime, color = RsColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.width(12.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (enabled) RsColors.Primary else RsColors.BorderBlue)
                    .clickable(enabled = enabled, onClick = onContinue)
                    .padding(horizontal = 22.dp, vertical = 17.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.roam_setup_continue),
                    color = if (enabled) Color.White else RsColors.TextMuted,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = if (enabled) Color.White else RsColors.TextMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun rsFormatRadius(valueM: Int): String =
    if (valueM >= 1000) stringResource(R.string.roam_sheet_radius_value_km, valueM / 1000.0)
    else stringResource(R.string.roam_sheet_radius_value, valueM)

@Composable
private fun rsFormatDuration(minutes: Int): String =
    if (minutes >= 60) stringResource(R.string.roam_sheet_duration_value_hr, minutes / 60, minutes % 60)
    else stringResource(R.string.roam_sheet_duration_value, minutes)

@Composable
private fun rsSummaryLine(radiusM: Int, durationMin: Int): String =
    "${rsFormatRadius(radiusM)} · ${rsFormatDuration(durationMin)}"

private fun rsEndTimeLabel(durationMin: Int): String {
    val cal = java.util.Calendar.getInstance()
    cal.add(java.util.Calendar.MINUTE, durationMin)
    return java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(cal.time)
}
