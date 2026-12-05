package com.mermela.nearby.ui.screens.roam

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.plugin.animation.MapAnimationOptions
import com.mermela.nearby.R
import com.mermela.nearby.data.remote.dto.nearby.RoamDiscoveryDto

private val PageBg = Color(0xFFF7F7F7)
private val CardBg = Color.White
private val PrimaryBlue = Color(0xFF4285F4)
private val Hairline = Color(0xFFEBEBEB)
private val TextPrimary = Color(0xFF1A1A2E)
private val TextSecondary = Color(0xFF444452)
private val TextMuted = Color(0xFF717171)
private val Rausch = Color(0xFFFF385C)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoamHistoryMapScreen(
    onNavigateBack: () -> Unit,
    viewModel: RoamHistoryMapViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    var selected by remember { mutableStateOf<RoamDiscoveryDto?>(null) }
    var wipeDialogVisible by remember { mutableStateOf(false) }

    val mapViewportState = rememberMapViewportState()
    val hasData = state.discoveries.isNotEmpty()

    LaunchedEffect(state.discoveries) {
        if (!hasData) return@LaunchedEffect
        val pts = state.discoveries.mapNotNull { d ->
            val la = d.lat;
            val ln = d.lng
            if (la != null && ln != null) Point.fromLngLat(ln, la) else null
        }
        runCatching {
            if (pts.size == 1) {
                mapViewportState.flyTo(
                    CameraOptions.Builder().center(pts.first()).zoom(15.0).build(),
                    MapAnimationOptions.Builder().duration(300L).build(),
                )
            } else if (pts.size > 1) {
                val cam = mapViewportState.cameraForCoordinates(
                    pts, CameraOptions.Builder().build(),
                    EdgeInsets(80.0, 80.0, 80.0, 80.0), null, null,
                )
                mapViewportState.flyTo(cam, MapAnimationOptions.Builder().duration(300L).build())
            }
        }
    }

    Column(modifier = Modifier
        .fillMaxSize()
        .background(PageBg)) {
        TopBar(
            onBack = onNavigateBack,
            onDeleteAll = { wipeDialogVisible = true },
            deleteEnabled = hasData && !state.isWiping,
        )

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.isLoading && !hasData -> {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFE9EAEE)))
                }

                !hasData -> EmptyState()
                else -> {
                    RoamMap(
                        viewportState = mapViewportState,
                        routePoints = emptyList(),
                        discoveries = state.discoveries,
                        onMarkerTap = { selected = it },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    selected?.let { d ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selected = null },
            sheetState = sheetState,
            containerColor = CardBg,
        ) {
            DiscoveryDetailContent(discovery = d)
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }

    if (wipeDialogVisible) {
        AlertDialog(
            onDismissRequest = { if (!state.isWiping) wipeDialogVisible = false },
            title = {
                Text(
                    text = stringResource(R.string.roam_wipe_dialog_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.roam_wipe_dialog_message),
                    color = TextMuted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.wipeHistory { ok ->
                            wipeDialogVisible = false
                            if (ok) selected = null
                        }
                    },
                    enabled = !state.isWiping,
                    colors = ButtonDefaults.buttonColors(containerColor = Rausch),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (state.isWiping) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.roam_wipe_dialog_confirm),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            },
            dismissButton = {
                if (!state.isWiping) {
                    TextButton(onClick = { wipeDialogVisible = false }) {
                        Text(stringResource(R.string.cancel), color = TextMuted)
                    }
                }
            },
            containerColor = CardBg,
            shape = RoundedCornerShape(20.dp),
        )
    }
}

@Composable
private fun TopBar(
    onBack: () -> Unit,
    onDeleteAll: () -> Unit,
    deleteEnabled: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBg)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = null,
                    tint = TextPrimary,
                )
            }
            Text(
                text = stringResource(R.string.roam_history_map_title),
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDeleteAll,
                enabled = deleteEnabled,
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteSweep,
                    contentDescription = null,
                    tint = if (deleteEnabled) Rausch else TextMuted,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Hairline),
        )
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(PrimaryBlue.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Explore,
                contentDescription = null,
                tint = PrimaryBlue,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.roam_history_map_empty_title),
            color = TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.roam_history_map_empty_body),
            color = TextMuted,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun DiscoveryDetailContent(discovery: RoamDiscoveryDto) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        if (!discovery.photo.isNullOrBlank()) {
            AsyncImage(
                model = discovery.photo,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
        Text(
            text = discovery.name,
            color = TextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        if (!discovery.category.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = discovery.category,
                color = PrimaryBlue,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (!discovery.address.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = discovery.address,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }
        }
        if (discovery.rating != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(
                    R.string.roam_history_map_rating,
                    discovery.rating,
                    discovery.ratingCount ?: 0,
                ),
                color = TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(
                R.string.roam_history_map_discovered_at,
                formatDateShort(discovery.discoveredAt),
            ),
            color = TextMuted,
            fontSize = 12.sp,
        )
    }
}

private fun formatDateShort(iso: String): String {
    return runCatching {
        val instant = java.time.Instant.parse(iso)
        val zoned = instant.atZone(java.time.ZoneId.systemDefault())
        zoned.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm"))
    }.getOrDefault(iso)
}
