package com.mermela.nearby.ui.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R

private val AirbnbRausch = Color(0xFFFF385C)
private val OnlineGreen = Color(0xFF4CAF50)
private val MutedText = Color(0xFF717171)
private val UnreadRed = Color(0xFFFF385C)
private val HeaderDivider = Color(0xFFEBEBEB)

@Composable
fun AssistantSheetHeader(
    isExpanded: Boolean,
    showUnreadDot: Boolean,
    onToggleTap: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Flat (no shadow) — Mert reverted the lift after seeing it land.
    // The sheet itself owns its 2dp ChatSheet shadow already; adding
    // an inner header shadow read as a heavy double-edge.
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = !isExpanded, onClick = onToggleTap),
        color = Color.White,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.assistant_brand_name),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF222222),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(color = OnlineGreen, shape = CircleShape),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.assistant_status_online),
                        fontSize = 11.sp,
                        color = MutedText,
                        style = MaterialTheme.typography.labelSmall,
                    )
                    // Unread nudge: red dot + "Yeni mesaj" sits to the
                    // right of "Çevrimiçi" while the sheet is closed
                    // and there's an unseen assistant reply. Goes away
                    // the moment the sheet snaps to Full (markSeen()
                    // fires from AssistantSurface).
                    if (showUnreadDot) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(color = UnreadRed, shape = CircleShape),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.assistant_sheet_unread_label),
                            fontSize = 11.sp,
                            color = UnreadRed,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }

            if (isExpanded) {
                var menuOpen by remember { mutableStateOf(false) }
                Box {
                    val optionsInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    IconButton(
                        onClick = { menuOpen = true },
                        interactionSource = optionsInteraction,
                        modifier = Modifier.pressScale(optionsInteraction),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = stringResource(R.string.assistant_sheet_options),
                            tint = MutedText,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.assistant_clear_chat)) },
                            onClick = {
                                menuOpen = false
                                onClearChat()
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                        )
                    }
                }
            }

            val toggleInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            IconButton(
                onClick = onToggleTap,
                interactionSource = toggleInteraction,
                modifier = Modifier.pressScale(toggleInteraction),
            ) {
                Icon(
                    imageVector = if (isExpanded) {
                        Icons.Filled.KeyboardArrowDown
                    } else {
                        Icons.Filled.KeyboardArrowUp
                    },
                    contentDescription = stringResource(
                        if (isExpanded) R.string.assistant_sheet_collapse
                        else R.string.assistant_sheet_expand
                    ),
                    tint = AirbnbRausch,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = HeaderDivider,
        )
        }
    }
}
