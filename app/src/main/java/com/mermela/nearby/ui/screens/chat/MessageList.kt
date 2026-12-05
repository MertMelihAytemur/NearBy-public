package com.mermela.nearby.ui.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mermela.nearby.R
import com.mermela.nearby.data.trips.TripIntentSubmitRequest
import com.mermela.nearby.domain.ChatMessage
import com.mermela.nearby.domain.MarkerState
import com.mermela.nearby.domain.ToolActivity
import com.mermela.nearby.ui.screens.chat.cards.ClarifyCard
import com.mermela.nearby.ui.screens.chat.cards.CuratedPicksCard
import com.mermela.nearby.ui.screens.chat.cards.DayPlanCard
import com.mermela.nearby.ui.screens.chat.cards.EventsCarouselCard
import com.mermela.nearby.ui.screens.chat.cards.FlightFormCard
import com.mermela.nearby.ui.screens.chat.cards.FlightsCarouselCard
import com.mermela.nearby.ui.screens.chat.cards.HotelsCarouselCard
import com.mermela.nearby.ui.screens.chat.cards.TransitDirectionsCard
import com.mermela.nearby.ui.screens.chat.cards.TravelBundleCard
import com.mermela.nearby.ui.screens.chat.cards.TravelGuideCard
import com.mermela.nearby.ui.screens.chat.cards.TripFormCard
import com.mermela.nearby.ui.screens.chat.cards.TripPlanCard
import com.mermela.nearby.ui.screens.chat.cards.TripPlanSkeletonCard
import com.mermela.nearby.ui.screens.wizard.TripWizardSheet
import com.mermela.nearby.ui.screens.wizard.parseWizardPrefill
import com.mermela.nearby.ui.theme.BrandIconBackgroundBrush

/**
 * Scrollable conversation list. Auto-scrolls to the bottom when the
 * user is already pinned within ~1 item of the bottom, so a manual
 * scroll-up to read older messages survives ongoing text deltas.
 *
 * Visual language ported from the old DiscoverChatScreen pattern:
 *   - Asymmetric bubble radii (tail-side corner is small)
 *   - AI message: light-gray surface, drop shadow
 *   - User message: Airbnb-themed pink-red gradient, white text
 *   - Trailing typing indicator (3-dot animation) when the server is
 *     processing but has not yet streamed text
 *
 * Inline cards (clarify) render in-flow; overlay cards (day_plan,
 * trip_plan) surface elsewhere (planOverlay slot).
 */
@Composable
fun MessageList(
    messages: List<ChatMessage>,
    modifier: Modifier = Modifier,
    showAssistantTyping: Boolean = false,
    statusText: String? = null,
    activitySteps: List<ToolActivity> = emptyList(),
    isStreaming: Boolean = false,
    onCardChipTap: (cardId: String, chipLabel: String) -> Unit = { _, _ -> },
    onMarkerTap: (MarkerState) -> Unit = {},
    onCardOpenDetail: (placeId: String) -> Unit = {},
    onShowOnMap: (layer: String) -> Unit = {},
    onLoadMoreMarkers: (messageId: String, layer: String) -> Unit = { _, _ -> },
    savedPlaceIds: Set<String> = emptySet(),
    onToggleSaved: (MarkerState) -> Unit = {},
    userLatitude: Double? = null,
    userLongitude: Double? = null,
    onFlightChangeDates: () -> Unit = {},
    onNearBottomChanged: (Boolean) -> Unit = {},
    onOpenTripDetail: (tripId: String) -> Unit = {},
    onSaveDayPlan: (rawJson: String, onResult: (Boolean) -> Unit) -> Unit = { _, _ -> },
    onSubmitTripIntent: (TripIntentSubmitRequest) -> Unit = {},
    onCancelTripIntent: (conversationId: String?) -> Unit = {},
    onConsumeCard: (cardId: String) -> Unit = {},
    /**
     * Bumped by the caller every time the sheet opens — drives an
     * unconditional jump-to-bottom so re-opening the chat always
     * lands on the freshest message, even if the user had scrolled
     * up earlier in the session.
     */
    scrollToBottomTrigger: Int = 0,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
) {
    val listState = rememberLazyListState()

    fun bottomTarget(): Int =
        (messages.lastIndex + if (showAssistantTyping) 1 else 0).coerceAtLeast(0)

    LaunchedEffect(scrollToBottomTrigger) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(bottomTarget(), Int.MAX_VALUE)
        }
    }

    val isNearBottom by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val total = listState.layoutInfo.totalItemsCount
            lastVisible >= total - 2
        }
    }

    LaunchedEffect(isNearBottom) { onNearBottomChanged(isNearBottom) }

    val viewportEnd by remember {
        derivedStateOf { listState.layoutInfo.viewportEndOffset }
    }

    LaunchedEffect(messages.size, showAssistantTyping, viewportEnd, activitySteps.size) {
        if (messages.isEmpty() && !showAssistantTyping) return@LaunchedEffect
        listState.scrollToItem(bottomTarget(), Int.MAX_VALUE)
    }

    // Streaming text growth (same item, text expanding): only follow when
    // already pinned near the bottom, so a manual scroll-up to read older
    // messages survives ongoing deltas.
    LaunchedEffect(messages.lastOrNull()?.let(::messageStreamingFingerprint)) {
        if (isNearBottom) {
            listState.scrollToItem(bottomTarget(), Int.MAX_VALUE)
        }
    }

    val travelBundles = remember(messages) { computeTravelBundles(messages) }
    val guideHiddenGroups = remember(messages) { computeGuideHiddenMarkerGroups(messages) }
    // Only the first still-unconsumed trip_wizard card may spawn the sheet — guards
    // against a double-emit / recomposition opening two sheets at once.
    val activeWizardId = remember(messages) {
        messages.firstOrNull { it is ChatMessage.Card && it.cardType == "trip_wizard" && !it.consumed }?.id
    }

    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = messages, key = ChatMessage::id) { msg ->
            val itemMod = Modifier.animateItem(
                fadeInSpec = tween(durationMillis = 220),
                placementSpec = tween(durationMillis = 220),
            )
            when (msg) {
                is ChatMessage.User -> UserBubble(
                    text = msg.text,
                    timestamp = msg.timestamp,
                    modifier = itemMod,
                )

                is ChatMessage.AssistantText -> if (msg.text.isNotEmpty()) {
                    AssistantBubble(
                        text = msg.text,
                        streaming = msg.streaming,
                        timestamp = msg.timestamp,
                        modifier = itemMod,
                    )
                }

                is ChatMessage.Card -> {
                    val bundle = travelBundles.anchors[msg.id]
                    when {
                        bundle != null -> TravelBundleCard(
                            flightsJson = bundle.flightsJson,
                            hotelsJson = bundle.hotelsJson,
                            flightsFirst = bundle.flightsFirst,
                            onChangeDates = onFlightChangeDates,
                            modifier = itemMod,
                        )

                        msg.id in travelBundles.hidden -> Unit
                        else -> when (msg.cardType) {
                            "clarify" -> AnimatedVisibility(
                                visible = !msg.consumed && !msg.deferred,
                                enter = fadeIn(tween(180)),
                                exit = fadeOut(tween(180)) + shrinkVertically(tween(220)),
                                modifier = itemMod,
                            ) {
                                ClarifyCard(
                                    rawJson = msg.rawJson,
                                    onChipTap = { label -> onCardChipTap(msg.id, label) },
                                )
                            }

                            "events_carousel" -> EventsCarouselCard(
                                rawJson = msg.rawJson,
                                modifier = itemMod,
                            )

                            "flights_carousel" -> FlightsCarouselCard(
                                rawJson = msg.rawJson,
                                modifier = itemMod,
                                onChangeDates = onFlightChangeDates,
                            )

                            "hotels_carousel" -> HotelsCarouselCard(
                                rawJson = msg.rawJson,
                                modifier = itemMod,
                            )

                            "transit_directions" -> TransitDirectionsCard(
                                rawJson = msg.rawJson,
                                modifier = itemMod,
                            )

                            "travel_guide" -> TravelGuideCard(
                                rawJson = msg.rawJson,
                                onOpenDetail = onCardOpenDetail,
                                modifier = itemMod,
                            )

                            "flight_form" -> AnimatedVisibility(
                                visible = !msg.consumed && !msg.deferred,
                                enter = fadeIn(tween(180)),
                                exit = fadeOut(tween(180)) + shrinkVertically(tween(220)),
                                modifier = itemMod,
                            ) {
                                FlightFormCard(
                                    rawJson = msg.rawJson,
                                    onSubmit = { prompt -> onCardChipTap(msg.id, prompt) },
                                )
                            }

                            "trip_form" -> AnimatedVisibility(
                                visible = !msg.consumed && !msg.deferred,
                                enter = fadeIn(tween(180)),
                                exit = fadeOut(tween(180)) + shrinkVertically(tween(220)),
                                modifier = itemMod,
                            ) {
                                TripFormCard(
                                    rawJson = msg.rawJson,
                                    onSubmit = { prompt -> onCardChipTap(msg.id, prompt) },
                                )
                            }

                            "trip_wizard" -> {
                                // Local one-shot so a dismiss (swipe/back) — not just the
                                // submit/cancel buttons — also stops it re-opening on the
                                // next recomposition, before the consume flag propagates.
                                var wizardDismissed by remember(msg.id) { mutableStateOf(false) }
                                if (msg.id == activeWizardId && !msg.consumed && !wizardDismissed && !isStreaming) {
                                    val prefill = remember(msg.rawJson) {
                                        parseWizardPrefill(msg.rawJson)
                                    }
                                    TripWizardSheet(
                                        prefill = prefill,
                                        onCancel = {
                                            wizardDismissed = true
                                            onConsumeCard(msg.id)
                                            onCancelTripIntent(prefill.conversationId)
                                        },
                                        onSubmit = { req ->
                                            wizardDismissed = true
                                            onConsumeCard(msg.id)
                                            onSubmitTripIntent(req)
                                        },
                                    )
                                }
                            }

                            "trip_plan" -> TripPlanCard(
                                rawJson = msg.rawJson,
                                onOpenDetail = onOpenTripDetail,
                                modifier = itemMod,
                            )

                            "day_plan" -> DayPlanCard(
                                rawJson = msg.rawJson,
                                onOpenDetail = onOpenTripDetail,
                                onSave = onSaveDayPlan,
                                modifier = itemMod,
                            )

                            "trip_plan_skeleton" -> Column(modifier = itemMod.fillMaxWidth()) {
                                if (activitySteps.isNotEmpty()) {
                                    ActivityTrace(steps = activitySteps)
                                    androidx.compose.foundation.layout.Spacer(
                                        modifier = Modifier.padding(top = 10.dp),
                                    )
                                }
                                TripPlanSkeletonCard(rawJson = msg.rawJson)
                            }

                            "curated_picks" -> CuratedPicksCard(
                                rawJson = msg.rawJson,
                                onOpenDetail = onCardOpenDetail,
                                modifier = itemMod,
                            )

                            else -> InlineCardPlaceholder(
                                cardType = msg.cardType,
                                modifier = itemMod
                            )
                        }
                    }
                }

                is ChatMessage.MarkerGroup -> if (msg.id in guideHiddenGroups) Unit else Column(
                    modifier = itemMod.fillMaxWidth(),
                ) {
                    if (msg.streaming && activitySteps.isNotEmpty()) {
                        ActivityTrace(steps = activitySteps)
                        androidx.compose.foundation.layout.Spacer(
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                    MarkerResultList(
                        markers = msg.markers,
                        onMarkerTap = { marker -> onCardOpenDetail(marker.placeId) },
                        loadingMore = msg.loadingMore,
                        targetTotal = msg.targetTotal?.takeIf { msg.streaming },
                        savedPlaceIds = savedPlaceIds,
                        onToggleSaved = onToggleSaved,
                        userLatitude = userLatitude,
                        userLongitude = userLongitude,
                    )
                    if (!msg.streaming && msg.markers.isNotEmpty()) {
                        androidx.compose.foundation.layout.Spacer(
                            modifier = Modifier.padding(top = 10.dp),
                        )
                        InlineMapCta(
                            count = msg.markers.size,
                            onTap = { onShowOnMap(msg.layer) },
                        )
                        androidx.compose.foundation.layout.Spacer(
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        LoadMoreMarkersCta(
                            enabled = !msg.loadingMore && !isStreaming,
                            loading = msg.loadingMore || isStreaming,
                            onTap = { onLoadMoreMarkers(msg.id, msg.layer) },
                        )
                    }
                }
            }
        }
        val hasInlineActivity = messages.any {
            (it is ChatMessage.MarkerGroup && it.streaming) ||
                    (it is ChatMessage.Card && it.cardType == "trip_plan_skeleton")
        }
        val hasResult = messages.any { m ->
            (m is ChatMessage.MarkerGroup && !m.streaming && m.markers.isNotEmpty()) ||
                    (m is ChatMessage.Card && m.cardType in RESULT_CARD_TYPES)
        }
        if (showAssistantTyping && !hasInlineActivity && !hasResult) {
            item(key = "_assistant_typing") {
                if (activitySteps.isNotEmpty()) {
                    ActivityTrace(steps = activitySteps)
                } else {
                    AssistantStatusPill(
                        statusText = statusText
                            ?: stringResource(R.string.assistant_status_thinking),
                    )
                }
            }
        }
    }
}

private val AiBubbleColor = Color(0xFFF2F2F7)
private val WarmOrange = Color(0xFFE0832E)
private val RESULT_CARD_TYPES = setOf(
    "trip_plan", "day_plan", "flights_carousel", "hotels_carousel",
    "curated_picks", "travel_guide", "transit_directions", "events_carousel",
)

private val GUIDE_LIST_CARD_TYPES = setOf("travel_guide", "curated_picks")

/**
 * MarkerGroup ids that share a turn-window (between User messages) with a
 * travel_guide / curated_picks card. That card already lists the places and
 * maps them, so the inline MarkerGroup would be a duplicate — hide it.
 */
private fun computeGuideHiddenMarkerGroups(messages: List<ChatMessage>): Set<String> {
    val hidden = HashSet<String>()
    var windowGroups = mutableListOf<String>()
    var windowHasGuide = false
    fun flush() {
        if (windowHasGuide) hidden += windowGroups
        windowGroups = mutableListOf()
        windowHasGuide = false
    }
    messages.forEach { m ->
        when {
            m is ChatMessage.User -> flush()
            m is ChatMessage.MarkerGroup -> windowGroups.add(m.id)
            m is ChatMessage.Card && m.cardType in GUIDE_LIST_CARD_TYPES -> windowHasGuide = true
        }
    }
    flush()
    return hidden
}

private data class TravelBundleInfo(
    val flightsJson: String,
    val hotelsJson: String,
    val flightsFirst: Boolean,
)

private data class TravelBundles(
    val anchors: Map<String, TravelBundleInfo>,
    val hidden: Set<String>,
)

/**
 * Groups a flights_carousel + hotels_carousel produced in the SAME turn (no
 * User message between them) into one segmented bundle. The earlier card is
 * the anchor (renders the bundle); the later one is hidden.
 */
private fun computeTravelBundles(messages: List<ChatMessage>): TravelBundles {
    val anchors = HashMap<String, TravelBundleInfo>()
    val hidden = HashSet<String>()
    val indexOf = HashMap<String, Int>()
    messages.forEachIndexed { i, m -> indexOf[m.id] = i }
    var winFlights: ChatMessage.Card? = null
    var winHotels: ChatMessage.Card? = null

    fun flush() {
        val f = winFlights
        val h = winHotels
        if (f != null && h != null) {
            val flightsFirst = (indexOf[f.id] ?: 0) <= (indexOf[h.id] ?: 0)
            val anchor = if (flightsFirst) f else h
            val other = if (flightsFirst) h else f
            anchors[anchor.id] = TravelBundleInfo(f.rawJson, h.rawJson, flightsFirst)
            hidden += other.id
        }
        winFlights = null
        winHotels = null
    }

    messages.forEach { m ->
        when {
            m is ChatMessage.User -> flush()
            m is ChatMessage.Card && m.cardType == "flights_carousel" -> if (winFlights == null) winFlights =
                m

            m is ChatMessage.Card && m.cardType == "hotels_carousel" -> if (winHotels == null) winHotels =
                m
        }
    }
    flush()
    return TravelBundles(anchors, hidden)
}

private val UserBubbleStart = com.mermela.nearby.ui.theme.PrimaryBlue
private val UserBubbleEnd = com.mermela.nearby.ui.theme.PrimaryBlueLight
private val UserBubbleGradient = Brush.linearGradient(listOf(UserBubbleStart, UserBubbleEnd))

@Composable
private fun UserBubble(text: String, timestamp: Long, modifier: Modifier = Modifier) {
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = 20.dp,
        bottomEnd = 4.dp,
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 40.dp, end = 4.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(horizontalAlignment = Alignment.End) {
            Surface(
                shape = bubbleShape,
                color = Color.Transparent,
                shadowElevation = 4.dp,
            ) {
                Box(modifier = Modifier.background(UserBubbleGradient, bubbleShape)) {
                    Text(
                        text = text,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 20.sp,
                    )
                }
            }
            BubbleTime(timestamp, Modifier.padding(top = 3.dp, end = 6.dp))
        }
    }
}

@Composable
private fun AssistantBubble(text: String, streaming: Boolean, timestamp: Long, modifier: Modifier = Modifier) {
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = 4.dp,
        bottomEnd = 20.dp,
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = 40.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        AssistantAvatar()
        Spacer(modifier = Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Surface(
                shape = bubbleShape,
                color = AiBubbleColor,
                contentColor = Color(0xFF222222),
                shadowElevation = 2.dp,
            ) {
                // streaming flag is currently used to fall back to a single
                // ellipsis while no delta has arrived; once the first delta
                // lands the text replaces it on the next recomposition.
                if (streaming && text.isEmpty()) {
                    Text(
                        text = "…",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 20.sp,
                    )
                } else {
                    AssistantMarkdownText(
                        text = text,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
            if (!streaming) BubbleTime(timestamp, Modifier.padding(top = 3.dp, start = 6.dp))
        }
    }
}

@Composable
private fun BubbleTime(timestamp: Long, modifier: Modifier = Modifier) {
    val label = remember(timestamp) {
        java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(timestamp))
    }
    Text(
        text = label,
        modifier = modifier,
        color = Color(0xFF9AA0A6),
        fontSize = 11.sp,
    )
}

/**
 * 28dp circular avatar paired with an assistant bubble — NearBy app
 * icon. The launcher icon is an AdaptiveIconDrawable on API 26+, which
 * `painterResource` refuses (vector / raster only). Coil's AsyncImage
 * decodes AdaptiveIconDrawable correctly when handed a resource id.
 */
@Composable
private fun AssistantAvatar() {
    AsyncImage(
        model = R.mipmap.ic_launcher_round,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(BrandIconBackgroundBrush),
    )
}

@Composable
private fun InlineCardPlaceholder(cardType: String, modifier: Modifier = Modifier) {
    // Inline-card variants land in commit 8; this placeholder keeps unknown
    // cardTypes visible during development so they're never silently dropped.
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = "[$cardType card]",
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

private fun messageStreamingFingerprint(msg: ChatMessage): Any = when (msg) {
    is ChatMessage.AssistantText -> msg.text.length
    else -> msg.id
}

/**
 * Inline version of the "Haritada göster" pill rendered under a
 * MarkerGroup carousel inside the chat flow. Stays in-message so
 * the chat scrolls past old recommendations naturally — unlike the
 * earlier floating CTA that sat above the input bar globally.
 */
/**
 * Outlined "Daha fazla öner" CTA under [InlineMapCta]. Tapping it
 * pushes a load_more_markers event through the assistant pipeline;
 * the carousel renders shimmer placeholders until the page-N+1
 * results land via MapUpdate(mode="add").
 *
 * Disabled (and shows a tiny spinner) while a page request is in
 * flight so the user can't fire a second request before the first
 * resolves.
 */
@Composable
private fun LoadMoreMarkersCta(
    enabled: Boolean,
    loading: Boolean,
    onTap: () -> Unit,
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = Color(0xFFE0E0E0),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(enabled = enabled, onClick = onTap),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color(0xFF717171),
                )
            } else {
                Text(
                    text = stringResource(R.string.assistant_load_more_markers),
                    color = Color(0xFF222222),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun InlineMapCta(count: Int, onTap: () -> Unit) {
    Surface(
        color = WarmOrange,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onTap),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (count > 0) {
                    stringResource(R.string.assistant_show_on_map_with_count, count)
                } else {
                    stringResource(R.string.assistant_show_on_map)
                },
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
