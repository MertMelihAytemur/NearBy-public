package com.mermela.nearby.ui.screens.recommendations

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Place
import com.mermela.nearby.ui.components.ShimmerBox
import com.mermela.nearby.ui.components.rememberShimmerAnimation
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.mermela.nearby.R
import com.mermela.nearby.data.remote.dto.nearby.RecommendationDto
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

private val PageBg = Color(0xFFF7F7F7)
private val CardBg = Color.White
private val Hairline = Color(0xFFEBEBEB)
private val PrimaryBlue = Color(0xFF4285F4)
private val StarYellow = Color(0xFFF4B400)
private val TextPrimary = Color(0xFF1A1A2E)
private val TextSecondary = Color(0xFF444452)
private val TextMuted = Color(0xFF717171)

private data class PlaceItem(
    val placeId: String,
    val name: String,
    val address: String?,
    val rating: Double?,
    val ratingCount: Int?,
    val category: String?,
    val photo: String?,
)

@Composable
fun RecommendationDetailScreen(
    onBack: () -> Unit,
    onPlaceClick: (String) -> Unit,
    viewModel: RecommendationDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val rec = state.rec
    val titleText = rec?.let { stringResource(resolveTitle(it).resId, *resolveTitle(it).args) }
        ?: stringResource(R.string.rec_list_title)

    Scaffold(
        topBar = {
            DetailTopBar(title = titleText, onBack = onBack)
        },
        containerColor = PageBg,
    ) { innerPad ->
        when {
            state.isLoading || rec == null -> LoadingState(innerPad)
            state.errorKey != null -> ErrorState(innerPad)
            else -> {
                val places = remember(rec) { extractPlaces(rec) }
                val subtitle = resolveSubtitle(rec)?.let { stringResource(it.resId, *it.args) }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPad),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (!subtitle.isNullOrBlank()) {
                        item {
                            Text(
                                text = subtitle,
                                fontSize = 13.sp,
                                color = TextMuted,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }
                    }
                    items(places, key = { it.placeId }) { place ->
                        PlaceCard(
                            place = place,
                            onClick = {
                                viewModel.markClicked()
                                onPlaceClick(place.placeId)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailTopBar(title: String, onBack: () -> Unit) {
    Surface(color = PageBg, shadowElevation = 0.dp) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.rec_detail_back),
                        tint = TextPrimary,
                    )
                }
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 2,
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider(thickness = 1.dp, color = Hairline)
        }
    }
}

@Composable
private fun LoadingState(padding: PaddingValues) {
    val anim = rememberShimmerAnimation()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        repeat(4) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White),
            ) {
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    animationValue = anim,
                )
                Column(modifier = Modifier.padding(14.dp)) {
                    ShimmerBox(
                        modifier = Modifier.width(170.dp).height(15.dp),
                        shape = RoundedCornerShape(6.dp),
                        animationValue = anim,
                    )
                    Spacer(Modifier.height(8.dp))
                    ShimmerBox(
                        modifier = Modifier.width(110.dp).height(12.dp),
                        shape = RoundedCornerShape(6.dp),
                        animationValue = anim,
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorState(padding: PaddingValues) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.rec_detail_error_fetch),
            fontSize = 14.sp,
            color = TextMuted,
        )
    }
}

@Composable
private fun PlaceCard(place: PlaceItem, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBg,
        shadowElevation = 3.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, Hairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!place.photo.isNullOrBlank()) {
                AsyncImage(
                    model = place.photo,
                    contentDescription = place.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                        .background(Hairline),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(PrimaryBlue.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Place,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = place.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                )
                if (!place.category.isNullOrBlank() || place.rating != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        place.rating?.let { r ->
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = StarYellow,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = String.format("%.1f", r),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondary,
                            )
                            place.ratingCount?.takeIf { it > 0 }?.let { c ->
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "($c)",
                                    fontSize = 12.sp,
                                    color = TextMuted,
                                )
                            }
                            if (!place.category.isNullOrBlank()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("·", fontSize = 12.sp, color = TextMuted)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                        }
                        if (!place.category.isNullOrBlank()) {
                            Text(
                                text = place.category,
                                fontSize = 12.sp,
                                color = TextMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (!place.address.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = place.address,
                        fontSize = 12.sp,
                        color = TextMuted,
                        maxLines = 2,
                    )
                }
            }
        }
    }
}

private fun extractPlaces(rec: RecommendationDto): List<PlaceItem> {
    val arr = rec.payload["places"] as? JsonArray ?: return emptyList()
    return arr.mapNotNull { el ->
        val o = el as? JsonObject ?: return@mapNotNull null
        val placeId = o["placeId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        val name = o["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        PlaceItem(
            placeId = placeId,
            name = name,
            address = o["address"]?.jsonPrimitive?.contentOrNull,
            rating = o["rating"]?.jsonPrimitive?.doubleOrNull,
            ratingCount = o["ratingCount"]?.jsonPrimitive?.intOrNull,
            category = o["category"]?.jsonPrimitive?.contentOrNull,
            photo = o["photo"]?.jsonPrimitive?.contentOrNull,
        )
    }
}
