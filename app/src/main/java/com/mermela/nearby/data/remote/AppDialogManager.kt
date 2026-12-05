package com.mermela.nearby.data.remote

import com.mermela.nearby.data.remote.dto.nearby.AppDialogDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Singleton manager that holds the current global dialog state.
 * Fed by AppDialogInterceptor from every API response.
 * Observed by GlobalDialogHost in the UI layer.
 */
@Singleton
class AppDialogManager @Inject constructor() {

    private val _dialogState = MutableStateFlow<AppDialogDto?>(null)
    val dialogState: StateFlow<AppDialogDto?> = _dialogState.asStateFlow()

    private var lastDialogHash: Int? = null

    /**
     * Called by the interceptor when a dialog is found in a response.
     * Deduplicates: if the same dialog (by type + title hash) is already showing, skip.
     */
    fun handle(dialog: AppDialogDto) {
        val hash = (dialog.type + dialog.title).hashCode()
        if (hash == lastDialogHash && _dialogState.value != null) {
            Timber.d("AppDialogManager: duplicate dialog skipped (type=${dialog.type})")
            return
        }
        lastDialogHash = hash
        _dialogState.value = dialog
        Timber.d("AppDialogManager: dialog emitted (type=${dialog.type})")
    }

    /**
     * Called when the user dismisses a dialog (only for cancellable dialogs).
     */
    fun dismissDialog() {
        _dialogState.value = null
        lastDialogHash = null
        Timber.d("AppDialogManager: dialog dismissed")
    }
}
