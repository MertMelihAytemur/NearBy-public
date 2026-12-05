package com.mermela.nearby.ui.screens.chat

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.mermela.nearby.R
import com.mermela.nearby.ui.components.voice.VoiceInputState
import com.mermela.nearby.ui.components.voice.VoiceInputViewModel
import kotlinx.coroutines.delay

private val AirbnbRausch = Color(0xFFFF385C)
private val PrimaryBlue = Color(0xFF4285F4)
private val HairlineGrey = Color(0xFFE6E6E6)
private val PlaceholderGrey = Color(0xFF9B9B9B)
private val RecordingRed = Color(0xFFFF3B30)
private val RecordingGreen = Color(0xFF34C759)
private val CancelChipBg = Color(0xFFFDECEC)
private val TimerInk = Color(0xFF222222)
private val WaveformGreen = Color(0xFF7CD992)

@Composable
fun ChatInput(
    onSend: (String) -> Unit,
    onFocusGained: () -> Unit = {},
    onVoiceTap: () -> Unit = {},
    enabled: Boolean = true,
    focusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    voiceViewModel: VoiceInputViewModel = hiltViewModel(),
) {
    var text by rememberSaveable { mutableStateOf("") }
    val canSend = enabled && text.isNotBlank()
    val context = LocalContext.current
    val voiceState by voiceViewModel.state.collectAsStateWithLifecycle()
    val amplitudes by voiceViewModel.amplitudes.collectAsStateWithLifecycle()

    var pendingStart by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingStart) {
            voiceViewModel.startRecording()
        }
        pendingStart = false
    }

    fun hasMicPermission(): Boolean = ContextCompat.checkSelfPermission(
        context, Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    fun beginVoice() {
        onVoiceTap()
        if (hasMicPermission()) {
            voiceViewModel.startRecording()
        } else {
            pendingStart = true
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun finishVoice() {
        if (voiceState !is VoiceInputState.Recording) return
        voiceViewModel.stopAndTranscribe { transcript ->
            if (!transcript.isNullOrBlank()) {
                text = transcript.trim()
            }
        }
    }

    fun cancelVoice() {
        if (voiceState is VoiceInputState.Recording) {
            voiceViewModel.cancelRecording()
        }
    }

    fun toggleVoice() {
        when (voiceState) {
            VoiceInputState.Idle -> beginVoice()
            is VoiceInputState.Recording -> finishVoice()
            VoiceInputState.Transcribing -> Unit
        }
    }

    fun submit() {
        if (!canSend) return
        onSend(text.trim())
        text = ""
    }

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(28.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(28.dp)),
        border = BorderStroke(1.dp, HairlineGrey),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (val s = voiceState) {
                is VoiceInputState.Recording -> RecordingBar(
                    startedAtMs = s.startedAtMs,
                    amplitudes = amplitudes,
                    onCancel = ::cancelVoice,
                    modifier = Modifier.weight(1f),
                )
                VoiceInputState.Transcribing -> TranscribingHint(modifier = Modifier.weight(1f))
                else -> {
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        enabled = enabled,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .then(
                                if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
                            )
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) onFocusGained()
                            },
                        textStyle = TextStyle(
                            color = TimerInk,
                            fontSize = 15.sp,
                        ),
                        singleLine = false,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submit() }),
                        decorationBox = { inner ->
                            if (text.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.chat_input_placeholder),
                                    color = if (enabled) PlaceholderGrey else PlaceholderGrey.copy(alpha = 0.6f),
                                    fontSize = 15.sp,
                                )
                            }
                            inner()
                        },
                    )
                }
            }

            // WhatsApp-style trailing action: mic by default (empty input),
            // send once the user has typed something. Voice states (recording /
            // transcribing) always keep the mic button so its stop/spinner show.
            if (voiceState is VoiceInputState.Idle && canSend) {
                val sendInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                IconButton(
                    onClick = ::submit,
                    interactionSource = sendInteraction,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(40.dp)
                        .pressScale(sendInteraction)
                        .clip(CircleShape)
                        .background(color = PrimaryBlue, shape = CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.chat_send),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                MicButton(
                    voiceState = voiceState,
                    onTap = ::toggleVoice,
                )
            }
        }
    }
}

@Composable
private fun MicButton(
    voiceState: VoiceInputState,
    onTap: () -> Unit,
) {
    val isRecording = voiceState is VoiceInputState.Recording
    val isTranscribing = voiceState is VoiceInputState.Transcribing

    val pulseTransition = rememberInfiniteTransition(label = "MicPulse")
    val pulseScale by if (isRecording) {
        pulseTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "MicScale",
        )
    } else {
        animateFloatAsState(targetValue = 1f, label = "MicScaleStatic")
    }
    val micInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }

    Box(
        modifier = Modifier
            .padding(end = 2.dp)
            .size(44.dp)
            .scale(pulseScale)
            .pressScale(micInteraction)
            .clip(CircleShape)
            .background(
                color = when {
                    isRecording -> RecordingGreen
                    isTranscribing -> Color(0xFFF1F1F4)
                    else -> Color.Transparent
                },
                shape = CircleShape,
            )
            .clickable(
                enabled = !isTranscribing,
                interactionSource = micInteraction,
                indication = null,
                onClick = onTap,
            ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isTranscribing -> CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = AirbnbRausch,
            )
            isRecording -> Icon(
                imageVector = Icons.Filled.Stop,
                contentDescription = stringResource(R.string.chat_voice_stop),
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
            else -> Icon(
                imageVector = Icons.Outlined.Mic,
                contentDescription = stringResource(R.string.chat_voice_start),
                tint = Color(0xFF717171),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun RecordingBar(
    startedAtMs: Long,
    amplitudes: FloatArray,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var elapsedMs by remember { mutableIntStateOf(0) }
    LaunchedEffect(startedAtMs) {
        while (true) {
            elapsedMs = (System.currentTimeMillis() - startedAtMs).toInt()
            delay(150)
        }
    }

    Row(
        modifier = modifier.padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(CancelChipBg)
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.chat_voice_cancel),
                tint = RecordingRed,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = formatElapsed(elapsedMs),
            color = TimerInk,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(40.dp),
        )
        Waveform(
            amplitudes = amplitudes,
            tint = WaveformGreen,
            modifier = Modifier
                .weight(1f)
                .height(28.dp),
        )
    }
}

@Composable
private fun Waveform(
    amplitudes: FloatArray,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val sampleAtNs = remember(amplitudes) { System.nanoTime() }
    var nowNs by remember { mutableLongStateOf(System.nanoTime()) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { frameTimeNanos -> nowNs = frameTimeNanos }
        }
    }
    Canvas(modifier = modifier) {
        if (amplitudes.isEmpty()) return@Canvas
        val barCount = amplitudes.size
        val totalWidth = size.width
        val totalHeight = size.height
        val slot = totalWidth / barCount
        val barWidth = (slot * 0.48f).coerceAtLeast(2f)
        val centerY = totalHeight / 2f
        val elapsedMs = ((nowNs - sampleAtNs).coerceAtLeast(0L) / 1_000_000L).toFloat()
        val scroll = (1f - elapsedMs / WAVEFORM_PUMP_MS).coerceIn(0f, 1f)
        val shift = slot * scroll
        for (i in 0 until barCount) {
            val amp = amplitudes[i].coerceIn(0f, 1f)
            if (amp <= 0f) continue
            val barHeight = (amp * totalHeight).coerceAtLeast(barWidth)
            val x = i * slot + shift + (slot - barWidth) / 2f
            val top = centerY - barHeight / 2f
            drawRoundRect(
                color = tint,
                topLeft = Offset(x, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

private const val WAVEFORM_PUMP_MS = 55f

private fun formatElapsed(ms: Int): String {
    val totalSec = ms / 1000
    val mm = totalSec / 60
    val ss = totalSec % 60
    return "%d:%02d".format(mm, ss)
}

@Composable
private fun TranscribingHint(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.chat_transcribing),
            color = PlaceholderGrey,
            fontSize = 14.sp,
        )
    }
}
