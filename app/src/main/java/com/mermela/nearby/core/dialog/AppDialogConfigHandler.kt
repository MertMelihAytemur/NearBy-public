package com.mermela.nearby.core.dialog

import com.mermela.nearby.data.remote.api.NearbyApiService
import dagger.Lazy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppDialogConfigHandler @Inject constructor(
    private val apiLazy: Lazy<NearbyApiService>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _currentDialog = MutableStateFlow<RemoteDialog?>(null)
    val currentDialog: StateFlow<RemoteDialog?> = _currentDialog.asStateFlow()

    private val queue = ArrayDeque<RemoteDialog>()

    @Synchronized
    fun enqueue(dialog: RemoteDialog) {
        if (_currentDialog.value?.seenPayload?.promptKey == dialog.seenPayload?.promptKey &&
            _currentDialog.value != null
        ) {
            return
        }
        if (queue.any { it.seenPayload?.promptKey == dialog.seenPayload?.promptKey }) return
        if (_currentDialog.value == null) {
            _currentDialog.value = dialog
        } else {
            queue.addLast(dialog)
        }
    }

    @Synchronized
    fun dismiss(outcome: String) {
        val active = _currentDialog.value ?: return
        val key = active.seenPayload?.promptKey
        if (active.requiresSeen && !key.isNullOrBlank()) {
            scope.launch {
                runCatching {
                    apiLazy.get().dialogSeen(DialogSeenRequest(promptKey = key, outcome = outcome))
                }.onFailure { Timber.w(it, "[dialog] markSeen failed key=$key outcome=$outcome") }
            }
        }
        _currentDialog.value = queue.removeFirstOrNull()
    }
}

@kotlinx.serialization.Serializable
data class DialogSeenRequest(
    val promptKey: String,
    val outcome: String,
)
