package com.mermela.nearby.ui.screens.chat

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Indication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Press-and-release scale: the element shrinks slightly while pressed and
 * springs back on release. Drive it from the SAME [interactionSource] that
 * handles the click (e.g. pass it to `Surface(onClick=…, interactionSource=…)`
 * or `clickable(interactionSource=…)`).
 */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.95f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "pressScale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Clickable + press-scale in one call, for plain clickable elements that don't
 * already use `Surface(onClick=…)`. Scale-only by default (no ripple) so the
 * shrink is the feedback; pass an [indication] to keep a ripple too.
 */
fun Modifier.bounceClick(
    enabled: Boolean = true,
    indication: Indication? = null,
    pressedScale: Float = 0.95f,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    pressScale(interaction, pressedScale)
        .clickable(
            interactionSource = interaction,
            indication = indication,
            enabled = enabled,
            onClick = onClick,
        )
}
