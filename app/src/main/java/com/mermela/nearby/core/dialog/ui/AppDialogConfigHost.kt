package com.mermela.nearby.core.dialog.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.mermela.nearby.core.dialog.AppDialogConfigHandler
import com.mermela.nearby.core.dialog.RemoteDialog
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AppDialogConfigHostViewModel @Inject constructor(
    val handler: AppDialogConfigHandler,
) : ViewModel()

@Composable
fun AppDialogConfigHost(
    viewModel: AppDialogConfigHostViewModel = hiltViewModel(),
) {
    val current by viewModel.handler.currentDialog.collectAsState()
    val dialog = current ?: return
    when (dialog.type) {
        "softRate" -> StarRateDialog(
            model = dialog,
            onOutcome = { outcome -> viewModel.handler.dismiss(outcome) },
        )
        else -> Unit
    }
}
