package com.mermela.nearby.ui.screens.roam

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mermela.nearby.R
import com.mermela.nearby.core.roam.RoamSessionService

private val CardBg = Color.White
private val PrimaryBlue = Color(0xFF4285F4)
private val TextPrimary = Color(0xFF1A1A2E)
private val TextMuted = Color(0xFF717171)
private val SwitchOffTrack = Color(0xFFD9D9D9)

@Composable
fun RoamModeCard(
    onOpenTimeline: (sessionId: String) -> Unit = {},
    onOpenLive: (sessionId: String) -> Unit = {},
    viewModel: RoamModeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var sheetVisible by remember { mutableStateOf(false) }
    var confirmOffVisible by remember { mutableStateOf(false) }
    var consentDialogVisible by remember { mutableStateOf(false) }
    var infoDialogVisible by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var permStep by remember { mutableStateOf(computeRoamPermissionStep(context)) }
    var permDialogVisible by remember { mutableStateOf(false) }
    val isOn = state.activeSession != null
    val lifecycleOwner = LocalLifecycleOwner.current

    val openSheetGated = {
        viewModel.checkConsent { active ->
            if (active) sheetVisible = true else consentDialogVisible = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permStep = computeRoamPermissionStep(context)
                if (permDialogVisible && permStep == RoamPermissionStep.DONE) {
                    permDialogVisible = false
                    openSheetGated()
                }
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CardBg,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoamCompassIcon(active = isOn)
                Spacer(modifier = Modifier.width(14.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (isOn) {
                                Modifier.clickable {
                                    state.activeSession?.id?.let(onOpenLive)
                                }
                            } else {
                                Modifier
                            }
                        ),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.roam_card_title),
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        androidx.compose.material3.IconButton(
                            onClick = { infoDialogVisible = true },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Outlined.Info,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.size(2.dp))
                    if (state.activeSession != null) {
                        ActiveRoamSubtitle(
                            endsAtIso = state.activeSession!!.endsAt,
                            discoveryCount = state.activeSession!!.discoveryCount,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.roam_card_subtitle_off),
                            color = TextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = isOn,
                    enabled = !state.isStarting && !state.isStopping,
                    onCheckedChange = { wantOn ->
                        if (wantOn) {
                            val step = computeRoamPermissionStep(context)
                            permStep = step
                            if (step == RoamPermissionStep.DONE) {
                                openSheetGated()
                            } else {
                                permDialogVisible = true
                            }
                        } else {
                            confirmOffVisible = true
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = PrimaryBlue,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = SwitchOffTrack,
                        uncheckedBorderColor = SwitchOffTrack,
                    ),
                )
            }
            if (isOn) {
                val cats = state.activeSession?.categories.orEmpty()
                if (cats.isNotEmpty()) {
                    Spacer(modifier = Modifier.size(10.dp))
                    CategoryChipsRow(cats)
                }
            }
        }
    }

    if (sheetVisible) {
        RoamSetupSheet(
            isStarting = state.isStarting,
            onDismiss = { sheetVisible = false },
            onStart = { cats, radius, durationMin, notify ->
                viewModel.start(
                    categories = cats,
                    radiusM = radius,
                    durationMin = durationMin,
                    notifyEnabled = notify,
                    notifyIntervalMin = 30,
                    onDone = { session ->
                        if (session != null) {
                            sheetVisible = false
                            RoamSessionService.start(context, session.id, session.endsAt)
                        }
                    },
                )
            },
        )
    }

    if (permDialogVisible) {
        RoamPermissionDialog(
            step = permStep,
            onCancel = { permDialogVisible = false },
            onStepResolved = {
                val next = computeRoamPermissionStep(context)
                permStep = next
                if (next == RoamPermissionStep.DONE) {
                    permDialogVisible = false
                    openSheetGated()
                }
            },
        )
    }

    if (consentDialogVisible) {
        RoamConsentDialog(
            isGranting = state.isGrantingConsent,
            onAccept = {
                viewModel.grantConsent { ok ->
                    if (ok) {
                        consentDialogVisible = false
                        sheetVisible = true
                    }
                }
            },
            onDecline = { consentDialogVisible = false },
        )
    }

    if (infoDialogVisible) {
        AlertDialog(
            onDismissRequest = { infoDialogVisible = false },
            title = {
                Text(
                    text = stringResource(R.string.roam_info_dialog_title),
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.roam_info_dialog_body),
                    color = TextMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { infoDialogVisible = false }) {
                    Text(
                        text = stringResource(R.string.roam_info_dialog_ok),
                        color = PrimaryBlue,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            containerColor = CardBg,
            shape = RoundedCornerShape(20.dp),
        )
    }

    if (confirmOffVisible) {
        AlertDialog(
            onDismissRequest = { confirmOffVisible = false },
            title = {
                Text(
                    text = stringResource(R.string.roam_off_dialog_title),
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.roam_off_dialog_body),
                    color = TextMuted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmOffVisible = false
                    viewModel.stop {
                        RoamSessionService.stop(context)
                    }
                }) {
                    Text(
                        text = stringResource(R.string.roam_off_dialog_confirm),
                        color = PrimaryBlue,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmOffVisible = false }) {
                    Text(
                        text = stringResource(R.string.roam_off_dialog_cancel),
                        color = TextMuted,
                    )
                }
            },
            containerColor = CardBg,
            shape = RoundedCornerShape(20.dp),
        )
    }
}

@Composable
private fun RoamCompassIcon(active: Boolean) {
    if (!active) {
        // Idle: match the SubscriptionCard icon footprint exactly (44dp
        // box, no pulse halo) so the surrounding padding reads the same.
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(PrimaryBlue.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Explore,
                contentDescription = null,
                tint = PrimaryBlue,
                modifier = Modifier.size(24.dp),
            )
        }
        return
    }

    val infinite = rememberInfiniteTransition(label = "roam-compass")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "roam-compass-rotation",
    )
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "roam-compass-pulse",
    )

    val density = LocalDensity.current
    val pulseStartPx = with(density) { 22.dp.toPx() }
    val pulseEndPx = with(density) { 36.dp.toPx() }

    Box(
        modifier = Modifier.size(64.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val r1 = pulseStartPx + (pulseEndPx - pulseStartPx) * phase
            val a1 = (1f - phase) * 0.35f
            drawCircle(color = PrimaryBlue.copy(alpha = a1), radius = r1, center = center)
            val phase2 = (phase + 0.5f) % 1f
            val r2 = pulseStartPx + (pulseEndPx - pulseStartPx) * phase2
            val a2 = (1f - phase2) * 0.35f
            drawCircle(color = PrimaryBlue.copy(alpha = a2), radius = r2, center = center)
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(PrimaryBlue.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Explore,
                contentDescription = null,
                tint = PrimaryBlue,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { rotationZ = rotation },
            )
        }
    }
}

@Composable
private fun ActiveRoamSubtitle(endsAtIso: String, discoveryCount: Int) {
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(endsAtIso) {
        while (true) {
            nowMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000L)
        }
    }
    val countdown = remember(nowMs, endsAtIso) { formatCountdown(endsAtIso, nowMs) }
    val activeLabel = stringResource(R.string.roam_card_status_active)
    val discoveriesLabel = stringResource(R.string.roam_card_discoveries_count, discoveryCount)
    val annotated = buildAnnotatedString {
        withStyle(
            SpanStyle(color = PrimaryBlue, fontWeight = FontWeight.Bold)
        ) { append(activeLabel) }
        withStyle(SpanStyle(color = TextMuted)) {
            append(" · ")
            append(countdown)
            append(" · ")
            append(discoveriesLabel)
        }
    }
    Text(
        text = annotated,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 2,
    )
}

private fun formatCountdown(endsAtIso: String, nowMs: Long): String {
    return runCatching {
        val ends = java.time.Instant.parse(endsAtIso).toEpochMilli()
        val remainingMs = (ends - nowMs).coerceAtLeast(0L)
        val h = remainingMs / 3_600_000L
        val m = (remainingMs % 3_600_000L) / 60_000L
        val s = (remainingMs % 60_000L) / 1000L
        if (h > 0) "%02d:%02d:%02d".format(h, m, s)
        else "%02d:%02d".format(m, s)
    }.getOrDefault("--:--")
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CategoryChipsRow(categories: List<String>) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
    ) {
        categories.forEach { c ->
            val label = categoryDisplayLabel(c)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(PrimaryBlue.copy(alpha = 0.10f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = label,
                    color = PrimaryBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun categoryDisplayLabel(token: String): String {
    // Modern tokens are PlaceCategory enum names. Legacy sessions still
    // carry the old Turkish keyword (e.g. "kafe") — fall back to the raw
    // token for those so the chip reads cleanly until they expire.
    val placeCategory = runCatching {
        com.mermela.nearby.domain.model.PlaceCategory.valueOf(token.uppercase())
    }.getOrNull() ?: return token
    return stringResource(placeCategory.nameRes)
}
