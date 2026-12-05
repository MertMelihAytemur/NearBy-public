package com.mermela.nearby.ui.screens.profile

import android.app.Activity
import android.view.ViewTreeObserver
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil.compose.AsyncImage
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.mermela.nearby.R
import com.mermela.nearby.ui.components.AssistantCollapsingTopBar
import com.mermela.nearby.ui.screens.favorites.AssistantFavoritesViewModel
import com.mermela.nearby.ui.screens.favorites.CollectionSummary
import com.mermela.nearby.ui.screens.favorites.CollectionType
import com.mermela.nearby.ui.screens.recommendations.RecommendationsListViewModel
import com.mermela.nearby.ui.screens.roam.RoamModeCard
import com.mermela.nearby.ui.screens.roam.RoamModeViewModel
import com.mermela.nearby.ui.theme.PrimaryBlue
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private val ProfilePageBg = Color(0xFFF7F7F7)
private val ProfileCardBg = Color.White
private val ProfileTextPrimary = Color(0xFF222222)
private val ProfileTextMuted = Color(0xFF717171)
private val ProfileHairline = Color(0xFFEBEBEB)
private val PrimaryBlue = Color(0xFF4285F4)
private val Rausch = Color(0xFFFF385C)

@Composable
fun AssistantProfileScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onOpenCollection: (CollectionType) -> Unit = {},
    onOpenRecommendations: () -> Unit = {},
    onOpenRoamLive: (String) -> Unit = {},
    isPro: Boolean = false,
    onUpgrade: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
    statsViewModel: AssistantProfileStatsViewModel = hiltViewModel(),
    favoritesViewModel: AssistantFavoritesViewModel = hiltViewModel(),
    recommendationsViewModel: RecommendationsListViewModel = hiltViewModel(),
    roamModeViewModel: RoamModeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val profileStats by statsViewModel.stats.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val showHeroShimmer = state.isLoading || profileStats == null
    val startGoogleSignIn = com.mermela.nearby.ui.screens.auth.rememberGoogleSignIn(
        onSignedIn = { com.mermela.nearby.core.util.restartApp(context) },
    )

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                statsViewModel.refresh()
                favoritesViewModel.refresh(silent = true)
                roamModeViewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val screenView = LocalView.current
    DisposableEffect(screenView, roamModeViewModel) {
        val listener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus) roamModeViewModel.refresh()
        }
        screenView.viewTreeObserver.addOnWindowFocusChangeListener(listener)
        onDispose {
            if (screenView.viewTreeObserver.isAlive) {
                screenView.viewTreeObserver.removeOnWindowFocusChangeListener(listener)
            }
        }
    }
    val scrolled by remember { derivedStateOf { scrollState.value > 0 } }

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effect.collectLatest { effect ->
                when (effect) {
                    is ProfileEffect.NavigateToLogin -> {
                        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                            .requestIdToken(context.getString(R.string.default_web_client_id))
                            .requestEmail()
                            .build()
                        GoogleSignIn.getClient(context, gso).signOut().addOnCompleteListener {
                            (context as? Activity)?.recreate()
                            onNavigateToLogin()
                        }
                    }

                    is ProfileEffect.ShowSnackbar -> {
                        scope.launch { snackbarHostState.showSnackbar(effect.message) }
                    }
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().animateContentSize(),
        topBar = {
            AssistantCollapsingTopBar(
                title = stringResource(R.string.bottom_nav_profile),
                scrolled = scrolled,
                actions = {
                    val recState by recommendationsViewModel.state.collectAsState()
                    val profileLifecycleOwner = LocalLifecycleOwner.current
                    DisposableEffect(profileLifecycleOwner) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) {
                                recommendationsViewModel.refresh()
                            }
                        }
                        profileLifecycleOwner.lifecycle.addObserver(observer)
                        onDispose { profileLifecycleOwner.lifecycle.removeObserver(observer) }
                    }
                    Box {
                        CircleIconButton(
                            icon = Icons.Outlined.Notifications,
                            contentDescription = stringResource(R.string.rec_list_title),
                            onClick = onOpenRecommendations,
                        )
                        if (recState.unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-4).dp, y = 4.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF4285F4)),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    // Settings gear pinned to the top-right of the
                    // header. Title position is fixed now (no collapse
                    // animation) so this just sits next to it.
                    CircleIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.bottom_nav_profile),
                        onClick = onNavigateToSettings,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                },
            )
        },
        containerColor = ProfilePageBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(innerPad)
                .padding(horizontal = 20.dp),
        ) {

            if (state.isLoggedIn) {
                Spacer(modifier = Modifier.height(16.dp))
                if (showHeroShimmer) {
                    ShimmerHeroCard()
                } else {
                    HeroProfileCard(
                        name = state.userName?.takeIf { it.isNotBlank() } ?: "User",
                        email = state.userEmail.orEmpty(),
                        photoUrl = state.userPhotoUrl,
                        discoveries = profileStats?.discoveries ?: 0,
                        savedPlaces = profileStats?.savedPlaces ?: 0,
                        tripsCount = profileStats?.tripsCount ?: 0,
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))
                GuestProfileCard(onSignIn = startGoogleSignIn)
            }

            Spacer(modifier = Modifier.height(20.dp))

            SubscriptionCard(isPro = isPro, onUpgrade = onUpgrade)
            Spacer(modifier = Modifier.height(20.dp))

            if (state.isLoggedIn) {
                val roamState by roamModeViewModel.state.collectAsState()
                if (roamState.activeSession != null) {
                    RoamModeCard(
                        onOpenLive = onOpenRoamLive,
                        viewModel = roamModeViewModel,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            if (state.isLoggedIn) {
                val favoritesState by favoritesViewModel.state.collectAsState()
                val summariesForDisplay = remember(favoritesState.summaries) {
                    val byType = favoritesState.summaries.associateBy { it.type }
                    CollectionType.entries
                        // TEMP: hide CHAT_HISTORY card per Mert — keep code path
                        // around in case we re-enable.
                        .filterNot { it == CollectionType.CHAT_HISTORY }
                        .map { t ->
                            byType[t]
                                ?: CollectionSummary(
                                    type = t, count = 0, thumbnailUrls = emptyList(),
                                )
                        }
                }
                if (favoritesState.isFirstLoad) {
                    ShimmerFavoritesGrid()
                } else {
                    ProfileFavoritesGrid(
                        summaries = summariesForDisplay,
                        onOpenCollection = onOpenCollection,
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            } else {
                val guestSummaries = remember {
                    CollectionType.entries
                        .filterNot { it == CollectionType.CHAT_HISTORY }
                        .map { CollectionSummary(type = it, count = 0, thumbnailUrls = emptyList()) }
                }
                ProfileFavoritesGrid(
                    summaries = guestSummaries,
                    onOpenCollection = { viewModel.requestSignIn() },
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            if (state.isLoggedIn) {
                Spacer(modifier = Modifier.height(24.dp))
                SectionCard {
                    DestructiveRow(
                        icon = Icons.AutoMirrored.Outlined.Logout,
                        label = stringResource(R.string.profile_sign_out),
                        onClick = { viewModel.sendIntent(ProfileIntent.ShowLogoutDialog) },
                    )
                }
            }

            // Tail breathing room so the last destructive row isn't
            // glued to the bottom-nav bar. Scaffold's innerPad already
            // reserved the bottom bar height; this is purely visual.
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (state.showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.sendIntent(ProfileIntent.HideLogoutDialog) },
            title = { Text(stringResource(R.string.logout_dialog_title)) },
            text = { Text(stringResource(R.string.logout_dialog_message)) },
            confirmButton = {
                TextButton(onClick = { viewModel.sendIntent(ProfileIntent.Logout) }) {
                    Text(stringResource(R.string.logout_confirm), color = Rausch)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.sendIntent(ProfileIntent.HideLogoutDialog) }) {
                    Text(stringResource(R.string.cancel), color = ProfileTextMuted)
                }
            },
            containerColor = ProfileCardBg,
            shape = RoundedCornerShape(20.dp),
        )
    }
}

@Composable
private fun HeroProfileCard(
    name: String,
    email: String,
    photoUrl: String?,
    discoveries: Int,
    savedPlaces: Int,
    tripsCount: Int,
) {
    Surface(
        color = ProfileCardBg,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(72.dp)) {
                    AvatarCircle(
                        photoUrl = photoUrl,
                        fallbackInitial = name.firstOrNull()?.uppercaseChar() ?: 'U',
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        color = PrimaryBlue,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .shadow(
                                elevation = 12.dp,
                                shape = CircleShape,
                                spotColor = Color.Black.copy(alpha = 0.42f),
                                ambientColor = Color.Black.copy(alpha = 0.20f),
                            )
                            .size(24.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Verified,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.padding(3.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        color = ProfileTextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (email.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = email,
                            color = ProfileTextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(thickness = 1.dp, color = Color(0xFFEBEBEB))
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProfileStatCell(
                    value = discoveries,
                    label = stringResource(R.string.profile_stat_discoveries),
                    icon = Icons.Outlined.Explore,
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(
                    modifier = Modifier.height(40.dp),
                    thickness = 1.dp,
                    color = ProfileHairline,
                )
                ProfileStatCell(
                    value = savedPlaces,
                    label = stringResource(R.string.profile_stat_saved),
                    icon = Icons.Outlined.Bookmark,
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(
                    modifier = Modifier.height(40.dp),
                    thickness = 1.dp,
                    color = ProfileHairline,
                )
                ProfileStatCell(
                    value = tripsCount,
                    label = stringResource(R.string.profile_stat_trips),
                    iconRes = R.drawable.ic_plane,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun GuestProfileCard(onSignIn: () -> Unit) {
    Surface(
        color = ProfileCardBg,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(PrimaryBlue.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.AccountCircle,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.profile_guest_title),
                        color = ProfileTextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.profile_guest_subtitle),
                        color = ProfileTextMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 18.sp,
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            com.mermela.nearby.ui.screens.auth.GoogleSignInButton(
                onClick = onSignIn,
                containerColor = PrimaryBlue,
            )
        }
    }
}

@Composable
private fun ProfileStatCell(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconRes: Int? = null,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                icon != null -> Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(16.dp),
                )

                iconRes != null -> Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = value.toString(),
                color = ProfileTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = ProfileTextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun BildirimSwitchRow(
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Notifications,
            contentDescription = null,
            tint = ProfileTextMuted,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = stringResource(R.string.profile_notifications),
            color = ProfileTextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PrimaryBlue,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFD9D9D9),
                uncheckedBorderColor = Color(0xFFD9D9D9),
            ),
        )
    }
}

@Composable
internal fun SectionLabel(text: String) {
    Text(
        text = text,
        color = ProfileTextMuted,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, bottom = 8.dp),
    )
}

@Composable
internal fun SectionCard(content: @Composable () -> Unit) {
    Surface(
        color = ProfileCardBg,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
internal fun NavRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PrimaryBlue,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = ProfileTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = ProfileTextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
internal fun DestructiveRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp)
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PrimaryBlue,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            color = PrimaryBlue,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
internal fun RowDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = ProfileHairline,
        modifier = Modifier.padding(start = 60.dp),
    )
}

@Composable
internal fun AvatarCircle(
    photoUrl: String?,
    fallbackInitial: Char,
    modifier: Modifier = Modifier,
) {
    val avatarShadow = Modifier.shadow(
        elevation = 28.dp,
        shape = CircleShape,
        spotColor = Color.Black.copy(alpha = 0.42f),
        ambientColor = Color.Black.copy(alpha = 0.22f),
    )
    if (!photoUrl.isNullOrBlank()) {
        AsyncImage(
            model = photoUrl,
            contentDescription = null,
            modifier = modifier
                .then(avatarShadow)
                .clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            modifier = modifier
                .then(avatarShadow)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(PrimaryBlue.copy(alpha = 0.85f), PrimaryBlue),
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = fallbackInitial.toString(),
                color = Color.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        color = Color(0xFFF0F0F0),
        shape = CircleShape,
        modifier = Modifier
            .shadow(
                elevation = 18.dp,
                shape = CircleShape,
                spotColor = Color.Black.copy(alpha = 0.38f),
                ambientColor = Color.Black.copy(alpha = 0.18f),
            )
            .size(40.dp),
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = ProfileTextPrimary,
            )
        }
    }
}

@Composable
private fun ProfileFavoritesGrid(
    summaries: List<CollectionSummary>,
    onOpenCollection: (CollectionType) -> Unit,
) {
    // Two-column grid, third card centred on the next row alone — same
    // shape Airbnb's profile uses for its "Past trips / Connections"
    // strip. Cards are compact (smaller stacked-polaroid thumbnails)
    // so the favorites section stays a profile-row, not a screen of
    // its own.
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            summaries.getOrNull(0)?.let {
                ProfileCollectionCard(
                    summary = it,
                    onClick = { onOpenCollection(it.type) },
                    modifier = Modifier.weight(1f),
                )
            }
            summaries.getOrNull(1)?.let {
                ProfileCollectionCard(
                    summary = it,
                    onClick = { onOpenCollection(it.type) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        summaries.getOrNull(2)?.let {
            Row {
                ProfileCollectionCard(
                    summary = it,
                    onClick = { onOpenCollection(it.type) },
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .padding(end = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun ProfileCollectionCard(
    summary: CollectionSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ProfileCardBg,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, ProfileHairline),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            CompactStackedThumbnails(
                thumbnails = summary.thumbnailUrls,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(summary.type.titleRes),
                color = ProfileTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (summary.count == 0) {
                    stringResource(R.string.assistant_collection_empty)
                } else {
                    stringResource(R.string.assistant_place_count, summary.count)
                },
                color = ProfileTextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CompactStackedThumbnails(
    thumbnails: List<String>,
    modifier: Modifier = Modifier,
) {
    val urls = remember(thumbnails) { thumbnails.filter { it.isNotBlank() } }
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        CompactStackedThumbnail(
            urls = urls, startIndex = 2,
            rotation = -14f, offsetX = (-26).dp, offsetY = (-3).dp, zIndex = 0f,
        )
        CompactStackedThumbnail(
            urls = urls, startIndex = 1,
            rotation = 10f, offsetX = 22.dp, offsetY = 4.dp, zIndex = 1f,
        )
        CompactStackedThumbnail(
            urls = urls, startIndex = 0,
            rotation = -2f, offsetX = 0.dp, offsetY = 0.dp, zIndex = 2f,
        )
    }
}

@Composable
private fun CompactStackedThumbnail(
    urls: List<String>,
    startIndex: Int,
    rotation: Float,
    offsetX: Dp,
    offsetY: Dp,
    zIndex: Float,
) {
    val frameShape = RoundedCornerShape(10.dp)
    val photoShape = RoundedCornerShape(6.dp)
    var currentIndex by remember(urls, startIndex) { mutableStateOf(startIndex) }
    val url = urls.getOrNull(currentIndex)
    Box(
        modifier = Modifier
            .zIndex(zIndex)
            .offset(x = offsetX, y = offsetY)
            .graphicsLayer { rotationZ = rotation }
            .size(width = 88.dp, height = 88.dp)
            .shadow(
                elevation = 18.dp,
                shape = frameShape,
                spotColor = Color.Black.copy(alpha = 0.40f),
                ambientColor = Color.Black.copy(alpha = 0.20f),
            )
            .clip(frameShape)
            .background(Color.White)
            .padding(5.dp)
            .clip(photoShape)
            .background(Color(0xFFEDEDED)),
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onError = {
                    val next = currentIndex + 3
                    if (next < urls.size) currentIndex = next
                },
            )
        }
    }
}

@Composable
private fun rememberProfileShimmerBrush(): Brush {
    val infinite = rememberInfiniteTransition(label = "profile-shimmer")
    val shift by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "profile-shimmer-shift",
    )
    return Brush.linearGradient(
        colors = listOf(Color(0xFFEDEDED), Color(0xFFF7F7F7), Color(0xFFEDEDED)),
        start = Offset(x = -300f + shift * 1800f, y = 0f),
        end = Offset(x = -100f + shift * 1800f, y = 0f),
    )
}

@Composable
private fun ShimmerHeroCard() {
    val brush = rememberProfileShimmerBrush()
    Surface(
        color = ProfileCardBg,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(brush))
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .width(140.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .width(100.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(brush)
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(thickness = 1.dp, color = ProfileHairline)
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                repeat(3) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .width(32.dp)
                                .height(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brush)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brush)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShimmerFavoritesGrid() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ShimmerCompactCollectionCard(modifier = Modifier.weight(1f))
        ShimmerCompactCollectionCard(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ShimmerCompactCollectionCard(modifier: Modifier = Modifier) {
    val brush = rememberProfileShimmerBrush()
    Surface(
        color = ProfileCardBg,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 4.dp,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(brush)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(15.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(brush)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.4f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(brush)
            )
        }
    }
}

@Composable
private fun SubscriptionCard(isPro: Boolean, onUpgrade: () -> Unit) {
    val rowModifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(ProfileCardBg)
        .border(1.dp, ProfileHairline, RoundedCornerShape(16.dp))
        .let { if (isPro) it else it.clickable { onUpgrade() } }
        .padding(16.dp)

    Row(modifier = rowModifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(PrimaryBlue.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Verified, null, tint = PrimaryBlue, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (isPro) stringResource(R.string.paywall_brand)
                else stringResource(R.string.profile_sub_upgrade_title),
                color = ProfileTextPrimary,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                if (isPro) stringResource(R.string.profile_sub_active_desc)
                else stringResource(R.string.profile_sub_upgrade_desc),
                color = ProfileTextMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.width(12.dp))
        if (isPro) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(PrimaryBlue.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    stringResource(R.string.profile_sub_active_badge),
                    color = PrimaryBlue,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(PrimaryBlue)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    stringResource(R.string.profile_sub_upgrade_cta),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
