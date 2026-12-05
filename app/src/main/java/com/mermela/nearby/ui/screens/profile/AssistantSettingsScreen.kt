package com.mermela.nearby.ui.screens.profile

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.RemoveCircle
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.mermela.nearby.BuildConfig
import com.mermela.nearby.R
import com.mermela.nearby.core.notifications.rememberAssistantNotificationStore
import com.mermela.nearby.data.subscription.SubscriptionManager
import com.mermela.nearby.ui.screens.roam.RoamModeViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private val SettingsPageBg = Color(0xFFF7F7F7)
private val SettingsCardBg = Color.White
private val SettingsTextPrimary = Color(0xFF222222)
private val SettingsTextMuted = Color(0xFF717171)
private val SettingsHairline = Color(0xFFEBEBEB)
private val SettingsRausch = Color(0xFFFF385C)

@Composable
fun AssistantSettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateToFeedback: () -> Unit,
    onNavigateToWebView: (url: String, title: String) -> Unit,
    onNavigateToLanguageSelection: () -> Unit = {},
    onOpenRoamHistory: () -> Unit = {},
    modifier: Modifier = Modifier,
    subscriptionManager: SubscriptionManager? = null,
    viewModel: ProfileViewModel = hiltViewModel(),
    roamViewModel: RoamModeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val roamState by roamViewModel.state.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var withdrawConsentDialog by remember { mutableStateOf(false) }
    var wipeHistoryDialog by remember { mutableStateOf(false) }
    var wipeAssistantHistoryDialog by remember { mutableStateOf(false) }
    val assistantStore =
        rememberAssistantNotificationStore()

    // Effect collection gated on lifecycle so the foreground screen
    // wins races against the back-stack Profile collector (same
    // Channel-backed effect, single-receiver semantics).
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SettingsPageBg)
            .animateContentSize(),
    ) {
        SettingsTopBar(onBack = onNavigateBack)

        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                QuickActionsSection(
                    notificationsEnabled = state.settings.notificationsEnabled,
                    onToggleNotifications = { wantOn ->
                        if (!wantOn) {
                            viewModel.sendIntent(ProfileIntent.SetNotificationsEnabled(false))
                            return@QuickActionsSection
                        }
                        val systemGranted =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.POST_NOTIFICATIONS,
                                ) == PackageManager.PERMISSION_GRANTED
                            } else {
                                NotificationManagerCompat.from(context)
                                    .areNotificationsEnabled()
                            }
                        if (systemGranted) {
                            viewModel.sendIntent(ProfileIntent.SetNotificationsEnabled(true))
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            val intent =
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(
                                        Settings.EXTRA_APP_PACKAGE,
                                        context.packageName
                                    )
                                }
                            context.startActivity(intent)
                        } else {
                            val intent =
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                            context.startActivity(intent)
                        }
                    },
                    onLanguageClick = onNavigateToLanguageSelection,
                    onRestoreClick = {
                        if (subscriptionManager == null) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(R.string.paywall_error_no_subscription)
                                )
                            }
                        } else {
                            subscriptionManager.restorePurchases(
                                onSuccess = {
                                    val isPro = subscriptionManager.isProUser()
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (isPro) context.getString(R.string.profile_restore_success)
                                            else context.getString(R.string.paywall_error_no_subscription)
                                        )
                                    }
                                },
                                onError = { error ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(
                                                R.string.paywall_error_restore,
                                                error.message.orEmpty(),
                                            )
                                        )
                                    }
                                },
                            )
                        }
                    },
                )

                BilgiSection(
                    onFeedbackClick = onNavigateToFeedback,
                    onPrivacyClick = {
                        onNavigateToWebView(
                            "https://nearbyplaces.tech/privacy-policy/",
                            context.getString(R.string.profile_privacy_policy),
                        )
                    },
                    onTermsClick = {
                        onNavigateToWebView(
                            "https://nearbyplaces.tech/terms/",
                            context.getString(R.string.profile_terms),
                        )
                    },
                    onAboutClick = { openAppListing(context) },
                )

                VeriYonetimiSection(
                    onWithdrawConsentClick = { withdrawConsentDialog = true },
                    onWipeHistoryClick = { wipeHistoryDialog = true },
                    onWipeAssistantHistoryClick = { wipeAssistantHistoryDialog = true },
                )

                if (state.isLoggedIn) {
                    HesapSection(
                        onDeleteAccountClick = { viewModel.sendIntent(ProfileIntent.ShowDeleteDialog) },
                    )
                }

                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                Spacer(modifier = Modifier.height(16.dp))
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
            )
        }
    }

    if (withdrawConsentDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!roamState.isWithdrawingConsent) withdrawConsentDialog = false
            },
            title = {
                Text(
                    text = stringResource(R.string.roam_withdraw_dialog_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = SettingsTextPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.roam_withdraw_dialog_message),
                    color = SettingsTextMuted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        roamViewModel.withdrawConsent { ok ->
                            withdrawConsentDialog = false
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(
                                        if (ok) R.string.roam_withdraw_dialog_success
                                        else R.string.roam_withdraw_dialog_error
                                    )
                                )
                            }
                        }
                    },
                    enabled = !roamState.isWithdrawingConsent,
                    colors = ButtonDefaults.buttonColors(containerColor = SettingsRausch),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (roamState.isWithdrawingConsent) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.roam_withdraw_dialog_confirm),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            },
            dismissButton = {
                if (!roamState.isWithdrawingConsent) {
                    TextButton(onClick = { withdrawConsentDialog = false }) {
                        Text(stringResource(R.string.cancel), color = SettingsTextMuted)
                    }
                }
            },
            containerColor = SettingsCardBg,
            shape = RoundedCornerShape(20.dp),
        )
    }

    if (wipeHistoryDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!roamState.isWipingHistory) wipeHistoryDialog = false
            },
            title = {
                Text(
                    text = stringResource(R.string.roam_wipe_dialog_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = SettingsTextPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.roam_wipe_dialog_message),
                    color = SettingsTextMuted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        roamViewModel.wipeHistory { ok ->
                            wipeHistoryDialog = false
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(
                                        if (ok) R.string.roam_wipe_dialog_success
                                        else R.string.roam_wipe_dialog_error
                                    )
                                )
                            }
                        }
                    },
                    enabled = !roamState.isWipingHistory,
                    colors = ButtonDefaults.buttonColors(containerColor = SettingsRausch),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (roamState.isWipingHistory) {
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
                if (!roamState.isWipingHistory) {
                    TextButton(onClick = { wipeHistoryDialog = false }) {
                        Text(stringResource(R.string.cancel), color = SettingsTextMuted)
                    }
                }
            },
            containerColor = SettingsCardBg,
            shape = RoundedCornerShape(20.dp),
        )
    }

    if (wipeAssistantHistoryDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!roamState.isWipingAssistantHistory) wipeAssistantHistoryDialog = false
            },
            title = {
                Text(
                    text = stringResource(R.string.assistant_wipe_dialog_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = SettingsTextPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.assistant_wipe_dialog_message),
                    color = SettingsTextMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        roamViewModel.wipeAssistantHistory { ok ->
                            wipeAssistantHistoryDialog = false
                            if (ok) assistantStore.fireHistoryReset()
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(
                                        if (ok) R.string.assistant_wipe_dialog_success
                                        else R.string.assistant_wipe_dialog_error
                                    )
                                )
                            }
                        }
                    },
                    enabled = !roamState.isWipingAssistantHistory,
                    colors = ButtonDefaults.buttonColors(containerColor = SettingsRausch),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (roamState.isWipingAssistantHistory) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.assistant_wipe_dialog_confirm),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            },
            dismissButton = {
                if (!roamState.isWipingAssistantHistory) {
                    TextButton(onClick = { wipeAssistantHistoryDialog = false }) {
                        Text(stringResource(R.string.cancel), color = SettingsTextMuted)
                    }
                }
            },
            containerColor = SettingsCardBg,
            shape = RoundedCornerShape(20.dp),
        )
    }

    if (state.showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.sendIntent(ProfileIntent.HideLogoutDialog) },
            title = { Text(stringResource(R.string.logout_dialog_title)) },
            text = { Text(stringResource(R.string.logout_dialog_message)) },
            confirmButton = {
                TextButton(onClick = { viewModel.sendIntent(ProfileIntent.Logout) }) {
                    Text(stringResource(R.string.logout_confirm), color = SettingsRausch)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.sendIntent(ProfileIntent.HideLogoutDialog) }) {
                    Text(stringResource(R.string.cancel), color = SettingsTextMuted)
                }
            },
            containerColor = SettingsCardBg,
            shape = RoundedCornerShape(20.dp),
        )
    }

    if (state.showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.sendIntent(ProfileIntent.HideDeleteDialog) },
            title = {
                Text(
                    text = stringResource(R.string.delete_account_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = SettingsTextPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.delete_account_message),
                    color = SettingsTextMuted,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.sendIntent(ProfileIntent.ShowDeleteFinalDialog) },
                    colors = ButtonDefaults.buttonColors(containerColor = SettingsRausch),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.delete_account_continue),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.sendIntent(ProfileIntent.HideDeleteDialog) }) {
                    Text(stringResource(R.string.cancel), color = SettingsTextMuted)
                }
            },
            containerColor = SettingsCardBg,
            shape = RoundedCornerShape(24.dp),
        )
    }

    if (state.showDeleteFinalDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!state.isDeletingAccount) viewModel.sendIntent(ProfileIntent.HideDeleteFinalDialog)
            },
            title = {
                Text(
                    text = stringResource(R.string.delete_account_final_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = SettingsRausch,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.delete_account_final_message),
                    color = SettingsTextMuted,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.sendIntent(ProfileIntent.ConfirmDeleteAccount) },
                    enabled = !state.isDeletingAccount,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SettingsRausch,
                        disabledContainerColor = SettingsRausch.copy(alpha = 0.5f),
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (state.isDeletingAccount) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.delete_account_deleting),
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.delete_account_confirm),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            },
            dismissButton = {
                if (!state.isDeletingAccount) {
                    TextButton(onClick = { viewModel.sendIntent(ProfileIntent.HideDeleteFinalDialog) }) {
                        Text(stringResource(R.string.cancel), color = SettingsTextMuted)
                    }
                }
            },
            containerColor = SettingsCardBg,
            shape = RoundedCornerShape(24.dp),
        )
    }
}

@Composable
private fun QuickActionsSection(
    notificationsEnabled: Boolean,
    onToggleNotifications: (Boolean) -> Unit,
    onLanguageClick: () -> Unit,
    onRestoreClick: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.profile_quick_actions))
        SectionCard {
            BildirimSwitchRow(
                checked = notificationsEnabled,
                onToggle = onToggleNotifications,
            )
            RowDivider()
            NavRow(
                icon = Icons.Outlined.Language,
                label = stringResource(R.string.profile_language),
                onClick = onLanguageClick,
            )
            RowDivider()
            NavRow(
                icon = Icons.Outlined.Restore,
                label = stringResource(R.string.profile_restore_purchase),
                onClick = onRestoreClick,
            )
        }
    }
}

@Composable
private fun BilgiSection(
    onFeedbackClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onTermsClick: () -> Unit,
    onAboutClick: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.profile_information))
        SectionCard {
            NavRow(
                icon = Icons.Outlined.Email,
                label = stringResource(R.string.profile_feedback),
                onClick = onFeedbackClick,
            )
            RowDivider()
            NavRow(
                icon = Icons.Outlined.Policy,
                label = stringResource(R.string.profile_privacy_policy),
                onClick = onPrivacyClick,
            )
            RowDivider()
            NavRow(
                icon = Icons.Outlined.Gavel,
                label = stringResource(R.string.profile_terms),
                onClick = onTermsClick,
            )
            RowDivider()
            // Mert request: "Hakkında" (version) row goes at the
            // very end of the Bilgi card.
            NavRow(
                icon = Icons.Outlined.Info,
                label = stringResource(R.string.profile_about),
                subtitle = stringResource(R.string.profile_version, BuildConfig.VERSION_NAME),
                onClick = onAboutClick,
            )
        }
    }
}

@Composable
private fun VeriYonetimiSection(
    onWithdrawConsentClick: () -> Unit,
    onWipeHistoryClick: () -> Unit,
    onWipeAssistantHistoryClick: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.roam_settings_section_title))
        SectionCard {
            // Re-enabled when Roam ships.
            /*
            NavRow(
                icon = Icons.Outlined.DeleteSweep,
                label = stringResource(R.string.roam_settings_wipe_history),
                onClick = onWipeHistoryClick,
            )
            RowDivider()
            */
            NavRow(
                icon = Icons.Outlined.History,
                label = stringResource(R.string.assistant_settings_wipe_history),
                onClick = onWipeAssistantHistoryClick,
            )
            /*
            RowDivider()
            NavRow(
                icon = Icons.Outlined.RemoveCircle,
                label = stringResource(R.string.roam_settings_withdraw_consent),
                onClick = onWithdrawConsentClick,
            )
            */
        }
    }
}

@Composable
private fun HesapSection(
    onDeleteAccountClick: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.profile_account))
        SectionCard {
            DestructiveRow(
                icon = Icons.Outlined.DeleteForever,
                label = stringResource(R.string.delete_account_title),
                onClick = onDeleteAccountClick,
            )
        }
    }
}

@Composable
private fun SettingsTopBar(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SettingsCardBg)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.cancel),
                    tint = SettingsTextPrimary,
                )
            }
            Text(
                text = stringResource(R.string.settings_title),
                color = SettingsTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
        HorizontalDivider(thickness = 1.dp, color = SettingsHairline)
    }
}

private fun openAppListing(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}"))
        )
    }.getOrElse {
        runCatching {
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}"),
                )
            )
        }.onFailure {
            Toast.makeText(
                context,
                context.getString(R.string.profile_store_unavailable),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
}
