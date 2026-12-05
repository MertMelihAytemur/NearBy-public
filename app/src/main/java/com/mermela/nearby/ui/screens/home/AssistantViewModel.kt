package com.mermela.nearby.ui.screens.home

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.R
import com.mermela.nearby.data.AssistantChatRequest
import com.mermela.nearby.data.AssistantLocationCache
import com.mermela.nearby.data.AssistantRepository
import com.mermela.nearby.data.AssistantSearchHistoryCache
import com.mermela.nearby.data.ClientEvent
import com.mermela.nearby.data.ClientWorldState
import com.mermela.nearby.data.collections.AssistantCollectionsRepository
import com.mermela.nearby.data.trips.TripIntentCancelRequest
import com.mermela.nearby.data.trips.TripIntentSubmitRequest
import com.mermela.nearby.domain.AssistantTurnUpdate
import com.mermela.nearby.domain.ChatMessage
import com.mermela.nearby.domain.ConversationState
import com.mermela.nearby.domain.MarkerState
import com.mermela.nearby.domain.QuickActionItem
import com.mermela.nearby.domain.SHIMMER_PLACEHOLDER_COUNT
import com.mermela.nearby.domain.TRIP_PLAN_SKELETON
import com.mermela.nearby.domain.applyTurnUpdate
import com.mermela.nearby.domain.buildTripIntentSkeletonJson
import com.mermela.nearby.core.notifications.AssistantNotificationStore
import com.mermela.nearby.ui.screens.home.AssistantViewModel.Companion.DEFAULT_RECENTER_ZOOM
import com.mermela.nearby.ui.screens.home.AssistantViewModel.Companion.FAKE_TYPING_MS
import com.mermela.nearby.ui.screens.home.AssistantViewModel.Companion.LOAD_MORE_MARKERS_EVENT
import com.mermela.nearby.ui.screens.home.AssistantViewModel.Companion.SEARCH_PICK_ZOOM
import com.mermela.nearby.core.language.LanguagePreferences
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.domain.model.City
import com.mermela.nearby.domain.model.Country
import com.mermela.nearby.domain.model.LatLng
import com.mermela.nearby.domain.repository.AuthRepository
import com.mermela.nearby.domain.repository.AutocompletePrediction
import com.mermela.nearby.domain.repository.LocationDataRepository
import com.mermela.nearby.domain.repository.LocationRepository
import com.mermela.nearby.domain.repository.PlacesRepository
import com.mermela.nearby.ui.components.topbar.DEFAULT_ASSISTANT_CHIPS
import com.mermela.nearby.ui.components.topbar.RecentCategoryStore
import com.mermela.nearby.ui.components.topbar.V2Chip
import com.mermela.nearby.ui.components.topbar.chipsFromCategoryNames
import com.mermela.nearby.ui.screens.favorites.CollectionPlace
import com.mermela.nearby.ui.screens.favorites.CollectionType
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import com.mermela.nearby.data.discoveries.AssistantDiscoveryRepository
import com.mermela.nearby.data.discoveries.CreateDiscoveryRequestDto
import com.mermela.nearby.data.discoveries.DiscoveryItemDto
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID
import javax.inject.Inject
import kotlin.collections.map

/**
 * Single ViewModel for the assistant surface. Owns the running
 * [ConversationState] and forwards user input through [AssistantRepository].
 *
 * One in-flight turn at a time — calling [sendMessage] while a previous
 * turn is still streaming cancels the previous flow. (Matches the server's
 * per-conversation rate limit and prevents events from two turns
 * interleaving in the same state.)
 */
@HiltViewModel
class AssistantViewModel @Inject constructor(
    private val repository: AssistantRepository,
    private val locationRepository: LocationRepository,
    private val locationCache: AssistantLocationCache,
    private val collectionsRepository: AssistantCollectionsRepository,
    private val discoveryRepository: AssistantDiscoveryRepository,
    private val notificationStore: AssistantNotificationStore,
    private val placesRepository: PlacesRepository,
    private val searchHistoryCache: AssistantSearchHistoryCache,
    private val locationDataRepository: LocationDataRepository,
    private val nearbyApiService: NearbyApiService,
    authRepository: AuthRepository,
    private val guestWall: com.mermela.nearby.core.auth.GuestWallEvents,
    @ApplicationContext private val appContext: Context,
    private val recentCategoryStore: RecentCategoryStore,
    private val onboardingProfileSync: com.mermela.nearby.core.onboarding.OnboardingProfileSync,
    private val entitlementRepository: com.mermela.nearby.data.subscription.EntitlementRepository,
    private val paywallTrigger: com.mermela.nearby.data.subscription.PaywallTrigger,
) : ViewModel() {

    val entitlements: StateFlow<com.mermela.nearby.data.subscription.EntitlementRepository.State> =
        entitlementRepository.state

    fun onChatUpgradeTap() {
        paywallTrigger.trigger(com.mermela.nearby.data.subscription.PaywallTrigger.Reason.USAGE_LIMIT_EXCEEDED)
    }

    val recentCategoryLabels: StateFlow<List<Int>> = recentCategoryStore.recent

    fun recordCategoryTap(labelRes: Int) {
        recentCategoryStore.recordTap(labelRes)
    }

    /**
     * Re-exposed from the @Singleton [AssistantNotificationStore] so
     * UI bound to this VM (ChatSheet → AssistantSheetHeader) can read
     * the unread bit without reaching for the store directly. The store
     * still survives the VM's death; this is just a convenience facet
     * for the chat surface.
     */
    val unread: StateFlow<Boolean> = notificationStore.unread

    /** Pendulum that the surface listens to so the banner tap can expand the sheet. */
    val pendingExpand: SharedFlow<Unit> = notificationStore.pendingExpand

    private val dayPlanSaveJson = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow(ConversationState())
    val state: StateFlow<ConversationState> = _state.asStateFlow()

    // Seeded synchronously from disk so the very first composition of
    // the assistant surface paints the map at the user's last-known
    // region — no Istanbul flash while the device location resolves.
    private val _userLocation = MutableStateFlow<LatLng?>(locationCache.read())
    val userLocation: StateFlow<LatLng?> = _userLocation.asStateFlow()

    // Same trick for the reverse-geocoded city — used by the top
    // toolbar's location pill. The cache write is fire-and-forget
    // inside refreshUserLocation, so this updates after the GPS fix.
    private val _cityName = MutableStateFlow<String?>(locationCache.readCity())
    val cityName: StateFlow<String?> = _cityName.asStateFlow()

    // One-shot events for the surface to animate the map camera. Used by
    // [updateUserLocation] so the MapPicker flow can pan/zoom to the new
    // pick even when the camera is already away from Istanbul (the
    // surface's seed-from-cache LaunchedEffect only fires once on first
    // composition). extraBufferCapacity = 1 + DROP_OLDEST so a stale
    // emit doesn't block; the latest pick always wins.
    /**
     * (LatLng, zoom) carried on the recenter bus so the surface can
     * animate the camera with the right framing per source:
     *   - generic location refresh / MapPicker handoff → city-level
     *     ([DEFAULT_RECENTER_ZOOM]) — fits "I moved across town".
     *   - search-bar suggestion tap → street-level ([SEARCH_PICK_ZOOM])
     *     — the user picked a specific place, they want to see it.
     */
    data class RecenterRequest(val latLng: LatLng, val zoom: Float)

    private val _recenterEvents = MutableSharedFlow<RecenterRequest>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val recenterEvents: SharedFlow<RecenterRequest> = _recenterEvents.asSharedFlow()

    /**
     * One-shot "scroll the chat list to the bottom" signal. Fires from
     * [requestMoreMarkers] so the freshly-appended shimmer group is
     * visible instantly even if the user had scrolled up to reread
     * older messages. ChatSheet collects and bumps its scrollTrigger.
     */
    private val _scrollToBottomEvents = MutableSharedFlow<Unit>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val scrollToBottomEvents: SharedFlow<Unit> = _scrollToBottomEvents.asSharedFlow()

    // Pan-to-marker events for marker taps. Separate from recenterEvents
    // because we explicitly want to preserve the current zoom — the
    // user already framed the area, we just nudge the camera over to
    // the picked marker. AssistantSurface collects this and runs a
    // newLatLng (no zoom) camera animation.
    private val _markerPanEvents = MutableSharedFlow<LatLng>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val markerPanEvents: SharedFlow<LatLng> = _markerPanEvents.asSharedFlow()

    private var inFlightTurn: Job? = null
    private var greetingShown = false

    // Marker info card state — non-null means the bottom card is up
    // for that marker. Pairs with [selectedMarkerSaved] (the bookmark
    // toggle on the card) so optimistic UI flips show up immediately.
    private val _selectedMarker = MutableStateFlow<MarkerState?>(null)
    val selectedMarker: StateFlow<MarkerState?> = _selectedMarker.asStateFlow()

    private val _selectedMarkerSaved = MutableStateFlow(false)
    val selectedMarkerSaved: StateFlow<Boolean> = _selectedMarkerSaved.asStateFlow()

    // In-memory mirror of the user's SAVED collection — populated once
    // on init so marker taps can show the correct bookmark state
    // without a per-tap GET. Exposed as a StateFlow so the chat
    // carousel can color its bookmark icons reactively. Toggle paths
    // optimistically mutate the value before the network round-trip
    // and revert on failure.
    private val _savedPlaceIds = MutableStateFlow<Set<String>>(emptySet())
    val savedPlaceIds: StateFlow<Set<String>> = _savedPlaceIds.asStateFlow()

    /**
     * Server-personalised quick-action chips. Defaults to the full static
     * catalogue so first-frame UI doesn't show empty chrome; replaced with
     * the server's ordered list on the first successful /v2/assistant/chips
     * fetch, refreshed after every turn_completed.
     */
    private val _assistantChips = MutableStateFlow(
        DEFAULT_ASSISTANT_CHIPS
    )
    val assistantChips: StateFlow<List<V2Chip>> =
        _assistantChips.asStateFlow()

    /**
     * Welcome-screen starter keys from the server (/v2/assistant/chips
     * `starters`). The client maps each key to a localized label + prompt +
     * icon; AssistantWelcome falls back to its built-in default order when
     * this is empty (offline / first frame).
     */
    private val _welcomeStarterKeys = MutableStateFlow<List<String>>(emptyList())
    val welcomeStarterKeys: StateFlow<List<String>> = _welcomeStarterKeys.asStateFlow()

    /**
     * Context-aware quick actions shown above the chat input. Seeded from
     * the top-4 of [assistantChips] (history-personalised category buckets)
     * and then overwritten on every server `suggest_followups` emission
     * (cardType=quick_actions) — the assistant produces 2-4 items relevant
     * to the last reply. Each item: label (1-3 word card text), prompt
     * (full message sent on tap), optional icon name.
     */
    private val _quickActions =
        MutableStateFlow<List<QuickActionItem>>(emptyList())
    val quickActions: StateFlow<List<QuickActionItem>> =
        _quickActions.asStateFlow()

    // Search bar state — drives the autocomplete dropdown shown under
    // the top toolbar. Lives here rather than in a separate search VM
    // because the suggestion-tap flow needs to feed marker + recenter
    // + chat-turn through this same VM.
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchSuggestions = MutableStateFlow<List<AutocompletePrediction>>(emptyList())
    val searchSuggestions: StateFlow<List<AutocompletePrediction>> =
        _searchSuggestions.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    // Persisted recent picks — surfaced as the dropdown content when
    // the search bar is focused with an empty query. Seeded
    // synchronously from SharedPreferences so the first focus event
    // already has history to show.
    private val _searchHistory = MutableStateFlow(searchHistoryCache.read())
    val searchHistory: StateFlow<List<AutocompletePrediction>> = _searchHistory.asStateFlow()

    private var searchJob: Job? = null

    // ── Location selector bottom sheet state ──────────────────────
    // Sheet is opened by the top-bar location pill. Three paths to
    // pick a location: device GPS, map picker, or country → city
    // dropdown. Countries are prefetched at VM init so the sheet
    // renders with data instantly on the first tap.
    private val _showLocationSheet = MutableStateFlow(false)
    val showLocationSheet: StateFlow<Boolean> = _showLocationSheet.asStateFlow()

    private val _availableCountries = MutableStateFlow<List<Country>>(emptyList())
    val availableCountries: StateFlow<List<Country>> = _availableCountries.asStateFlow()

    private val _selectedCountry = MutableStateFlow<Country?>(null)
    val selectedCountry: StateFlow<Country?> = _selectedCountry.asStateFlow()

    private val _availableCities = MutableStateFlow<List<City>>(emptyList())
    val availableCities: StateFlow<List<City>> = _availableCities.asStateFlow()

    private val _selectedCity = MutableStateFlow<City?>(null)
    val selectedCity: StateFlow<City?> = _selectedCity.asStateFlow()

    private val _isLoadingCities = MutableStateFlow(false)
    val isLoadingCities: StateFlow<Boolean> = _isLoadingCities.asStateFlow()

    init {
        // (Greeting dispatch deferred — see triggerSessionStartGreetingIfNeeded.)
        // We used to fire `session_start` from init, which raced the sheet
        // auto-open: server greeting could land before the sheet finished
        // animating, leaving the chime and the text-reveal out of sync.
        // Now the surface drives the timing — once the sheet is open it
        // calls into the VM and we run a deterministic "fake typing →
        // dispatch → text → chime" sequence (Mert 2026-05-18).

        // Warm the SAVED-id mirror so marker info cards show the right
        // bookmark state from the first tap. Fire-and-forget — empty
        // set on failure just means the user sees an unsaved bookmark
        // for an actually-saved place until they re-toggle, which is
        // an acceptable fallback for v1.
        viewModelScope.launch {
            collectionsRepository.loadList(CollectionType.SAVED, limit = 200, offset = 0)
                .onSuccess { page -> _savedPlaceIds.value = page.items.map { it.placeId }.toSet() }
        }

        viewModelScope.launch {
            onboardingProfileSync.flushIfPending()
        }

        refreshAssistantChips()

        // Auto-message rule: the assistant ONLY speaks when the resolved
        // district (semt) changes. Small moves (FAB taps, drift within the
        // same neighbourhood) are silent on the chat side. The server
        // still receives every fresh coordinate via the worldState of the
        // next user message, so it stays in sync without nudging the bot.
        // [[feedback]] Mert 2026-05-30.
        //
        // _cityName is the reverse-geocoded district (falls back to city);
        // it's the right granularity for "user moved somewhere new". Seed
        // lastDispatchedCity from the cached initial value so a cold start
        // with the same name doesn't fire.
        viewModelScope.launch {
            var lastDispatchedCity = _cityName.value
            var firstResolution = true
            _cityName
                .filterNotNull()
                .distinctUntilChanged()
                .collect { city ->
                    if (city == lastDispatchedCity) return@collect
                    lastDispatchedCity = city
                    // A location pick during an active turn updates the focal
                    // location SILENTLY — don't cancel the in-flight answer or
                    // fire an auto-turn; the user's next message carries the new
                    // worldState. (Fixes: picking Bilecik mid-stream then asking
                    // "nearby cafes" must search Bilecik, not the old spot.)
                    if (_state.value.isStreaming) return@collect
                    // District change → previous spot's markers are not
                    // relevant to the new context. Wipe (chat history
                    // preserves the MarkerGroup messages for scrollback).
                    _state.update { it.copy(markers = emptyList()) }
                    // Cold-start city resolution must NOT auto-greet — the welcome screen is the entry point now.
                    if (firstResolution) {
                        firstResolution = false
                        return@collect
                    }
                    val current = _userLocation.value ?: return@collect
                    dispatchClientEvent(
                        ClientEvent(
                            type = "place_selected",
                            placeId = null,
                            name = city,
                            secondaryText = null,
                            latitude = current.latitude,
                            longitude = current.longitude,
                        ),
                    )
                }
        }

        // Cross-surface client-event bus. Other screens (PlaceDetails,
        // search bar, etc.) call notificationStore.fireClientEvent(…)
        // without knowing about chat state; we collect here and turn
        // each event into a chat-less turn so the assistant can react.
        viewModelScope.launch {
            notificationStore.clientEvents.collect { event ->
                if (_state.value.isStreaming && event.type !in ALWAYS_DISPATCH_EVENT_TYPES) {
                    return@collect
                }
                dispatchClientEvent(event)
            }
        }

        // Settings "Asistan geçmişimi temizle" → wipe the in-memory
        // chat state so the Assistant surface looks like first-open.
        viewModelScope.launch {
            notificationStore.historyResetEvents.collect {
                resetForFreshUser()
            }
        }

        // Warm the country list so the LocationSelectorSheet opens
        // with data on the very first tap. Fire-and-forget — the
        // sheet's openLocationSelector also falls back to a fresh
        // fetch if this hasn't completed yet.
        viewModelScope.launch { locationDataRepository.prefetchCountries() }
    }

    /**
     * Pulls a fresh device location and persists it to the cache so
     * the next app launch can paint the map at the user's region
     * instantly. Called by the surface once the permission gate opens.
     * Two-phase:
     *
     *   1. `getLastKnownLocation()` — instant, may be stale.
     *      Surfaces immediately so a permission grant doesn't leave
     *      the user staring at the old cached location longer than
     *      necessary.
     *   2. `getCurrentLocation()` — slower fresh GPS fix. Overwrites
     *      whatever phase 1 emitted.
     *
     * Failures at either step are swallowed; the assistant can still
     * ask "where are you?" via its get_world_state tool, and the
     * cached location (or Istanbul fallback) keeps the map usable.
     * City label is reverse-geocoded in a fire-and-forget side flow
     * so it can land in the cache for the next launch's greeting.
     */
    fun refreshUserLocation(
        recenterAfter: Boolean = false,
        recenterZoom: Float = DEFAULT_RECENTER_ZOOM,
        force: Boolean = false,
    ) {
        // Skip when the user has an explicit manual pick (search bar /
        // location sheet). The LaunchedEffect on permission grant fires
        // on every composition (i.e. every app launch) and would
        // otherwise overwrite the manual pick with the device's GPS.
        // `force = true` (location FAB tap, "use current location" tile)
        // bypasses the guard and clears the flag for next time.
        if (!force && locationCache.isManualPick()) return
        if (force) locationCache.clearManualPick()

        viewModelScope.launch {
            locationRepository.getLastKnownLocation()
                .onSuccess { latLng ->
                    if (latLng != null) {
                        _userLocation.value = latLng
                        if (recenterAfter) {
                            _recenterEvents.tryEmit(RecenterRequest(latLng, recenterZoom))
                        }
                    }
                }
            locationRepository.getCurrentLocation()
                .onSuccess { latLng ->
                    _userLocation.value = latLng
                    locationCache.write(latLng)
                    if (recenterAfter) {
                        _recenterEvents.tryEmit(RecenterRequest(latLng, recenterZoom))
                    }
                    launch {
                        runCatching {
                            locationRepository.getDetailedAddress(latLng).getOrNull()
                                ?.let { it.district ?: it.city }
                        }.getOrNull()?.let { city ->
                            _cityName.value = city
                            locationCache.write(latLng, city = city)
                        }
                    }
                }
        }
    }

    /**
     * Appends the user's message immediately for optimistic render, then
     * opens the SSE turn. If [worldState] is null we auto-fill it from
     * the latest known user location so the server always has lat/lng
     * to ground a query — critical for nearby-search calls. Callers
     * that want to override viewport hints can still pass an explicit
     * [ClientWorldState].
     */
    fun submitTripIntent(request: TripIntentSubmitRequest) {
        if (_state.value.isStreaming) return
        val skeletonJson = buildTripIntentSkeletonJson(request)
        _state.update {
            it.copy(
                messages = it.messages + ChatMessage.Card(
                    id = "skeleton-${UUID.randomUUID()}",
                    cardType = TRIP_PLAN_SKELETON,
                    rawJson = skeletonJson,
                ),
                isStreaming = true,
            )
        }
        val effectiveRequest = request.copy(
            conversationId = request.conversationId ?: _state.value.conversationId,
        )
        inFlightTurn?.cancel()
        inFlightTurn = viewModelScope.launch {
            val chimedBlocks = mutableSetOf<String>()
            repository.submitTripIntent(effectiveRequest).collect { update ->
                _state.update { current -> current.applyTurnUpdate(update) }
                handleTextStreamingEvent(update, chimedBlocks, fireBanner = true)
                applyQuickActionsUpdate(update)
                if (update is AssistantTurnUpdate.TurnFinished) refreshAssistantChips()
            }
        }
    }

    fun cancelTripIntent(conversationId: String?) {
        // Local fallback first — show the cancel ack immediately so the
        // user sees an answer even if the network call fails or returns
        // an empty payload.
        val fallback = appContext.getString(R.string.trip_wizard_cancel_ack)
        appendAssistantCancelText(fallback)
        viewModelScope.launch {
            val req = TripIntentCancelRequest(
                conversationId = conversationId ?: _state.value.conversationId,
            )
            repository.cancelTripIntent(req)
                .onSuccess { resp ->
                    val text = resp.assistantText.orEmpty()
                    if (text.isNotBlank() && text != fallback) {
                        replaceLastCancelText(fallback, text)
                    }
                }
                .onFailure { err ->
                    // Fallback already on screen; just log so we can tell
                    // whether the server even saw the request.
                    Log.w("AssistantVM", "cancelTripIntent failed: ${err.message}")
                }
        }
    }

    private fun appendAssistantCancelText(text: String) {
        _state.update {
            it.copy(
                messages = it.messages + ChatMessage.AssistantText(
                    id = UUID.randomUUID().toString(),
                    text = text,
                    streaming = false,
                ),
            )
        }
    }

    private fun replaceLastCancelText(oldText: String, newText: String) {
        _state.update { st ->
            val idx =
                st.messages.indexOfLast { it is ChatMessage.AssistantText && it.text == oldText }
            if (idx < 0) st
            else {
                val updated = (st.messages[idx] as ChatMessage.AssistantText).copy(text = newText)
                st.copy(messages = st.messages.toMutableList().also { it[idx] = updated })
            }
        }
    }

    fun sendMessage(text: String, worldState: ClientWorldState? = null) {
        if (_state.value.isStreaming) return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        // isStreaming flips true the instant we append the user bubble —
        // before any server event arrives — so the typing indicator
        // shows during the round-trip latency before TurnStarted lands.
        // TurnFinished / Failed flip it back to false in the reducer.
        _state.update {
            it.copy(
                messages = it.messages + ChatMessage.User(
                    id = UUID.randomUUID().toString(),
                    text = trimmed,
                    timestamp = System.currentTimeMillis(),
                ),
                isStreaming = true,
            )
        }

        val effectiveWorldState = worldState ?: _userLocation.value?.let { loc ->
            ClientWorldState(
                latitude = loc.latitude,
                longitude = loc.longitude,
                clientTimestamp = Instant.now().toString(),
                cityName = _cityName.value,
            )
        }

        inFlightTurn?.cancel()
        inFlightTurn = viewModelScope.launch {
            val request = AssistantChatRequest(
                conversationId = _state.value.conversationId,
                userMessage = trimmed,
                worldState = effectiveWorldState,
                language = LanguagePreferences.getAppLanguage(appContext),
            )
            val chimedBlocks = mutableSetOf<String>()
            repository.sendMessage(request).collect { update ->
                _state.update { current -> current.applyTurnUpdate(update) }
                handleTextStreamingEvent(update, chimedBlocks, fireBanner = true)
                applyQuickActionsUpdate(update)
                if (update is AssistantTurnUpdate.TurnFinished) refreshAssistantChips()
            }
            entitlementRepository.refresh()
        }
    }

    private fun applyQuickActionsUpdate(update: AssistantTurnUpdate) {
        if (update is AssistantTurnUpdate.QuickActionsArrived && update.items.isNotEmpty()) {
            _quickActions.value = update.items
        }
    }

    /**
     * Sequenced cold-start greeting:
     *   1. Caller waits until the sheet is visibly open (auto-open snap
     *      or manual). That guarantees step 1 of Mert's spec — "önce
     *      sheet açılmalı".
     *   2. We flip isStreaming = true immediately so the TypingIndicator
     *      becomes visible on an empty message list — "fake typing".
     *   3. Hold for [FAKE_TYPING_MS] so the typing animation is visible
     *      regardless of how fast the server responds (cache hits can
     *      come back in <500ms which would otherwise skip the
     *      animation entirely).
     *   4. Dispatch the actual session_start event. Server streams text,
     *      the first delta fires the chime (handleTextStreamingEvent).
     *
     * No-op if the greeting already fired (one per VM lifetime, i.e.
     * one per cold start) or if the conversation already has messages
     * (process resurrection scenario).
     */
    fun triggerSessionStartGreetingIfNeeded() {
        if (greetingShown || _state.value.messages.isNotEmpty()) return
        greetingShown = true
        viewModelScope.launch {
            // Wait for the device location (with timeout) so the
            // greeting's worldState carries the user's spot. Same
            // contract as the old init-time dispatch had.
            withTimeoutOrNull(GREETING_LOCATION_WAIT_MS) {
                _userLocation.filterNotNull().first()
            }
            // Step 2 — typing indicator becomes visible.
            _state.update { it.copy(isStreaming = true) }
            // Step 3 — fake typing duration. delay(...) on the main
            // scope so cancellation propagates if the VM clears.
            delay(FAKE_TYPING_MS)
            // Step 4 — real dispatch. dispatchClientEvent re-sets
            // isStreaming = true (idempotent) and then the SSE stream
            // takes over.
            dispatchClientEvent(ClientEvent(type = SESSION_START_EVENT))
        }
    }

    /**
     * Side-effect for streamed assistant text:
     *   - First delta of a block → playChime() (sound coincides with
     *     the message first appearing — Mert: "mesaj gelirken sound
     *     oynamalı"). Skipped when [fireBanner] is false (suppressed
     *     events).
     *   - done = true → notifyNewAssistantMessage(preview) so the
     *     banner + unread bit + history surfaces have the final text.
     *     Banner is route-gated inside [AssistantNotificationStore] so
     *     it doesn't surface when the user is already on the chat.
     */
    private fun handleTextStreamingEvent(
        update: AssistantTurnUpdate,
        chimedBlocks: MutableSet<String>,
        fireBanner: Boolean,
    ) {
        if (update !is AssistantTurnUpdate.TextDelta) return
        if (fireBanner && update.delta.isNotEmpty() && chimedBlocks.add(update.blockId)) {
            notificationStore.playChime()
        }
        if (update.done && fireBanner) {
            val finished = _state.value.messages
                .lastOrNull { it is ChatMessage.AssistantText && it.id == update.blockId }
                    as? ChatMessage.AssistantText
            val preview = finished?.text?.trim()
            if (!preview.isNullOrEmpty()) {
                notificationStore.notifyNewAssistantMessage(preview)
            }
        }
    }

    /**
     * Called when the user picks a different location from the
     * MapPicker. Persists immediately so the next launch lands on
     * the chosen region, fires a reverse-geocode side flow to refresh
     * the city label, and emits a recenter event so the surface can
     * animate the map camera to the new pick (the camera is already
     * away from its Istanbul seed, so we can't rely on the surface's
     * "seed from cache" effect).
     */
    fun updateUserLocation(latLng: LatLng, recenterZoom: Float = DEFAULT_RECENTER_ZOOM) {
        _userLocation.value = latLng
        locationCache.write(latLng, manual = true)
        _recenterEvents.tryEmit(RecenterRequest(latLng, recenterZoom))
        viewModelScope.launch {
            runCatching {
                locationRepository.getDetailedAddress(latLng).getOrNull()
                    ?.let { it.district ?: it.city }
            }.getOrNull()?.let { city ->
                _cityName.value = city
                locationCache.write(latLng, city = city, manual = true)
            }
        }
    }

    /** Dismisses the plan overlay after the user closes it. */
    fun dismissPlanOverlay() {
        _state.update { it.copy(planOverlay = null) }
    }

    /** Toggles the "♡ Kayıtlılar" filter chip in the top bar. */
    fun toggleSavedFilter() {
        _state.update { it.copy(savedFilterEnabled = !it.savedFilterEnabled) }
    }

    /** Clears the last error after the UI has shown it. */
    fun clearError() {
        _state.update { it.copy(lastError = null) }
    }

    /**
     * Settings → "Asistan geçmişimi temizle". Server has already wiped
     * the conversation tables — here we reset every piece of in-memory
     * state so the next sheet open looks like a brand-new install
     * (empty messages, no markers, fresh conversationId on the next
     * turn). Any in-flight SSE stream is cancelled first.
     */
    fun resetForFreshUser() {
        inFlightTurn?.cancel()
        inFlightTurn = null
        _state.value = ConversationState()
    }

    fun saveDayPlan(rawJson: String, onResult: (Boolean) -> Unit) {
        if (guestWall.isGuest()) {
            guestWall.request(com.mermela.nearby.core.auth.GuestWallAction.SAVE_TRIP)
            onResult(false)
            return
        }
        viewModelScope.launch {
            val request = runCatching { dayPlanToDiscovery(rawJson) }.getOrNull()
            if (request == null || request.items.isEmpty()) {
                onResult(false)
                return@launch
            }
            onResult(discoveryRepository.create(request).isSuccess)
        }
    }

    private fun dayPlanToDiscovery(rawJson: String): CreateDiscoveryRequestDto {
        val root = dayPlanSaveJson.parseToJsonElement(rawJson).jsonObject
        val title = root["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "Plan"
        val stops = root["stops"] as? JsonArray ?: JsonArray(emptyList())
        val items = stops.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val name = o["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            DiscoveryItemDto(
                placeId = o["placeId"]?.jsonPrimitive?.contentOrNull,
                name = name,
                blurb = o["note"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                latitude = o["latitude"]?.jsonPrimitive?.doubleOrNull,
                longitude = o["longitude"]?.jsonPrimitive?.doubleOrNull,
                photoUrl = o["photoUrl"]?.jsonPrimitive?.contentOrNull,
                rating = o["rating"]?.jsonPrimitive?.doubleOrNull,
                category = o["placeType"]?.jsonPrimitive?.contentOrNull,
            )
        }
        return CreateDiscoveryRequestDto(title = title, items = items)
    }

    /**
     * Surface tells us the sheet has expanded to Full — the user is now
     * actively looking at the thread, so the unread indicators (tab dot,
     * header dot) should drop. Idempotent; safe to call from the same
     * LaunchedEffect that drives the sheet animation.
     */
    fun markSheetVisible() {
        notificationStore.markSeen()
    }

    /**
     * Top-bar search field text changes route here. Debounced 300ms
     * then dispatched to the Google Places autocomplete repository
     * (delegated through the existing backend proxy — no client-side
     * PlacesClient SDK is initialised). Suggestions returned populate
     * [searchSuggestions]; the topbar reads it and renders a dropdown.
     */
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _searchSuggestions.value = emptyList()
            _isSearching.value = false
            return
        }
        _isSearching.value = true
        searchJob = viewModelScope.launch {
            delay(300)
            val location = _userLocation.value
            placesRepository.getAutocompleteSuggestions(query.trim(), location)
                .onSuccess { _searchSuggestions.value = it }
                .onFailure { _searchSuggestions.value = emptyList() }
            _isSearching.value = false
        }
    }

    /** User dismissed the search bar (X tap, IME close, etc). */
    fun clearSearch() {
        searchJob?.cancel()
        _searchQuery.value = ""
        _searchSuggestions.value = emptyList()
        _isSearching.value = false
    }

    /**
     * Search-bar suggestion tap. End-to-end picked-place flow:
     *
     *   1. Resolve coordinates — inline if the prediction already has
     *      them, otherwise one extra getPlaceCoordinates() call.
     *   2. Drop a single "selection" layer marker so the user sees
     *      where on the map they landed; previous selection markers
     *      are cleared (one pick = one marker, not a trail).
     *   3. Recenter the map camera on the picked place.
     *   4. Auto-expand the chat sheet via the notification store's
     *      pendingExpand bus — the user just initiated an action that
     *      the assistant is about to respond to, so jumping to the
     *      thread is the natural next step.
     *   5. Send a synthesized user-intent chat message ("📍 X seçtim
     *      …") so the server's existing chat flow can describe the
     *      place and offer to find similar nearby. v0 mechanism with
     *      zero server changes; if we later add a structured
     *      /v2/assistant/event endpoint, this is the call site that
     *      swaps to it.
     */
    fun selectPrediction(prediction: AutocompletePrediction) {
        clearSearch()
        viewModelScope.launch {
            val coords = if (prediction.latitude != null && prediction.longitude != null) {
                LatLng(prediction.latitude!!, prediction.longitude!!)
            } else {
                placesRepository.getPlaceCoordinates(prediction.placeId).getOrNull()
                    ?: return@launch
            }

            // Per Mert 2026-05-18: drop the dedicated SELECTION_LAYER
            // teardrop marker. A picked location is the user's new
            // "current location" — the UserLocationPuck (blue pulse)
            // already conveys that. Two markers at the same spot
            // (teardrop + puck) was visually redundant. Clear any
            // stale selection-layer marker from a previous build.
            _state.update { current ->
                current.copy(markers = current.markers.filterNot { it.layer == SELECTION_LAYER })
            }

            // Picking a place from the top-bar search also re-anchors
            // the user's "current location" to that spot — the
            // location pill label refreshes (district-preferred via
            // updateUserLocation's reverse-geocode), the cache
            // persists for next launch, and the map camera animates
            // to the new pick. SEARCH_PICK_ZOOM (street-level) instead
            // of the default city-level zoom — Mert: "konum seçince
            // ilgili konuma zoom yapalım, şu an camera çok uzakta".
            updateUserLocation(coords, recenterZoom = SEARCH_PICK_ZOOM)

            // Persist to recent picks so the next search-bar focus
            // surfaces this place as a one-tap history entry.
            val nextHistory = searchHistoryCache.add(prediction)
            _searchHistory.value = nextHistory
        }
    }

    /**
     * Fires a chat-less assistant turn driven by a [ClientEvent].
     * The server synthesizes an internal prompt fragment from the
     * event (see `synthesizeEventPrompt` in nearbyserver
     * AssistantRoutes.kt) and runs the LLM normally; the response
     * streams back via the usual SSE path. **No user bubble** is
     * appended locally — events are user actions, not user typed
     * messages, and we don't want phantom bubbles in the thread.
     *
     * Cancels any in-flight turn for parity with [sendMessage]:
     * the server's per-conversation rate limit + event ordering
     * stay consistent.
     */
    private fun dispatchClientEvent(event: ClientEvent) {
        _state.update { it.copy(isStreaming = true) }

        val effectiveWorldState = _userLocation.value?.let { loc ->
            ClientWorldState(
                latitude = loc.latitude,
                longitude = loc.longitude,
                clientTimestamp = Instant.now().toString(),
                cityName = _cityName.value,
            )
        }

        // Suppress in-app chime/banner for events the user just
        // initiated synchronously — the system FCM push already
        // played a sound for notification_tap, and session_start
        // fires while the surface is in front of the user. The reply
        // still streams into the chat list normally; we just don't
        // double-nudge.
        val suppressNotification = event.type in NOTIFICATION_SUPPRESSED_EVENTS

        inFlightTurn?.cancel()
        inFlightTurn = viewModelScope.launch {
            val request = AssistantChatRequest(
                conversationId = _state.value.conversationId,
                userMessage = "",
                worldState = effectiveWorldState,
                clientEvent = event,
                language = LanguagePreferences.getAppLanguage(appContext),
            )
            val chimedBlocks = mutableSetOf<String>()
            repository.sendMessage(request).collect { update ->
                _state.update { current -> current.applyTurnUpdate(update) }
                handleTextStreamingEvent(
                    update = update,
                    chimedBlocks = chimedBlocks,
                    fireBanner = !suppressNotification,
                )
                applyQuickActionsUpdate(update)
                if (update is AssistantTurnUpdate.TurnFinished) refreshAssistantChips()
            }
        }
    }

    /**
     * Flips a clarify card's [ChatMessage.Card.consumed] bit so the
     * renderer fades it out. The card stays in the message list (no
     * destructive edit of history) but visually leaves the thread.
     */
    fun consumeCard(messageId: String) {
        _state.update { current ->
            val next = current.messages.map { msg ->
                if (msg is ChatMessage.Card && msg.id == messageId) msg.copy(consumed = true) else msg
            }
            current.copy(messages = next)
        }
    }

    /**
     * Marker tap entry point. Opens the marker info card and fires a
     * fire-and-forget RECENTLY_VIEWED event in the same step (a tap
     * is unambiguously a "view"). Bookmark state on the card seeds
     * from the in-memory [savedPlaceIds] mirror so the icon shows
     * the right variant before any network round trip.
     */
    fun selectMarker(marker: MarkerState) {
        _selectedMarker.value = marker
        _selectedMarkerSaved.value = marker.placeId in _savedPlaceIds.value
        // Pan the map onto the picked marker (no zoom change — the user
        // already framed the area). Done before the postViewed side
        // effect so the camera animation kicks off immediately.
        _markerPanEvents.tryEmit(LatLng(marker.latitude, marker.longitude))
        viewModelScope.launch {
            collectionsRepository.postViewed(
                place = CollectionPlace(
                    placeId = marker.placeId,
                    name = marker.name,
                    subtitle = null,
                    thumbnailUrl = marker.photoUrl,
                ),
                latitude = marker.latitude,
                longitude = marker.longitude,
            )
        }
    }

    /** Close button on the marker info card. */
    fun dismissMarkerSheet() {
        _selectedMarker.value = null
    }

    /**
     * Bookmark icon on the marker info card. Optimistic: flips the
     * UI bit before the request lands, reverts the bit on failure so
     * the user doesn't see a "saved" state that didn't actually
     * persist server-side.
     */
    fun toggleSelectedMarkerSaved() {
        val marker = _selectedMarker.value ?: return
        toggleSavedFor(marker)
    }

    /**
     * Generic "save / unsave" entrypoint reachable from any marker
     * UI — info card bookmark, chat-carousel bookmark icon, etc.
     * Optimistic: flips the in-memory savedPlaceIds set before the
     * network round-trip, reverts on failure. Keeps the selected-
     * marker bookmark flag in sync when this is the active marker.
     */
    fun toggleSavedFor(marker: MarkerState) {
        if (guestWall.isGuest()) {
            guestWall.request(com.mermela.nearby.core.auth.GuestWallAction.SAVE_PLACE)
            return
        }
        val currentlySaved = marker.placeId in _savedPlaceIds.value
        val newSaved = !currentlySaved
        _savedPlaceIds.update { current ->
            if (newSaved) current + marker.placeId else current - marker.placeId
        }
        if (_selectedMarker.value?.placeId == marker.placeId) {
            _selectedMarkerSaved.value = newSaved
        }
        viewModelScope.launch {
            collectionsRepository.toggleSaved(
                place = CollectionPlace(
                    placeId = marker.placeId,
                    name = marker.name,
                    // Persist the placeType as subtitle so the SAVED
                    // list can later resolve a PlaceCategory bucket
                    // via PlaceCategory.fromLabel(subtitle). Without
                    // this the saved café showed up under
                    // RECOMMENDED because the subtitle was null →
                    // resolver fell back to RECOMMENDED.
                    subtitle = marker.placeType,
                    thumbnailUrl = marker.photoUrl,
                ),
                latitude = marker.latitude,
                longitude = marker.longitude,
                saved = newSaved,
            ).onFailure {
                _savedPlaceIds.update { current ->
                    if (newSaved) current - marker.placeId else current + marker.placeId
                }
                if (_selectedMarker.value?.placeId == marker.placeId) {
                    _selectedMarkerSaved.value = !newSaved
                }
            }
        }
    }

    /**
     * "Daha fazla öner" tap on a chat MarkerGroup. Flips the group's
     * loadingMore flag (carousel renders 3 shimmer placeholders),
     * then fires a synthetic [LOAD_MORE_MARKERS_EVENT] client event.
     * Server prompt synthesis tells Claude to re-run the last
     * search_places with page += 1 and present_places(mode="add"),
     * which the reducer's "add" branch will absorb into this same
     * MarkerGroup — also dropping the shimmer when it lands.
     */
    private fun refreshAssistantChips() {
        viewModelScope.launch {
            runCatching { nearbyApiService.getAssistantChips() }
                .onSuccess { response ->
                    if (response.starters.isNotEmpty()) {
                        _welcomeStarterKeys.value = response.starters
                    }
                    val mapped = chipsFromCategoryNames(response.chips)
                    if (mapped.isNotEmpty()) {
                        _assistantChips.value = mapped
                        // Seed quickActions on cold start so users see something
                        // before the first turn lands; server suggest_followups
                        // overwrites these as soon as the assistant replies.
                        if (_quickActions.value.isEmpty()) {
                            _quickActions.value = mapped.take(4).map { v2 ->
                                QuickActionItem(
                                    label = appContext.getString(v2.labelRes),
                                    prompt = appContext.getString(v2.promptRes),
                                    icon = "place",
                                )
                            }
                        }
                    }
                }
        }
    }

    fun requestMoreMarkers(messageId: String, layer: String) {
        if (_state.value.isStreaming) return
        _scrollToBottomEvents.tryEmit(Unit)
        // Append a NEW shimmer MarkerGroup so the user sees a fresh
        // batch landing below the previous list. The old group stays
        // untouched (no late-arriving shimmer on a finalized card row).
        // MarkersChanged in the reducer finds the streaming group and
        // fills it when the server's map_update lands.
        _state.update { current ->
            current.copy(
                messages = current.messages + ChatMessage.MarkerGroup(
                    id = "stream-${UUID.randomUUID()}",
                    markers = emptyList(),
                    layer = layer,
                    streaming = true,
                    targetTotal = SHIMMER_PLACEHOLDER_COUNT,
                ),
            )
        }
        dispatchClientEvent(
            ClientEvent(
                type = LOAD_MORE_MARKERS_EVENT,
                placeId = layer,
            ),
        )
    }

    // ── Location selector sheet actions ──────────────────────────
    /**
     * Top-bar location pill tap. Opens the sheet with cached
     * countries if available, otherwise fetches in the background
     * and re-publishes when ready.
     */
    fun openLocationSelector() {
        viewModelScope.launch {
            val cached = if (locationDataRepository.isCountriesCached()) {
                locationDataRepository.getCountries().getOrNull().orEmpty()
            } else emptyList()
            _availableCountries.value = cached.sortedBy { it.name }
            _selectedCountry.value = null
            _selectedCity.value = null
            _availableCities.value = emptyList()
            _isLoadingCities.value = false
            _showLocationSheet.value = true

            if (cached.isEmpty()) {
                locationDataRepository.getCountries()
                    .onSuccess { _availableCountries.value = it.sortedBy { c -> c.name } }
            }
        }
    }

    fun closeLocationSelector() {
        _showLocationSheet.value = false
        _selectedCountry.value = null
        _selectedCity.value = null
        _availableCities.value = emptyList()
        _isLoadingCities.value = false
    }

    fun selectCountry(country: Country) {
        _selectedCountry.value = country
        _selectedCity.value = null
        _availableCities.value = emptyList()
        _isLoadingCities.value = true
        viewModelScope.launch {
            locationDataRepository.getCities(country.code)
                .onSuccess {
                    _availableCities.value = it.sortedBy { c -> c.name }
                    _isLoadingCities.value = false
                }
                .onFailure { _isLoadingCities.value = false }
        }
    }

    fun selectCity(city: City) {
        _selectedCity.value = city
    }

    /**
     * Confirm button on the sheet. Pushes the picked city's lat/lng
     * through [updateUserLocation] using the street-level search
     * pick zoom — a manually-selected city should land you ON that
     * city, not at the regional outline.
     */
    fun confirmLocationSelection() {
        val city = _selectedCity.value ?: return
        closeLocationSelector()
        updateUserLocation(city.toLatLng(), recenterZoom = SEARCH_PICK_ZOOM)
    }

    /**
     * "Use current location" tile. Closes the sheet then triggers a
     * fresh GPS read; refreshUserLocation pushes the result into
     * userLocation + city flows and persists to the cache.
     */
    fun useCurrentLocationFromSheet() {
        closeLocationSelector()
        refreshUserLocation(recenterAfter = true, recenterZoom = SEARCH_PICK_ZOOM, force = true)
    }

    override fun onCleared() {
        inFlightTurn?.cancel()
        super.onCleared()
    }

    private companion object {
        const val GREETING_LOCATION_WAIT_MS = 3_000L

        /**
         * Minimum visible "typing…" duration before the session_start
         * SSE call is made. The server can warm-cache the greeting in
         * <500ms; without this the typing indicator would barely flash
         * and the text would land before the user finishes registering
         * the sheet animation. 1s feels deliberate without being slow.
         */
        const val FAKE_TYPING_MS = 300L

        /** Layer key for top-bar search picks — kept distinct from server-driven layers. */
        val SELECTION_LAYER = MarkerState.SELECTION_LAYER

        /**
         * Event type for the continuation-greeting turn fired once per
         * AssistantViewModel lifecycle (effectively once per app
         * process now that the VM is hoisted to NavGraph scope). Server
         * synthesizes a personalized greeting from USER PROFILE +
         * RECENT BEHAVIOR. The chime fires (Mert 2026-05-18: "ilk
         * mesaj için de message sound çalsın") so the user hears the
         * "asistan konuştu" cue. The banner is still route-gated
         * inside AssistantNotificationBanner — it doesn't surface on
         * the Discover tab, so leaving session_start out of the
         * suppression set here doesn't show a redundant nudge.
         */
        const val SESSION_START_EVENT = "session_start"
        const val NOTIFICATION_TAP_EVENT = "notification_tap"

        const val LOAD_MORE_MARKERS_EVENT = "load_more_markers"

        /**
         * City-block zoom for "I moved across town" recenters
         * (MapPicker handoff, location refresh). Matches the map's
         * cold-start framing so the user lands on familiar context.
         */
        const val DEFAULT_RECENTER_ZOOM = 13f

        /**
         * Street-level zoom for a search-bar pick. The user picked
         * a specific place from autocomplete — they want to see the
         * building, not the district. ~250m across at typical 360dp
         * screen widths, which is roughly "I can see the place
         * marker comfortably with a few blocks of context".
         */
        const val SEARCH_PICK_ZOOM = 16f

        /**
         * Event types whose assistant reply must NOT play the chime
         * or banner. notification_tap is the only one: FCM already
         * played its own system sound, so we'd double-up.
         */
        val ALWAYS_DISPATCH_EVENT_TYPES = setOf(SESSION_START_EVENT, NOTIFICATION_TAP_EVENT)
        val NOTIFICATION_SUPPRESSED_EVENTS = setOf(
            NOTIFICATION_TAP_EVENT,
            // load_more is a UI-driven pagination — no chime / banner.
            LOAD_MORE_MARKERS_EVENT,
        )
    }
}
