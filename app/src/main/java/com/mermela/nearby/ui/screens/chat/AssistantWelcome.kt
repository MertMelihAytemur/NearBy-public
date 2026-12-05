package com.mermela.nearby.ui.screens.chat

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R

private data class Starter(
    @StringRes val labelRes: Int,
    @StringRes val promptRes: Int,
    val icon: ImageVector,
    val iconTint: Color,
)

private val STARTER_CATALOG: Map<String, Starter> = mapOf(
    "trip" to Starter(R.string.assistant_starter_trip_label, R.string.assistant_starter_trip_prompt, Icons.Outlined.Luggage, Color(0xFF1D75D8)),
    "coffee" to Starter(R.string.assistant_starter_coffee_label, R.string.assistant_starter_coffee_prompt, Icons.Outlined.Coffee, Color(0xFF9C6B45)),
    "evening" to Starter(R.string.assistant_starter_evening_label, R.string.assistant_starter_evening_prompt, Icons.Outlined.NightsStay, Color(0xFF6B6FB0)),
    "pharmacy" to Starter(R.string.assistant_starter_pharmacy_label, R.string.assistant_starter_pharmacy_prompt, Icons.Outlined.LocalPharmacy, Color(0xFF4C9A5A)),
    "route" to Starter(R.string.assistant_starter_route_label, R.string.assistant_starter_route_prompt, Icons.Outlined.Route, Color(0xFFD08237)),
)

private val DEFAULT_STARTER_KEYS = listOf("trip", "coffee", "evening", "pharmacy")

private val TitleColor = Color(0xFF1A1A1A)
private val SubtitleColor = Color(0xFF6E6E73)
private val CardFill = Color(0xFFEEF5FF)
private val CardBorder = Color(0xFFC9DCFF)
private val CardLabel = Color(0xFF2A2A2A)
private val IconCircle = Color(0xFFFFFFFF)
private val Chevron = Color(0xFF8FA3C4)

@Composable
fun AssistantWelcome(
    onStarterTap: (String) -> Unit,
    modifier: Modifier = Modifier,
    starterKeys: List<String> = emptyList(),
) {
    val context = LocalContext.current
    val rows = remember(starterKeys) {
        val keys = starterKeys.ifEmpty { DEFAULT_STARTER_KEYS }
        val resolved = keys.mapNotNull { STARTER_CATALOG[it] }
            .ifEmpty { DEFAULT_STARTER_KEYS.mapNotNull { STARTER_CATALOG[it] } }
        resolved.chunked(2)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "👋", fontSize = 15.sp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.assistant_welcome_label),
                color = SubtitleColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.assistant_welcome_title),
            color = TitleColor,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 32.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.assistant_welcome_subtitle),
            color = SubtitleColor,
            fontSize = 15.sp,
            lineHeight = 21.sp,
        )
        Spacer(Modifier.height(22.dp))
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                row.forEach { starter ->
                    StarterCard(
                        starter = starter,
                        onTap = { onStarterTap(context.getString(starter.promptRes)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StarterCard(
    starter: Starter,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Surface(
        modifier = modifier.height(76.dp).pressScale(interaction),
        shape = RoundedCornerShape(16.dp),
        color = CardFill,
        border = BorderStroke(1.dp, CardBorder),
        onClick = onTap,
        interactionSource = interaction,
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(IconCircle, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = starter.icon,
                    contentDescription = null,
                    tint = starter.iconTint,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(starter.labelRes),
                color = CardLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = Chevron,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
