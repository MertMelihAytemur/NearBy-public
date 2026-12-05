package com.mermela.nearby.ui.screens.roam

import androidx.lifecycle.ViewModel
import com.mermela.nearby.data.roam.RoamExportBundle
import com.mermela.nearby.data.roam.RoamRouteLocalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.serialization.json.Json
import javax.inject.Inject

@HiltViewModel
class RoamTransferViewModel @Inject constructor(
    private val routeStore: RoamRouteLocalRepository,
    private val json: Json,
) : ViewModel() {

    suspend fun buildExportJson(): String {
        val bundle = routeStore.exportBundle()
        return json.encodeToString(RoamExportBundle.serializer(), bundle)
    }

    suspend fun importFromJson(text: String): Int {
        val bundle = json.decodeFromString(RoamExportBundle.serializer(), text)
        return routeStore.importBundle(bundle)
    }
}
