package com.mermela.nearby.ui.screens.chat.cards

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R
import com.mermela.nearby.ui.screens.chat.bounceClick

private val SegmentTrack = Color(0xFFF1EEE7)
private val SegmentSelected = Color(0xFFE0832E)
private val SegmentIdleText = Color(0xFF6E6E73)

/**
 * Container shown when one assistant turn produced BOTH a flights_carousel and
 * a hotels_carousel. A "Flights / Hotels" segmented toggle switches between the
 * two — no extra network, the cards are already in hand. Pure client-side
 * grouping (no server bundle card).
 */
@Composable
fun TravelBundleCard(
    flightsJson: String,
    hotelsJson: String,
    flightsFirst: Boolean,
    onChangeDates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFlights by remember(flightsJson, hotelsJson) { mutableStateOf(flightsFirst) }
    Column(modifier = modifier
        .fillMaxWidth()
        .padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(SegmentTrack)
                .padding(3.dp),
        ) {
            SegmentTab(
                label = stringResource(R.string.travel_segment_flights),
                selected = showFlights,
                onTap = { showFlights = true },
                modifier = Modifier.weight(1f),
            )
            SegmentTab(
                label = stringResource(R.string.travel_segment_hotels),
                selected = !showFlights,
                onTap = { showFlights = false },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        AnimatedContent(
            targetState = showFlights,
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
            label = "travel-bundle",
        ) { flights ->
            if (flights) {
                FlightsCarouselCard(rawJson = flightsJson, onChangeDates = onChangeDates)
            } else {
                HotelsCarouselCard(rawJson = hotelsJson)
            }
        }
    }
}

@Composable
private fun SegmentTab(
    label: String,
    selected: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) SegmentSelected else Color.Transparent)
            .bounceClick(onClick = onTap)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else SegmentIdleText,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
