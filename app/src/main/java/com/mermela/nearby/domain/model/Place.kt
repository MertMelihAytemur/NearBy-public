package com.mermela.nearby.domain.model

import androidx.annotation.Keep
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.mermela.nearby.R

/**
 * Domain model representing a place from Google Places API.
 */
@Serializable
@Keep
data class Place(
    @SerialName("placeId") val placeId: String,
    @SerialName("name") val name: String,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("address") val address: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("userRatingsTotal") val userRatingsTotal: Int? = null,
    @SerialName("isOpenNow") val isOpenNow: Boolean? = null,
    @SerialName("openingHoursText") val openingHoursText: List<String>? = null,
    @SerialName("photoReferences") val photoReferences: List<String> = emptyList(),
    @SerialName("photoUrls") val photoUrls: List<String> = emptyList(),  // Pre-resolved photo URLs from backend
    @SerialName("phone") val phone: String? = null,
    @SerialName("website") val website: String? = null,
    @SerialName("types") val types: List<String> = emptyList(),
    @SerialName("priceLevel") val priceLevel: Int? = null,
    @SerialName("iconUrl") val iconUrl: String? = null,
    @SerialName("businessStatus") val businessStatus: BusinessStatus? = null,
    @SerialName("reviews") val reviews: List<Review> = emptyList(),
    // Real amenities from Google Places API
    @SerialName("allowsDogs") val allowsDogs: Boolean? = null,
    @SerialName("hasRestroom") val hasRestroom: Boolean? = null,
    @SerialName("wheelchairAccessible") val wheelchairAccessible: Boolean? = null,
    @SerialName("servesVegetarianFood") val servesVegetarianFood: Boolean? = null,
    @SerialName("outdoorSeating") val outdoorSeating: Boolean? = null,
    @SerialName("goodForChildren") val goodForChildren: Boolean? = null,
    @SerialName("isSaved") val isSaved: Boolean = false,
    
    // Tripadvisor enrichment - Full data
    @SerialName("tripadvisorRating") val tripadvisorRating: Double? = null,
    @SerialName("tripadvisorReviewCount") val tripadvisorReviewCount: Int? = null,
    @SerialName("tripadvisorRanking") val tripadvisorRanking: String? = null,
    @SerialName("tripadvisorCuisines") val tripadvisorCuisines: List<String> = emptyList(),
    @SerialName("tripadvisorMealTypes") val tripadvisorMealTypes: List<String> = emptyList(),
    @SerialName("tripadvisorDiningOptions") val tripadvisorDiningOptions: List<String> = emptyList(),
    @SerialName("tripadvisorImages") val tripadvisorImages: List<String> = emptyList(),
    @SerialName("tripadvisorReviewHighlights") val tripadvisorReviewHighlights: List<TripadvisorReviewHighlight> = emptyList(),
    @SerialName("tripadvisorTopReviews") val tripadvisorTopReviews: List<TripadvisorReview> = emptyList(),
    @SerialName("tripadvisorNearbyRestaurants") val tripadvisorNearbyRestaurants: List<TripadvisorNearbyItem> = emptyList(),
    @SerialName("tripadvisorNearbyAttractions") val tripadvisorNearbyAttractions: List<TripadvisorNearbyItem> = emptyList(),

    @SerialName("confidence") val confidence: PlaceConfidence = PlaceConfidence.VERIFIED
) {
    val latLng: LatLng get() = LatLng(latitude, longitude)
    
    val formattedRating: String
        get() = rating?.let { String.format("%.1f", it) } ?: "N/A"
    
    val formattedTripadvisorRating: String
        get() = tripadvisorRating?.let { String.format("%.1f", it) } ?: "N/A"
    
    val hasTripadvisorData: Boolean
        get() = tripadvisorRating != null || tripadvisorRanking != null
    
    val hasPhotos: Boolean get() = photoUrls.isNotEmpty() || photoReferences.isNotEmpty()
    
    /**
     * Get the first photo URL, preferring pre-resolved photoUrls over photoReferences.
     */
    val firstPhotoUrl: String? get() = photoUrls.firstOrNull() ?: photoReferences.firstOrNull()
}

/**
 * Domain model for a place review.
 */
@Serializable
@Keep
data class Review(
    @SerialName("authorName") val authorName: String,
    @SerialName("rating") val rating: Int,
    @SerialName("text") val text: String,
    @SerialName("relativeTimeDescription") val relativeTimeDescription: String,
    @SerialName("profilePhotoUrl") val profilePhotoUrl: String? = null
)

/**
 * Simple LatLng data class for coordinates.
 */
@Serializable
data class LatLng(
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double
)

/**
 * Business operation status.
 */
@Serializable
@Keep
enum class BusinessStatus {
    @SerialName("OPERATIONAL") OPERATIONAL,
    @SerialName("CLOSED_TEMPORARILY") CLOSED_TEMPORARILY,
    @SerialName("CLOSED_PERMANENTLY") CLOSED_PERMANENTLY,
    @SerialName("UNKNOWN") UNKNOWN
}

/**
 * Trust signal attached to every server-returned place (Phase 2 contract).
 * Today the server only emits [VERIFIED]; the other values are declared so the
 * client is ready when the no-hallucination policy softens.
 */
@Serializable
@Keep
enum class PlaceConfidence {
    @SerialName("VERIFIED") VERIFIED,
    @SerialName("AI_SUGGESTED") AI_SUGGESTED,
    @SerialName("FALLBACK") FALLBACK
}

/**
 * Popular place categories for quick search chips.
 */
@Serializable
@Keep
enum class PlaceCategory(
    val nameRes: Int,
    val googlePlaceType: String,
    val icon: String,
    val homeIconRes: Int
) {
    @SerialName("RECOMMENDED") RECOMMENDED(R.string.home_category_recommended, "recommended_highlights", "✨", R.drawable.ic_suggestions),
    @SerialName("HOTEL") HOTEL(R.string.home_category_hotels, "hotel", "🏨", R.drawable.ic_hotels),
    @SerialName("CAMPING") CAMPING(R.string.category_camping, "campground", "⛺", R.drawable.ic_category_camping),
    @SerialName("GAS_STATION") GAS_STATION(R.string.category_gas_station, "gas_station", "⛽", R.drawable.ic_gas_station),
    @SerialName("AUTO_SERVICE") AUTO_SERVICE(R.string.category_auto_service, "car_repair", "🔧", R.drawable.ic_category_car_repair),
    @SerialName("PHARMACY") PHARMACY(R.string.category_pharmacy, "pharmacy", "💊", R.drawable.ic_pharmacy),
    @SerialName("ATM") ATM(R.string.category_atm, "atm", "🏧", R.drawable.ic_atm),
    @SerialName("BANK") BANK(R.string.category_bank, "bank", "🏦", R.drawable.ic_bank),
    @SerialName("HOSPITAL") HOSPITAL(R.string.category_hospital, "hospital", "🏥", R.drawable.ic_hospital),
    @SerialName("MARKET") MARKET(R.string.category_market, "supermarket", "🛒", R.drawable.ic_shopping),
    @SerialName("PARKING") PARKING(R.string.category_parking, "parking", "🅿️", R.drawable.ic_car_park),
    @SerialName("RESTROOM") RESTROOM(R.string.category_restroom, "public_bathroom", "🚻", R.drawable.ic_category_toilet),
    @SerialName("MUSEUM") MUSEUM(R.string.category_museum, "museum", "🏛️", R.drawable.ic_museum),
    @SerialName("ART_GALLERY") ART_GALLERY(R.string.category_art_gallery, "art_gallery", "🖼️", R.drawable.ic_art_gallery),
    @SerialName("LIBRARY") LIBRARY(R.string.category_library, "library", "📚", R.drawable.ic_museum),
    @SerialName("BOOK_STORE") BOOK_STORE(R.string.category_book_store, "book_store", "📖", R.drawable.ic_book_store),
    @SerialName("RELIGIOUS_PLACES") RELIGIOUS_PLACES(R.string.category_religious_places, "place_of_worship", "🛐", R.drawable.ic_religion),
    @SerialName("RESTAURANT") RESTAURANT(R.string.home_category_restaurants, "restaurant", "🍽️", R.drawable.ic_restourants),
    @SerialName("SHOPPING") SHOPPING(R.string.category_shopping, "shopping_mall", "🛍️", R.drawable.ic_mall),
    @SerialName("BEAUTY_HAIR") BEAUTY_HAIR(R.string.category_beauty_hair, "beauty_salon", "✂️", R.drawable.ic_hairdresser),
    @SerialName("SPA") SPA(R.string.category_spa, "spa", "💆", R.drawable.ic_spa),
    @SerialName("COFFEE") COFFEE(R.string.home_category_coffee, "cafe", "☕", R.drawable.ic_coffee),
    @SerialName("BAKERY") BAKERY(R.string.category_bakery, "bakery", "🥐", R.drawable.ic_bakery),
    @SerialName("ATTRACTION") ATTRACTION(R.string.home_category_attractions, "tourist_attraction", "🎡", R.drawable.ic_attraction),
    @SerialName("BEACH") BEACH(R.string.category_beach, "beach", "🏖️", R.drawable.ic_beach),
    @SerialName("PARK") PARK(R.string.home_category_parks, "park", "🌳", R.drawable.ic_parks),
    @SerialName("DOG_PARK") DOG_PARK(R.string.category_dog_park, "dog_park", "🐕", R.drawable.ic_dog_park),
    @SerialName("NIGHTLIFE") NIGHTLIFE(R.string.category_nightlife, "bar", "💃", R.drawable.ic_night_club),
    @SerialName("CINEMA") CINEMA(R.string.category_cinema, "movie_theater", "🎬", R.drawable.ic_cinema),
    @SerialName("GYM") GYM(R.string.category_gym, "gym", "🏋️", R.drawable.ic_gym);

    val displayName: String get() = "" // Temporary to avoid breaking too much at once, but better to remove later

    val isFreeCategory: Boolean get() = this in FREE_CATEGORIES

    companion object {
        val FREE_CATEGORIES = setOf(
            RECOMMENDED,
            HOTEL,
            CAMPING,
            GAS_STATION,
            AUTO_SERVICE,
            PHARMACY,
            ATM,
            BANK,
            HOSPITAL,
            MARKET,
            PARKING,
            RESTROOM
        )

        /**
         * Resolves a Serper / Google Places category label (e.g.
         * "Coffee shop", "Italian restaurant", "Hotel") to the best
         * matching [PlaceCategory]. Three-pass:
         *
         *   1. Exact slug match against [googlePlaceType] (legacy
         *      callers passing canonical Google slugs).
         *   2. Substring of the canonical slug appears inside the
         *      label (e.g. "Italian restaurant" → contains "restaurant").
         *   3. Common keyword overrides for Serper-isms whose stems
         *      don't share a root with the canonical slug (e.g.
         *      "coffee" → CAFE, "bar" → NIGHTLIFE, "kebab" → RESTAURANT).
         *
         * Returns [RECOMMENDED] when nothing matches so the caller
         * always has a non-null category to bucket against.
         */
        fun fromLabel(label: String?): PlaceCategory {
            if (label.isNullOrBlank()) return RECOMMENDED
            val lower = label.lowercase()

            entries.firstOrNull { it.googlePlaceType.equals(lower, ignoreCase = true) }
                ?.let { return it }
            entries.firstOrNull { lower.contains(it.googlePlaceType.replace('_', ' ')) }
                ?.let { return it }
            KEYWORD_OVERRIDES_SORTED.firstOrNull { (kw, _) -> lower.contains(kw) }?.second
                ?.let { return it }
            return RECOMMENDED
        }

        private val KEYWORD_OVERRIDES_SORTED: List<Pair<String, PlaceCategory>> by lazy {
            KEYWORD_OVERRIDES.sortedByDescending { it.first.length }
        }

        /**
         * Same list mirrored on the server in
         * `PlaceCategoryResolver.KEYWORD_OVERRIDES`. Whenever this
         * list changes, update both files — Mert's explicit rule.
         */
        private val KEYWORD_OVERRIDES: List<Pair<String, PlaceCategory>> = listOf(
            // English / international
            "coffee" to COFFEE,
            "café" to COFFEE,
            "cafe" to COFFEE,
            "bakery" to BAKERY,
            "patisserie" to BAKERY,
            "restaurant" to RESTAURANT,
            "kebab" to RESTAURANT,
            "pizza" to RESTAURANT,
            "burger" to RESTAURANT,
            "sushi" to RESTAURANT,
            "bistro" to RESTAURANT,
            "hotel" to HOTEL,
            "hostel" to HOTEL,
            "resort" to HOTEL,
            "museum" to MUSEUM,
            "gallery" to ART_GALLERY,
            "library" to LIBRARY,
            "book" to BOOK_STORE,
            "mosque" to RELIGIOUS_PLACES,
            "church" to RELIGIOUS_PLACES,
            "temple" to RELIGIOUS_PLACES,
            "synagogue" to RELIGIOUS_PLACES,
            "worship" to RELIGIOUS_PLACES,
            "park" to PARK,
            "beach" to BEACH,
            "bar" to NIGHTLIFE,
            "pub" to NIGHTLIFE,
            "club" to NIGHTLIFE,
            "cinema" to CINEMA,
            "theater" to CINEMA,
            "theatre" to CINEMA,
            "movie" to CINEMA,
            "gym" to GYM,
            "fitness" to GYM,
            "spa" to SPA,
            "hammam" to SPA,
            "salon" to BEAUTY_HAIR,
            "barber" to BEAUTY_HAIR,
            "hair" to BEAUTY_HAIR,
            "shopping" to SHOPPING,
            "mall" to SHOPPING,
            "store" to SHOPPING,
            "market" to MARKET,
            "supermarket" to MARKET,
            "grocery" to MARKET,
            "pharmacy" to PHARMACY,
            "atm" to ATM,
            "bank" to BANK,
            "hospital" to HOSPITAL,
            "clinic" to HOSPITAL,
            "gas" to GAS_STATION,
            "fuel" to GAS_STATION,
            "parking" to PARKING,
            "garage" to AUTO_SERVICE,
            "repair" to AUTO_SERVICE,
            "camp" to CAMPING,
            "attraction" to ATTRACTION,
            "tourist" to ATTRACTION,
            "castle" to ATTRACTION,
            "fortress" to ATTRACTION,
            "ruins" to ATTRACTION,
            "archaeological" to ATTRACTION,
            "ancient" to ATTRACTION,
            "monument" to ATTRACTION,
            "waterfall" to ATTRACTION,
            "marina" to ATTRACTION,
            "harbor" to ATTRACTION,
            "harbour" to ATTRACTION,
            "viewpoint" to ATTRACTION,
            "island" to ATTRACTION,
            // Turkish — Serper returns localized type labels for TR
            // queries (e.g. "Kafe", "Restoran").
            "kafe" to COFFEE,
            "kahve" to COFFEE,
            "kahveci" to COFFEE,
            "kahvehane" to COFFEE,
            "fırın" to BAKERY,
            "pastane" to BAKERY,
            "tatlıcı" to BAKERY,
            "restoran" to RESTAURANT,
            "lokanta" to RESTAURANT,
            "köfteci" to RESTAURANT,
            "pideci" to RESTAURANT,
            "döner" to RESTAURANT,
            "kebapçı" to RESTAURANT,
            "balıkçı" to RESTAURANT,
            "otel" to HOTEL,
            "pansiyon" to HOTEL,
            "müze" to MUSEUM,
            "sergi" to ART_GALLERY,
            "galeri" to ART_GALLERY,
            "kütüphane" to LIBRARY,
            "kitap" to BOOK_STORE,
            "kitabevi" to BOOK_STORE,
            "cami" to RELIGIOUS_PLACES,
            "mescit" to RELIGIOUS_PLACES,
            "kilise" to RELIGIOUS_PLACES,
            "sinagog" to RELIGIOUS_PLACES,
            "ibadet" to RELIGIOUS_PLACES,
            "plaj" to BEACH,
            "sahil" to BEACH,
            "bahçe" to PARK,
            "meydan" to PARK,
            "meyhane" to NIGHTLIFE,
            "gece kulübü" to NIGHTLIFE,
            "kulüp" to NIGHTLIFE,
            "sinema" to CINEMA,
            "tiyatro" to CINEMA,
            "spor salonu" to GYM,
            "pilates" to GYM,
            "yoga" to GYM,
            "crossfit" to GYM,
            "spor" to GYM,
            "kuaför" to BEAUTY_HAIR,
            "berber" to BEAUTY_HAIR,
            "güzellik salonu" to BEAUTY_HAIR,
            "alışveriş" to SHOPPING,
            "avm" to SHOPPING,
            "mağaza" to SHOPPING,
            "süpermarket" to MARKET,
            "manav" to MARKET,
            "bakkal" to MARKET,
            "eczane" to PHARMACY,
            "banka" to BANK,
            "hastane" to HOSPITAL,
            "poliklinik" to HOSPITAL,
            "sağlık" to HOSPITAL,
            "benzin" to GAS_STATION,
            "yakıt" to GAS_STATION,
            "akaryakıt" to GAS_STATION,
            "otopark" to PARKING,
            "oto tamir" to AUTO_SERVICE,
            "oto servis" to AUTO_SERVICE,
            "lastik" to AUTO_SERVICE,
            "kamping" to CAMPING,
            "turistik" to ATTRACTION,
            "tarihi" to ATTRACTION,
            "kale" to ATTRACTION,
            "hisar" to ATTRACTION,
            "ören" to ATTRACTION,
            "antik" to ATTRACTION,
            "harabe" to ATTRACTION,
            "şelale" to ATTRACTION,
            "yat limanı" to ATTRACTION,
            "anıt" to ATTRACTION,
            "manzara" to ATTRACTION,
            "seyir" to ATTRACTION,
            "adası" to ATTRACTION,
        )
    }
}

/**
 * Search filter options.
 */
@Serializable
@Keep
data class SearchFilters(
    @SerialName("openNow") val openNow: Boolean = false,
    @SerialName("topRated") val topRated: Boolean = false,
    @SerialName("maxDistanceKm") val maxDistanceKm: Double? = null,
    @SerialName("minRating") val minRating: Double? = null
)

/**
 * Sort options for search results.
 */
// ==================== Tripadvisor Models ====================

@Serializable
@Keep
data class TripadvisorReviewHighlight(
    @SerialName("category") val category: String,
    @SerialName("score") val score: Double? = null,
    @SerialName("summary") val summary: String? = null,
    @SerialName("quotes") val quotes: List<String> = emptyList()
)

@Serializable
@Keep
data class TripadvisorReview(
    @SerialName("title") val title: String? = null,
    @SerialName("snippet") val snippet: String? = null,
    @SerialName("rating") val rating: Int? = null,
    @SerialName("date") val date: String? = null,
    @SerialName("author") val author: String? = null
)

@Serializable
@Keep
data class TripadvisorNearbyItem(
    @SerialName("title") val title: String,
    @SerialName("placeId") val placeId: String? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("reviewsCount") val reviewsCount: Int? = null,
    @SerialName("distance") val distance: String? = null,
    @SerialName("thumbnail") val thumbnail: String? = null
)

@Serializable
@Keep
enum class SortOption {
    @SerialName("DISTANCE") DISTANCE,
    @SerialName("RATING") RATING,
    @SerialName("RELEVANCE") RELEVANCE
}
