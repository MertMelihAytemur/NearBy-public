package com.mermela.nearby.ui.screens.chat.cards

import androidx.lifecycle.ViewModel
import com.mermela.nearby.core.language.resolvedAppCountryCode
import com.mermela.nearby.data.trips.AirportOptionDto
import com.mermela.nearby.data.trips.AssistantTripRepository
import com.mermela.nearby.data.trips.FlightPrefillResponseDto
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class FlightFormViewModel @Inject constructor(
    private val repository: AssistantTripRepository,
) : ViewModel() {

    fun defaultCountry(): String = resolvedAppCountryCode(null)

    suspend fun airportsFor(country: String): List<AirportOptionDto> =
        repository.airportsByCountry(country).getOrDefault(emptyList())

    /** Seeds the picker, resolving free-text origin/dest hints + the chat's focal location. */
    suspend fun prefill(origin: String?, dest: String?, lat: Double?, lng: Double?): FlightPrefillResponseDto =
        repository.airportPrefill(origin, dest, defaultCountry(), lat, lng).getOrElse { FlightPrefillResponseDto() }
}
