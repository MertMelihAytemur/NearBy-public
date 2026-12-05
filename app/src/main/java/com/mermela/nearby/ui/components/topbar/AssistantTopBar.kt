package com.mermela.nearby.ui.components.topbar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R
import com.mermela.nearby.domain.repository.AutocompletePrediction
import kotlinx.coroutines.delay

/**
 * Floating overlay toolbar above the map. Two slots in the row:
 *   - Left:  location pill — current city + tap to open the
 *            location picker.
 *   - Right: live Google Places autocomplete search field rendered
 *            in the same visual language as v1's HomeHeader pill —
 *            32dp rounded, 18dp shadow elevation, LightGray border.
 *
 * Three dropdown states (anchored under the row in the same Column):
 *   - Focused, query empty, history non-empty → recent picks list
 *     (Icons.Outlined.History rows). Surfaces immediately on first
 *     focus so the user can re-tap a previously visited place.
 *   - Query non-empty + (loading or have suggestions) → autocomplete
 *     results (Icons.Outlined.Place rows).
 *   - Otherwise → hidden.
 *
 * Picking a row routes through AssistantViewModel.selectPrediction
 * → marker drop + camera recenter + chat-less assistant turn (event
 * driven; no user bubble, no sheet auto-expand). The assistant
 * reply surfaces via the in-app banner / header dot / chime.
 */
private val InactiveGrey = Color(0xFF717171)
private val CardWhite = Color(0xFFFFFFFF)
private val OnPill = Color(0xFF222222)
private val AirbnbRausch = Color(0xFFFF385C)
private val Hairline = Color(0xFFEBEBEB)
// Bumped from LightGray @ 0.3 → near-solid #DDD so the pill outline
// reads clearly against the white surface on a sunlit screen. v1
// HomeHeader's 0.3 alpha was too faint to register as a border.
private val PillBorder = Color(0xFFDDDDDD)

// Cycling placeholder hints shown when the search field is empty +
// unfocused. Backed by `R.array.assistant_topbar_search_hints` so the
// cadence follows the active locale (see SearchPill).

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssistantTopBar(
    cityName: String?,
    onLocationTap: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    suggestions: List<AutocompletePrediction>,
    searchHistory: List<AutocompletePrediction>,
    isSearching: Boolean,
    isFocused: Boolean,
    onSearchFocusChange: (Boolean) -> Unit,
    onSuggestionSelected: (AutocompletePrediction) -> Unit,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Fixed 40/60 split — long city names no longer crush the
            // search box. Both halves are single-line ellipsized.
            LocationPill(
                cityName = cityName,
                onClick = onLocationTap,
                modifier = Modifier.weight(0.4f),
            )
            SearchPill(
                query = searchQuery,
                isFocused = isFocused,
                onQueryChange = onSearchQueryChange,
                onClear = onClearSearch,
                onFocusChange = onSearchFocusChange,
                modifier = Modifier.weight(0.6f),
            )
        }

        // Dropdown decision tree. History wins only when nothing has
        // been typed; the moment the user starts typing we switch to
        // live suggestions even if history would otherwise still be
        // showing.
        val showHistory = isFocused && searchQuery.isBlank() && searchHistory.isNotEmpty()
        val showSuggestions = searchQuery.isNotBlank() && (isSearching || suggestions.isNotEmpty())
        val showDropdown = showHistory || showSuggestions

        AnimatedVisibility(
            visible = showDropdown,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(180)),
        ) {
            DropdownPanel(
                items = if (showHistory) searchHistory else suggestions,
                rowIcon = if (showHistory) Icons.Outlined.History else Icons.Outlined.Place,
                isLoading = !showHistory && isSearching && suggestions.isEmpty(),
                onItemTap = onSuggestionSelected,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

/**
 * Compact location chip — pin icon + city name + collapse caret.
 * Shows "Konum" placeholder when the city hasn't reverse-geocoded yet.
 */
@Composable
private fun LocationPill(
    cityName: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clip(CircleShape),
        shape = CircleShape,
        color = CardWhite,
        border = BorderStroke(1.dp, PillBorder),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.LocationOn,
                contentDescription = null,
                tint = OnPill,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = cityName?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.assistant_topbar_location_placeholder),
                color = OnPill,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = InactiveGrey,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Pill-shaped search field. Visual language mirrors v1 HomeHeader:
 *   - Surface with 32dp rounded shape, 18dp shadow (black 35%+15%),
 *     LightGray 30% border.
 *   - 14dp horizontal padding, 12dp vertical padding.
 *   - 22dp leading search icon, 10dp gap.
 *
 * Hint behaviour:
 *   - Empty + unfocused → animated typewriter loop over [SearchHints].
 *   - Empty + focused   → static placeholder ("Bir yer ara…").
 *   - Non-empty         → user's text only.
 *
 * Vertical centering: handled via [BasicTextField.decorationBox] so
 * the hint Text and the inner text field share the same Box and
 * both align to CenterStart — earlier the hint sat above the text
 * baseline because the two composables stacked without an explicit
 * alignment container.
 */
@Composable
private fun SearchPill(
    query: String,
    isFocused: Boolean,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val hints = stringArrayResource(R.array.assistant_topbar_search_hints).toList()
    val animatedHint = rememberTypewriterHint(hints, paused = isFocused || query.isNotEmpty())

    // Same flat treatment as LocationPill — sits inside the gradient
    // toolbar, hairline border for shape, no shadow.
    Surface(
        modifier = modifier.clip(RoundedCornerShape(32.dp)),
        shape = RoundedCornerShape(32.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = InactiveGrey,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(
                    color = OnPill,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(AirbnbRausch),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { keyboardController?.hide() },
                ),
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { onFocusChange(it.isFocused) },
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            val hint = if (isFocused) {
                                stringResource(R.string.assistant_topbar_search_placeholder)
                            } else animatedHint
                            Text(
                                text = hint,
                                color = InactiveGrey,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = {
                        onClear()
                        keyboardController?.hide()
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.assistant_action_clear),
                        tint = InactiveGrey,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Cycling typewriter hint — types out each entry in [hints], pauses,
 * then deletes back to empty before moving to the next. Pauses while
 * [paused] is true so we don't animate behind a focused field.
 *
 * Logic mirrors v1 HomeHeader so the cadence feels identical to the
 * legacy home screen for users coming from there.
 */
@Composable
private fun rememberTypewriterHint(hints: List<String>, paused: Boolean): String {
    var currentHintIndex by remember { mutableIntStateOf(0) }
    var displayText by remember { mutableStateOf("") }
    var isDeleting by remember { mutableStateOf(false) }

    LaunchedEffect(paused) {
        if (paused) return@LaunchedEffect
        while (true) {
            val fullText = hints[currentHintIndex]
            if (isDeleting) {
                if (displayText.isNotEmpty()) {
                    delay(40)
                    displayText = displayText.dropLast(1)
                } else {
                    isDeleting = false
                    currentHintIndex = (currentHintIndex + 1) % hints.size
                }
            } else {
                if (displayText.length < fullText.length) {
                    delay(80)
                    displayText = fullText.take(displayText.length + 1)
                } else {
                    delay(2000)
                    isDeleting = true
                }
            }
        }
    }
    return displayText
}

@Composable
private fun DropdownPanel(
    items: List<AutocompletePrediction>,
    rowIcon: ImageVector,
    isLoading: Boolean,
    onItemTap: (AutocompletePrediction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CardWhite,
        shadowElevation = 8.dp,
    ) {
        Column {
            when {
                isLoading -> {
                    // Three skeleton rows while autocomplete is in
                    // flight — mirrors the silhouette of a real
                    // DropdownRow (leading icon dot + title bar +
                    // subtitle bar) so the dropdown doesn't visually
                    // pop when results land. Shared shimmer transition
                    // across all three.
                    val brush = rememberShimmerBrush()
                    repeat(3) { idx ->
                        ShimmerDropdownRow(brush)
                        if (idx != 2) {
                            HorizontalDivider(
                                color = Hairline,
                                modifier = Modifier.padding(start = 56.dp),
                            )
                        }
                    }
                }
                items.isEmpty() -> EmptyRow()
                else -> {
                    val visible = items.take(5)
                    visible.forEachIndexed { idx, prediction ->
                        DropdownRow(
                            prediction = prediction,
                            leadingIcon = rowIcon,
                            onClick = { onItemTap(prediction) },
                        )
                        if (idx != visible.lastIndex) {
                            HorizontalDivider(
                                color = Hairline,
                                modifier = Modifier.padding(start = 56.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberShimmerBrush(): Brush {
    val infinite = rememberInfiniteTransition(label = "topbar-shimmer")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "topbar-shimmer-shift",
    )
    return Brush.linearGradient(
        colors = listOf(
            Color(0xFFEDEDED),
            Color(0xFFF7F7F7),
            Color(0xFFEDEDED),
        ),
        start = Offset(x = -300f + shift * 1800f, y = 0f),
        end = Offset(x = -100f + shift * 1800f, y = 0f),
    )
}

@Composable
private fun ShimmerDropdownRow(brush: Brush) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(brush),
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(brush),
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.35f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(brush),
            )
        }
    }
}

@Composable
private fun EmptyRow() {
    Text(
        text = stringResource(R.string.assistant_topbar_search_no_results),
        color = InactiveGrey,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
    )
}

@Composable
private fun DropdownRow(
    prediction: AutocompletePrediction,
    leadingIcon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            tint = InactiveGrey,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = prediction.primaryText,
                color = OnPill,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (prediction.secondaryText.isNotBlank()) {
                Spacer(Modifier.size(2.dp))
                Text(
                    text = prediction.secondaryText,
                    color = InactiveGrey,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
