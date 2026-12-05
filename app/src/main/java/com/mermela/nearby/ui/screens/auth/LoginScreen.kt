package com.mermela.nearby.ui.screens.auth

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.mermela.nearby.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

private val PrimaryBlue = Color(0xFF4285F4)
private val TextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.45f),
    offset = Offset(0f, 1.5f),
    blurRadius = 6f,
)

private val CYCLE_DESCRIPTIONS = listOf(
    R.string.login_feature_explore_ai_desc,
    R.string.login_feature_explore_visual_desc,
    R.string.login_feature_explore_detail_desc,
    R.string.login_feature_travel_build_desc,
    R.string.login_feature_travel_bundle_desc,
)

@Composable
fun LoginScreen(
    viewModel: AuthViewModel = hiltViewModel(),
    onSignInSuccess: () -> Unit,
) {
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(false) }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(Exception::class.java)
                val idToken = account?.idToken
                if (idToken != null) {
                    viewModel.signInWithGoogle(
                        idToken = idToken,
                        name = account.displayName,
                        email = account.email,
                        photoUrl = account.photoUrl?.toString(),
                    )
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.login_error_no_id_token),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    context.getString(R.string.login_error_sign_in_failed, e.message.orEmpty()),
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.authEvent.collectLatest { event ->
            when (event) {
                is AuthViewModel.AuthEvent.Success -> {
                    isLoading = false
                    Toast.makeText(
                        context,
                        context.getString(R.string.login_welcome_toast),
                        Toast.LENGTH_SHORT,
                    ).show()
                    onSignInSuccess()
                }
                is AuthViewModel.AuthEvent.Error -> {
                    isLoading = false
                    Toast.makeText(
                        context,
                        event.message ?: context.getString(R.string.login_error_unknown),
                        Toast.LENGTH_LONG,
                    ).show()
                }
                is AuthViewModel.AuthEvent.Loading -> {
                    isLoading = true
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        LoginVideoBackground(modifier = Modifier.fillMaxSize())

        // Bottom vignette so foreground text stays readable over the
        // video. The fade starts roughly two-thirds down so the upper
        // part of the video stays visually clean.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.15f),
                            Color.Black.copy(alpha = 0.55f),
                            Color.Black.copy(alpha = 0.78f),
                        ),
                        startY = 0f,
                        endY = Float.POSITIVE_INFINITY,
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Spacer(modifier = Modifier.height(40.dp))

            Text(
                text = stringResource(R.string.login_title),
                style = MaterialTheme.typography.headlineLarge.copy(shadow = TextShadow),
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedRotatingDescription()

            Spacer(modifier = Modifier.weight(1f))

            GoogleSignInButton(
                isLoading = isLoading,
                onClick = {
                    if (!isLoading) {
                        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                            .requestIdToken(context.getString(R.string.default_web_client_id))
                            .requestEmail()
                            .build()
                        val googleSignInClient = GoogleSignIn.getClient(context, gso)
                        googleSignInClient.signOut().addOnCompleteListener {
                            googleSignInLauncher.launch(googleSignInClient.signInIntent)
                        }
                    }
                },
            )

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
                onClick = { if (!isLoading) viewModel.continueAsGuest() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.login_continue_as_guest),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            LegalFooter()

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun LoginVideoBackground(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val videoUri = remember {
        "android.resource://${context.packageName}/${R.raw.paywall}".toUri()
    }
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUri))
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
            playWhenReady = true
            prepare()
        }
    }
    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                setShutterBackgroundColor(android.graphics.Color.BLACK)
            }
        },
        modifier = modifier.clip(RoundedCornerShape(0.dp)),
    )
}

@Composable
private fun AnimatedRotatingDescription() {
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3600)
            index = (index + 1) % CYCLE_DESCRIPTIONS.size
        }
    }
    AnimatedContent(
        targetState = index,
        transitionSpec = {
            (fadeIn(animationSpec = tween(durationMillis = 520)) togetherWith
                fadeOut(animationSpec = tween(durationMillis = 320)))
        },
        label = "login-description",
    ) { current ->
        Text(
            text = stringResource(CYCLE_DESCRIPTIONS[current]),
            style = MaterialTheme.typography.titleMedium.copy(
                shadow = TextShadow,
                lineHeight = 24.sp,
            ),
            color = Color.White.copy(alpha = 0.95f),
            textAlign = TextAlign.Start,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun GoogleSignInButton(
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = Color.White,
                strokeWidth = 2.5.dp,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_google),
                        contentDescription = "Google",
                        modifier = Modifier.size(16.dp),
                        colorFilter = ColorFilter.tint(Color.White),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.login_sign_in_google),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
    }
}

private const val PRIVACY_POLICY_URL = "https://nearbyplaces.tech/privacy-policy/"
private const val TERMS_URL = "https://nearbyplaces.tech/terms/"

@Composable
private fun LegalFooter() {
    val context = LocalContext.current
    val intro = stringResource(R.string.login_legal_intro)
    val privacy = stringResource(R.string.login_legal_privacy)
    val and = stringResource(R.string.login_legal_and)
    val terms = stringResource(R.string.login_legal_terms)
    val outro = stringResource(R.string.login_legal_outro)

    val mutedColor = Color.White.copy(alpha = 0.82f)
    val linkColor = Color.White

    val annotated = buildAnnotatedString {
        if (intro.isNotBlank()) {
            withStyle(SpanStyle(color = mutedColor)) { append(intro) }
            append(' ')
        }
        val privacyStart = length
        append(privacy)
        addLink(
            LinkAnnotation.Url(
                url = PRIVACY_POLICY_URL,
                styles = TextLinkStyles(
                    style = SpanStyle(
                        color = linkColor,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline,
                    ),
                ),
                linkInteractionListener = {
                    runCatching {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(PRIVACY_POLICY_URL),
                            )
                        )
                    }
                },
            ),
            start = privacyStart,
            end = length,
        )
        append(' ')
        withStyle(SpanStyle(color = mutedColor)) { append(and) }
        append(' ')
        val termsStart = length
        append(terms)
        addLink(
            LinkAnnotation.Url(
                url = TERMS_URL,
                styles = TextLinkStyles(
                    style = SpanStyle(
                        color = linkColor,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline,
                    ),
                ),
                linkInteractionListener = {
                    runCatching {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(TERMS_URL),
                            )
                        )
                    }
                },
            ),
            start = termsStart,
            end = length,
        )
        if (outro.isNotBlank()) {
            withStyle(SpanStyle(color = mutedColor)) { append(outro) }
        }
        withStyle(SpanStyle(color = mutedColor)) { append('.') }
    }

    Text(
        text = annotated,
        style = TextStyle(
            fontSize = 12.sp,
            lineHeight = 17.sp,
            shadow = TextShadow,
        ),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
    )
}
