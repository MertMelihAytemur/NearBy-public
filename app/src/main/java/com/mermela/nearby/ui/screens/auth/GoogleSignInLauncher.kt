package com.mermela.nearby.ui.screens.auth

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.mermela.nearby.R
import kotlinx.coroutines.flow.collectLatest

/**
 * Sets up a Google sign-in flow and returns a lambda that launches it directly
 * (account picker → token → [AuthViewModel.signInWithGoogle]). [onSignedIn]
 * fires on success. Use when a button should start sign-in inline rather than
 * routing through the login-wall sheet.
 */
@Composable
fun rememberGoogleSignIn(
    onSignedIn: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
): () -> Unit {
    val context = LocalContext.current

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
                        Toast.makeText(context, context.getString(R.string.login_error_no_id_token), Toast.LENGTH_SHORT).show()
                    }
                }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.authEvent.collectLatest { event ->
            when (event) {
                is AuthViewModel.AuthEvent.Success -> onSignedIn()
                is AuthViewModel.AuthEvent.Error ->
                    Toast.makeText(context, event.message ?: context.getString(R.string.login_error_unknown), Toast.LENGTH_LONG).show()
                is AuthViewModel.AuthEvent.Loading -> Unit
            }
        }
    }

    return remember(launcher, context) {
        {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(context.getString(R.string.default_web_client_id))
                .requestEmail()
                .build()
            val client = GoogleSignIn.getClient(context, gso)
            client.signOut().addOnCompleteListener { launcher.launch(client.signInIntent) }
        }
    }
}
