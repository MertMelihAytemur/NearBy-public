package com.mermela.nearby.ui.screens.placedetail

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Accessible
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Museum
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.RoomService
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.mermela.nearby.R
import com.mermela.nearby.data.PlaceScoreDto
import com.mermela.nearby.domain.model.Place
import com.mermela.nearby.domain.model.PlaceCategory
import com.mermela.nearby.ui.screens.chat.bounceClick
import com.mermela.nearby.ui.screens.chat.pressScale
import com.mermela.nearby.ui.theme.NunitoSansFontFamily

// ===== Place Detail design tokens (single source for this screen) =====
private val Bg = Color(0xFFF7F7F7)
private val Surface = Color(0xFFFFFFFF)
private val Primary = Color(0xFF4285F4)
private val PrimaryLight = Color(0xFFEAF2FF)
private val Title = Color(0xFF121426)
private val Body = Color(0xFF343640)
private val Secondary = Color(0xFF767A86)
private val Border = Color(0xFFE5E7EB)
private val OpenGreen = Color(0xFF2E7D32)

private const val H = 16

@Composable
fun PlaceDetailScreen(
    placeId: String,
    onNavigateBack: () -> Unit,
    onOpenGallery: (photoUrls: List<String>, placeName: String, initialPage: Int) -> Unit,
    viewModel: PlaceDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var analysisExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(placeId) { viewModel.load(placeId) }

    Box(modifier = Modifier.fillMaxSize().background(Bg)) {
        PlaceDetailContent(
            state = state,
            isSaved = state.isSaved,
            analysisExpanded = analysisExpanded,
            onToggleAnalysis = { analysisExpanded = !analysisExpanded },
            onBack = onNavigateBack,
            onOpenGallery = onOpenGallery,
            onToggleSave = viewModel::toggleSave,
            onShare = { sharePlace(context, state.place) },
            contentPadding = WindowInsets.systemBars.asPaddingValues(),
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
internal fun PlaceDetailContent(
    state: PlaceDetailViewModel.UiState,
    isSaved: Boolean,
    analysisExpanded: Boolean,
    onToggleAnalysis: () -> Unit,
    onBack: (() -> Unit)?,
    onOpenGallery: (photoUrls: List<String>, placeName: String, initialPage: Int) -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val place = state.place
    LazyColumn(modifier = modifier, contentPadding = contentPadding) {
        if (place == null) {
            item { PlaceDetailSkeleton() }
        } else {
            val photos = place.photoUrls.filter { it.isNotBlank() }
            item {
                PlaceHeroGallery(
                    photos = photos,
                    isSaved = isSaved,
                    onBack = onBack,
                    onOpenGallery = { page -> if (photos.isNotEmpty()) onOpenGallery(photos, place.name, page) },
                    onToggleSave = onToggleSave,
                    onShare = onShare,
                )
            }
            item { PlaceHeader(place) }
            item { PlaceRatingCard(place) }

            val summary = analysisSummary(state.narrative)
            if (state.analysisLoading || summary.isNotBlank()) {
                item {
                    NearbyAnalysisCard(
                        summary = summary,
                        fullText = state.narrative,
                        loading = state.analysisLoading && summary.isBlank(),
                        expanded = analysisExpanded,
                        hasMore = state.narrative.contains("##") || state.narrative.length > summary.length + 8,
                        onToggle = onToggleAnalysis,
                    )
                }
            }

            val scores = state.analysis?.scores.orEmpty().take(4)
            if (scores.isNotEmpty() || state.analysisLoading) {
                item { PlaceInsightsGrid(scores = scores, loading = state.analysisLoading && scores.isEmpty()) }
            }

            val tags = state.analysis?.tags.orEmpty().take(5)
            if (tags.isNotEmpty()) item { PlaceSuitabilityChips(tags) }

            item { PlacePracticalInfoCard(place) }
            item { PlaceActionButtons(place = place, isSaved = isSaved, onToggleSave = onToggleSave) }

            val sources = state.sources.mapNotNull { it.label }.distinct()
            if (sources.isNotEmpty()) item { PlaceSources(sources) }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

private fun sharePlace(context: Context, place: Place?) {
    place ?: return
    val text = listOfNotNull(place.name, place.website).joinToString("\n")
    runCatching {
        context.startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text),
                null,
            )
        )
    }
}

@Composable
private fun PlaceHeroGallery(
    photos: List<String>,
    isSaved: Boolean,
    onBack: (() -> Unit)?,
    onOpenGallery: (Int) -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
) {
    if (photos.isEmpty()) {
        if (onBack != null) {
            Row(modifier = Modifier.fillMaxWidth().padding(start = H.dp, end = H.dp, top = 8.dp, bottom = 4.dp)) {
                CircleIcon(Icons.AutoMirrored.Filled.ArrowBack, onClick = onBack)
            }
        }
        return
    }
    val hasThumbs = photos.size > 1
    val heroH = 220
    val thumb = 60
    val overlap = 30
    val outerHeight = if (hasThumbs) (heroH + thumb - overlap).dp else heroH.dp
    Box(modifier = Modifier.fillMaxWidth().height(outerHeight)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = H.dp, end = H.dp)
                .height(heroH.dp)
                .clip(RoundedCornerShape(23.dp))
                .clickable { onOpenGallery(0) },
        ) {
            if (photos.isNotEmpty()) {
                AsyncImage(model = photos.first(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFFE3E5E9)))
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = if (onBack != null) Arrangement.SpaceBetween else Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) CircleIcon(Icons.AutoMirrored.Filled.ArrowBack, onClick = onBack)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircleIcon(
                        if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        tint = if (isSaved) Primary else Title,
                        onClick = onToggleSave,
                    )
                    CircleIcon(Icons.Outlined.Share, onClick = onShare)
                }
            }
        }
        if (hasThumbs) {
            val thumbs = photos.drop(1)
            val count = minOf(thumbs.size, 5)
            Row(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = H.dp, end = H.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                for (i in 0 until count) {
                    val photoIndex = i + 1
                    val showOverlay = i == count - 1 && photos.size > 6
                    Box(
                        modifier = Modifier
                            .size(thumb.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(Color(0xFFE3E5E9))
                            .border(2.dp, Color.White, RoundedCornerShape(15.dp))
                            .clickable { onOpenGallery(photoIndex) },
                    ) {
                        AsyncImage(model = thumbs[i], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        if (showOverlay) {
                            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.52f)), contentAlignment = Alignment.Center) {
                                Text("+${photos.size - 5}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircleIcon(icon: ImageVector, tint: Color = Title, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 2.dp,
        onClick = onClick,
        interactionSource = interaction,
        modifier = Modifier.size(40.dp).pressScale(interaction),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        }
    }
}

@Composable
private fun PlaceHeader(place: Place) {
    val categoryRes = remember(place.types) { PlaceCategory.fromLabel(place.types.firstOrNull()).nameRes }
    Column(modifier = Modifier.fillMaxWidth().padding(start = H.dp, end = H.dp, top = 14.dp)) {
        Text(
            place.name,
            color = Title,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = NunitoSansFontFamily,
            lineHeight = 35.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(categoryRes), color = Secondary, fontSize = 16.sp)
            place.isOpenNow?.let { open ->
                Text("  ·  ", color = Secondary, fontSize = 16.sp)
                Text(
                    stringResource(if (open) R.string.open_now else R.string.place_status_closed),
                    color = if (open) OpenGreen else Color(0xFFB00020),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun PlaceRatingCard(place: Place) {
    val hasGoogle = place.rating != null
    val hasTa = place.hasTripadvisorData
    if (!hasGoogle && !hasTa) return
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = H.dp, end = H.dp, top = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val both = hasGoogle && hasTa
        if (hasGoogle) {
            RatingChip(
                modifier = if (both) Modifier.weight(1f) else Modifier,
                leading = { Icon(painterResource(R.drawable.ic_google), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(18.dp)) },
                score = String.format("%.1f", place.rating),
                desc = place.userRatingsTotal?.let { stringResource(R.string.place_detail_ratings_count, formatCount(it)) },
            )
        }
        if (hasTa) {
            RatingChip(
                modifier = if (both) Modifier.weight(1f) else Modifier,
                leading = { Icon(Icons.Filled.Star, contentDescription = null, tint = Primary, modifier = Modifier.size(18.dp)) },
                score = place.tripadvisorRating?.let { String.format("%.1f", it) } ?: "-",
                desc = place.tripadvisorRanking ?: place.tripadvisorReviewCount?.let { stringResource(R.string.place_detail_ratings_count, formatCount(it)) },
            )
        }
    }
}

@Composable
private fun RatingChip(modifier: Modifier, leading: @Composable () -> Unit, score: String, desc: String?) {
    Surface(modifier = modifier.height(64.dp), shape = RoundedCornerShape(18.dp), color = Surface, shadowElevation = 1.5.dp) {
        Row(modifier = Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            leading()
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(score, color = Title, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoSansFontFamily)
                    Spacer(Modifier.width(3.dp))
                    Icon(Icons.Filled.Star, contentDescription = null, tint = Primary, modifier = Modifier.size(13.dp))
                }
                desc?.let { Text(it, color = Secondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Secondary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun NearbyAnalysisCard(
    summary: String,
    fullText: String,
    loading: Boolean,
    expanded: Boolean,
    hasMore: Boolean,
    onToggle: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth().padding(start = H.dp, end = H.dp, top = 18.dp)) {
        Surface(shape = RoundedCornerShape(20.dp), color = Surface, shadowElevation = 1.5.dp) {
            Column(modifier = Modifier.padding(16.dp).animateContentSize()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(30.dp).clip(CircleShape).background(PrimaryLight), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Primary, modifier = Modifier.size(17.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.place_detail_analysis_title), color = Title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(10.dp))
                if (loading) {
                    ShimmerLines(3)
                } else {
                    Text(
                        if (expanded) fullText.replace("## ", "").trim() else summary,
                        color = Body,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        maxLines = if (expanded) Int.MAX_VALUE else 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (hasMore) {
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.clickable { onToggle() }, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(if (expanded) R.string.place_detail_analysis_less else R.string.place_detail_analysis_more),
                                color = Primary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceInsightsGrid(scores: List<PlaceScoreDto>, loading: Boolean) {
    SectionScaffold(stringResource(R.string.place_detail_insights_title)) {
        if (loading) {
            Column(modifier = Modifier.padding(horizontal = H.dp)) { ShimmerBlock(Modifier.fillMaxWidth().height(76.dp), RoundedCornerShape(16.dp)) }
            return@SectionScaffold
        }
        Column(modifier = Modifier.padding(horizontal = H.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            scores.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { s -> InsightCard(score = s, modifier = Modifier.weight(1f)) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun InsightCard(score: PlaceScoreDto, modifier: Modifier) {
    Surface(modifier = modifier.height(76.dp), shape = RoundedCornerShape(16.dp), color = Surface, shadowElevation = 1.5.dp) {
        Row(modifier = Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(PrimaryLight), contentAlignment = Alignment.Center) {
                Icon(insightIcon(score.label), contentDescription = null, tint = Primary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(score.label, color = Secondary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 2, lineHeight = 14.sp)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(trimScore(score.score), color = Title, fontSize = 19.sp, fontWeight = FontWeight.Bold, fontFamily = NunitoSansFontFamily)
                    Text("/10", color = Secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 2.dp, start = 1.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaceSuitabilityChips(tags: List<String>) {
    SectionScaffold(stringResource(R.string.place_detail_why_title)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = H.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tags.forEach { tag ->
                Surface(shape = CircleShape, color = Color(0xFFF4F8FE), border = BorderStroke(1.dp, Primary.copy(alpha = 0.28f))) {
                    Text(tag, color = Title, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun PlacePracticalInfoCard(place: Place) {
    val fields = buildList<Triple<ImageVector, Int, String>> {
        place.address?.let { add(Triple(Icons.Outlined.Place, R.string.place_detail_field_address, it)) }
        place.openingHoursText?.firstOrNull()?.let { add(Triple(Icons.Outlined.Schedule, R.string.place_details_opening_hours, it)) }
        place.phone?.let { add(Triple(Icons.Outlined.Phone, R.string.place_detail_field_phone, it)) }
        place.website?.let { add(Triple(Icons.Outlined.Language, R.string.place_details_website, it.removePrefix("https://").removePrefix("http://").removeSuffix("/"))) }
        priceSymbols(place.priceLevel)?.let { add(Triple(Icons.Outlined.Payments, R.string.place_detail_field_price, it)) }
        place.tripadvisorCuisines.takeIf { it.isNotEmpty() }?.let { add(Triple(Icons.Outlined.Restaurant, R.string.place_detail_field_cuisine, it.joinToString(" · "))) }
    }.take(4)
    if (fields.isEmpty()) return
    SectionScaffold(stringResource(R.string.place_detail_practical_title)) {
        Box(modifier = Modifier.padding(horizontal = H.dp)) {
            Surface(shape = RoundedCornerShape(18.dp), color = Surface, shadowElevation = 1.5.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    fields.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                            PracticalField(pair[0], Modifier.weight(1f))
                            if (pair.size == 2) {
                                Box(modifier = Modifier.width(1.dp).fillMaxHeight().padding(horizontal = 6.dp).background(Border))
                                PracticalField(pair[1], Modifier.weight(1f))
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticalField(field: Triple<ImageVector, Int, String>, modifier: Modifier) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(field.first, contentDescription = null, tint = Primary, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(field.second), color = Secondary, fontSize = 12.sp)
        }
        Spacer(Modifier.height(3.dp))
        Text(field.third, color = Title, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlaceActionButtons(place: Place, isSaved: Boolean, onToggleSave: () -> Unit) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = H.dp, end = H.dp, top = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlineAction(
            icon = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
            label = stringResource(R.string.save),
            filled = isSaved,
            modifier = Modifier.weight(1f),
            onClick = onToggleSave,
        )
        OutlineAction(
            icon = Icons.Outlined.Directions,
            label = stringResource(R.string.directions),
            filled = false,
            modifier = Modifier.weight(1f),
            onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${place.latitude},${place.longitude}?q=${place.latitude},${place.longitude}(${Uri.encode(place.name)})")))
                }
            },
        )
    }
}

@Composable
private fun OutlineAction(icon: ImageVector, label: String, filled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.height(50.dp).bounceClick(onClick = onClick),
        shape = RoundedCornerShape(15.dp),
        color = if (filled) PrimaryLight else Surface,
        border = BorderStroke(1.dp, Primary.copy(alpha = if (filled) 0.55f else 0.40f)),
    ) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Primary, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, color = Primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaceSources(labels: List<String>) {
    SectionScaffold(stringResource(R.string.place_detail_sources_title)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = H.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            labels.forEach { label ->
                Surface(shape = CircleShape, color = Surface, border = BorderStroke(1.dp, Border)) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (label.contains("google", ignoreCase = true)) {
                            Icon(painterResource(R.drawable.ic_google), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(label, color = Body, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionScaffold(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(top = 20.dp)) {
        Text(
            title,
            color = Title,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = NunitoSansFontFamily,
            modifier = Modifier.padding(start = H.dp, end = H.dp, bottom = 10.dp),
        )
        content()
    }
}

@Composable
private fun ShimmerLines(lines: Int) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.35f, targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "alpha",
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(lines) { i ->
            Box(modifier = Modifier.fillMaxWidth(if (i == lines - 1) 0.6f else 1f).height(12.dp).alpha(alpha).background(Color(0xFFE6E8EC), RoundedCornerShape(6.dp)))
        }
    }
}

@Composable
private fun ShimmerBlock(modifier: Modifier, shape: Shape = RoundedCornerShape(12.dp)) {
    val transition = rememberInfiniteTransition(label = "shimmerBlock")
    val alpha by transition.animateFloat(
        initialValue = 0.4f, targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse), label = "blockAlpha",
    )
    Box(modifier.alpha(alpha).background(Color(0xFFE6E8EC), shape))
}

@Composable
private fun PlaceDetailSkeleton() {
    Column {
        ShimmerBlock(Modifier.fillMaxWidth().padding(start = H.dp, end = H.dp).height(220.dp), RoundedCornerShape(23.dp))
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = H.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(5) { ShimmerBlock(Modifier.size(60.dp), RoundedCornerShape(15.dp)) }
        }
        Spacer(Modifier.height(16.dp))
        Column(modifier = Modifier.padding(horizontal = H.dp)) {
            ShimmerBlock(Modifier.fillMaxWidth(0.65f).height(30.dp), RoundedCornerShape(8.dp))
            Spacer(Modifier.height(8.dp))
            ShimmerBlock(Modifier.fillMaxWidth(0.35f).height(16.dp), RoundedCornerShape(8.dp))
        }
        Spacer(Modifier.height(14.dp))
        ShimmerBlock(Modifier.padding(horizontal = H.dp).width(200.dp).height(64.dp), RoundedCornerShape(18.dp))
        Spacer(Modifier.height(18.dp))
        ShimmerBlock(Modifier.fillMaxWidth().padding(horizontal = H.dp).height(110.dp), RoundedCornerShape(20.dp))
        Spacer(Modifier.height(18.dp))
        Column(modifier = Modifier.padding(horizontal = H.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(2) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ShimmerBlock(Modifier.weight(1f).height(76.dp), RoundedCornerShape(16.dp))
                    ShimmerBlock(Modifier.weight(1f).height(76.dp), RoundedCornerShape(16.dp))
                }
            }
        }
    }
}

private fun analysisSummary(narrative: String): String {
    if (narrative.isBlank()) return ""
    val intro = narrative.substringBefore("##").trim()
    val base = intro.ifBlank { narrative.replace(Regex("##[^\n]*"), " ").replace(Regex("\\s+"), " ").trim() }
    return if (base.length > 340) base.take(340).trimEnd().trimEnd(',', '.', ';') + "…" else base
}

private fun insightIcon(label: String): ImageVector {
    val l = label.lowercase()
    return when {
        listOf("kahve", "coffee", "çay", "tea", "içecek", "drink").any { l.contains(it) } -> Icons.Outlined.LocalCafe
        listOf("yemek", "food", "lezzet", "mutfak", "cuisine", "tatlı", "dessert").any { l.contains(it) } -> Icons.Outlined.Restaurant
        listOf("servis", "service", "hizmet", "personel", "staff").any { l.contains(it) } -> Icons.Outlined.RoomService
        listOf("temiz", "clean", "hijyen", "hygiene", "düzen").any { l.contains(it) } -> Icons.Outlined.CleaningServices
        listOf("erişi", "access", "ulaşı", "transport").any { l.contains(it) } -> Icons.Outlined.Accessible
        listOf("fiyat", "value", "uygun", "price", "worth", "ücret").any { l.contains(it) } -> Icons.Outlined.Payments
        listOf("mimari", "architect", "tasarım", "design", "yapı").any { l.contains(it) } -> Icons.Outlined.Apartment
        listOf("müze", "museum", "koleksiyon", "collection", "sergi", "tarih", "history", "historic", "değer").any { l.contains(it) } -> Icons.Outlined.Museum
        listOf("çalış", "work", "laptop", "ofis", "study").any { l.contains(it) } -> Icons.Outlined.Laptop
        listOf("manzara", "view", "doğa", "nature", "peyzaj", "landscape", "bahçe", "garden", "konum", "location", "merkez").any { l.contains(it) } -> Icons.Outlined.Landscape
        listOf("atmosfer", "atmosphere", "ambiyans", "ambiance", "huzur", "sakin", "calm", "mood", "ortam").any { l.contains(it) } -> Icons.Outlined.Mood
        listOf("saygı", "respect", "duygu", "emotion", "manevi", "spiritual", "gurur", "anlam").any { l.contains(it) } -> Icons.Outlined.FavoriteBorder
        else -> Icons.Outlined.Place
    }
}

private fun trimScore(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format("%.1f", value)

private fun formatCount(count: Int): String =
    if (count >= 1000) String.format("%.1fk", count / 1000.0) else count.toString()

private fun priceSymbols(level: Int?): String? {
    val n = level ?: return null
    if (n <= 0) return null
    return "₺".repeat(n.coerceAtMost(4))
}
