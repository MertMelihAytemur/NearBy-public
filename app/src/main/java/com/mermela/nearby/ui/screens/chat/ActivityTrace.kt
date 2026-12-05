package com.mermela.nearby.ui.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R
import com.mermela.nearby.domain.ToolActivity

private val TraceBackground = Color(0xFFF6F5F2)
private val TraceDoneText = Color(0xFF9A958C)
private val TraceActiveText = Color(0xFF3C3A36)
private val StepIconTint = Color(0xFF9A958C)
private val TraceCheck = Color(0xFF4C9A5A)
private val TraceSpinner = Color(0xFFE0832E)

@Composable
fun ActivityTrace(
    steps: List<ToolActivity>,
    modifier: Modifier = Modifier,
) {
    if (steps.isEmpty()) return
    Column(
        modifier = modifier
            .background(color = TraceBackground, shape = RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        steps.forEach { step ->
            val visibility = remember(step.tool) { MutableTransitionState(false) }
                .apply { targetState = true }
            AnimatedVisibility(
                visibleState = visibility,
                enter = fadeIn(tween(220)) + expandVertically(tween(220)),
            ) {
                StepRow(step)
            }
        }
    }
}

@Composable
private fun StepRow(step: ToolActivity) {
    val label = if (step.done) {
        doneLabelFor(step.tool, step.label)
    } else {
        runningLabelFor(step.tool, step.label)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = stepIconFor(step.tool),
            contentDescription = null,
            tint = StepIconTint,
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            color = if (step.done) TraceDoneText else TraceActiveText,
            fontSize = 13.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier.size(18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(
                targetState = step.done,
                animationSpec = tween(durationMillis = 280),
                label = "trace-status",
            ) { done ->
                if (done) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = TraceCheck,
                        modifier = Modifier.size(15.dp),
                    )
                } else {
                    CircularProgressIndicator(
                        color = TraceSpinner,
                        strokeWidth = 1.8.dp,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

private fun stepIconFor(tool: String): ImageVector = when (tool) {
    "search_places", "find_similar_places", "search_pharmacy_on_duty" -> Icons.Outlined.Search
    "get_place_reviews" -> Icons.Outlined.Star
    "present_places", "get_reachable_area", "present_curated_picks" -> Icons.Outlined.Place
    "plan_trip", "plan_day", "optimize_trip_stops",
    "trip_prefs", "trip_research", "trip_days", "trip_map", "trip_notes", "request_trip_form" -> Icons.Outlined.Map
    "search_flights", "request_flight_form" -> Icons.Outlined.Flight
    "search_hotels", "recommend_accommodation_zone", "present_hotels" -> Icons.Outlined.Hotel
    "get_weather" -> Icons.Outlined.WbSunny
    "web_research", "rank_attractions" -> Icons.Outlined.Public
    "get_wikipedia_summary", "present_travel_guide", "explain_place" -> Icons.Outlined.MenuBook
    "get_route", "get_transit_route" -> Icons.Outlined.Directions
    "recall_saved_places" -> Icons.Outlined.Bookmark
    "update_user_profile" -> Icons.Outlined.Person
    "ask_clarify" -> Icons.Outlined.HelpOutline
    "suggest_followups" -> Icons.Outlined.AutoAwesome
    "get_world_state" -> Icons.Outlined.Explore
    "get_reachable_area_2" -> Icons.Outlined.Tune
    "explain_info" -> Icons.Outlined.Info
    else -> Icons.Outlined.AutoAwesome
}

@Composable
private fun doneLabelFor(tool: String, fallback: String): String {
    val res = when (tool) {
        "search_places" -> R.string.assistant_done_search_places
        "present_places" -> R.string.assistant_done_present_places
        "update_user_profile" -> R.string.assistant_done_update_user_profile
        "ask_clarify" -> R.string.assistant_done_ask_clarify
        "plan_day" -> R.string.assistant_done_plan_day
        "plan_trip" -> R.string.assistant_done_plan_trip
        "recommend_accommodation_zone" -> R.string.assistant_done_recommend_accommodation_zone
        "explain_place" -> R.string.assistant_done_explain_place
        "get_place_reviews" -> R.string.assistant_done_get_place_reviews
        "recall_saved_places" -> R.string.assistant_done_recall_saved_places
        "find_similar_places" -> R.string.assistant_done_find_similar_places
        "search_flights" -> R.string.assistant_done_search_flights
        "search_hotels" -> R.string.assistant_done_search_hotels
        "search_pharmacy_on_duty" -> R.string.assistant_done_search_pharmacy_on_duty
        "web_research" -> R.string.assistant_done_web_research
        "rank_attractions" -> R.string.assistant_done_rank_attractions
        "request_trip_form" -> R.string.assistant_done_request_trip_form
        "request_flight_form" -> R.string.assistant_done_request_flight_form
        "get_world_state" -> R.string.assistant_done_get_world_state
        "present_curated_picks" -> R.string.assistant_done_present_curated_picks
        "present_hotels" -> R.string.assistant_done_present_hotels
        "get_events" -> R.string.assistant_done_get_events
        "get_wikipedia_summary" -> R.string.assistant_done_get_wikipedia_summary
        "get_weather" -> R.string.assistant_done_get_weather
        "suggest_followups" -> R.string.assistant_done_suggest_followups
        "get_route" -> R.string.assistant_done_get_route
        "get_transit_route" -> R.string.assistant_done_get_transit_route
        "present_travel_guide" -> R.string.assistant_done_present_travel_guide
        "optimize_trip_stops" -> R.string.assistant_done_optimize_trip_stops
        "get_reachable_area" -> R.string.assistant_done_get_reachable_area
        "trip_prefs" -> R.string.assistant_done_trip_prefs
        "trip_research" -> R.string.assistant_done_trip_research
        "trip_days" -> R.string.assistant_done_trip_days
        "trip_map" -> R.string.assistant_done_trip_map
        "trip_notes" -> R.string.assistant_done_trip_notes
        else -> null
    }
    return res?.let { stringResource(it) } ?: fallback
}

@Composable
private fun runningLabelFor(tool: String, fallback: String): String {
    val res = when (tool) {
        "search_places" -> R.string.assistant_running_search_places
        "present_places" -> R.string.assistant_running_present_places
        "update_user_profile" -> R.string.assistant_running_update_user_profile
        "ask_clarify" -> R.string.assistant_running_ask_clarify
        "plan_day" -> R.string.assistant_running_plan_day
        "plan_trip" -> R.string.assistant_running_plan_trip
        "recommend_accommodation_zone" -> R.string.assistant_running_recommend_accommodation_zone
        "explain_place" -> R.string.assistant_running_explain_place
        "get_place_reviews" -> R.string.assistant_running_get_place_reviews
        "recall_saved_places" -> R.string.assistant_running_recall_saved_places
        "find_similar_places" -> R.string.assistant_running_find_similar_places
        "search_flights" -> R.string.assistant_running_search_flights
        "search_hotels" -> R.string.assistant_running_search_hotels
        "search_pharmacy_on_duty" -> R.string.assistant_running_search_pharmacy_on_duty
        "web_research" -> R.string.assistant_running_web_research
        "rank_attractions" -> R.string.assistant_running_rank_attractions
        "request_trip_form" -> R.string.assistant_running_request_trip_form
        "request_flight_form" -> R.string.assistant_running_request_flight_form
        "get_world_state" -> R.string.assistant_running_get_world_state
        "present_curated_picks" -> R.string.assistant_running_present_curated_picks
        "present_hotels" -> R.string.assistant_running_present_hotels
        "get_events" -> R.string.assistant_running_get_events
        "get_wikipedia_summary" -> R.string.assistant_running_get_wikipedia_summary
        "get_weather" -> R.string.assistant_running_get_weather
        "suggest_followups" -> R.string.assistant_running_suggest_followups
        "get_route" -> R.string.assistant_running_get_route
        "get_transit_route" -> R.string.assistant_running_get_transit_route
        "present_travel_guide" -> R.string.assistant_running_present_travel_guide
        "optimize_trip_stops" -> R.string.assistant_running_optimize_trip_stops
        "get_reachable_area" -> R.string.assistant_running_get_reachable_area
        "trip_prefs" -> R.string.assistant_running_trip_prefs
        "trip_research" -> R.string.assistant_running_trip_research
        "trip_days" -> R.string.assistant_running_trip_days
        "trip_map" -> R.string.assistant_running_trip_map
        "trip_notes" -> R.string.assistant_running_trip_notes
        else -> null
    }
    return res?.let { stringResource(it) } ?: fallback
}
