package com.mermela.nearby.ui.screens.recommendations

import com.mermela.nearby.R
import com.mermela.nearby.data.remote.dto.nearby.RecommendationDto
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

internal data class TitleResolution(
    val resId: Int,
    val args: Array<Any>,
) {
    override fun equals(other: Any?): Boolean = false
    override fun hashCode(): Int = resId
}

internal fun JsonObject.string(key: String): String? =
    this[key]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }

internal fun JsonObject.int(key: String): Int? =
    this[key]?.jsonPrimitive?.intOrNull

internal fun resolveTitle(rec: RecommendationDto): TitleResolution {
    val count = rec.titleVars.int("count") ?: 0
    val location = rec.titleVars.string("location")
    return when (rec.type) {
        "hotels" -> if (location != null) {
            TitleResolution(R.string.rec_hotels_title_with_location, arrayOf<Any>(count, location))
        } else {
            TitleResolution(R.string.rec_hotels_title_generic, arrayOf<Any>(count))
        }
        "flights" -> if (location != null) {
            TitleResolution(R.string.rec_flights_title_with_location, arrayOf<Any>(count, location))
        } else {
            TitleResolution(R.string.rec_flights_title_generic, arrayOf<Any>(count))
        }
        else -> if (location != null) {
            TitleResolution(R.string.rec_places_title_with_location, arrayOf<Any>(count, location))
        } else {
            TitleResolution(R.string.rec_places_title_generic, arrayOf<Any>(count))
        }
    }
}

internal fun resolveSubtitle(rec: RecommendationDto): TitleResolution? {
    val query = rec.subtitleVars.string("query") ?: return null
    val resId = when (rec.type) {
        "hotels" -> R.string.rec_hotels_subtitle
        "flights" -> R.string.rec_flights_subtitle
        else -> R.string.rec_places_subtitle
    }
    return TitleResolution(resId, arrayOf<Any>(query))
}
