package com.mermela.nearby.ui.screens.travel.explore3d

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.android.gms.maps3d.GoogleMap3D
import com.google.android.gms.maps3d.Map3DView
import com.google.android.gms.maps3d.OnCameraAnimationEndListener
import com.google.android.gms.maps3d.OnMap3DViewReadyCallback
import com.google.android.gms.maps3d.OnMapSteadyListener
import com.google.android.gms.maps3d.model.AltitudeMode
import com.google.android.gms.maps3d.model.Camera
import com.google.android.gms.maps3d.model.CollisionBehavior
import com.google.android.gms.maps3d.model.camera
import com.google.android.gms.maps3d.model.flyAroundOptions
import com.google.android.gms.maps3d.model.flyToOptions
import com.google.android.gms.maps3d.model.latLngAltitude
import com.google.android.gms.maps3d.model.markerOptions
import com.google.android.gms.maps3d.model.polylineOptions
import com.mermela.nearby.domain.model.LatLng

data class PreviewStop(val name: String, val point: LatLng)

private enum class Phase { Loading, Ready, Error }

/**
 * Full-screen "Explore in 3D": Google photorealistic 3D Maps over the selected
 * trip day — route polyline + stop markers + an automated fly-to/orbit tour
 * through the day's stops. Separate screen (no Mapbox) per Google ToS.
 */
@Composable
fun Explore3DOverlay(
    title: String,
    subtitle: String,
    stops: List<PreviewStop>,
    routePoints: List<LatLng>,
    onClose: () -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false, decorFitsSystemWindows = false),
    ) {
        var phase by remember { mutableStateOf(Phase.Loading) }
        val lifecycleOwner = LocalLifecycleOwner.current
        val mapView = remember { mutableStateOf<Map3DView?>(null) }

        // Edge-to-edge full screen: fill the window and draw behind the system bars.
        val dialogView = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.SideEffect {
            (dialogView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let { w ->
                w.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
                w.statusBarColor = android.graphics.Color.TRANSPARENT
                w.navigationBarColor = android.graphics.Color.TRANSPARENT
            }
        }

        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    Map3DView(ctx).also { view ->
                        mapView.value = view
                        view.onCreate(null)
                        // The host is already RESUMED when the dialog opens, so the
                        // lifecycle observer won't replay ON_RESUME on a reopen —
                        // resume explicitly or the new view never authenticates.
                        view.onResume()
                        view.getMap3DViewAsync(object : OnMap3DViewReadyCallback {
                            override fun onMap3DViewReady(map: GoogleMap3D) {
                                setupExplore3D(map, stops, routePoints) {
                                    // Add geometry only once the map is fully loaded —
                                    // markers added in onReady get dropped on the first
                                    // (cold) map init.
                                    addGeometry(map, stops, routePoints)
                                    phase = Phase.Ready
                                    runTour(map, stops)
                                }
                            }
                            override fun onError(error: Exception) {
                                phase = Phase.Error
                            }
                        })
                    }
                },
            )

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> mapView.value?.onResume()
                        Lifecycle.Event.ON_PAUSE -> mapView.value?.onPause()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    mapView.value?.onPause()
                    mapView.value?.onDestroy()
                }
            }

            if (phase == Phase.Loading) {
                Column(
                    modifier = Modifier.fillMaxSize().background(Color.Black),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(40.dp))
                    androidx.compose.foundation.layout.Spacer(Modifier.size(16.dp))
                    Text("3D harita yükleniyor…", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
            if (phase == Phase.Error) {
                Text(
                    "Bu konum için 3D görünüm şu an kullanılamıyor.",
                    color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 40.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 48.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (subtitle.isNotBlank()) {
                        Text(subtitle, color = Color.White.copy(alpha = 0.82f), fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f))
                        .clickable { mapView.value?.let { runCatching { it.getMap3DViewAsync(object : OnMap3DViewReadyCallback { override fun onMap3DViewReady(m: GoogleMap3D) { m.stopCameraAnimation() } }) } }; onClose() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Kapat", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

// Add geometry + an overview camera (so destination tiles start loading), then
// fire [onFirstSteady] once the map has actually loaded + settled.
private fun setupExplore3D(
    map: GoogleMap3D,
    stops: List<PreviewStop>,
    routePoints: List<LatLng>,
    onFirstSteady: () -> Unit,
) {
    runCatching {
        val focus = stops.firstOrNull()?.point ?: routePoints.firstOrNull()
        if (focus != null) {
            map.setCamera(camera {
                center = latLngAltitude { latitude = focus.latitude; longitude = focus.longitude; altitude = 0.0 }
                tilt = 45.0
                range = 2400.0
                heading = 0.0
            })
        }
        var started = false
        map.setOnMapSteadyListener(
            OnMapSteadyListener { steady ->
                if (steady && !started) {
                    started = true
                    onFirstSteady()
                }
            },
        )
    }
}

private fun addGeometry(map: GoogleMap3D, stops: List<PreviewStop>, routePoints: List<LatLng>) {
    runCatching {
        if (routePoints.size >= 2) {
            map.addPolyline(
                polylineOptions {
                    path = routePoints.map { latLngAltitude { latitude = it.latitude; longitude = it.longitude; altitude = 0.0 } }
                    strokeColor = android.graphics.Color.parseColor("#4285F4")
                    strokeWidth = 9.0
                    altitudeMode = AltitudeMode.CLAMP_TO_GROUND
                },
            )
        }
        stops.forEach { s ->
            map.addMarker(
                markerOptions {
                    position = latLngAltitude { latitude = s.point.latitude; longitude = s.point.longitude; altitude = 0.0 }
                    label = s.name
                    altitudeMode = AltitudeMode.CLAMP_TO_GROUND
                    collisionBehavior = CollisionBehavior.REQUIRED
                    isDrawnWhenOccluded = true
                },
            )
        }
    }
}

private fun runTour(map: GoogleMap3D, stops: List<PreviewStop>) {
    runCatching {
        if (stops.isEmpty()) return@runCatching
        fun cameraAt(p: LatLng): Camera = camera {
            center = latLngAltitude { latitude = p.latitude; longitude = p.longitude; altitude = 0.0 }
            tilt = 67.0
            range = 380.0
            heading = 25.0
        }
        var idx = 0
        var orbiting = false
        map.setCameraAnimationEndListener(
            OnCameraAnimationEndListener {
                runCatching {
                    if (!orbiting) {
                        orbiting = true
                        map.flyCameraAround(flyAroundOptions { center = cameraAt(stops[idx].point); durationInMillis = 7000; rounds = 0.55 })
                    } else {
                        idx++
                        if (idx < stops.size) {
                            orbiting = false
                            map.flyCameraTo(flyToOptions { endCamera = cameraAt(stops[idx].point); durationInMillis = 2800 })
                        }
                    }
                }
            },
        )
        map.flyCameraTo(flyToOptions { endCamera = cameraAt(stops[0].point); durationInMillis = 3200 })
    }
}
