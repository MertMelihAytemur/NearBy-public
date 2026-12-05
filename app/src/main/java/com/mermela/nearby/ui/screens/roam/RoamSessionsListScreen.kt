package com.mermela.nearby.ui.screens.roam

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.mermela.nearby.ui.components.ShimmerBox
import com.mermela.nearby.ui.components.rememberShimmerAnimation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.mermela.nearby.R
import com.mermela.nearby.data.remote.dto.nearby.RoamSessionDto
import com.mermela.nearby.domain.model.PlaceCategory
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val PageBg = Color(0xFFF7F7F7)
private val CardBg = Color.White
@Composable
private fun RoamSessionsSkeleton(modifier: Modifier = Modifier) {
    val anim = rememberShimmerAnimation()
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        repeat(4) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(start = 14.dp, end = 16.dp, top = 16.dp, bottom = 18.dp),
            ) {
                ShimmerBox(
                    modifier = Modifier.size(110.dp),
                    shape = RoundedCornerShape(12.dp),
                    animationValue = anim,
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f).padding(top = 6.dp)) {
                    ShimmerBox(Modifier.width(150.dp).height(16.dp), RoundedCornerShape(6.dp), anim)
                    Spacer(Modifier.height(10.dp))
                    ShimmerBox(Modifier.width(90.dp).height(12.dp), RoundedCornerShape(6.dp), anim)
                    Spacer(Modifier.height(12.dp))
                    ShimmerBox(Modifier.width(70.dp).height(20.dp), RoundedCornerShape(10.dp), anim)
                }
            }
        }
    }
}

private val ChipBg = Color(0xFFF2F2F4)
private val Hairline = Color(0xFFEBEBEB)
private val PrimaryBlue = Color(0xFF4285F4)
private val TextPrimary = Color(0xFF1A1A2E)
private val TextSecondary = Color(0xFF444452)
private val TextMuted = Color(0xFF717171)
private val ThumbPlaceholder = Color(0xFFEDEDF0)
private val Rausch = Color(0xFFFF385C)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoamSessionsListScreen(
    onNavigateBack: () -> Unit,
    onOpenSession: (sessionId: String) -> Unit,
    onStartNew: () -> Unit = {},
    viewModel: RoamHistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    var sheetTarget by remember { mutableStateOf<RoamSessionDto?>(null) }
    var renameTarget by remember { mutableStateOf<RoamSessionDto?>(null) }
    var deleteTarget by remember { mutableStateOf<RoamSessionDto?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = Modifier.fillMaxSize().background(PageBg)) {
        TopBar(onBack = onNavigateBack)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isLoading && state.sessions.isEmpty() -> {
                    RoamSessionsSkeleton(Modifier.fillMaxSize())
                }
                state.sessions.isEmpty() -> EmptyState()
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(state.sessions, key = { it.id }) { session ->
                        SessionCard(
                            session = session,
                            displayName = state.names[session.id],
                            onClick = { onOpenSession(session.id) },
                            onLongClick = { sheetTarget = session },
                        )
                    }
                }
            }
        }

        Surface(color = CardBg, shadowElevation = 12.dp, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Button(
                    onClick = onStartNew,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.roam_hub_start_new),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }

    sheetTarget?.let { s ->
        ModalBottomSheet(
            onDismissRequest = { sheetTarget = null },
            sheetState = rememberModalBottomSheetState(),
            containerColor = CardBg,
        ) {
            OptionRow(icon = Icons.Outlined.Edit, label = stringResource(R.string.roam_session_rename), tint = TextPrimary) {
                renameTarget = s
                sheetTarget = null
            }
            OptionRow(icon = Icons.Outlined.DeleteOutline, label = stringResource(R.string.roam_session_delete_confirm), tint = Rausch) {
                deleteTarget = s
                sheetTarget = null
            }
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }

    renameTarget?.let { s ->
        var text by remember(s.id) { mutableStateOf(state.names[s.id].orEmpty()) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = {
                Text(
                    text = stringResource(R.string.roam_session_rename),
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.roam_session_rename_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.rename(s.id, text)
                    renameTarget = null
                }) {
                    Text(
                        text = stringResource(R.string.roam_session_rename_save),
                        color = PrimaryBlue,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(stringResource(R.string.cancel), color = TextMuted)
                }
            },
            containerColor = CardBg,
            shape = RoundedCornerShape(20.dp),
        )
    }

    deleteTarget?.let { s ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = {
                Text(
                    text = stringResource(R.string.roam_session_delete_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.roam_session_delete_body),
                    color = TextMuted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSession(s.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rausch),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.roam_session_delete_confirm),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.cancel), color = TextMuted)
                }
            },
            containerColor = CardBg,
            shape = RoundedCornerShape(20.dp),
        )
    }
}

@Composable
private fun OptionRow(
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
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = label, color = tint, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun TopBar(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBg)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = null,
                    tint = TextPrimary,
                )
            }
            Text(
                text = stringResource(R.string.roam_history_map_title),
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Hairline),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SessionCard(
    session: RoamSessionDto,
    displayName: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Surface(
        color = CardBg,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 16.dp, top = 16.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SessionStackedThumbnails(
                thumbnails = session.thumbnailUrls,
                modifier = Modifier
                    .width(150.dp)
                    .height(130.dp),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName ?: formatSessionDate(session.startedAt),
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatSessionDuration(session.plannedDurationMin),
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(8.dp))
                CategorySummary(session.categories)
                Spacer(modifier = Modifier.height(10.dp))
                Surface(color = ChipBg, shape = RoundedCornerShape(10.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Place,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(
                                R.string.roam_history_map_rating_count_only,
                                session.discoveryCount,
                            ),
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySummary(categories: List<String>) {
    val labels = categories.take(3).map { token ->
        val cat = runCatching { PlaceCategory.valueOf(token.uppercase()) }.getOrNull()
        if (cat != null) stringResource(cat.nameRes) else token
    }
    Text(
        text = labels.joinToString(" · "),
        color = TextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun SessionStackedThumbnails(
    thumbnails: List<String>,
    modifier: Modifier = Modifier,
) {
    val urls = remember(thumbnails) { thumbnails.filter { it.isNotBlank() } }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (urls.isEmpty()) {
            EmptyThumbStack()
        } else {
            // Back, middle, front — same as Discover feed.
            StackedThumb(urls, startIndex = 2, rotation = -14f, offsetX = (-26).dp, offsetY = (-4).dp, zIndex = 0f)
            StackedThumb(urls, startIndex = 1, rotation = 10f, offsetX = 22.dp, offsetY = 4.dp, zIndex = 1f)
            StackedThumb(urls, startIndex = 0, rotation = -2f, offsetX = 0.dp, offsetY = 0.dp, zIndex = 2f)
        }
    }
}

@Composable
private fun StackedThumb(
    urls: List<String>,
    startIndex: Int,
    rotation: Float,
    offsetX: Dp,
    offsetY: Dp,
    zIndex: Float,
) {
    val frameShape = RoundedCornerShape(12.dp)
    val photoShape = RoundedCornerShape(7.dp)
    val url = urls.getOrNull(startIndex) ?: urls.first()
    Box(
        modifier = Modifier
            .zIndex(zIndex)
            .offset(x = offsetX, y = offsetY)
            .graphicsLayer { rotationZ = rotation }
            .size(width = 100.dp, height = 100.dp)
            .shadow(
                elevation = 18.dp,
                shape = frameShape,
                spotColor = Color.Black.copy(alpha = 0.40f),
                ambientColor = Color.Black.copy(alpha = 0.20f),
            )
            .clip(frameShape)
            .background(Color.White)
            .padding(5.dp)
            .clip(photoShape)
            .background(ThumbPlaceholder),
    ) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun EmptyThumbStack() {
    Box(
        modifier = Modifier
            .size(width = 100.dp, height = 100.dp)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(12.dp),
                spotColor = Color.Black.copy(alpha = 0.20f),
            )
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(5.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(PrimaryBlue.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Explore,
            contentDescription = null,
            tint = PrimaryBlue,
            modifier = Modifier.size(32.dp),
        )
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(PrimaryBlue.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Explore,
                contentDescription = null,
                tint = PrimaryBlue,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.roam_history_map_empty_title),
            color = TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.roam_history_map_empty_body),
            color = TextMuted,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

private val SESSION_DATE_FORMAT = DateTimeFormatter.ofPattern("d MMMM yyyy · HH:mm")

private fun formatSessionDate(iso: String): String {
    return runCatching {
        Instant.parse(iso).atZone(ZoneId.systemDefault()).format(SESSION_DATE_FORMAT)
    }.getOrDefault(iso)
}

private fun formatSessionDuration(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "${h}sa ${m}dk"
        h > 0 -> "${h}sa"
        else -> "${m}dk"
    }
}
