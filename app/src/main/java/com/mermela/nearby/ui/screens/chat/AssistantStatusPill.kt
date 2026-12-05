package com.mermela.nearby.ui.screens.chat

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PillBackground = Color(0xFFF2F2F7)
private val PillTextColor = Color(0xFF6E6E73)
private val PillDotColor = Color(0xFF8E8E93)

@Composable
fun AssistantStatusPill(
    statusText: String,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "status-pill")
    val dotAlphas = List(3) { i ->
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 720, delayMillis = i * 180),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dot-$i",
        )
    }

    Row(
        modifier = modifier
            .padding(start = 8.dp)
            .background(color = PillBackground, shape = RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            dotAlphas.forEach { alpha ->
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(PillDotColor.copy(alpha = alpha.value)),
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        AnimatedContent(
            targetState = statusText,
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
            },
            label = "status-text",
        ) { current ->
            Text(
                text = current,
                style = MaterialTheme.typography.bodyMedium,
                color = PillTextColor,
                fontSize = 14.sp,
            )
        }
    }
}
