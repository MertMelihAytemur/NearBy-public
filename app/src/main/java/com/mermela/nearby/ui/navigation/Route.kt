package com.mermela.nearby.ui.navigation

import com.mermela.nearby.domain.model.AppDefaultLocation
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Pending actions to execute after successful paywall purchase
 */
@Serializable
enum class PaywallPendingAction {
    NONE,
    REFRESH_SCREEN
}

/**
 * Type-safe navigation routes for NearBy app.
 */
@Serializable
sealed interface Route {
    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.Splash")
    data object Splash : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.Onboarding")
    data object Onboarding : Route


    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.Saved")
    data object Saved : Route

    /**
     * "Keşif" tab — horizontal deck of discovery modes (Roam, saved
     * reminders, group trips, picks for you). Replaced the old curated
     * country lists feed.
     */
    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.Discover")
    data object Discover : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.Routes")
    data object Routes : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.TravelLibrary")
    data object TravelLibrary : Route


    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.AssistantPlaceList")
    data class AssistantPlaceList(
        val collectionType: String,
        val title: String,
    ) : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.Profile")
    data object Profile : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.ProfileSettings")
    data object ProfileSettings : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.RoamHistoryMap")
    data object RoamHistoryMap : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.RoamSessionsList")
    data object RoamSessionsList : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.RoamSessionDetail")
    data class RoamSessionDetail(val sessionId: String) : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.RoamLive")
    data class RoamLive(val sessionId: String) : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.RoamResult")
    data class RoamResult(val sessionId: String) : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.RoamIntro")
    data object RoamIntro : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.RoamSetup")
    data object RoamSetup : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.RoamPreparation")
    data class RoamPreparation(
        val categoriesCsv: String,
        val radiusM: Int,
        val durationMin: Int,
        val notifyEnabled: Boolean,
    ) : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.Feedback")
    data object Feedback : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.Login")
    data object Login : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.PlaceDetail")
    data class PlaceDetail(
        val placeId: String
    ) : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.Paywall")
    data class Paywall(
        val pendingAction: PaywallPendingAction = PaywallPendingAction.NONE,
        val pendingPlaceId: String? = null,
        val pendingSharedUrl: String? = null
    ) : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.WebView")
    data class WebView(
        val url: String,
        val title: String
    ) : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.PhotoGallery")
    data class PhotoGallery(
        val photoUrls: String,
        val placeName: String,
        val initialPage: Int = 0
    ) : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.MapPicker")
    data class MapPicker(
        val initialLatitude: Double = AppDefaultLocation.LATITUDE,
        val initialLongitude: Double = AppDefaultLocation.LONGITUDE
    ) : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.Events")
    data class Events(
        val cityName: String
    ) : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.LanguageSelection")
    data object LanguageSelection : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.RecommendationsList")
    data object RecommendationsList : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.RecommendationDetail")
    data class RecommendationDetail(
        val recommendationId: String,
    ) : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.RoamTimeline")
    data class RoamTimeline(
        val sessionId: String,
    ) : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.AssistantTripDetail")
    data class AssistantTripDetail(val tripId: String) : Route

    @Serializable
    @SerialName("com.mermela.nearby.ui.navigation.Route.AssistantDiscoveryDetail")
    data class AssistantDiscoveryDetail(val discoveryId: String) : Route
}
