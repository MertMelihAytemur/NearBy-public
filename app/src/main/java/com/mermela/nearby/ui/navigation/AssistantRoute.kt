package com.mermela.nearby.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.mermela.nearby.ui.screens.home.AssistantViewModel
import com.mermela.nearby.domain.model.LatLng
import kotlinx.serialization.Serializable


@Serializable
data object AssistantRoute

private const val MAP_PICKER_RESULT_LAT = "map_lat"
private const val MAP_PICKER_RESULT_LNG = "map_lng"

fun NavGraphBuilder.assistantDestination(
    sharedAssistantViewModel: AssistantViewModel,
) {
    composable<AssistantRoute> { backStackEntry ->
        val savedStateHandle = remember(backStackEntry) { backStackEntry.savedStateHandle }

        val lat by savedStateHandle
            .getStateFlow<Double?>(MAP_PICKER_RESULT_LAT, null)
            .collectAsStateWithLifecycle()
        val lng by savedStateHandle
            .getStateFlow<Double?>(MAP_PICKER_RESULT_LNG, null)
            .collectAsStateWithLifecycle()
        LaunchedEffect(lat, lng) {
            val la = lat
            val ln = lng
            if (la != null && ln != null) {
                sharedAssistantViewModel.updateUserLocation(LatLng(la, ln))
                savedStateHandle.remove<Double>(MAP_PICKER_RESULT_LAT)
                savedStateHandle.remove<Double>(MAP_PICKER_RESULT_LNG)
            }
        }

        // Empty UI — the always-composed AssistantSurface at the
        // NearByNavGraph shell shows through this transparent box.
        Box(modifier = Modifier.fillMaxSize())
    }
}
