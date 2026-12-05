package com.mermela.nearby.ui.screens.favorites

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlin.math.floor
import kotlin.math.pow

/** A single map pin: stable id, position, optional thumbnail. */
internal data class MapMarkerItem(
    val id: String,
    val lat: Double,
    val lng: Double,
    val thumbnailUrl: String?,
)

/** A group of [MapMarkerItem]s sharing a grid cell at the current zoom. */
internal data class MarkerCluster(
    val lat: Double,
    val lng: Double,
    val members: List<MapMarkerItem>,
)

/**
 * Grid-based clustering: bucket items into a lat/lng cell whose size shrinks
 * with zoom, so far-out views group nearby pins and zooming in splits them.
 * Cluster position is the member centroid.
 */
internal fun clusterMarkers(items: List<MapMarkerItem>, zoom: Double): List<MarkerCluster> {
    if (items.isEmpty()) return emptyList()
    val cell = (90.0 / 2.0.pow(zoom.coerceIn(1.0, 22.0))).coerceAtLeast(1e-7)
    return items.groupBy {
        val gx = floor(it.lng / cell).toLong()
        val gy = floor(it.lat / cell).toLong()
        gx to gy
    }.values.map { members ->
        MarkerCluster(
            lat = members.map { it.lat }.average(),
            lng = members.map { it.lng }.average(),
            members = members,
        )
    }
}

/**
 * NestedScrollConnection that swallows leftover vertical scroll so an inner
 * Lazy list never bubbles it up to a BottomSheetScaffold's anchored drag —
 * the sheet then only drags from its top handle while the list scrolls freely.
 */
@Composable
internal fun rememberKeepScrollInBody(): NestedScrollConnection = remember {
    object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
            Offset(0f, available.y)
        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
            Velocity(0f, available.y)
    }
}
