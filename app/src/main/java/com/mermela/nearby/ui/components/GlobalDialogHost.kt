package com.mermela.nearby.ui.components

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.mermela.nearby.data.remote.AppDialogManager
import com.mermela.nearby.data.remote.dto.nearby.AppDialogDto
import com.mermela.nearby.ui.theme.PrimaryBlue

/**
 * Global dialog host that observes AppDialogManager and shows
 * force update / maintenance dialogs over any screen.
 */
@Composable
fun GlobalDialogHost(
    appDialogManager: AppDialogManager
) {
    val dialog by appDialogManager.dialogState.collectAsState()

    dialog?.let { dialogData ->
        val context = LocalContext.current
        val activity = context as? Activity

        AlertDialog(
            onDismissRequest = {
                if (dialogData.cancellable) {
                    appDialogManager.dismissDialog()
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        handleAction(dialogData.primaryButtonAction, activity)
                        if (dialogData.cancellable) {
                            appDialogManager.dismissDialog()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = dialogData.primaryButtonText,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = if (dialogData.secondaryButtonText != null) {
                {
                    OutlinedButton(
                        onClick = {
                            handleAction(dialogData.secondaryButtonAction, activity)
                            if (dialogData.cancellable) {
                                appDialogManager.dismissDialog()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = dialogData.secondaryButtonText,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            } else null,
            title = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (dialogData.imageUrl != null) {
                        AsyncImage(
                            model = dialogData.imageUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(80.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    Text(
                        text = dialogData.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            },
            text = {
                Text(
                    text = dialogData.description,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                )
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

private fun handleAction(action: String?, activity: Activity?) {
    when (action) {
        AppDialogDto.ACTION_OPEN_STORE -> {
            activity?.let { act ->
                try {
                    act.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${act.packageName}")))
                } catch (e: Exception) {
                    act.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${act.packageName}")))
                }
            }
        }
        AppDialogDto.ACTION_CLOSE_APP -> {
            activity?.finishAffinity()
        }
        AppDialogDto.ACTION_RETRY -> {
            // Retry is handled by dismissing — the next API call will re-check
        }
    }
}
