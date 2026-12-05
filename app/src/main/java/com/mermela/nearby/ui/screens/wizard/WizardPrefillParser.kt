package com.mermela.nearby.ui.screens.wizard

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

private val wizardJson = Json { ignoreUnknownKeys = true }

fun parseWizardPrefill(rawJson: String): TripWizardPrefill {
    val obj = runCatching { wizardJson.parseToJsonElement(rawJson).jsonObject }.getOrNull()
        ?: return TripWizardPrefill()

    fun str(k: String): String? =
        (obj[k] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    fun int(k: String): Int? = (obj[k] as? JsonPrimitive)?.intOrNull
    val interests = (obj["interests"] as? JsonArray)
        ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.takeIf { v -> v.isNotBlank() } }
        .orEmpty()
    return TripWizardPrefill(
        destination = str("destination").orEmpty(),
        durationDays = int("durationDays"),
        startDate = str("startDate"),
        party = str("party"),
        budget = str("budget"),
        diet = str("diet"),
        interests = interests,
        conversationId = str("conversationId"),
    )
}
