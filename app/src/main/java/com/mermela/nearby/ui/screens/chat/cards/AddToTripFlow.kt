package com.mermela.nearby.ui.screens.chat.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.R
import com.mermela.nearby.data.trips.AddBookingRequestDto
import com.mermela.nearby.data.trips.AssistantTripRepository
import com.mermela.nearby.data.trips.TripListItemDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private val AttPrimary = Color(0xFF4285F4)
private val AttGreen = Color(0xFF34A853)
private val AttInk = Color(0xFF13294B)
private val AttMuted = Color(0xFF8492A8)
private val AttSurface = Color(0xFFEEF5FF)
private val AttBorder = Color(0xFFC9DCFF)

@HiltViewModel
class AddToTripViewModel @Inject constructor(
    private val tripRepo: AssistantTripRepository,
) : ViewModel() {

    private val _trips = MutableStateFlow<List<TripListItemDto>?>(null)
    val trips: StateFlow<List<TripListItemDto>?> = _trips.asStateFlow()

    fun loadTrips() {
        viewModelScope.launch {
            _trips.value = tripRepo.list().getOrDefault(emptyList())
                .filter { it.status != "completed" }
        }
    }

    fun add(tripId: String, draft: AddBookingRequestDto, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(tripRepo.addBooking(tripId, draft).isSuccess)
        }
    }
}

/**
 * Per-option "add to trip" action under a flight/hotel card. Self-contained:
 * opens a trip-picker sheet, posts the snapshot side-channel (no chat
 * message), and flips to a green "added" state in place.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToTripRow(
    draft: AddBookingRequestDto,
    modifier: Modifier = Modifier,
    fixedTripId: String? = null,
    viewModel: AddToTripViewModel = hiltViewModel(),
) {
    var added by rememberSaveable("${draft.type}-${draft.title}-${draft.subtitle}") { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (added) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(AttGreen.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Check, null, tint = AttGreen, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    stringResource(R.string.trip_booking_added),
                    color = AttGreen,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(AttSurface)
                    .clickable(enabled = !adding) {
                        if (fixedTripId != null) {
                            adding = true
                            viewModel.add(fixedTripId, draft) { ok ->
                                adding = false
                                if (ok) added = true
                            }
                        } else {
                            viewModel.loadTrips()
                            showPicker = true
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (adding && fixedTripId != null) {
                    CircularProgressIndicator(color = AttPrimary, strokeWidth = 1.6.dp, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    stringResource(R.string.chat_add_to_trip),
                    color = AttPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }

    if (showPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val trips by viewModel.trips.collectAsStateWithLifecycle()
        ModalBottomSheet(
            onDismissRequest = { if (!adding) showPicker = false },
            sheetState = sheetState,
            containerColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
            ) {
                Text(
                    stringResource(R.string.add_to_trip_picker_title),
                    color = AttInk,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(Modifier.padding(top = 10.dp))
                when {
                    trips == null -> Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = AttPrimary, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    }

                    trips.orEmpty().isEmpty() -> Text(
                        stringResource(R.string.add_to_trip_empty),
                        color = AttMuted,
                        fontSize = 13.5.sp,
                        modifier = Modifier.padding(vertical = 20.dp),
                    )

                    else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        trips.orEmpty().forEach { trip ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(AttSurface.copy(alpha = 0.55f))
                                    .clickable(enabled = !adding) {
                                        adding = true
                                        viewModel.add(trip.id, draft) { ok ->
                                            adding = false
                                            if (ok) {
                                                added = true
                                                showPicker = false
                                            }
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(AttPrimary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Outlined.Map, null, tint = AttPrimary, modifier = Modifier.size(17.dp))
                                }
                                Spacer(Modifier.width(11.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        trip.title.ifBlank { trip.destination },
                                        color = AttInk,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        "${trip.destination} · ${stringResource(R.string.travel_trip_days_count, trip.totalDays)}",
                                        color = AttMuted,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (adding) {
                                    CircularProgressIndicator(
                                        color = AttPrimary,
                                        strokeWidth = 1.8.dp,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
