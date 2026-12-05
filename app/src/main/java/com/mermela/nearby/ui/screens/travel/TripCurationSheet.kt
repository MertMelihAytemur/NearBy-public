package com.mermela.nearby.ui.screens.travel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R
import com.mermela.nearby.data.trips.TripCurationQuestionDto

private val CcPrimary = Color(0xFF4285F4)
private val CcSurfaceBlue = Color(0xFFEEF5FF)
private val CcBorderBlue = Color(0xFFC9DCFF)
private val CcInk = Color(0xFF13294B)
private val CcMuted = Color(0xFF8492A8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripCurationSheet(
    questions: List<TripCurationQuestionDto>,
    isResolving: Boolean,
    onAddDay: () -> Unit,
    onDrop: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { if (!isResolving) onDismiss() },
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = { CcDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 14.dp),
        ) {
            Text(
                text = stringResource(R.string.curation_sheet_title),
                color = CcInk,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
            )

            Spacer(Modifier.height(16.dp))
            questions.forEach { q ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CcSurfaceBlue)
                        .border(1.dp, CcBorderBlue, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    Text(
                        text = curationMessage(q),
                        color = CcInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            // "Give it its own day" only makes sense for a far/overflow outlier —
            // not for a semantic duplicate, where the resolution is just to drop one.
            val canAddDay = questions.any { it.kind != "semantic_redundancy" }
            if (canAddDay) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CcPrimary)
                        .clickable(enabled = !isResolving, onClick = onAddDay),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isResolving) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    } else {
                        Text(
                            text = stringResource(R.string.curation_add_day),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, CcBorderBlue, RoundedCornerShape(16.dp))
                    .clickable(enabled = !isResolving, onClick = onDrop),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.curation_drop),
                    color = CcPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clickable(enabled = !isResolving, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.convert_cancel),
                    color = CcMuted,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun curationMessage(q: TripCurationQuestionDto): String = when (q.kind) {
    "geographic_outlier" -> stringResource(
        R.string.curation_outlier,
        q.placeNames.joinToString(", "),
        q.minutes ?: 0,
    )
    "capacity_overflow" -> stringResource(R.string.curation_capacity, q.count ?: 0)
    "semantic_redundancy" -> stringResource(
        R.string.curation_redundant,
        q.placeNames.getOrElse(0) { "" },
        q.placeNames.getOrElse(1) { q.placeNames.getOrElse(0) { "" } },
    )
    else -> q.placeNames.joinToString(", ")
}

@Composable
private fun CcDragHandle() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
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
}
