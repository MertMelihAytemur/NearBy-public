package com.mermela.nearby.ui.screens.roam

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.mermela.nearby.R

private val PrimaryBlue = Color(0xFF4285F4)
private val PrimaryBlueDeep = Color(0xFF3367D6)
private val TextPrimary = Color(0xFF1A1A2E)
private val TextMuted = Color(0xFF717171)

enum class RoamPermissionStep {
    DONE,
    LOCATION_SERVICE,
    FINE_LOCATION,
    BACKGROUND_LOCATION,
    NOTIFICATIONS,
}

fun computeRoamPermissionStep(context: Context): RoamPermissionStep {
    if (!isDeviceLocationEnabled(context)) return RoamPermissionStep.LOCATION_SERVICE

    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        != PackageManager.PERMISSION_GRANTED
    ) return RoamPermissionStep.FINE_LOCATION

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        != PackageManager.PERMISSION_GRANTED
    ) return RoamPermissionStep.BACKGROUND_LOCATION

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        != PackageManager.PERMISSION_GRANTED
    ) return RoamPermissionStep.NOTIFICATIONS

    return RoamPermissionStep.DONE
}

fun hasAllRoamPermissions(context: Context): Boolean =
    computeRoamPermissionStep(context) == RoamPermissionStep.DONE

private fun isDeviceLocationEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        ?: return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        lm.isLocationEnabled
    } else {
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoamPermissionDialog(
    step: RoamPermissionStep,
    onCancel: () -> Unit,
    onStepResolved: () -> Unit,
) {
    if (step == RoamPermissionStep.DONE) return
    val context = LocalContext.current

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> onStepResolved() }

    val foregroundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ -> onStepResolved() }

    val backgroundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> onStepResolved() }

    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { _ -> onStepResolved() }

    val (icon, bodyRes, ctaRes, action) = when (step) {
        RoamPermissionStep.LOCATION_SERVICE -> Quad(
            Icons.Outlined.MyLocation,
            R.string.roam_perm_dialog_body_location_service,
            R.string.roam_perm_dialog_open_settings,
        ) {
            settingsLauncher.launch(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        }

        RoamPermissionStep.FINE_LOCATION -> Quad(
            Icons.Outlined.LocationOn,
            R.string.roam_perm_dialog_body_location,
            R.string.roam_perm_dialog_grant,
        ) {
            foregroundLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }

        RoamPermissionStep.BACKGROUND_LOCATION -> {
            val supportsRuntime = Build.VERSION.SDK_INT == Build.VERSION_CODES.Q
            Quad(
                Icons.Outlined.LocationOn,
                R.string.roam_perm_dialog_body_background,
                if (supportsRuntime) R.string.roam_perm_dialog_grant
                else R.string.roam_perm_dialog_open_settings,
            ) {
                if (supportsRuntime) {
                    backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                } else {
                    settingsLauncher.launch(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                    )
                }
            }
        }

        RoamPermissionStep.NOTIFICATIONS -> Quad(
            Icons.Outlined.Notifications,
            R.string.roam_perm_dialog_body_notifications,
            R.string.roam_perm_dialog_grant,
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                onStepResolved()
            }
        }

        RoamPermissionStep.DONE -> Quad(
            Icons.Outlined.LocationOn,
            R.string.roam_perm_dialog_body_location,
            R.string.roam_perm_dialog_grant,
        ) { onStepResolved() }
    }

    BasicAlertDialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(PrimaryBlue, PrimaryBlueDeep))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.roam_perm_dialog_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(bodyRes),
                    fontSize = 13.sp,
                    color = TextMuted,
                    lineHeight = 18.sp,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onCancel) {
                        Text(
                            text = stringResource(R.string.roam_perm_dialog_cancel),
                            color = TextMuted,
                            fontSize = 14.sp,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(PrimaryBlue, PrimaryBlueDeep)))
                            .clickable { action() }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(ctaRes),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

private data class Quad(
    val icon: ImageVector,
    val bodyRes: Int,
    val ctaRes: Int,
    val action: () -> Unit,
)
