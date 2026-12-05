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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R
import com.mermela.nearby.data.trips.AirportOptionDto
import com.mermela.nearby.data.trips.FlightPrefillResponseDto
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import java.util.Locale

internal data class SelectItem(val id: String, val primary: String, val secondary: String?)

private val nameCollator: java.text.Collator =
    java.text.Collator.getInstance().apply { strength = java.text.Collator.PRIMARY }

internal fun List<SelectItem>.sortedAlphabetically(): List<SelectItem> =
    sortedWith(compareBy(nameCollator) { it.primary })

internal fun countryLabel(code: String): String =
    Locale("", code).displayCountry.ifBlank { code }

internal fun countrySelectItems(codes: List<String>): List<SelectItem> =
    codes.map { SelectItem(it, countryLabel(it), null) }.sortedAlphabetically()

internal fun airportSelectItems(list: List<AirportOptionDto>): List<SelectItem> =
    list.map { SelectItem(it.iata, it.city?.takeIf { c -> c.isNotBlank() } ?: it.name, "${it.name} · ${it.iata}") }
        .sortedAlphabetically()

@Composable
fun FlightAirportPickerContent(
    prefill: FlightPrefillResponseDto,
    airportsFor: suspend (String) -> List<AirportOptionDto>,
    onSearch: (origin: String, dest: String) -> Unit,
) {
    val scope = rememberCoroutineScope()

    var originCountry by remember { mutableStateOf(prefill.originCountry) }
    var destCountry by remember { mutableStateOf(prefill.destCountry) }
    var originAirports by remember { mutableStateOf(prefill.originAirports) }
    var destAirports by remember { mutableStateOf(prefill.destAirports) }
    var originIata by remember { mutableStateOf(prefill.originAirport) }
    var destIata by remember { mutableStateOf(prefill.destAirport) }

    val countryItems = remember(prefill.countries) { countrySelectItems(prefill.countries) }

    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 14.dp)) {
            Icon(Icons.Outlined.Flight, null, tint = NeedPrimary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(8.dp))
            Text(
                stringResource(R.string.flight_picker_title),
                color = NeedTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        PickerField(
            label = stringResource(R.string.flight_picker_from_country),
            value = originCountry?.let(::countryLabel),
            items = countryItems,
        ) { sel ->
            originCountry = sel; originIata = null
            scope.launch { originAirports = airportsFor(sel) }
        }
        Spacer(Modifier.size(10.dp))
        PickerField(
            label = stringResource(R.string.flight_picker_from_airport),
            value = originAirports.firstOrNull { it.iata == originIata }
                ?.let { (it.city?.takeIf { c -> c.isNotBlank() } ?: it.name) + " (" + it.iata + ")" },
            items = airportSelectItems(originAirports),
            enabled = originAirports.isNotEmpty(),
        ) { originIata = it }

        Spacer(Modifier.size(18.dp))

        PickerField(
            label = stringResource(R.string.flight_picker_to_country),
            value = destCountry?.let(::countryLabel),
            items = countryItems,
        ) { sel ->
            destCountry = sel; destIata = null
            scope.launch { destAirports = airportsFor(sel) }
        }
        Spacer(Modifier.size(10.dp))
        PickerField(
            label = stringResource(R.string.flight_picker_to_airport),
            value = destAirports.firstOrNull { it.iata == destIata }
                ?.let { (it.city?.takeIf { c -> c.isNotBlank() } ?: it.name) + " (" + it.iata + ")" },
            items = airportSelectItems(destAirports),
            enabled = destAirports.isNotEmpty(),
        ) { destIata = it }

        Spacer(Modifier.size(22.dp))

        val ready = !originIata.isNullOrBlank() && !destIata.isNullOrBlank()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (ready) NeedPrimary else NeedPrimary.copy(alpha = 0.35f))
                .clickable(enabled = ready) { onSearch(originIata!!, destIata!!) }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(R.string.flight_picker_search),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
internal fun PickerField(
    label: String,
    value: String?,
    items: List<SelectItem>,
    enabled: Boolean = true,
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = NeedTextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.size(5.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(1.dp, NeedBorder, RoundedCornerShape(12.dp))
                .clickable(enabled = enabled) { open = true }
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                value ?: stringResource(R.string.flight_picker_select),
                color = if (value != null) NeedTextPrimary else NeedTextMuted,
                fontSize = 14.sp,
                fontWeight = if (value != null) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Filled.KeyboardArrowDown, null, tint = NeedTextMuted, modifier = Modifier.size(20.dp))
        }
    }
    if (open) {
        SelectorDialog(title = label, items = items, onDismiss = { open = false }) {
            onSelect(it); open = false
        }
    }
}

@Composable
private fun SelectorDialog(
    title: String,
    items: List<SelectItem>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, items) {
        if (query.isBlank()) items
        else items.filter {
            it.primary.contains(query, ignoreCase = true) || it.secondary?.contains(query, ignoreCase = true) == true
        }
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White)
                .padding(16.dp),
        ) {
            Text(title, color = NeedTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.size(10.dp))
            TextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, null, tint = NeedTextMuted, modifier = Modifier.size(18.dp)) },
                placeholder = { Text(stringResource(R.string.flight_picker_search_hint), color = NeedTextMuted, fontSize = 14.sp) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = NeedFieldBg,
                    unfocusedContainerColor = NeedFieldBg,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.size(8.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(filtered, key = { it.id }) { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(item.id) }
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                    ) {
                        Text(item.primary, color = NeedTextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        item.secondary?.let {
                            Text(it, color = NeedTextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.dp))
                        }
                    }
                }
            }
        }
    }
}

private val NeedPrimary = Color(0xFF4285F4)
private val NeedTextPrimary = Color(0xFF1A1A2E)
private val NeedTextMuted = Color(0xFF717171)
private val NeedBorder = Color(0xFFE3EBF8)
private val NeedFieldBg = Color(0xFFF2F5FB)
