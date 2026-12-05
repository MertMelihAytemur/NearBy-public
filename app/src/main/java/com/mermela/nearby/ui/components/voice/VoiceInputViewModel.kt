package com.mermela.nearby.ui.components.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mermela.nearby.core.language.LanguagePreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Push-to-talk voice input backed by Android's [SpeechRecognizer].
 *
 * Why not the OpenAI Whisper batch path: the OS-bundled recogniser is
 * free, available offline on Android 12+, and "iyi yeter" for chat
 * queries. Google Maps uses the same engine. Quality gap vs. Whisper
 * is invisible for short query-style speech.
 *
 * Why this isn't the old VAD-driven flow: the v1 chat reused the OS
 * recogniser too, but with stock silence-timeouts (~2.8s) that
 * triggered mid-sentence cut-offs. Here we set those timeouts to
 * "effectively infinite" and rely on the user's finger to drive the
 * lifecycle:
 *
 *   press   → startRecording → SpeechRecognizer.startListening
 *   release → stopAndTranscribe → SpeechRecognizer.stopListening
 *             → onResults fires with the final transcript
 *   drag-off → cancelRecording → SpeechRecognizer.cancel (silent)
 *
 * Language follows the user's app-language preference (Türkçe by
 * default for the closed test cohort, falls back to en when the user
 * picks a locale the recogniser can't serve).
 */
@HiltViewModel
class VoiceInputViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _state = MutableStateFlow<VoiceInputState>(VoiceInputState.Idle)
    val state: StateFlow<VoiceInputState> = _state.asStateFlow()

    private val _amplitudes = MutableStateFlow(baselineAmplitudes())
    val amplitudes: StateFlow<FloatArray> = _amplitudes.asStateFlow()

    private val latestRms = MutableStateFlow(0f)
    private var pumpJob: Job? = null

    private var recognizer: SpeechRecognizer? = null
    private var pendingOnResult: ((String?) -> Unit)? = null
    private var preferOnDevice: Boolean = true
    private var accumulatedTranscript: String = ""
    private var userInitiatedStop: Boolean = false

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            Log.d(TAG, "onReadyForSpeech")
        }
        override fun onBeginningOfSpeech() {
            Log.d(TAG, "onBeginningOfSpeech")
        }
        override fun onRmsChanged(rmsdB: Float) {
            val raw = ((rmsdB + 1f) / 11f).coerceIn(0f, 1f)
            latestRms.value = latestRms.value * 0.5f + raw * 0.5f
        }
        override fun onBufferReceived(buffer: ByteArray?) {
            Log.d(TAG, "onBufferReceived size=${buffer?.size ?: 0}")
        }
        override fun onEndOfSpeech() {
            Log.d(TAG, "onEndOfSpeech (state=${_state.value::class.simpleName}) userInitiatedStop=$userInitiatedStop")
        }

        override fun onError(error: Int) {
            Log.w(TAG, "onError code=$error name=${errorName(error)} state=${_state.value::class.simpleName} userInitiatedStop=$userInitiatedStop")
            val isLanguageError = error == 13 || error == 12
            if (preferOnDevice && isLanguageError) {
                Log.w(TAG, "on-device lang unavailable — switching to network recognizer + auto-retry")
                preferOnDevice = false
                stopAmplitudePump()
                viewModelScope.launch {
                    withContext(Dispatchers.Main) {
                        destroyRecognizer()
                        _state.value = VoiceInputState.Idle
                        startRecording()
                    }
                }
                return
            }
            val isSilenceError = error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                error == SpeechRecognizer.ERROR_NO_MATCH
            if (!userInitiatedStop && isSilenceError && _state.value is VoiceInputState.Recording) {
                scheduleSilentRestart()
                return
            }
            val cb = pendingOnResult
            pendingOnResult = null
            _state.value = VoiceInputState.Idle
            stopAmplitudePump()
            cb?.invoke(accumulatedTranscript.cleanupOrNull())
            accumulatedTranscript = ""
        }

        override fun onResults(results: Bundle?) {
            val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val segment = list?.firstOrNull()?.trim().orEmpty()
            if (segment.isNotEmpty()) {
                accumulatedTranscript = if (accumulatedTranscript.isBlank()) segment
                    else "$accumulatedTranscript $segment"
            }
            if (!userInitiatedStop && _state.value is VoiceInputState.Recording) {
                scheduleSilentRestart()
                return
            }
            val cb = pendingOnResult
            pendingOnResult = null
            _state.value = VoiceInputState.Idle
            stopAmplitudePump()
            cb?.invoke(accumulatedTranscript.cleanupOrNull())
            accumulatedTranscript = ""
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val list = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        }
        override fun onEvent(eventType: Int, params: Bundle?) {
        }
    }

    fun startRecording() {
        if (_state.value != VoiceInputState.Idle) {
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            return
        }
        val onDeviceAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)

        _amplitudes.value = baselineAmplitudes()
        latestRms.value = 0f
        accumulatedTranscript = ""
        userInitiatedStop = false
        startAmplitudePump()
        viewModelScope.launch {
            withContext(Dispatchers.Main) {
                val rec = ensureRecognizer() ?: return@withContext
                runCatching { rec.cancel() }
                    .onFailure { Log.w(TAG, "pre-start cancel failed: ${it.message}") }
                rec.setRecognitionListener(listener)
                val intent = buildIntent()
                Log.d(TAG, "calling startListening locale=${intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE)}")
                runCatching { rec.startListening(intent) }
                    .onSuccess {
                        _state.value = VoiceInputState.Recording(startedAtMs = System.currentTimeMillis())
                        Log.d(TAG, "startListening dispatched — state=Recording")
                    }
                    .onFailure {
                        Log.e(TAG, "startListening threw", it)
                        _state.value = VoiceInputState.Idle
                        stopAmplitudePump()
                    }
            }
        }
    }

    private fun startAmplitudePump() {
        pumpJob?.cancel()
        pumpJob = viewModelScope.launch(Dispatchers.Default) {
            delay(WARMUP_MS)
            latestRms.value = 0f
            while (isActive) {
                val rms = latestRms.value
                val amp = (BASELINE + rms * (1f - BASELINE)).coerceIn(0f, 1f)
                val previous = _amplitudes.value
                val next = FloatArray(BAR_COUNT)
                System.arraycopy(previous, 1, next, 0, BAR_COUNT - 1)
                next[BAR_COUNT - 1] = amp
                _amplitudes.value = next
                delay(PUMP_INTERVAL_MS)
            }
        }
    }

    private fun stopAmplitudePump() {
        pumpJob?.cancel()
        pumpJob = null
    }

    /**
     * Stop the active recording. The recogniser will emit the final
     * transcript through [RecognitionListener.onResults], which forwards
     * via [onResult]. An empty / failed outcome forwards null.
     */
    fun stopAndTranscribe(onResult: (String?) -> Unit) {
        Log.d(TAG, "stopAndTranscribe entry state=${_state.value::class.simpleName}")
        val current = _state.value
        if (current !is VoiceInputState.Recording) {
            Log.w(TAG, "stopAndTranscribe skipped — state not Recording")
            return
        }
        userInitiatedStop = true
        pendingOnResult = onResult
        _state.value = VoiceInputState.Transcribing
        stopAmplitudePump()
        viewModelScope.launch {
            withContext(Dispatchers.Main) {
                runCatching { recognizer?.stopListening() }
                    .onFailure { Log.e(TAG, "stopListening threw", it) }
            }
        }
    }

    fun cancelRecording() {
        Log.d(TAG, "cancelRecording entry state=${_state.value::class.simpleName}")
        if (_state.value !is VoiceInputState.Recording) {
            Log.w(TAG, "cancelRecording skipped — state not Recording")
            return
        }
        userInitiatedStop = false
        accumulatedTranscript = ""
        pendingOnResult = null
        _state.value = VoiceInputState.Idle
        stopAmplitudePump()
        viewModelScope.launch {
            withContext(Dispatchers.Main) {
                runCatching { recognizer?.cancel() }
                    .onFailure { Log.e(TAG, "cancel threw", it) }
            }
        }
    }

    private fun scheduleSilentRestart() {
        viewModelScope.launch {
            delay(80)
            withContext(Dispatchers.Main) {
                if (_state.value !is VoiceInputState.Recording) return@withContext
                if (userInitiatedStop) return@withContext
                val rec = recognizer ?: return@withContext
                runCatching { rec.startListening(buildIntent()) }
                    .onSuccess { Log.d(TAG, "silent restart dispatched") }
                    .onFailure { Log.e(TAG, "silent restart failed", it) }
            }
        }
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        recognizer?.let { return it }
        val useOnDevice = preferOnDevice &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
        Log.d(TAG, "ensureRecognizer using=${if (useOnDevice) "OnDevice" else "Network"} preferOnDevice=$preferOnDevice")
        val rec = runCatching {
            if (useOnDevice) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
            } else {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            }
        }.getOrNull()
        recognizer = rec
        return rec
    }

    private fun destroyRecognizer() {
        runCatching { recognizer?.destroy() }
            .onFailure { Log.w(TAG, "destroy threw: ${it.message}") }
        recognizer = null
    }

    private fun buildIntent(): Intent {
        val locale = LanguagePreferences.getAppLanguage(appContext).toBcp47Tag()
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            // Effectively disable silence-driven cut-offs — the user's
            // finger is the source of truth for end-of-speech.
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS,
                60_000L,
            )
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                60_000L,
            )
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                60_000L,
            )
        }
    }

    override fun onCleared() {
        stopAmplitudePump()
        runCatching { recognizer?.destroy() }
        recognizer = null
        pendingOnResult = null
        super.onCleared()
    }
}

sealed class VoiceInputState {
    data object Idle : VoiceInputState()
    data class Recording(val startedAtMs: Long) : VoiceInputState()
    data object Transcribing : VoiceInputState()
}

const val BAR_COUNT = 36
private const val BASELINE = 0.09f
private const val PUMP_INTERVAL_MS = 55L
private const val WARMUP_MS = 450L
private const val TAG = "VoiceInput"

private fun baselineAmplitudes(): FloatArray = FloatArray(BAR_COUNT) { BASELINE }

private fun String.cleanupOrNull(): String? {
    val collapsed = trim().replace(Regex("\\s+"), " ")
    return collapsed.takeIf { it.isNotEmpty() }
}

private fun errorName(code: Int): String = when (code) {
    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "NETWORK_TIMEOUT"
    SpeechRecognizer.ERROR_NETWORK -> "NETWORK"
    SpeechRecognizer.ERROR_AUDIO -> "AUDIO"
    SpeechRecognizer.ERROR_SERVER -> "SERVER"
    SpeechRecognizer.ERROR_CLIENT -> "CLIENT"
    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "SPEECH_TIMEOUT"
    SpeechRecognizer.ERROR_NO_MATCH -> "NO_MATCH"
    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "RECOGNIZER_BUSY"
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "INSUFFICIENT_PERMISSIONS"
    10 -> "TOO_MANY_REQUESTS"
    11 -> "SERVER_DISCONNECTED"
    12 -> "LANGUAGE_NOT_SUPPORTED"
    13 -> "LANGUAGE_UNAVAILABLE"
    14 -> "CANNOT_CHECK_SUPPORT"
    15 -> "CANNOT_LISTEN_TO_DOWNLOAD_EVENTS"
    else -> "UNKNOWN($code)"
}

/**
 * Convert the app-language ISO-639-1 code stored by
 * [LanguagePreferences] into a BCP-47 tag the recognizer accepts.
 * Region defaults follow the most-used variant per language inside
 * the NearBy supported set.
 */
private fun String.toBcp47Tag(): String = when (this) {
    "tr" -> "tr-TR"
    "de" -> "de-DE"
    "es" -> "es-ES"
    "fr" -> "fr-FR"
    "it" -> "it-IT"
    "pt" -> "pt-PT"
    "ru" -> "ru-RU"
    "en" -> "en-US"
    else -> "en-US"
}
