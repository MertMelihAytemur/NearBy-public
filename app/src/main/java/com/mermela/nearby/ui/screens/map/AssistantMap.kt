package com.mermela.nearby.ui.screens.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mapbox.android.gestures.MoveGestureDetector
import com.mapbox.geojson.Point
import com.mapbox.maps.AnnotatedFeature
import com.mapbox.maps.ViewAnnotationOptions
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.MapViewportState
import com.mapbox.maps.extension.compose.annotation.ViewAnnotation
import com.mapbox.maps.extension.compose.style.standard.MapboxStandardStyle
import com.mapbox.maps.plugin.gestures.OnMoveListener
import com.mapbox.maps.plugin.gestures.gestures
import com.mermela.nearby.R
import com.mermela.nearby.domain.MarkerState

@Composable
fun AssistantMap(
    mapViewportState: MapViewportState,
    markers: List<MarkerState>,
    hasLocationPermission: Boolean,
    isLocationServicesEnabled: Boolean,
    userLocation: Point?,
    onMarkerTap: (MarkerState) -> Unit,
    onLocationFabTap: () -> Unit,
    onUserMapGesture: () -> Unit,
    modifier: Modifier = Modifier,
    bottomFabPadding: Dp = 96.dp,
    onMapLoaded: () -> Unit = {},
) {
    Box(modifier = modifier.fillMaxSize()) {
        MapboxMap(
            modifier = Modifier.fillMaxSize(),
            mapViewportState = mapViewportState,
            style = { MapboxStandardStyle() },
            // Compass + scale bar fully off (they popped up over the chat
            // sheet on rotate). Logo + attribution are required by Mapbox
            // ToS — keep them, lifted above the sheet peek so they're not
            // occluded (mirrors the old GoogleMap contentPadding trick).
            compass = {},
            scaleBar = {},
            logo = { Logo(contentPadding = PaddingValues(start = 8.dp, bottom = bottomFabPadding)) },
            attribution = { Attribution(contentPadding = PaddingValues(start = 8.dp, bottom = bottomFabPadding)) },
        ) {
            // User-driven pan/zoom → collapse the sheet. addOnMoveListener
            // only fires for real touch gestures, not our programmatic
            // flyTo, so it's the clean discriminator the Google build got
            // from CameraMoveStartedReason.GESTURE. onMapLoaded is fired
            // here because MapEffect runs once the MapView is live.
            MapEffect(Unit) { mapView ->
                onMapLoaded()
                mapView.gestures.addOnMoveListener(object : OnMoveListener {
                    override fun onMoveBegin(detector: MoveGestureDetector) = onUserMapGesture()
                    override fun onMove(detector: MoveGestureDetector): Boolean = false
                    override fun onMoveEnd(detector: MoveGestureDetector) {}
                })
            }

            markers.forEach { m ->
                key(m.placeId, m.latitude, m.longitude) {
                    ViewAnnotation(
                        options = ViewAnnotationOptions.Builder()
                            .annotatedFeature(AnnotatedFeature(Point.fromLngLat(m.longitude, m.latitude)))
                            .allowOverlap(true)
                            .build(),
                    ) {
                        AssistantMarkerPin(marker = m, onTap = { onMarkerTap(m) })
                    }
                }
            }

            if (hasLocationPermission && userLocation != null) {
                ViewAnnotation(
                    options = ViewAnnotationOptions.Builder()
                        .annotatedFeature(AnnotatedFeature(userLocation))
                        .allowOverlap(true)
                        .build(),
                ) {
                    AssistantUserPuck()
                }
            }
        }

        val locationReady = hasLocationPermission && isLocationServicesEnabled
        FloatingActionButton(
            onClick = onLocationFabTap,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = bottomFabPadding)
                .size(48.dp),
            shape = CircleShape,
            containerColor = Color.White,
            contentColor = com.mermela.nearby.ui.theme.PrimaryBlue,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 6.dp,
                pressedElevation = 8.dp,
                focusedElevation = 6.dp,
                hoveredElevation = 6.dp,
            ),
        ) {
            Icon(
                imageVector = if (locationReady) Icons.Filled.MyLocation else Icons.Filled.LocationOff,
                contentDescription = stringResource(R.string.app_name),
            )
        }
    }
}

internal const val DEFAULT_ZOOM = 13.0
internal val ISTANBUL_DEFAULT: Point = Point.fromLngLat(28.9784, 41.0082)
