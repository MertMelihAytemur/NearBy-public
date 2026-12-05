package com.mermela.nearby.ui.screens.auth

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.mermela.nearby.R
import com.mermela.nearby.core.auth.GuestWallAction
import kotlinx.coroutines.flow.collectLatest

private val WallPrimary = Color(0xFF4285F4)
private val WallTextPrimary = Color(0xFF1A1A2E)
private val WallTextMuted = Color(0xFF717171)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginWallSheet(
    action: GuestWallAction = GuestWallAction.GENERIC,
    onSignedIn: () -> Unit,
    onDismiss: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val (wallTitleRes, wallBodyRes) = when (action) {
        GuestWallAction.SAVE_PLACE -> R.string.guest_wall_save_place_title to R.string.guest_wall_save_place_body
        GuestWallAction.SAVE_TRIP -> R.string.guest_wall_save_trip_title to R.string.guest_wall_save_trip_body
        GuestWallAction.CONVERT_DISCOVERY -> R.string.guest_wall_convert_title to R.string.guest_wall_convert_body
        GuestWallAction.START_ROAM -> R.string.guest_wall_roam_title to R.string.guest_wall_roam_body
        GuestWallAction.GENERIC -> R.string.guest_wall_title to R.string.guest_wall_subtitle
    }
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var loading by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            runCatching { task.getResult(Exception::class.java) }
                .getOrNull()
                ?.let { account ->
                    val idToken = account.idToken
                    if (idToken != null) {
                        viewModel.signInWithGoogle(
                            idToken = idToken,
                            name = account.displayName,
                            email = account.email,
                            photoUrl = account.photoUrl?.toString(),
                        )
                    } else {
                        loading = false
                        Toast.makeText(context, context.getString(R.string.login_error_no_id_token), Toast.LENGTH_SHORT).show()
                    }
                } ?: run { loading = false }
        } else {
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        viewModel.authEvent.collectLatest { event ->
            when (event) {
                is AuthViewModel.AuthEvent.Success -> onSignedIn()
                is AuthViewModel.AuthEvent.Error -> {
                    loading = false
                    Toast.makeText(context, event.message ?: context.getString(R.string.login_error_unknown), Toast.LENGTH_LONG).show()
                }
                is AuthViewModel.AuthEvent.Loading -> loading = true
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 28.dp, top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(WallPrimary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.BookmarkBorder, null, tint = WallPrimary, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(wallTitleRes),
                color = WallTextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(wallBodyRes),
                color = WallTextMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            GoogleSignInButton(
                onClick = {
                    loading = true
                    val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                        .requestIdToken(context.getString(R.string.default_web_client_id))
                        .requestEmail()
                        .build()
                    val client = GoogleSignIn.getClient(context, gso)
                    client.signOut().addOnCompleteListener { launcher.launch(client.signInIntent) }
                },
                loading = loading,
                containerColor = WallPrimary,
            )
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), enabled = !loading) {
                Text(stringResource(R.string.guest_wall_dismiss), color = WallTextMuted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
