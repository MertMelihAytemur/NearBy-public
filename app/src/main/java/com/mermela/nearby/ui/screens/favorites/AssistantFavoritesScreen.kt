package com.mermela.nearby.ui.screens.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.mermela.nearby.ui.components.AssistantCollapsingTopBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mermela.nearby.R

/**
 * Favoriler shell — Scaffold + LargeTopAppBar that collapses into a
 * normal-height app bar as the list scrolls down. The 32sp ExtraBold
 * "Favoriler" title is the topbar's large content; once collapsed,
 * it sits in the smaller header style. List below is LazyColumn so
 * the nested scroll connection drives the collapse animation.
 */
private val PageBg = Color(0xFFF7F7F7)
private val CardBg = Color.White
private val TextPrimary = Color(0xFF222222)
private val TextMuted = Color(0xFF717171)
private val ThumbPlaceholder = Color(0xFFEDEDED)

@Composable
fun AssistantFavoritesScreen(
    onOpenCollection: (CollectionType) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AssistantFavoritesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    // `canScrollBackward` is the cleanest "user has moved off the top"
    // signal from a LazyListState; derivedStateOf so recompositions only
    // fire on the boundary crossing, not every scroll pixel.
    val scrolled by remember { derivedStateOf { listState.canScrollBackward } }

    LaunchedEffect(Unit) {
        viewModel.refresh(silent = true)
    }

    val summariesForDisplay = remember(state.summaries) {
        val byType = state.summaries.associateBy { it.type }
        CollectionType.entries.map { t ->
            byType[t] ?: CollectionSummary(type = t, count = 0, thumbnailUrls = emptyList())
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            AssistantCollapsingTopBar(
                title = stringResource(R.string.bottom_nav_saved),
                scrolled = scrolled,
            )
        },
        containerColor = PageBg,
    ) { innerPad ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPad.calculateTopPadding(),
                bottom = innerPad.calculateBottomPadding() + 24.dp,
                start = 20.dp,
                end = 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                state.isFirstLoad -> {
                    items(CollectionType.entries.size) { ShimmerGroupCard() }
                }
                state.error != null && state.summaries.isEmpty() -> {
                    item {
                        ErrorRetryBlock(
                            message = state.error ?: "",
                            onRetry = { viewModel.refresh(silent = false) },
                        )
                    }
                }
                else -> {
                    items(summariesForDisplay, key = { it.type.name }) { summary ->
                        CollectionGroupCard(
                            summary = summary,
                            onClick = { onOpenCollection(summary.type) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Placeholder card shown during the very first load — matches the
 * real [CollectionGroupCard] silhouette so the layout doesn't shift
 * when data swaps in. Single shimmer transition shared across the
 * three placeholder rectangles inside.
 */
@Composable
private fun ShimmerGroupCard() {
    val infinite = rememberInfiniteTransition(label = "favoriler-shimmer")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "favoriler-shimmer-shift",
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFEDEDED),
            Color(0xFFF7F7F7),
            Color(0xFFEDEDED),
        ),
        start = Offset(x = -300f + shift * 1800f, y = 0f),
        end = Offset(x = -100f + shift * 1800f, y = 0f),
    )

    Surface(
        color = CardBg,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.6f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(brush),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(18.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.3f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush),
            )
        }
    }
}

@Composable
private fun ErrorRetryBlock(message: String, onRetry: () -> Unit) {
    Surface(
        color = CardBg,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.assistant_collections_load_failed),
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                color = TextMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onRetry) {
                Text(text = stringResource(R.string.assistant_action_retry), color = Color(0xFFFF385C))
            }
        }
    }
}

@Composable
private fun CollectionGroupCard(
    summary: CollectionSummary,
    onClick: () -> Unit,
) {
    Surface(
        color = CardBg,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            ThumbnailMosaic(
                thumbnails = summary.thumbnailUrls,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.6f),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(summary.type.titleRes),
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (summary.count == 0) {
                    stringResource(R.string.assistant_collection_empty)
                } else {
                    stringResource(R.string.assistant_place_count, summary.count)
                },
                color = TextMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/**
 * Three thumbnail cards stacked with mild rotations — same silhouette
 * Airbnb's profile "Past trips" card uses. Empty slots (fewer than 3
 * places in the collection) fall through to a neutral placeholder so
 * the stack height stays consistent.
 */
@Composable
private fun ThumbnailMosaic(
    thumbnails: List<String>,
    modifier: Modifier = Modifier,
) {
    val urls = remember(thumbnails) { thumbnails.filter { it.isNotBlank() } }
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        // Back: most rotated, peeks out on the left
        StackedThumbnail(
            urls = urls,
            startIndex = 2,
            rotation = -14f,
            offsetX = (-54).dp,
            offsetY = (-6).dp,
            zIndex = 0f,
        )
        // Middle: tilts right
        StackedThumbnail(
            urls = urls,
            startIndex = 1,
            rotation = 10f,
            offsetX = 46.dp,
            offsetY = 8.dp,
            zIndex = 1f,
        )
        // Front: nearly upright, centered
        StackedThumbnail(
            urls = urls,
            startIndex = 0,
            rotation = -2f,
            offsetX = 0.dp,
            offsetY = 0.dp,
            zIndex = 2f,
        )
    }
}

/**
 * One card in the stacked group. Picks a URL from [urls] starting at
 * [startIndex] and steps forward by 3 if the picked URL fails to load
 * (Coil's onError → next candidate). Lets us skip broken assistant-
 * suggested thumbnails so the polaroid stack stays photo-filled.
 * Returns to an empty placeholder if every URL in its slot lane fails.
 */
@Composable
private fun StackedThumbnail(
    urls: List<String>,
    startIndex: Int,
    rotation: Float,
    offsetX: androidx.compose.ui.unit.Dp,
    offsetY: androidx.compose.ui.unit.Dp,
    zIndex: Float,
) {
    val frameShape = RoundedCornerShape(14.dp)
    val photoShape = RoundedCornerShape(8.dp)
    var currentIndex by remember(urls, startIndex) { mutableStateOf(startIndex) }
    val url = urls.getOrNull(currentIndex)
    Box(
        modifier = Modifier
            .zIndex(zIndex)
            .offset(x = offsetX, y = offsetY)
            .graphicsLayer { rotationZ = rotation }
            .size(width = 172.dp, height = 172.dp)
            .shadow(
                elevation = 24.dp,
                shape = frameShape,
                spotColor = Color.Black.copy(alpha = 0.42f),
                ambientColor = Color.Black.copy(alpha = 0.20f),
            )
            .clip(frameShape)
            .background(Color.White)
            .padding(8.dp)
            .clip(photoShape)
            .background(ThumbPlaceholder),
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onError = {
                    val next = currentIndex + 3
                    if (next < urls.size) currentIndex = next
                },
            )
        }
    }
}
