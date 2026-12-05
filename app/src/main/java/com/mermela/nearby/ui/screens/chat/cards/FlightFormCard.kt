package com.mermela.nearby.ui.screens.chat.cards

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R
import com.mermela.nearby.data.trips.AirportOptionDto
import com.mermela.nearby.ui.screens.travel.PickerField
import com.mermela.nearby.ui.screens.travel.airportSelectItems
import com.mermela.nearby.ui.screens.travel.countryLabel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val flightJson = Json { ignoreUnknownKeys = true }
private fun flightHint(rawJson: String, key: String): String? =
    runCatching {
        (flightJson.parseToJsonElement(rawJson).jsonObject[key] as? JsonPrimitive)
            ?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() && it != "null" }
    }.getOrNull()

private fun flightHintDouble(rawJson: String, key: String): Double? =
    runCatching {
        (flightJson.parseToJsonElement(rawJson).jsonObject[key] as? JsonPrimitive)?.content?.toDoubleOrNull()
    }.getOrNull()

private val FormPrimary = Color(0xFF4285F4)
private val FormTextPrimary = Color(0xFF1A1A2E)
private val FormTextMuted = Color(0xFF717171)
private val FormFieldBg = Color(0xFFF6F7F9)
private val FormBorder = Color(0xFFE2E5EA)
private val displayFmt = DateTimeFormatter.ofPattern("d MMM", Locale("tr"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlightFormCard(
    rawJson: String,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FlightFormViewModel = hiltViewModel(),
) {
    val scope = rememberCoroutineScope()
    var countries by remember { mutableStateOf<List<String>>(emptyList()) }
    var originCountry by remember { mutableStateOf(viewModel.defaultCountry()) }
    var destCountry by remember { mutableStateOf<String?>(null) }
    var originAirports by remember { mutableStateOf<List<AirportOptionDto>>(emptyList()) }
    var destAirports by remember { mutableStateOf<List<AirportOptionDto>>(emptyList()) }
    var originIata by remember { mutableStateOf<String?>(null) }
    var destIata by remember { mutableStateOf<String?>(null) }

    val originHint = remember(rawJson) { flightHint(rawJson, "origin") }
    val destHint = remember(rawJson) { flightHint(rawJson, "destination") }
    val originLat = remember(rawJson) { flightHintDouble(rawJson, "originLat") }
    val originLng = remember(rawJson) { flightHintDouble(rawJson, "originLng") }
    LaunchedEffect(rawJson) {
        val p = viewModel.prefill(originHint, destHint, originLat, originLng)
        countries = p.countries
        p.originCountry?.let { originCountry = it }
        originAirports = p.originAirports
        originIata = p.originAirport
        destCountry = p.destCountry
        destAirports = p.destAirports
        destIata = p.destAirport
    }

    var roundTrip by remember { mutableStateOf(false) }
    var departureMillis by remember { mutableStateOf<Long?>(null) }
    var returnMillis by remember { mutableStateOf<Long?>(null) }
    var passengers by remember { mutableIntStateOf(1) }
    var showDeparturePicker by remember { mutableStateOf(false) }
    var showReturnPicker by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Flight, null, tint = FormPrimary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.flight_form_title), color = FormTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                com.mermela.nearby.ui.components.ProBadge()
            }
            Spacer(Modifier.height(12.dp))

            val countryItems = remember(countries) {
                com.mermela.nearby.ui.screens.travel.countrySelectItems(countries)
            }
            PickerField(
                label = stringResource(R.string.flight_picker_from_country),
                value = countryLabel(originCountry),
                items = countryItems,
            ) { sel ->
                originCountry = sel; originIata = null
                scope.launch { originAirports = viewModel.airportsFor(sel) }
            }
            Spacer(Modifier.height(8.dp))
            PickerField(
                label = stringResource(R.string.flight_picker_from_airport),
                value = originAirports.firstOrNull { it.iata == originIata }
                    ?.let { (it.city?.takeIf { c -> c.isNotBlank() } ?: it.name) + " (" + it.iata + ")" },
                items = airportSelectItems(originAirports),
                enabled = originAirports.isNotEmpty(),
            ) { originIata = it }
            Spacer(Modifier.height(12.dp))
            PickerField(
                label = stringResource(R.string.flight_picker_to_country),
                value = destCountry?.let(::countryLabel),
                items = countryItems,
            ) { sel ->
                destCountry = sel; destIata = null
                scope.launch { destAirports = viewModel.airportsFor(sel) }
            }
            Spacer(Modifier.height(8.dp))
            PickerField(
                label = stringResource(R.string.flight_picker_to_airport),
                value = destAirports.firstOrNull { it.iata == destIata }
                    ?.let { (it.city?.takeIf { c -> c.isNotBlank() } ?: it.name) + " (" + it.iata + ")" },
                items = airportSelectItems(destAirports),
                enabled = destAirports.isNotEmpty(),
            ) { destIata = it }
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TripToggle(stringResource(R.string.flight_form_one_way), selected = !roundTrip, modifier = Modifier.weight(1f)) { roundTrip = false }
                TripToggle(stringResource(R.string.flight_form_round_trip), selected = roundTrip, modifier = Modifier.weight(1f)) { roundTrip = true }
            }
            Spacer(Modifier.height(12.dp))

            DateField(
                label = stringResource(R.string.flight_form_departure),
                millis = departureMillis,
                onClick = { showDeparturePicker = true },
            )
            if (roundTrip) {
                Spacer(Modifier.height(8.dp))
                DateField(
                    label = stringResource(R.string.flight_form_return),
                    millis = returnMillis,
                    onClick = { showReturnPicker = true },
                )
            }
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.flight_form_passengers), color = FormTextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                StepperButton(Icons.Filled.Remove, enabled = passengers > 1) { passengers-- }
                Text(
                    text = "$passengers",
                    color = FormTextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp),
                )
                StepperButton(Icons.Filled.Add, enabled = passengers < 9) { passengers++ }
            }
            Spacer(Modifier.height(16.dp))

            val canSubmit = !originIata.isNullOrBlank() && !destIata.isNullOrBlank() &&
                departureMillis != null && (!roundTrip || returnMillis != null)
            Button(
                onClick = {
                    val out = isoOf(departureMillis!!)
                    val ret = if (roundTrip) returnMillis?.let { isoOf(it) } else null
                    val prompt = buildString {
                        append("Search flights: ")
                        append(originIata); append(" → "); append(destIata)
                        append(", departure "); append(out)
                        if (ret != null) { append(", return "); append(ret) }
                        append(", "); append(passengers); append(" adults")
                        if (!roundTrip) append(", one way")
                    }
                    onSubmit(prompt)
                },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = FormPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.flight_form_title), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }

    if (showDeparturePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = departureMillis ?: todayUtcMillis())
        DatePickerDialog(
            onDismissRequest = { showDeparturePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    departureMillis = state.selectedDateMillis
                    if (returnMillis != null && returnMillis!! < (state.selectedDateMillis ?: 0)) returnMillis = null
                    showDeparturePicker = false
                }) { Text(stringResource(R.string.common_ok)) }
            },
            dismissButton = { TextButton(onClick = { showDeparturePicker = false }) { Text(stringResource(R.string.travel_dialog_cancel)) } },
        ) { DatePicker(state = state) }
    }

    if (showReturnPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = returnMillis ?: departureMillis ?: todayUtcMillis())
        DatePickerDialog(
            onDismissRequest = { showReturnPicker = false },
            confirmButton = {
                TextButton(onClick = { returnMillis = state.selectedDateMillis; showReturnPicker = false }) { Text(stringResource(R.string.common_ok)) }
            },
            dismissButton = { TextButton(onClick = { showReturnPicker = false }) { Text(stringResource(R.string.travel_dialog_cancel)) } },
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun TripToggle(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (selected) FormPrimary else FormFieldBg,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else FormTextMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(vertical = 10.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun DateField(label: String, millis: Long?, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(FormFieldBg, RoundedCornerShape(12.dp))
            .border(1.dp, FormBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Icon(Icons.Outlined.CalendarMonth, null, tint = FormPrimary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.flight_form_date_label, label), color = FormTextMuted, fontSize = 14.sp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = millis?.let { displayOf(it) } ?: stringResource(R.string.flight_form_pick_date),
            color = if (millis != null) FormTextPrimary else FormTextMuted,
            fontSize = 14.sp,
            fontWeight = if (millis != null) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun StepperButton(icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, onClick: () -> Unit) {
    val tint = if (enabled) FormPrimary else FormBorder
    Box(
        modifier = Modifier
            .size(32.dp)
            .background(FormFieldBg, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

private fun localDateOf(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

private fun isoOf(millis: Long): String = localDateOf(millis).toString()

private fun displayOf(millis: Long): String = localDateOf(millis).format(displayFmt)

private fun todayUtcMillis(): Long = LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
