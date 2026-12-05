package com.mermela.nearby.ui.screens.map

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Attractions
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.CarRepair
import androidx.compose.material.icons.filled.Church
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Museum
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wc
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.domain.MarkerState as DomainMarkerState
import com.mermela.nearby.domain.model.PlaceCategory

private val Rausch = Color(0xFFFF385C)
private val PuckBlue = Color(0xFF1A73E8)
private val PillBlack = Color(0xFF1A1A1A)

/**
 * Compose marker pin rendered inside a Mapbox `ViewAnnotation`,
 * anchored on the place coordinate. Filled circle (Rausch, or blue
 * for an anchor) with a white Material category icon — the same
 * visual language the Google build drew into a BitmapDescriptor.
 * Highlighted / anchor pins get a white ring + larger size so the
 * focused pin reads above its neighbours. Selection-layer markers
 * (search-bar pick) render as a label pill above a teardrop.
 */
@Composable
fun AssistantMarkerPin(
    marker: DomainMarkerState,
    onTap: () -> Unit,
) {
    if (marker.layer == DomainMarkerState.SELECTION_LAYER) {
        SelectionPin(label = marker.name, onTap = onTap)
        return
    }

    // ChatGPT-maps style: flat black stadium pill, white category icon +
    // rating. Selected inverts (white pill, black content) so the picked
    // pin pops against its black neighbours. No shadow / elevation.
    val selected = marker.highlighted
    val emphasized = selected || marker.isAnchor
    val bg = if (selected) Color.White else PillBlack
    val fg = if (selected) PillBlack else Color.White
    val borderColor = if (selected) PillBlack else Color.White
    val iconSize = if (emphasized) 16.dp else 13.dp
    val textSize = if (emphasized) 13.sp else 12.sp
    val rating = marker.rating?.takeIf { it > 0.0 }?.let { "%.1f".format(it) }
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .padding(1.dp)
            .clip(shape)
            .background(bg)
            .border(1.5.dp, borderColor, shape)
            .clickable(onClick = onTap)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = resolveCategory(marker).materialIcon,
            contentDescription = marker.name,
            tint = fg,
            modifier = Modifier.size(iconSize),
        )
        if (rating != null) {
            Spacer(Modifier.width(3.dp))
            Text(
                text = rating,
                color = fg,
                fontSize = textSize,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SelectionPin(label: String, onTap: () -> Unit) {
    androidx.compose.foundation.layout.Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onTap),
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White,
        ) {
            Text(
                text = label,
                color = Color(0xFF222222),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = label,
            tint = Rausch,
            modifier = Modifier.size(36.dp),
        )
    }
}

/**
 * "You are here" puck — pulsing rings + dot. Positioned by the
 * enclosing ViewAnnotation on the user's coordinate, so (unlike the
 * Google build) it needs no manual camera projection; the pulse runs
 * in a fixed-size Canvas.
 */
@Composable
fun AssistantUserPuck() {
    val infinite = rememberInfiniteTransition(label = "user-puck-pulse")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "user-puck-phase",
    )
    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val dotR = 7.dp.toPx()
            val borderW = 3.dp.toPx()
            val pulseMin = 8.dp.toPx()
            val pulseMax = 20.dp.toPx()

            val r1 = pulseMin + (pulseMax - pulseMin) * phase
            drawCircle(PuckBlue.copy(alpha = (1f - phase) * 0.35f), radius = r1, center = c)
            val phase2 = (phase + 0.5f) % 1f
            val r2 = pulseMin + (pulseMax - pulseMin) * phase2
            drawCircle(PuckBlue.copy(alpha = (1f - phase2) * 0.35f), radius = r2, center = c)

            drawCircle(Color.Black.copy(alpha = 0.2f), radius = dotR + borderW / 2f, center = c.copy(y = c.y + 1.5f))
            drawCircle(Color.White, radius = dotR + borderW / 2f, center = c)
            drawCircle(PuckBlue, radius = dotR, center = c)
        }
    }
}

/**
 * Prefer the server-resolved category (string enum name). Fall back
 * to client-side keyword resolution from placeType for older server
 * builds + selection-layer paths that never went through the resolver.
 */
private fun resolveCategory(marker: DomainMarkerState): PlaceCategory {
    val byCode = marker.category?.let { code ->
        runCatching { PlaceCategory.valueOf(code) }.getOrNull()
    }
    return byCode ?: PlaceCategory.fromLabel(marker.placeType)
}

private val PlaceCategory.materialIcon: ImageVector
    get() = when (this) {
        PlaceCategory.RECOMMENDED -> Icons.Filled.Star
        PlaceCategory.HOTEL -> Icons.Filled.Hotel
        PlaceCategory.CAMPING -> Icons.Filled.Forest
        PlaceCategory.GAS_STATION -> Icons.Filled.LocalGasStation
        PlaceCategory.AUTO_SERVICE -> Icons.Filled.CarRepair
        PlaceCategory.PHARMACY -> Icons.Filled.LocalPharmacy
        PlaceCategory.ATM -> Icons.Filled.LocalAtm
        PlaceCategory.BANK -> Icons.Filled.AccountBalance
        PlaceCategory.HOSPITAL -> Icons.Filled.LocalHospital
        PlaceCategory.MARKET -> Icons.Filled.LocalGroceryStore
        PlaceCategory.PARKING -> Icons.Filled.LocalParking
        PlaceCategory.RESTROOM -> Icons.Filled.Wc
        PlaceCategory.MUSEUM -> Icons.Filled.Museum
        PlaceCategory.ART_GALLERY -> Icons.Filled.Palette
        PlaceCategory.LIBRARY -> Icons.Filled.LocalLibrary
        PlaceCategory.BOOK_STORE -> Icons.Filled.MenuBook
        PlaceCategory.RELIGIOUS_PLACES -> Icons.Filled.Church
        PlaceCategory.RESTAURANT -> Icons.Filled.Restaurant
        PlaceCategory.SHOPPING -> Icons.Filled.ShoppingBag
        PlaceCategory.BEAUTY_HAIR -> Icons.Filled.ContentCut
        PlaceCategory.SPA -> Icons.Filled.Spa
        PlaceCategory.COFFEE -> Icons.Filled.LocalCafe
        PlaceCategory.BAKERY -> Icons.Filled.BakeryDining
        PlaceCategory.ATTRACTION -> Icons.Filled.Attractions
        PlaceCategory.BEACH -> Icons.Filled.BeachAccess
        PlaceCategory.PARK -> Icons.Filled.Park
        PlaceCategory.DOG_PARK -> Icons.Filled.Pets
        PlaceCategory.NIGHTLIFE -> Icons.Filled.LocalBar
        PlaceCategory.CINEMA -> Icons.Filled.LocalMovies
        PlaceCategory.GYM -> Icons.Filled.FitnessCenter
    }
