package com.mermela.nearby.ui.screens.roam

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mapbox.geojson.Point
import com.mapbox.maps.AnnotatedFeature
import com.mapbox.maps.ViewAnnotationOptions
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.MapViewportState
import com.mapbox.maps.extension.compose.annotation.ViewAnnotation
import com.mapbox.maps.extension.compose.annotation.generated.PolylineAnnotation
import com.mapbox.maps.extension.compose.style.standard.MapboxStandardStyle
import com.mapbox.maps.plugin.gestures.gestures
import com.mermela.nearby.data.remote.dto.nearby.RoamDiscoveryDto
import com.mermela.nearby.domain.model.PlaceCategory
import com.mermela.nearby.ui.theme.PrimaryBlue

private val Rausch = Color(0xFFFF385C)

@Composable
fun RoamMap(
    viewportState: MapViewportState,
    routePoints: List<Point>,
    discoveries: List<RoamDiscoveryDto>,
    modifier: Modifier = Modifier,
    userLocation: Point? = null,
    interactive: Boolean = true,
    logoBottomPadding: Dp = 12.dp,
    onMarkerTap: (RoamDiscoveryDto) -> Unit = {},
) {
    MapboxMap(
        modifier = modifier.fillMaxSize(),
        mapViewportState = viewportState,
        style = { MapboxStandardStyle() },
        compass = {},
        scaleBar = {},
        logo = { Logo(contentPadding = PaddingValues(start = 8.dp, bottom = logoBottomPadding)) },
        attribution = { Attribution(contentPadding = PaddingValues(start = 8.dp, bottom = logoBottomPadding)) },
    ) {
        if (!interactive) {
            MapEffect(Unit) { mapView ->
                mapView.gestures.updateSettings {
                    scrollEnabled = false
                    pinchToZoomEnabled = false
                    rotateEnabled = false
                    pitchEnabled = false
                    doubleTapToZoomInEnabled = false
                    quickZoomEnabled = false
                }
            }
        }

        if (routePoints.size >= 2) {
            PolylineAnnotation(points = routePoints) {
                lineColor = PrimaryBlue
                lineWidth = 6.0
            }
        }

        userLocation?.let { loc ->
            ViewAnnotation(
                options = ViewAnnotationOptions.Builder()
                    .annotatedFeature(AnnotatedFeature(loc))
                    .allowOverlap(true)
                    .build(),
            ) {
                RoamUserDot()
            }
        }

        discoveries.forEach { d ->
            val la = d.lat ?: return@forEach
            val ln = d.lng ?: return@forEach
            key(d.id, la, ln) {
                ViewAnnotation(
                    options = ViewAnnotationOptions.Builder()
                        .annotatedFeature(AnnotatedFeature(Point.fromLngLat(ln, la)))
                        .allowOverlap(true)
                        .build(),
                ) {
                    Box(modifier = Modifier.clickable { onMarkerTap(d) }) {
                        RoamMapMarker(PlaceCategory.fromLabel(d.category))
                    }
                }
            }
        }
    }
}

@Composable
private fun RoamMapMarker(category: PlaceCategory) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .shadow(elevation = 4.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(Rausch),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = category.markerIcon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun RoamUserDot() {
    Box(
        modifier = Modifier
            .size(22.dp)
            .shadow(elevation = 3.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(Color.White)
            .padding(4.dp)
            .clip(CircleShape)
            .background(PrimaryBlue),
    )
}
