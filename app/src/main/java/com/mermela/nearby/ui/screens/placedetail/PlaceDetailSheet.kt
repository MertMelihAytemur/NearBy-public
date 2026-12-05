package com.mermela.nearby.ui.screens.placedetail

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import android.content.Intent
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceDetailSheet(
    placeId: String,
    saved: Boolean,
    onToggleSave: () -> Unit,
    onDismiss: () -> Unit,
    viewModel: PlaceDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var analysisExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(placeId) { viewModel.load(placeId) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val keepScrollInBody = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                Offset(0f, available.y)

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                Velocity(0f, available.y)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFFF7F7F7),
    ) {
        PlaceDetailContent(
            state = state,
            isSaved = saved,
            analysisExpanded = analysisExpanded,
            onToggleAnalysis = { analysisExpanded = !analysisExpanded },
            onBack = null,
            onOpenGallery = { _, _, _ -> },
            onToggleSave = onToggleSave,
            onShare = {
                val place = state.place
                if (place != null) {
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
            },
            contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
            modifier = Modifier.fillMaxHeight(0.92f).nestedScroll(keepScrollInBody),
        )
    }
}
