package com.mermela.nearby.ui.screens.sheet

import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Three-snap bottom sheet inspired by Google Maps and Mert's reference
 * implementation at MertMelihAytemur/GoogleMapsStyleBottomSheet.
 *
 * Built on Compose foundation's [AnchoredDraggableState] rather than
 * Material 3's [androidx.compose.material3.BottomSheetScaffold] because
 * the scaffold ships only two anchors (PartiallyExpanded + Expanded);
 * we need three so the sheet at HALF still leaves the map ~half visible.
 *
 * Anchors are expressed as fractions of the container height (so the
 * sheet adapts to different device sizes) plus a fixed peek height in
 * dp for the always-visible input bar.
 */
/**
 * Two resting positions for the assistant's map-backed bottom sheet.
 *
 *   Closed → minimal peek (drag handle + persistent header, no input bar)
 *   Full   → chat fills the available container — top bar reserve
 *            stays visible because [AssistantSurface] insets the
 *            sheet container by the top bar height
 *
 * Mert pass (2026-05-17): the intermediate Half state was removed in
 * favour of a simple open/closed model — partial drag positions still
 * settle to the nearest endpoint via the underlying
 * [AnchoredDraggableState] thresholds.
 */
enum class MapSheetValue { Closed, Full }

@OptIn(ExperimentalFoundationApi::class)
@Stable
class MapSheetState internal constructor(
    initialValue: MapSheetValue,
    internal val peekHeight: Dp,
    /**
     * Reserved space at the top of the container that the Full
     * anchor never crosses — used by [com.mermela.nearby.assistant.ui.
     * AssistantSurface] to leave the floating top bar (+ status
     * bars) visible behind the sheet at its tallest snap. The map
     * underneath stays full-bleed; only the sheet's anchor is
     * inset.
     */
    internal val fullTopReserve: Dp,
) {

    /** Underlying foundation state — exposed for the modifier; tests can poke it. */
    val draggable = AnchoredDraggableState(
        initialValue = initialValue,
        positionalThreshold = { distance: Float -> distance * POSITIONAL_THRESHOLD_FRACTION },
        velocityThreshold = { VELOCITY_THRESHOLD_PX_PER_S },
        snapAnimationSpec = tween(durationMillis = SNAP_DURATION_MS),
        decayAnimationSpec = exponentialDecay(),
        confirmValueChange = { true },
    )

    /** True once [updateAnchors] has been called with a real container size. */
    val anchorsReady: Boolean get() = draggable.anchors.size > 0

    /** The anchor the sheet is currently settled at. */
    val currentValue: MapSheetValue get() = draggable.currentValue

    /** The anchor the sheet is currently animating toward. */
    val targetValue: MapSheetValue get() = draggable.targetValue

    /**
     * Vertical pixel offset of the sheet's top edge from the container's
     * top. Returns NaN before [updateAnchors] has been called; callers
     * must guard with [anchorsReady].
     */
    val offset: Float get() = draggable.offset

    /** Animate to the given snap point. No-op if anchors aren't ready yet. */
    suspend fun animateTo(value: MapSheetValue) {
        if (!anchorsReady) return
        draggable.animateTo(value)
    }

    /** Snap without animation — useful for first-frame state restoration. */
    suspend fun snapTo(value: MapSheetValue) {
        if (!anchorsReady) return
        draggable.snapTo(value)
    }

    /**
     * Recomputes anchor pixel positions for the given container height.
     * Idempotent — the underlying state diffs against existing anchors.
     * Safe to call from a [SideEffect] every recomposition.
     */
    internal fun updateAnchors(
        containerHeightPx: Float,
        peekHeightPx: Float,
        fullTopReservePx: Float,
    ) {
        if (containerHeightPx <= 0f) return
        val anchors = DraggableAnchors {
            MapSheetValue.Closed at (containerHeightPx - peekHeightPx)
            MapSheetValue.Full at fullTopReservePx.coerceAtLeast(0f)
        }
        draggable.updateAnchors(anchors)
    }

    companion object {
        // Calibrated to feel close to Google Maps' sheet: a release past
        // ~half the gap to the next anchor commits; a fling above 800px/s
        // (~125dp/s on most devices) commits regardless of distance.
        private const val POSITIONAL_THRESHOLD_FRACTION = 0.5f
        private const val VELOCITY_THRESHOLD_PX_PER_S = 800f
        private const val SNAP_DURATION_MS = 280

        /** Saver that preserves the settled anchor across config changes. */
        fun saver(
            peekHeight: Dp,
            fullTopReserve: Dp,
        ): Saver<MapSheetState, MapSheetValue> = Saver(
            save = { it.currentValue },
            restore = { restored ->
                MapSheetState(
                    initialValue = restored,
                    peekHeight = peekHeight,
                    fullTopReserve = fullTopReserve,
                )
            },
        )
    }
}

@Composable
fun rememberMapSheetState(
    initialValue: MapSheetValue = MapSheetValue.Closed,
    peekHeight: Dp = 88.dp,
    fullTopReserve: Dp = 0.dp,
): MapSheetState = rememberSaveable(
    saver = MapSheetState.saver(peekHeight, fullTopReserve),
) {
    MapSheetState(initialValue, peekHeight, fullTopReserve)
}

/**
 * Layout primitive: backdrop ([content]) with a draggable bottom sheet
 * ([sheetContent]) over it. Three snaps driven by [state].
 *
 * Container sizing uses [BoxWithConstraints] so anchors can be installed
 * synchronously during the first measure pass — without this, the sheet
 * has no anchors for one frame, drag gestures are silently rejected
 * and `state.animateTo(Half)` becomes a no-op (causing both "drag does
 * nothing" and "tap-to-expand does nothing" on a cold cold start).
 *
 * Drag detection lives on a dedicated handle area at the top of the
 * sheet, NOT the whole Surface. The chat input and the message
 * LazyColumn underneath consume vertical drag for their own purposes
 * (text field scrolling, list scrolling) — putting the draggable on
 * the parent would race with them. Google Maps uses the same split.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MapSheet(
    state: MapSheetState,
    sheetContent: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    sheetContainerColor: Color = MaterialTheme.colorScheme.surface,
    sheetContentColor: Color = MaterialTheme.colorScheme.onSurface,
    sheetShape: Shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    sheetShadowElevation: Dp = 8.dp,
    dragHandle: @Composable (() -> Unit)? = { DefaultDragHandle() },
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val peekHeightPx = with(density) { state.peekHeight.toPx() }
    val fullTopReservePx = with(density) { state.fullTopReserve.toPx() }
    var containerHeightPx by remember { mutableFloatStateOf(0f) }

    Box(modifier = modifier.fillMaxSize()) {
        // Anchors install in a content-less BoxWithConstraints so the backdrop +
        // sheet compose in the normal pass — inside the SubcomposeLayout their
        // content stayed stale until a remeasure (drag). SideEffect keeps the
        // cold-start synchronous anchor install (drag/animateTo work first frame).
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val measured = constraints.maxHeight.toFloat()
            SideEffect {
                containerHeightPx = measured
                state.updateAnchors(measured, peekHeightPx, fullTopReservePx)
            }
        }

        content()

        if (containerHeightPx > 0f) {
            // Sheet position. Before anchors are installed offset() is NaN — we
            // park the sheet at PEEK so it doesn't flash at y=0.
            val rawOffset = state.offset
            val offsetY = if (rawOffset.isNaN()) {
                (containerHeightPx - peekHeightPx).coerceAtLeast(0f)
            } else {
                rawOffset.coerceIn(0f, containerHeightPx)
            }
            val sheetPx = (containerHeightPx - offsetY).coerceAtLeast(peekHeightPx)
            val sheetHeightDp = with(density) { sheetPx.toDp() }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(sheetHeightDp)
                    .offset { IntOffset(x = 0, y = offsetY.roundToInt()) },
                color = sheetContainerColor,
                contentColor = sheetContentColor,
                shape = sheetShape,
                shadowElevation = sheetShadowElevation,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (dragHandle != null) {
                        // Drag-only zone — full-width and tall enough (~40dp) to be
                        // easy to grab. The handle's draw is its visual; the Modifier
                        // makes the entire row swipable while leaving the body's
                        // tap/scroll handling untouched.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .anchoredDraggable(state.draggable, Orientation.Vertical),
                            contentAlignment = Alignment.Center,
                        ) {
                            dragHandle()
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        content = sheetContent,
                    )
                }
            }
        }
    }
}

/**
 * Default 32×4 pill drag indicator, wrapped in a ~40dp tall hit area.
 * The hit area is the [Box] inside [MapSheet]; this composable just
 * supplies the pill drawable.
 */
@Composable
fun DefaultDragHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 4.dp)
                .background(
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(2.dp),
                ),
        )
    }
}
