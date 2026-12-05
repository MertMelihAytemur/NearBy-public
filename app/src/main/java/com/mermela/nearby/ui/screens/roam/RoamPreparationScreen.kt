package com.mermela.nearby.ui.screens.roam

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.mermela.nearby.ui.theme.PrimaryBlue

private val PrepTextPrimary = Color(0xFF1C1C1E)
private val PrepTextMuted = Color(0xFF5B5B62)
private val PrepHairline = Color(0xFFEBEBEB)
private val PrepDotIdle = Color(0xFFCFD3DA)

@Composable
fun RoamPreparationScreen(
    categories: List<String>,
    radiusM: Int,
    durationMin: Int,
    notifyEnabled: Boolean,
    onStarted: (sessionId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoamModeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var permStep by remember { mutableStateOf(computeRoamPermissionStep(context)) }
    var permDialogVisible by remember { mutableStateOf(false) }
    var consentDialogVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.checkConsent {} }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permStep = computeRoamPermissionStep(context)
                if (permDialogVisible && permStep == RoamPermissionStep.DONE) {
                    permDialogVisible = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locationOk = permStep != RoamPermissionStep.LOCATION_SERVICE &&
        permStep != RoamPermissionStep.FINE_LOCATION
    val backgroundOk = permStep == RoamPermissionStep.NOTIFICATIONS ||
        permStep == RoamPermissionStep.DONE
    val notifOk = permStep == RoamPermissionStep.DONE
    val consentOk = state.consentActive == true
    val coreReady = backgroundOk
    val allReady = coreReady && consentOk

    fun resolveNext() {
        when {
            !coreReady -> {
                permStep = computeRoamPermissionStep(context)
                permDialogVisible = true
            }
            !consentOk -> consentDialogVisible = true
            else -> viewModel.start(
                categories = categories,
                radiusM = radiusM,
                durationMin = durationMin,
                notifyEnabled = notifyEnabled,
                notifyIntervalMin = 30,
                onDone = { session ->
                    if (session != null) {
                        RoamSessionService.start(context, session.id, session.endsAt)
                        onStarted(session.id)
                    }
                },
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = PrepTextPrimary,
                )
            }
            Text(
                text = stringResource(R.string.roam_prep_title),
                color = PrepTextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        HorizontalDivider(thickness = 1.dp, color = PrepHairline)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            PrepRow(
                title = stringResource(R.string.roam_prep_location_title),
                body = stringResource(R.string.roam_prep_location_body),
                ok = locationOk,
                onResolve = if (!locationOk) {
                    { permStep = computeRoamPermissionStep(context); permDialogVisible = true }
                } else null,
            )
            PrepRow(
                title = stringResource(R.string.roam_prep_background_title),
                body = stringResource(R.string.roam_prep_background_body),
                ok = backgroundOk,
                onResolve = if (locationOk && !backgroundOk) {
                    { permStep = computeRoamPermissionStep(context); permDialogVisible = true }
                } else null,
            )
            PrepRow(
                title = stringResource(R.string.roam_prep_notif_title),
                body = stringResource(R.string.roam_prep_notif_body),
                ok = notifOk,
                optional = true,
                onResolve = if (backgroundOk && !notifOk) {
                    { permStep = computeRoamPermissionStep(context); permDialogVisible = true }
                } else null,
            )
            PrepRow(
                title = stringResource(R.string.roam_prep_consent_title),
                body = stringResource(R.string.roam_prep_consent_body),
                ok = consentOk,
                onResolve = if (!consentOk) {
                    { consentDialogVisible = true }
                } else null,
            )
        }

        HorizontalDivider(thickness = 1.dp, color = PrepHairline)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            val enabled = !state.isStarting
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (enabled) PrimaryBlue else PrepHairline)
                    .clickable(enabled = enabled) { resolveNext() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(
                        if (allReady) R.string.roam_prep_start else R.string.roam_setup_continue
                    ),
                    color = if (enabled) Color.White else PrepTextMuted,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    if (permDialogVisible) {
        RoamPermissionDialog(
            step = permStep,
            onCancel = { permDialogVisible = false },
            onStepResolved = {
                val next = computeRoamPermissionStep(context)
                permStep = next
                if (next == RoamPermissionStep.DONE) permDialogVisible = false
            },
        )
    }

    if (consentDialogVisible) {
        RoamConsentDialog(
            isGranting = state.isGrantingConsent,
            onAccept = {
                viewModel.grantConsent { ok -> if (ok) consentDialogVisible = false }
            },
            onDecline = { consentDialogVisible = false },
        )
    }
}

@Composable
private fun PrepRow(
    title: String,
    body: String,
    ok: Boolean,
    optional: Boolean = false,
    onResolve: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onResolve != null) Modifier.clickable(onClick = onResolve) else Modifier)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ok) {
            Box(
                modifier = Modifier.size(24.dp).clip(CircleShape).background(PrimaryBlue),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .border(width = 2.dp, color = PrepDotIdle, shape = CircleShape),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = title, color = PrepTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (optional) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(PrepDotIdle.copy(alpha = 0.3f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.roam_prep_optional),
                            color = PrepTextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = body, color = PrepTextMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp)
        }
        Text(
            text = stringResource(if (ok) R.string.roam_prep_status_ok else R.string.roam_prep_status_needed),
            color = if (ok) PrimaryBlue else PrepTextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
