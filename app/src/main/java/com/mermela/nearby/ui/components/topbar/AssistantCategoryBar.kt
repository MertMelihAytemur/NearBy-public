package com.mermela.nearby.ui.components.topbar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mermela.nearby.R
import com.mermela.nearby.domain.model.PlaceCategory
import com.mermela.nearby.ui.screens.chat.pressScale

data class V2Chip(
    @StringRes val labelRes: Int,
    val iconRes: Int,
    @StringRes val promptRes: Int,
)

private val ChipFill = Color(0xFFFFFFFF)
private val ChipBorder = Color(0xFFE5E5E5)
private val LabelText = Color(0xFF222222)

fun chipsFromCategoryNames(categoryNames: List<String>): List<V2Chip> {
    val byLabelRes = DEFAULT_ASSISTANT_CHIPS.associateBy { it.labelRes }
    return categoryNames.mapNotNull { name ->
        val cat = runCatching { PlaceCategory.valueOf(name) }
            .getOrNull() ?: return@mapNotNull null
        byLabelRes[cat.nameRes]
    }
}

val DEFAULT_ASSISTANT_CHIPS: List<V2Chip> = listOf(
    V2Chip(R.string.home_category_hotels, R.drawable.ic_hotels, R.string.chip_prompt_hotels),
    V2Chip(R.string.category_camping, R.drawable.ic_category_camping, R.string.chip_prompt_camping),
    V2Chip(R.string.category_gas_station, R.drawable.ic_gas_station, R.string.chip_prompt_gas_station),
    V2Chip(R.string.category_auto_service, R.drawable.ic_category_car_repair, R.string.chip_prompt_auto_service),
    V2Chip(R.string.category_pharmacy, R.drawable.ic_pharmacy, R.string.chip_prompt_pharmacy),
    V2Chip(R.string.category_atm, R.drawable.ic_atm, R.string.chip_prompt_atm),
    V2Chip(R.string.category_bank, R.drawable.ic_bank, R.string.chip_prompt_bank),
    V2Chip(R.string.category_hospital, R.drawable.ic_hospital, R.string.chip_prompt_hospital),
    V2Chip(R.string.category_market, R.drawable.ic_shopping, R.string.chip_prompt_market),
    V2Chip(R.string.category_parking, R.drawable.ic_car_park, R.string.chip_prompt_parking),
    V2Chip(R.string.category_restroom, R.drawable.ic_category_toilet, R.string.chip_prompt_restroom),
    V2Chip(R.string.category_museum, R.drawable.ic_museum, R.string.chip_prompt_museum),
    V2Chip(R.string.category_art_gallery, R.drawable.ic_art_gallery, R.string.chip_prompt_art_gallery),
    V2Chip(R.string.category_library, R.drawable.ic_museum, R.string.chip_prompt_library),
    V2Chip(R.string.category_book_store, R.drawable.ic_book_store, R.string.chip_prompt_book_store),
    V2Chip(R.string.category_religious_places, R.drawable.ic_religion, R.string.chip_prompt_religious_places),
    V2Chip(R.string.home_category_restaurants, R.drawable.ic_restourants, R.string.chip_prompt_restaurants),
    V2Chip(R.string.category_shopping, R.drawable.ic_mall, R.string.chip_prompt_shopping),
    V2Chip(R.string.category_beauty_hair, R.drawable.ic_hairdresser, R.string.chip_prompt_beauty_hair),
    V2Chip(R.string.category_spa, R.drawable.ic_spa, R.string.chip_prompt_spa),
    V2Chip(R.string.home_category_coffee, R.drawable.ic_coffee, R.string.chip_prompt_coffee),
    V2Chip(R.string.category_bakery, R.drawable.ic_bakery, R.string.chip_prompt_bakery),
    V2Chip(R.string.home_category_attractions, R.drawable.ic_attraction, R.string.chip_prompt_attractions),
    V2Chip(R.string.category_beach, R.drawable.ic_beach, R.string.chip_prompt_beach),
    V2Chip(R.string.home_category_parks, R.drawable.ic_parks, R.string.chip_prompt_parks),
    V2Chip(R.string.category_dog_park, R.drawable.ic_dog_park, R.string.chip_prompt_dog_park),
    V2Chip(R.string.category_nightlife, R.drawable.ic_night_club, R.string.chip_prompt_nightlife),
    V2Chip(R.string.category_cinema, R.drawable.ic_cinema, R.string.chip_prompt_cinema),
    V2Chip(R.string.category_gym, R.drawable.ic_gym, R.string.chip_prompt_gym),
)

@Composable
fun AssistantCategoryBar(
    chips: List<V2Chip> = DEFAULT_ASSISTANT_CHIPS,
    recentLabels: List<Int> = emptyList(),
    onChipTap: (V2Chip) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ordered = remember(chips, recentLabels) {
        if (recentLabels.isEmpty()) return@remember chips
        val byLabel = chips.associateBy { it.labelRes }
        val recents = recentLabels.mapNotNull { byLabel[it] }
        val recentSet = recentLabels.toSet()
        val rest = chips.filterNot { it.labelRes in recentSet }
        recents + rest
    }
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = ordered, key = { it.labelRes }) { chip ->
            CategoryChipItem(chip = chip, onTap = { onChipTap(chip) })
        }
    }
}

@Composable
private fun CategoryChipItem(
    chip: V2Chip,
    onTap: () -> Unit,
) {
    val label = stringResource(chip.labelRes)
    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ChipFill,
        border = BorderStroke(1.dp, ChipBorder),
        onClick = onTap,
        interactionSource = interaction,
        modifier = Modifier.pressScale(interaction),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(id = chip.iconRes),
                contentDescription = label,
                tint = Color.Unspecified,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                color = LabelText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}
