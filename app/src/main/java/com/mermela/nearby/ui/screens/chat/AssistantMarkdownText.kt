package com.mermela.nearby.ui.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.ui.theme.PrimaryBlue

@Composable
fun AssistantMarkdownText(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = Color(0xFF222222),
    accentColor: Color = PrimaryBlue,
) {
    val blocks = remember(text) { parseMarkdownBlocks(text) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> Text(
                    text = inlineAnnotated(block.text, accentColor),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    lineHeight = 22.sp,
                )

                is MdBlock.Paragraph -> Text(
                    text = inlineAnnotated(block.text, accentColor),
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor,
                    lineHeight = 20.sp,
                )

                is MdBlock.Bullet -> Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = inlineAnnotated(block.text, accentColor),
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor,
                        lineHeight = 20.sp,
                        modifier = Modifier.weight(1f),
                    )
                }

                is MdBlock.Numbered -> Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = "${block.number}.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = inlineAnnotated(block.text, accentColor),
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor,
                        lineHeight = 20.sp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private sealed interface MdBlock {
    data class Heading(val text: String, val level: Int) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Bullet(val text: String) : MdBlock
    data class Numbered(val number: String, val text: String) : MdBlock
}

private val numberedRegex = Regex("""^(\d{1,2})[.)]\s+(.*)""")
private val linkRegex = Regex("""\[([^\]]+)]\(([^)\s]+)\)""")

private fun parseMarkdownBlocks(input: String): List<MdBlock> {
    val blocks = mutableListOf<MdBlock>()
    val paragraph = StringBuilder()

    fun flushParagraph() {
        if (paragraph.isNotEmpty()) {
            blocks += MdBlock.Paragraph(paragraph.toString())
            paragraph.clear()
        }
    }

    input.replace("\r\n", "\n").split("\n").forEach { rawLine ->
        val line = rawLine.trimEnd()
        val trimmed = line.trimStart()
        when {
            trimmed.isEmpty() -> flushParagraph()

            trimmed.startsWith("### ") || trimmed.startsWith("## ") || trimmed.startsWith("# ") -> {
                flushParagraph()
                val level = trimmed.takeWhile { it == '#' }.length
                blocks += MdBlock.Heading(trimmed.drop(level).trim(), level)
            }

            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                flushParagraph()
                blocks += MdBlock.Bullet(trimmed.drop(2).trim())
            }

            else -> {
                val match = numberedRegex.find(trimmed)
                if (match != null) {
                    flushParagraph()
                    blocks += MdBlock.Numbered(match.groupValues[1], match.groupValues[2].trim())
                } else {
                    if (paragraph.isNotEmpty()) paragraph.append('\n')
                    paragraph.append(line)
                }
            }
        }
    }
    flushParagraph()
    return blocks
}

private fun inlineAnnotated(raw: String, accent: Color): AnnotatedString = buildAnnotatedString {
    var i = 0
    val n = raw.length
    while (i < n) {
        when {
            raw.startsWith("**", i) -> {
                val end = raw.indexOf("**", i + 2)
                if (end > i + 1) {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                        append(raw.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append("**")
                    i += 2
                }
            }

            raw[i] == '*' -> {
                val end = raw.indexOf('*', i + 1)
                if (end > i) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(raw.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append('*')
                    i += 1
                }
            }

            raw[i] == '[' -> {
                val match = linkRegex.find(raw, i)
                if (match != null && match.range.first == i) {
                    withLink(
                        LinkAnnotation.Url(
                            url = match.groupValues[2],
                            styles = TextLinkStyles(
                                SpanStyle(color = accent, textDecoration = TextDecoration.Underline),
                            ),
                        ),
                    ) {
                        append(match.groupValues[1])
                    }
                    i = match.range.last + 1
                } else {
                    append('[')
                    i += 1
                }
            }

            else -> {
                append(raw[i])
                i += 1
            }
        }
    }
}
