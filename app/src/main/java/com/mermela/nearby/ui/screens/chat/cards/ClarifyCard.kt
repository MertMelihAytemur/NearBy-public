package com.mermela.nearby.ui.screens.chat.cards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.ui.screens.chat.pressScale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

private val CardFill = Color(0xFFF2F2F7)
private val ChipFill = Color(0xFFF0F0F0)
private val ChipBorder = Color(0xFFD9D9D9)
private val ChipText = Color(0xFF333333)
private val TextPrimary = Color(0xFF222222)

@Composable
fun ClarifyCard(
    rawJson: String,
    onChipTap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val parsed = remember(rawJson) { parseClarifyPayload(rawJson) }


    if (parsed == null) return

    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = 4.dp,
        bottomEnd = 20.dp,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = 40.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Surface(
            shape = bubbleShape,
            color = CardFill,
            shadowElevation = 2.dp,
        ) {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = parsed.question,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 20.sp,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                if (parsed.suggestions.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(parsed.suggestions) { label ->
                            val chipInteraction =
                                remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                            Surface(
                                color = ChipFill,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, ChipBorder),
                                onClick = { onChipTap(label) },
                                interactionSource = chipInteraction,
                                modifier = Modifier.pressScale(chipInteraction),
                            ) {
                                Text(
                                    text = label,
                                    color = ChipText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(
                                        horizontal = 14.dp,
                                        vertical = 8.dp
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ClarifyPayload(
    val question: String,
    val suggestions: List<String>,
)

private val json = Json { ignoreUnknownKeys = true }

private fun parseClarifyPayload(raw: String): ClarifyPayload? = runCatching {
    val root = json.parseToJsonElement(raw) as? JsonObject ?: return@runCatching null
    val question = (root["question"] as? kotlinx.serialization.json.JsonPrimitive)
        ?.contentOrNull?.trim()
        ?: return@runCatching null
    if (question.isEmpty()) return@runCatching null
    val suggestions = (root["suggestions"] as? kotlinx.serialization.json.JsonArray)
        ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf { s -> s.isNotEmpty() } }
        ?.take(5)
        .orEmpty()
    ClarifyPayload(question = question, suggestions = suggestions)
}.getOrNull()
