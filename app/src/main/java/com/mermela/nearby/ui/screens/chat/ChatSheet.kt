package com.mermela.nearby.ui.screens.chat

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R
import com.mermela.nearby.domain.ActiveToolStatus
import com.mermela.nearby.domain.ChatMessage
import com.mermela.nearby.domain.MarkerState
import com.mermela.nearby.data.trips.TripIntentSubmitRequest
import com.mermela.nearby.domain.QuickActionItem
import com.mermela.nearby.domain.ToolActivity
import com.mermela.nearby.ui.screens.sheet.MapSheetValue
import com.mermela.nearby.ui.theme.PrimaryBlue

@Composable
fun ChatSheet(
    sheetValue: MapSheetValue,
    sheetTargetValue: MapSheetValue,
    messages: List<ChatMessage>,
    activeTool: ActiveToolStatus?,
    activitySteps: List<ToolActivity> = emptyList(),
    isStreaming: Boolean,
    markers: List<MarkerState>,
    hasUnread: Boolean,
    onSendMessage: (String) -> Unit,
    onShowOnMap: (layer: String) -> Unit,
    onMarkerTap: (MarkerState) -> Unit,
    onCardOpenDetail: (placeId: String) -> Unit,
    onOpenTripDetail: (tripId: String) -> Unit = {},
    onSaveDayPlan: (rawJson: String, onResult: (Boolean) -> Unit) -> Unit = { _, _ -> },
    onLoadMoreMarkers: (messageId: String, layer: String) -> Unit,
    savedPlaceIds: Set<String>,
    onToggleSaved: (MarkerState) -> Unit,
    userLatitude: Double? = null,
    userLongitude: Double? = null,
    onCardChipTap: (cardId: String, chipLabel: String) -> Unit,
    onSubmitTripIntent: (TripIntentSubmitRequest) -> Unit = {},
    onCancelTripIntent: (conversationId: String?) -> Unit = {},
    onConsumeCard: (cardId: String) -> Unit = {},
    onInputFocused: () -> Unit,
    onToggleSheet: () -> Unit,
    onClearChat: () -> Unit = {},
    onStarterTap: (String) -> Unit = {},
    welcomeStarterKeys: List<String> = emptyList(),
    inputFocusRequester: FocusRequester,
    quickActions: List<QuickActionItem> = emptyList(),
    scrollToBottomSignal: kotlinx.coroutines.flow.SharedFlow<Unit>? = null,
    chatLimitReached: Boolean = false,
    onUpgradeTap: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = LocalContext.current

    var scrollTrigger by remember { mutableStateOf(0) }

    var chatAtBottom by remember { mutableStateOf(true) }
    LaunchedEffect(sheetValue) {
        if (sheetValue != MapSheetValue.Closed) scrollTrigger++
    }
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val isImeOpen = imeBottom > 0.dp
    LaunchedEffect(isImeOpen) {
        if (isImeOpen) scrollTrigger++
    }

    LaunchedEffect(scrollToBottomSignal) {
        scrollToBottomSignal?.collect { scrollTrigger++ }
    }

    val pendingReply = isStreaming && run {
        val lastUserIdx = messages.indexOfLast { it is ChatMessage.User }
        messages.drop(lastUserIdx + 1)
            .none { it is ChatMessage.AssistantText && it.text.isNotEmpty() }
    }
    val effectiveStatus = activeTool?.takeIf { it.tool != "_thinking" }?.status

    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                })
            },
    ) {
        AssistantSheetHeader(
            isExpanded = sheetValue != MapSheetValue.Closed,
            showUnreadDot = hasUnread && sheetValue == MapSheetValue.Closed,
            onToggleTap = onToggleSheet,
            onClearChat = onClearChat,
        )

        val showBody = sheetValue != MapSheetValue.Closed ||
            sheetTargetValue != MapSheetValue.Closed
        if (showBody) {
            if (messages.isEmpty()) {
                AssistantWelcome(
                    onStarterTap = onStarterTap,
                    starterKeys = welcomeStarterKeys,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true),
                )
            } else {
                MessageList(
                    messages = messages,
                    showAssistantTyping = pendingReply,
                    statusText = effectiveStatus,
                    activitySteps = activitySteps,
                    isStreaming = isStreaming,
                    onCardChipTap = onCardChipTap,
                    onMarkerTap = onMarkerTap,
                    onCardOpenDetail = onCardOpenDetail,
                    onOpenTripDetail = onOpenTripDetail,
                    onSaveDayPlan = onSaveDayPlan,
                    onSubmitTripIntent = onSubmitTripIntent,
                    onCancelTripIntent = onCancelTripIntent,
                    onConsumeCard = onConsumeCard,
                    onLoadMoreMarkers = onLoadMoreMarkers,
                    savedPlaceIds = savedPlaceIds,
                    onToggleSaved = onToggleSaved,
                    userLatitude = userLatitude,
                    userLongitude = userLongitude,
                    onFlightChangeDates = { onSendMessage(context.getString(R.string.flight_change_dates_prompt)) },
                    onShowOnMap = { layer -> onShowOnMap(layer) },
                    onNearBottomChanged = { chatAtBottom = it },
                    scrollToBottomTrigger = scrollTrigger,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 0.dp)
                        .weight(1f, fill = true),
                )
            }

            // Suggestion chips hidden for now (server still sends them).
            // Re-enable by uncommenting this block.
            /*
            AnimatedVisibility(
                visible = !isStreaming && quickActions.isNotEmpty() && chatAtBottom,
                enter = slideInVertically(tween(240)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(140)),
            ) {
                QuickActionsCard(
                    items = quickActions,
                    onItemTap = { item -> onSendMessage(item.prompt) },
                )
            }
            */

            if (chatLimitReached) {
                ChatLimitBar(onTap = onUpgradeTap)
            } else {
                ChatInput(
                    onSend = onSendMessage,
                    onFocusGained = onInputFocused,
                    enabled = !isStreaming,
                    focusRequester = inputFocusRequester,
                )
            }
        }
    }
}

@Composable
private fun ChatLimitBar(onTap: () -> Unit) {
    Surface(color = Color.White, modifier = Modifier.fillMaxWidth()) {
        Surface(
            color = PrimaryBlue.copy(alpha = 0.10f),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .clickable(onClick = onTap),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.chat_limit_reached_upgrade),
                    color = PrimaryBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

private val CtaColor = Color(0xFFFF385C)

@Composable
private fun ShowOnMapCta(count: Int, onTap: () -> Unit) {
    Surface(
        color = CtaColor,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onTap),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Map,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (count > 0) {
                    stringResource(R.string.assistant_show_on_map_with_count, count)
                } else {
                    stringResource(R.string.assistant_show_on_map)
                },
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
