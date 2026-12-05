package com.mermela.nearby.ui.screens.favorites

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.mapbox.geojson.Point
import com.mapbox.maps.AnnotatedFeature
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.ViewAnnotationOptions
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.ViewAnnotation
import com.mapbox.maps.extension.compose.style.standard.MapboxStandardStyle
import com.mapbox.maps.plugin.animation.MapAnimationOptions
import com.mermela.nearby.R
import com.mermela.nearby.ui.components.LocalBottomBarUiController
import com.mermela.nearby.ui.components.LocalShellBottomPadding
import kotlinx.coroutines.launch
import kotlin.math.pow

private val ListPageBg = Color(0xFFF7F7F7)
private val CardBg = Color.White
private val TextPrimary = Color(0xFF222222)
private val TextMuted = Color(0xFF717171)
private val Hairline = Color(0xFFEBEBEB)
private val ThumbPlaceholder = Color(0xFFEDEDED)
private val Rausch = Color(0xFFFF385C)
private val MapMarkerBorder = Color(0xFF4285F4)

@Composable
fun AssistantPlaceListScreen(
    type: CollectionType,
    title: String,
    onNavigateBack: () -> Unit,
    onOpenPlace: (placeId: String) -> Unit,
    /**
     * Empty-state CTA: route the user to the assistant's Discover
     * surface so they can start a chat instead of bouncing to the
     * v1 saved screen. Mert: "buton action hala eski ekran (v1)
     * yönlendiriyor, bizim home ekranımıza yönlendirsin".
     */
    onNavigateToDiscover: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AssistantPlaceListViewModel = hiltViewModel(),
) {
    if (type == CollectionType.SAVED || type == CollectionType.RECENTLY_VIEWED) {
        PlaceMapSheet(
            type = type,
            onNavigateBack = onNavigateBack,
            onOpenPlace = onOpenPlace,
            onNavigateToDiscover = onNavigateToDiscover,
            viewModel = viewModel,
        )
        return
    }

    val shellBottomPadding = LocalShellBottomPadding.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val gridState = rememberLazyStaggeredGridState()
    val screenHaptic = LocalHapticFeedback.current

    val shouldLoadMore by remember {
        derivedStateOf {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
                ?: return@derivedStateOf false
            val total = gridState.layoutInfo.totalItemsCount
            total > 0 && last >= total - 6
        }
    }
    LaunchedEffect(shouldLoadMore) {
        snapshotFlow { shouldLoadMore }
            .collect { trigger -> if (trigger) viewModel.loadNextPage() }
    }

    // Background painted BEFORE navigationBarsPadding so the off-white
    // also covers the system gesture-bar inset at the bottom. Without
    // this order, the inset strip stays transparent and the
    // always-composed AssistantSurface behind us (chat sheet, map)
    // bleeds through — Mert: "navigationbarspadding olduğu için altta
    // keşfet ekranındaki chat'i görebiliyorum".
    val bottomBarController = LocalBottomBarUiController.current
    androidx.compose.runtime.DisposableEffect(state.isEditMode, bottomBarController) {
        bottomBarController.hidden = state.isEditMode
        onDispose { bottomBarController.hidden = false }
    }

    val allSelected = state.items.isNotEmpty() && state.selectedIds.size == state.items.size

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ListPageBg)
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (state.isEditMode) {
                EditModeTopBar(
                    allSelected = allSelected,
                    onToggleAll = viewModel::toggleSelectAll,
                    onCancel = { viewModel.setEditMode(false) },
                )
            } else {
                ListTopBar(
                    title = title,
                    onBack = onNavigateBack,
                    editEnabled = state.items.isNotEmpty(),
                    onEdit = { viewModel.setEditMode(true) },
                )
            }

            when {
                state.isLoading && state.items.isEmpty() -> {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 10.dp, end = 10.dp,
                            top = 16.dp, bottom = shellBottomPadding + 24.dp,
                        ),
                        verticalItemSpacing = 10.dp,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(count = 6, key = { "shimmer-$it" }) { i ->
                            ShimmerPlaceCard(isTall = i % 4 == 1 || i % 4 == 2)
                        }
                    }
                }

                state.items.isEmpty() && state.error == null -> {
                    EmptyStateBody(type = type, onActionTap = onNavigateToDiscover)
                }

                state.items.isEmpty() && state.error != null -> {
                    ErrorBlock(message = state.error ?: "", onRetry = viewModel::refresh)
                }

                else -> {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 10.dp,
                            end = 10.dp,
                            top = 16.dp,
                            bottom = (if (state.isEditMode) 72.dp else shellBottomPadding) + 24.dp,
                        ),
                        verticalItemSpacing = 10.dp,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        itemsIndexed(
                            items = state.items,
                            key = { _, p -> p.placeId },
                        ) { index, place ->
                            val isTall = index % 4 == 1 || index % 4 == 2
                            PlaceGridCard(
                                place = place,
                                isTall = isTall,
                                isEditMode = state.isEditMode,
                                isSelected = place.placeId in state.selectedIds,
                                onClick = {
                                    if (state.isEditMode) {
                                        screenHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleSelection(place.placeId)
                                    } else {
                                        onOpenPlace(place.placeId)
                                    }
                                },
                                onRemove = { viewModel.removeItem(place.placeId) },
                            )
                        }
                    }
                }
            }
        }

        if (state.isEditMode) {
            DeleteActionBar(
                selectedCount = state.selectedIds.size,
                onDelete = viewModel::deleteSelected,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun PlaceGridCard(
    place: CollectionPlace,
    isTall: Boolean,
    isEditMode: Boolean = false,
    isSelected: Boolean = false,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    var showOptions by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    val imageHeight = if (isTall) 220.dp else 140.dp
    val cardShape = RoundedCornerShape(16.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = cardShape,
                spotColor = Color.Black.copy(alpha = 0.2f),
            )
            .clip(cardShape)
            .then(
                if (highlighted) Modifier.border(2.5.dp, MapMarkerBorder, cardShape) else Modifier,
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    if (!isEditMode) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showOptions = true
                    }
                },
            ),
    ) {
        Surface(color = CardBg, shape = cardShape) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(imageHeight)
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                        .background(ThumbPlaceholder),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!place.thumbnailUrl.isNullOrBlank()) {
                        timber.log.Timber.tag("AssistantPhotoDebug")
                            .d(
                                "FavoritesListTile name='%s' placeId=%s url=%s",
                                place.name, place.placeId, place.thumbnailUrl
                            )
                        AsyncImage(
                            model = place.thumbnailUrl,
                            contentDescription = place.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        timber.log.Timber.tag("AssistantPhotoDebug")
                            .d(
                                "FavoritesListTile name='%s' placeId=%s url=NULL",
                                place.name, place.placeId
                            )
                        Icon(
                            imageVector = Icons.Outlined.Place,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = place.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!place.subtitle.isNullOrBlank()) {
                        Text(
                            text = place.subtitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (isEditMode) {
            Box(
                modifier = Modifier
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(if (isSelected) Rausch else Color.White.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isSelected) Icons.Outlined.CheckCircle
                    else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else TextMuted,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }

    if (showOptions && !isEditMode) {
        ModalBottomSheet(
            onDismissRequest = { showOptions = false },
            containerColor = CardBg,
        ) {
            OptionsSheetBody(
                onDetailTap = {
                    showOptions = false
                    onClick()
                },
                onRemoveTap = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    showOptions = false
                    onRemove()
                },
            )
        }
    }
}

@Composable
private fun OptionsSheetBody(
    onDetailTap: () -> Unit,
    onRemoveTap: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp, top = 4.dp),
    ) {
        Text(
            text = stringResource(R.string.assistant_action_options),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))

        SheetRow(
            icon = Icons.Outlined.Info,
            label = stringResource(R.string.assistant_action_details),
            tint = TextPrimary,
            onClick = onDetailTap,
        )
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 24.dp),
            thickness = 1.dp,
            color = Hairline,
        )
        SheetRow(
            icon = Icons.Outlined.DeleteOutline,
            label = stringResource(R.string.assistant_action_remove),
            tint = Rausch,
            onClick = onRemoveTap,
        )
    }
}

@Composable
private fun SheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = tint,
        )
    }
}

@Composable
private fun EmptyStateBody(type: CollectionType, onActionTap: () -> Unit) {
    val (headlineRes, bodyRes) = when (type) {
        CollectionType.SAVED ->
            R.string.assistant_empty_saved_title to R.string.assistant_empty_saved_body

        CollectionType.CHAT_HISTORY ->
            R.string.assistant_empty_chat_history_title to R.string.assistant_empty_chat_history_body

        CollectionType.RECENTLY_VIEWED ->
            R.string.assistant_empty_recently_viewed_title to R.string.assistant_empty_recently_viewed_body
    }
    val headline = stringResource(headlineRes)
    val body = stringResource(bodyRes)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = headline,
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            color = TextMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))
        androidx.compose.material3.Button(
            onClick = onActionTap,
            shape = RoundedCornerShape(12.dp),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = com.mermela.nearby.ui.theme.PrimaryBlue,
                contentColor = Color.White,
            ),
        ) {
            Text(
                text = stringResource(R.string.assistant_empty_action_discover),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ErrorBlock(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.assistant_list_load_failed),
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            color = TextMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(12.dp))
        androidx.compose.material3.TextButton(onClick = onRetry) {
            Text(text = stringResource(R.string.assistant_action_retry), color = Rausch)
        }
    }
}

@Composable
private fun ListTopBar(
    title: String,
    onBack: () -> Unit,
    editEnabled: Boolean = false,
    onEdit: () -> Unit = {},
) {
    // No-op clickable on the toolbar root so empty space next to the
    // back arrow / title doesn't fall through to AssistantSurface's
    // search/location pills underneath the NavHost — Mert noticed the
    // chat input firing when tapping the toolbar. IconButton inside
    // still receives its own click; this only catches the gaps.
    val tapAbsorber = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBg)
            .statusBarsPadding()
            .clickable(
                interactionSource = tapAbsorber,
                indication = null,
                onClick = {},
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.assistant_action_back),
                    tint = TextPrimary,
                )
            }
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .weight(1f),
            )
            if (editEnabled) {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.edit),
                        tint = TextPrimary,
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = Hairline)
    }
}

@Composable
private fun EditModeTopBar(
    allSelected: Boolean,
    onToggleAll: () -> Unit,
    onCancel: () -> Unit,
) {
    val alpha = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        alpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 240),
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 6.dp, spotColor = Color.Black.copy(alpha = 0.15f))
            .background(CardBg)
            .statusBarsPadding()
            .alpha(alpha.value),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            androidx.compose.material3.TextButton(onClick = onToggleAll) {
                Text(
                    text = stringResource(
                        if (allSelected) R.string.deselect_all else R.string.select_all,
                    ),
                    color = Rausch,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            androidx.compose.material3.TextButton(onClick = onCancel) {
                Text(
                    text = stringResource(R.string.cancel),
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = Hairline)
    }
}

@Composable
private fun DeleteActionBar(
    selectedCount: Int,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val alpha = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        alpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 240),
        )
    }
    val enabled = selectedCount > 0
    val pillShape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                spotColor = Color.Black.copy(alpha = 0.20f),
                ambientColor = Color.Black.copy(alpha = 0.08f),
            )
            .background(CardBg)
            .alpha(alpha.value)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = if (enabled) Rausch else Color(0xFFE5E5E5),
            shape = pillShape,
            shadowElevation = if (enabled) 4.dp else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onDelete),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = if (enabled) Color.White else TextMuted,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.delete_with_count, selectedCount),
                    color = if (enabled) Color.White else TextMuted,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun rememberPlaceListShimmerBrush(): Brush {
    val infinite = rememberInfiniteTransition(label = "place-shimmer")
    val shift by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "place-shimmer-shift",
    )
    return Brush.linearGradient(
        colors = listOf(Color(0xFFEDEDED), Color(0xFFF7F7F7), Color(0xFFEDEDED)),
        start = Offset(x = -300f + shift * 1800f, y = 0f),
        end = Offset(x = -100f + shift * 1800f, y = 0f),
    )
}

@Composable
private fun ShimmerPlaceCard(isTall: Boolean) {
    val brush = rememberPlaceListShimmerBrush()
    val cardShape = RoundedCornerShape(16.dp)
    val imageHeight = if (isTall) 220.dp else 140.dp
    Surface(
        color = CardBg,
        shape = cardShape,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(imageHeight)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(brush),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(brush),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(brush),
                )
            }
        }
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
)
@Composable
private fun PlaceMapSheet(
    type: CollectionType,
    onNavigateBack: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onNavigateToDiscover: () -> Unit,
    viewModel: AssistantPlaceListViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyStaggeredGridState()
    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(initialValue = SheetValue.PartiallyExpanded),
    )
    var highlightedId by remember { mutableStateOf<String?>(null) }
    var zoomBucket by remember { androidx.compose.runtime.mutableIntStateOf(10) }

    androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.refresh(silent = true) }

    val pinned = remember(state.items) {
        state.items.filter { it.latitude != null && it.longitude != null }
    }
    val clusters = remember(pinned, zoomBucket) { clusterPlaces(pinned, zoomBucket.toDouble()) }

    val mapViewportState = rememberMapViewportState {
        val first = pinned.firstOrNull()
        setCameraOptions {
            center(Point.fromLngLat(first?.longitude ?: 28.9784, first?.latitude ?: 41.0082))
            zoom(0.2)
        }
    }

    var hasFramed by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(pinned.map { it.placeId }) {
        if (hasFramed) return@LaunchedEffect
        val pts = pinned.mapNotNull { p ->
            val la = p.latitude
            val ln = p.longitude
            if (la != null && ln != null) Point.fromLngLat(ln, la) else null
        }
        if (pts.isNotEmpty()) {
            hasFramed = true

            runCatching {
                if (pts.size == 1) {
                    mapViewportState.flyTo(
                        CameraOptions.Builder().center(pts.first()).zoom(13.0).build(),
                        MapAnimationOptions.Builder().duration(2800L).build(),
                    )
                } else {
                    val cam = mapViewportState.cameraForCoordinates(
                        pts,
                        CameraOptions.Builder().build(),
                        EdgeInsets(160.0, 90.0, 540.0, 90.0),
                        null,
                        null,
                    )
                    mapViewportState.flyTo(
                        cam,
                        MapAnimationOptions.Builder().duration(2800L).build()
                    )
                }
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(highlightedId) {
        if (highlightedId != null) {
            kotlinx.coroutines.delay(2400)
            highlightedId = null
        }
    }

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = 320.dp,
        sheetContainerColor = CardBg,
        sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        sheetDragHandle = { SheetDragHandle(title = stringResource(type.titleRes)) },
        sheetSwipeEnabled = true,
        sheetContent = {
            PlaceSheetGrid(
                isLoading = state.isLoading && state.items.isEmpty(),
                items = state.items,
                error = state.error,
                gridState = gridState,
                highlightedId = highlightedId,
                onOpenPlace = onOpenPlace,
                onRemove = viewModel::removeItem,
                onActionTap = onNavigateToDiscover,
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MapboxMap(
                modifier = Modifier.fillMaxSize(),
                mapViewportState = mapViewportState,
                style = { MapboxStandardStyle() },
                compass = {},
                scaleBar = {},
                logo = { Logo(contentPadding = PaddingValues(start = 8.dp, bottom = 332.dp)) },
                attribution = {
                    Attribution(
                        contentPadding = PaddingValues(
                            start = 8.dp,
                            bottom = 332.dp
                        )
                    )
                },
            ) {
                MapEffect(Unit) { mapView ->
                    mapView.mapboxMap.subscribeCameraChanged {
                        val b = mapView.mapboxMap.cameraState.zoom.toInt()
                        if (b != zoomBucket) zoomBucket = b
                    }
                }
                clusters.forEach { cluster ->
                    key(cluster.members.first().placeId, cluster.members.size) {
                        ViewAnnotation(
                            options = ViewAnnotationOptions.Builder()
                                .annotatedFeature(
                                    AnnotatedFeature(
                                        Point.fromLngLat(
                                            cluster.lng,
                                            cluster.lat
                                        )
                                    )
                                )
                                .allowOverlap(true)
                                .build(),
                        ) {
                            if (cluster.members.size == 1) {
                                val place = cluster.members.first()
                                PhotoMarker(
                                    thumbnailUrl = place.thumbnailUrl,
                                    highlighted = highlightedId == place.placeId,
                                    onTap = {
                                        highlightedId = place.placeId
                                        val idx =
                                            state.items.indexOfFirst { it.placeId == place.placeId }
                                        scope.launch {
                                            scaffoldState.bottomSheetState.expand()
                                            if (idx >= 0) gridState.animateScrollToItem(idx)
                                        }
                                    },
                                )
                            } else {
                                ClusterMarker(
                                    thumbnails = cluster.members.mapNotNull { it.thumbnailUrl }
                                        .take(3),
                                    count = cluster.members.size,
                                    onTap = {
                                        val pts = cluster.members.mapNotNull { m ->
                                            val mla = m.latitude
                                            val mln = m.longitude
                                            if (mla != null && mln != null) Point.fromLngLat(
                                                mln,
                                                mla
                                            ) else null
                                        }
                                        scope.launch {
                                            runCatching {
                                                val cam = mapViewportState.cameraForCoordinates(
                                                    pts,
                                                    CameraOptions.Builder().build(),
                                                    EdgeInsets(220.0, 120.0, 560.0, 120.0),
                                                    null,
                                                    null,
                                                )
                                                mapViewportState.flyTo(
                                                    cam,
                                                    MapAnimationOptions.Builder().duration(600L)
                                                        .build()
                                                )
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .padding(start = 16.dp, top = 48.dp)
                    .size(44.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(CardBg)
                    .clickable(onClick = onNavigateBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = null,
                    tint = TextPrimary
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaceSheetGrid(
    isLoading: Boolean,
    items: List<CollectionPlace>,
    error: String?,
    gridState: androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState,
    highlightedId: String?,
    onOpenPlace: (String) -> Unit,
    onRemove: (String) -> Unit,
    onActionTap: () -> Unit,
) {
    val keepScrollInBody = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): Offset = Offset(0f, available.y)

            override suspend fun onPostFling(
                consumed: androidx.compose.ui.unit.Velocity,
                available: androidx.compose.ui.unit.Velocity,
            ): androidx.compose.ui.unit.Velocity =
                androidx.compose.ui.unit.Velocity(0f, available.y)
        }
    }
    val phase = when {
        isLoading -> "loading"
        items.isEmpty() && error == null -> "empty"
        else -> "grid"
    }
    Crossfade(targetState = phase, animationSpec = tween(280), label = "sheet-grid") { p ->
        when (p) {
            "loading" -> {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(560.dp),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 24.dp),
                    verticalItemSpacing = 10.dp,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(count = 6, key = { "sheet-shimmer-$it" }) { i ->
                        ShimmerPlaceCard(isTall = i % 4 == 1 || i % 4 == 2)
                    }
                }
            }

            "empty" -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateBody(type = CollectionType.SAVED, onActionTap = onActionTap)
                }
            }

            else -> {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    state = gridState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(620.dp)
                        .nestedScroll(keepScrollInBody),
                    contentPadding = PaddingValues(
                        start = 10.dp,
                        end = 10.dp,
                        bottom = 28.dp + WindowInsets.navigationBars.asPaddingValues()
                            .calculateBottomPadding(),
                    ),
                    verticalItemSpacing = 10.dp,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(items = items, key = { _, pl -> pl.placeId }) { index, place ->
                        PlaceGridCard(
                            place = place,
                            isTall = index % 4 == 1 || index % 4 == 2,
                            highlighted = highlightedId == place.placeId,
                            onClick = { onOpenPlace(place.placeId) },
                            onRemove = { onRemove(place.placeId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PhotoMarker(thumbnailUrl: String?, highlighted: Boolean, onTap: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(width = 46.dp, height = 58.dp)
            .clip(shape)
            .clickable(onClick = onTap)
            .background(Color.White)
            .border(
                if (highlighted) 3.dp else 2.dp,
                if (highlighted) MapMarkerBorder else Color.White,
                shape
            )
            .padding(2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(ThumbPlaceholder),
        contentAlignment = Alignment.Center,
    ) {
        if (!thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(thumbnailUrl)
                    .allowHardware(false)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                Icons.Filled.Place,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SheetDragHandle(title: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFD8D8DC)),
            )
        }
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp),
        )
    }
}

@Composable
internal fun ClusterMarker(thumbnails: List<String>, count: Int, onTap: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 58.dp, height = 64.dp)
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center,
    ) {
        ClusterThumb(url = thumbnails.getOrNull(1), rotation = -10f, offsetX = (-7).dp)
        ClusterThumb(url = thumbnails.getOrNull(0), rotation = 7f, offsetX = 7.dp)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(21.dp)
                .clip(CircleShape)
                .background(MapMarkerBorder),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (count > 99) "99+" else "$count",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
internal fun ClusterThumb(url: String?, rotation: Float, offsetX: Dp) {
    Box(
        modifier = Modifier
            .size(width = 42.dp, height = 52.dp)
            .offset(x = offsetX)
            .rotate(rotation)
            .clip(RoundedCornerShape(11.dp))
            .background(Color.White)
            .padding(2.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(ThumbPlaceholder),
        contentAlignment = Alignment.Center,
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(url).allowHardware(false)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                Icons.Filled.Place,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private data class PlaceCluster(
    val lat: Double,
    val lng: Double,
    val members: List<CollectionPlace>
)

private fun clusterPlaces(places: List<CollectionPlace>, zoom: Double): List<PlaceCluster> {
    if (places.isEmpty()) return emptyList()
    val cell = (90.0 / 2.0.pow(zoom.coerceIn(1.0, 22.0))).coerceAtLeast(1e-7)
    return places.groupBy { p ->
        val gx = kotlin.math.floor((p.longitude ?: 0.0) / cell).toLong()
        val gy = kotlin.math.floor((p.latitude ?: 0.0) / cell).toLong()
        gx to gy
    }.values.map { members ->
        PlaceCluster(
            lat = members.mapNotNull { it.latitude }.average(),
            lng = members.mapNotNull { it.longitude }.average(),
            members = members,
        )
    }
}
