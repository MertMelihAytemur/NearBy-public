package com.mermela.nearby.ui.screens.travel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R

private val CtPrimary = Color(0xFF4285F4)
private val CtSurfaceBlue = Color(0xFFEEF5FF)
private val CtBorderBlue = Color(0xFFC9DCFF)
private val CtInk = Color(0xFF13294B)
private val CtMuted = Color(0xFF8492A8)

private data class TempoOption(val pace: String, val labelRes: Int)

private val CT_TEMPOS = listOf(
    TempoOption("relaxed", R.string.convert_tempo_relaxed),
    TempoOption("balanced", R.string.convert_tempo_balanced),
    TempoOption("intensive", R.string.convert_tempo_intensive),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConvertToTripSheet(
    seedCount: Int,
    isCreating: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onCreate: (totalDays: Int, pace: String, startDate: String?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var days by rememberSaveable { mutableIntStateOf(2) }
    var pace by rememberSaveable { mutableStateOf("balanced") }
    var startDate by rememberSaveable { mutableStateOf<String?>(null) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = { if (!isCreating) onDismiss() },
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = { CtDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 14.dp),
        ) {
            Text(
                text = stringResource(R.string.convert_sheet_title),
                color = CtInk,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
            )

            Spacer(Modifier.height(18.dp))
            CtLabel(stringResource(R.string.convert_days_label))
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                (1..4).forEach { d ->
                    CtPill(
                        modifier = Modifier.weight(1f),
                        label = pluralStringResource(R.plurals.convert_day_chip, d, d),
                        selected = days == d,
                        enabled = !isCreating,
                        onClick = { days = d },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            CtLabel(stringResource(R.string.convert_tempo_label))
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CT_TEMPOS.forEach { opt ->
                    CtPill(
                        modifier = Modifier.weight(1f),
                        label = stringResource(opt.labelRes),
                        selected = pace == opt.pace,
                        enabled = !isCreating,
                        onClick = { pace = opt.pace },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CtLabel(stringResource(R.string.convert_date_label))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.convert_date_optional),
                    color = CtMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CtPill(
                    modifier = Modifier.weight(1f),
                    label = startDate?.let { convertDateLabel(it) } ?: stringResource(R.string.convert_date_add),
                    selected = startDate != null,
                    enabled = !isCreating,
                    onClick = { showDatePicker = true },
                )
                CtPill(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.convert_date_later),
                    selected = startDate == null,
                    enabled = !isCreating,
                    onClick = { startDate = null },
                )
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.convert_seed_count, seedCount),
                color = CtMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )

            if (errorMessage != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.convert_error),
                    color = Color(0xFFC5221F),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CtPrimary)
                    .clickable(enabled = !isCreating) { onCreate(days, pace, startDate) },
                contentAlignment = Alignment.Center,
            ) {
                if (isCreating) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                } else {
                    Text(
                        text = stringResource(R.string.convert_create),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clickable(enabled = !isCreating, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.convert_cancel),
                    color = CtMuted,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = startDate?.let {
                runCatching {
                    java.time.LocalDate.parse(it).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
                }.getOrNull()
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        startDate = java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.trip_date_confirm), color = CtPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.trip_date_cancel), color = CtMuted)
                }
            },
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun convertDateLabel(date: String): String =
    runCatching {
        java.time.LocalDate.parse(date).format(java.time.format.DateTimeFormatter.ofPattern("d MMM"))
    }.getOrDefault(date)

@Composable
private fun CtLabel(text: String) {
    Text(text = text, color = CtInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun CtPill(
    modifier: Modifier,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) CtSurfaceBlue else Color.White
    val border = if (selected) CtPrimary else CtBorderBlue
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(if (selected) 1.5.dp else 1.dp, border, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = CtPrimary,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun CtDragHandle() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFFD8D8DC)),
        )
    }
}
