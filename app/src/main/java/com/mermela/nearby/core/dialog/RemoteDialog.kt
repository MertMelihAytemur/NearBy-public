package com.mermela.nearby.core.dialog

import kotlinx.serialization.Serializable

@Serializable
data class RemoteDialog(
    val type: String,
    val data: RemoteDialogData,
    val requiresSeen: Boolean = false,
    val seenPayload: SeenPayload? = null,
)

@Serializable
data class RemoteDialogData(
    val title: String? = null,
    val description: String? = null,
    val additionalDesc: String? = null,
    val primaryButtonText: String? = null,
    val secondaryButtonText: String? = null,
)

@Serializable
data class SeenPayload(
    val promptKey: String,
)
