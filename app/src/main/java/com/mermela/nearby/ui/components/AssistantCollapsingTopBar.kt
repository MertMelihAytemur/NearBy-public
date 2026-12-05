package com.mermela.nearby.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PageBg = Color(0xFFF7F7F7)
private val ScrolledBarBg = Color(0xFFFFFFFF)
private val TitleColor = Color(0xFF222222)

@Composable
fun AssistantCollapsingTopBar(
    title: String,
    scrolled: Boolean,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val elevation by animateDpAsState(
        targetValue = if (scrolled) 6.dp else 0.dp,
        animationSpec = tween(150),
        label = "header-elevation",
    )

    Surface(
        modifier = modifier,
        shadowElevation = elevation,
        color = if (scrolled) ScrolledBarBg else PageBg,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    color = TitleColor,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                actions()
            }
            //HorizontalDivider(thickness = 1.dp, color = Color(0xFFEBEBEB))
        }
    }
}
