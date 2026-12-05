package com.mermela.nearby.core.speech

import android.content.Intent
import android.speech.RecognizerIntent

private const val MINIMUM_LISTENING_LENGTH_MS = 18_000L
private const val POSSIBLY_COMPLETE_SILENCE_LENGTH_MS = 2_200L
private const val COMPLETE_SILENCE_LENGTH_MS = 2_800L

fun buildSpeechToTextIntent(localeTag: String): Intent {
    return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(
            RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS,
            MINIMUM_LISTENING_LENGTH_MS
        )
        putExtra(
            RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
            POSSIBLY_COMPLETE_SILENCE_LENGTH_MS
        )
        putExtra(
            RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
            COMPLETE_SILENCE_LENGTH_MS
        )
    }
}
