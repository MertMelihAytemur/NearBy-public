package com.mermela.nearby.data.remote.dto.nearby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AppDialogDto(
    @SerialName("type") val type: String,
    @SerialName("cancellable") val cancellable: Boolean = false,
    @SerialName("imageUrl") val imageUrl: String? = null,
    @SerialName("title") val title: String,
    @SerialName("description") val description: String,
    @SerialName("primaryButtonText") val primaryButtonText: String,
    @SerialName("primaryButtonAction") val primaryButtonAction: String? = null,
    @SerialName("secondaryButtonText") val secondaryButtonText: String? = null,
    @SerialName("secondaryButtonAction") val secondaryButtonAction: String? = null
) {
    companion object {
        const val TYPE_FORCE_UPDATE = "forceUpdate"
        const val TYPE_MAINTENANCE = "maintenance"

        const val ACTION_OPEN_STORE = "openStore"
        const val ACTION_CLOSE_APP = "closeApp"
        const val ACTION_RETRY = "retry"
    }
}
