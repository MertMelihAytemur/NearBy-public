package com.mermela.nearby.ui.screens.paywall

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import com.mermela.nearby.R
import com.mermela.nearby.ui.theme.AccentGreen
import com.mermela.nearby.ui.theme.AccentOrange
import com.mermela.nearby.ui.theme.AccentRed
import com.mermela.nearby.ui.theme.NearByTheme
import com.mermela.nearby.ui.theme.OnSurfaceLight
import com.mermela.nearby.ui.theme.OnSurfaceVariantLight
import com.mermela.nearby.ui.theme.OpenNowGreen
import com.mermela.nearby.ui.theme.OutlineLight
import com.mermela.nearby.ui.theme.PrimaryBlue
import com.mermela.nearby.ui.theme.PrimaryBlueDark
import com.mermela.nearby.ui.theme.RatingGold
import com.mermela.nearby.ui.theme.SecondaryTeal
import com.revenuecat.purchases.Package
import com.revenuecat.purchases.models.Period
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val ScreenBg = Color(0xFFF7F9FE)
private val CardBg = Color.White
private val SelectedBg = Color(0xFFF0F5FF)

private data class ProFeature(
    val icon: ImageVector,
    val tint: Color,
    val labelRes: Int,
    val badgeRes: Int? = null
)

@Composable
fun PaywallScreen(
    viewModel: PaywallViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onPurchaseSuccess: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity

    LaunchedEffect(Unit) {
        delay(500)
        viewModel.refreshPackages()
    }

    LaunchedEffect(uiState.purchaseSuccess) {
        if (uiState.purchaseSuccess) {
            delay(300)
            onPurchaseSuccess()
        }
    }

    var selectedPlanIndex by remember { mutableIntStateOf(uiState.selectedPlanIndex) }
    LaunchedEffect(selectedPlanIndex) { viewModel.selectPlan(selectedPlanIndex) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PrimaryBlue.copy(alpha = 0.07f), ScreenBg, CardBg)
                )
            )
    ) {
        when {
            uiState.isLoading -> LoadingState()
            else -> PaywallContent(
                weeklyPrice = uiState.weeklyPackage?.product?.price?.formatted ?: "—",
                yearlyPrice = uiState.yearlyPackage?.product?.price?.formatted ?: "—",
                savePercent = computeSavePercent(uiState.weeklyPackage, uiState.yearlyPackage),
                trialDays = resolveTrialDays(uiState.weeklyPackage),
                errorMessage = uiState.errorMessage,
                isPurchasing = uiState.isPurchasing,
                selectedPlanIndex = selectedPlanIndex,
                onSelectPlan = { selectedPlanIndex = it },
                onPurchase = { activity?.let(viewModel::purchase) },
                onRestore = viewModel::restorePurchases,
                onNavigateBack = onNavigateBack
            )
        }

        if (uiState.isPurchasing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.85f))
                    .zIndex(100f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = PrimaryBlue, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(16.dp))
                    Text(
                        stringResource(R.string.paywall_processing),
                        color = OnSurfaceLight,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = PrimaryBlue)
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.paywall_loading_offers), color = OnSurfaceVariantLight)
        }
    }
}

@Composable
private fun PaywallContent(
    weeklyPrice: String,
    yearlyPrice: String,
    savePercent: Int?,
    trialDays: Int?,
    errorMessage: String?,
    isPurchasing: Boolean,
    selectedPlanIndex: Int,
    onSelectPlan: (Int) -> Unit,
    onPurchase: () -> Unit,
    onRestore: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val features = remember {
        listOf(
            ProFeature(Icons.AutoMirrored.Filled.Chat, PrimaryBlue, R.string.paywall_feat_ai_chat),
            ProFeature(Icons.Filled.CalendarMonth, SecondaryTeal, R.string.paywall_feat_trip),
            ProFeature(Icons.Filled.Flight, AccentOrange, R.string.paywall_feat_flight),
            ProFeature(Icons.Filled.Hotel, AccentRed, R.string.paywall_feat_hotel),
            ProFeature(Icons.Filled.Sensors, AccentGreen, R.string.paywall_feat_roam),
            ProFeature(Icons.AutoMirrored.Filled.MenuBook, PrimaryBlue, R.string.paywall_feat_guides),
            ProFeature(Icons.Filled.Bookmark, PrimaryBlue, R.string.paywall_feat_saves),
            ProFeature(Icons.Filled.ViewInAr, SecondaryTeal, R.string.paywall_feat_3d_map, R.string.paywall_badge_soon)
        )
    }

    val isWeeklySelected = selectedPlanIndex == 0

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.statusBarsPadding())
            Spacer(Modifier.height(44.dp))

            HeadlineBlock()

            Spacer(Modifier.height(24.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                features.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { feature ->
                            FeatureCard(feature, Modifier.weight(1f))
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            SocialProof()
            Spacer(Modifier.height(24.dp))

            PlanRow(
                title = stringResource(R.string.paywall_yearly_title),
                billed = stringResource(R.string.paywall_billed_yearly),
                priceLine = yearlyPrice + stringResource(R.string.paywall_per_year),
                isSelected = !isWeeklySelected,
                badge = stringResource(R.string.paywall_best_value_label),
                trailing = if (savePercent != null) stringResource(R.string.paywall_save_percent, savePercent) else null,
                trailingColor = OpenNowGreen,
                onClick = { onSelectPlan(1) }
            )
            Spacer(Modifier.height(12.dp))
            PlanRow(
                title = stringResource(R.string.paywall_weekly_title),
                billed = stringResource(R.string.paywall_billed_weekly),
                priceLine = weeklyPrice + stringResource(R.string.paywall_per_week),
                isSelected = isWeeklySelected,
                pill = trialDays?.let { stringResource(R.string.paywall_trial_badge, it) },
                onClick = { onSelectPlan(0) }
            )

            Spacer(Modifier.height(16.dp))

            AnimatedVisibility(visible = isWeeklySelected && trialDays != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Verified, null, tint = PrimaryBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.paywall_trial_line, trialDays ?: 0, weeklyPrice),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariantLight
                    )
                }
            }

            AnimatedVisibility(visible = errorMessage != null) {
                Text(
                    text = errorMessage ?: "",
                    color = AccentRed,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onPurchase,
                enabled = !isPurchasing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Text(
                    text = if (isWeeklySelected && trialDays != null) stringResource(R.string.paywall_cta_trial)
                    else stringResource(R.string.paywall_cta_subscribe),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }

            Spacer(Modifier.height(14.dp))

            Text(
                stringResource(R.string.paywall_restore_purchases),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = PrimaryBlue,
                modifier = Modifier.clickable { onRestore() }
            )

            Spacer(Modifier.height(12.dp))

            val uriHandler = LocalUriHandler.current
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.paywall_terms),
                    style = MaterialTheme.typography.bodySmall,
                    color = PrimaryBlue,
                    modifier = Modifier.clickable {
                        uriHandler.openUri("https://nearbyplaces.tech/terms/")
                    }
                )
                Text("•", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantLight)
                Text(
                    stringResource(R.string.paywall_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = PrimaryBlue,
                    modifier = Modifier.clickable {
                        uriHandler.openUri("https://nearbyplaces.tech/privacy-policy/")
                    }
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                if (isWeeklySelected && trialDays != null) stringResource(R.string.paywall_auto_renew)
                else stringResource(R.string.paywall_auto_renew_no_trial),
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceVariantLight,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Verified, null, tint = OnSurfaceVariantLight, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.paywall_cancel_anytime),
                    style = MaterialTheme.typography.labelMedium,
                    color = OnSurfaceVariantLight
                )
            }

            Spacer(Modifier.height(16.dp))
            Spacer(Modifier.navigationBarsPadding())
        }

        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 12.dp, top = 8.dp)
                .zIndex(10f)
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.06f), CircleShape)
                    .size(36.dp)
            ) {
                Icon(Icons.Default.Close, null, tint = OnSurfaceVariantLight, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun HeadlineBlock() {
    val headline = stringResource(R.string.paywall_headline)
    val brand = stringResource(R.string.paywall_brand)
    val annotated = buildAnnotatedString {
        val idx = headline.indexOf(brand)
        if (idx >= 0) {
            append(headline.substring(0, idx))
            withStyle(SpanStyle(color = PrimaryBlue)) { append(brand) }
            append(headline.substring(idx + brand.length))
        } else {
            append(headline)
        }
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
        color = OnSurfaceLight,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.paywall_subtitle2),
        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
        color = OnSurfaceVariantLight,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun FeatureCard(feature: ProFeature, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CardBg)
            .border(BorderStroke(1.dp, OutlineLight.copy(alpha = 0.6f)), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(feature.tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(feature.icon, null, tint = feature.tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                stringResource(feature.labelRes),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium, lineHeight = 16.sp),
                color = OnSurfaceLight,
                maxLines = 2
            )
            if (feature.badgeRes != null) {
                Spacer(Modifier.height(3.dp))
                Pill(
                    stringResource(feature.badgeRes),
                    OnSurfaceVariantLight.copy(alpha = 0.12f),
                    OnSurfaceVariantLight
                )
            }
        }
    }
}

@Composable
private fun SocialProof() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBg)
            .border(BorderStroke(1.dp, OutlineLight.copy(alpha = 0.6f)), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row {
                repeat(5) {
                    Icon(Icons.Filled.Star, null, tint = RatingGold, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.paywall_social_proof),
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariantLight
            )
        }
    }
}

@Composable
private fun PlanRow(
    title: String,
    billed: String,
    priceLine: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    badge: String? = null,
    pill: String? = null,
    trailing: String? = null,
    trailingColor: Color = OnSurfaceVariantLight
) {
    val borderColor = if (isSelected) PrimaryBlue else OutlineLight
    val bg = if (isSelected) SelectedBg else CardBg

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .border(2.dp, if (isSelected) PrimaryBlue else OutlineLight, CircleShape)
                .padding(4.dp)
        ) {
            if (isSelected) {
                Box(Modifier.fillMaxSize().clip(CircleShape).background(PrimaryBlue))
            }
        }
        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = OnSurfaceLight
                )
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    Pill(badge, PrimaryBlue.copy(alpha = 0.12f), PrimaryBlueDark)
                }
            }
            Text(billed, style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantLight)
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                priceLine,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = OnSurfaceLight
            )
            if (trailing != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    trailing,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = trailingColor
                )
            }
            if (pill != null) {
                Spacer(Modifier.height(4.dp))
                Pill(pill, PrimaryBlue.copy(alpha = 0.12f), PrimaryBlueDark)
            }
        }
    }
}

@Composable
private fun Pill(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = fg
        )
    }
}

private fun computeSavePercent(weekly: Package?, yearly: Package?): Int? {
    val weeklyMicros = weekly?.product?.price?.amountMicros ?: return null
    val yearlyMicros = yearly?.product?.price?.amountMicros ?: return null
    if (weeklyMicros <= 0L) return null
    val yearlyAtWeeklyRate = weeklyMicros * 52.0
    if (yearlyAtWeeklyRate <= 0.0) return null
    val pct = (1.0 - (yearlyMicros / yearlyAtWeeklyRate)) * 100.0
    return if (pct <= 0.0) null else pct.roundToInt()
}

/** Free-trial length in days from the package's offer, or null if there's no free phase
 *  (e.g. the user already used their trial and is no longer eligible). */
private fun resolveTrialDays(pkg: Package?): Int? {
    val phases = pkg?.product?.defaultOption?.pricingPhases ?: return null
    val freePhase = phases.firstOrNull { it.price.amountMicros == 0L } ?: return null
    val period = freePhase.billingPeriod
    return when (period.unit) {
        Period.Unit.DAY -> period.value
        Period.Unit.WEEK -> period.value * 7
        Period.Unit.MONTH -> period.value * 30
        Period.Unit.YEAR -> period.value * 365
        else -> period.value
    }
}

@Preview(name = "Paywall — weekly selected", showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun PaywallWeeklyPreview() {
    NearByTheme {
        PaywallContent(
            weeklyPrice = "$3.99",
            yearlyPrice = "$39.99",
            savePercent = 81,
            trialDays = 3,
            errorMessage = null,
            isPurchasing = false,
            selectedPlanIndex = 0,
            onSelectPlan = {},
            onPurchase = {},
            onRestore = {},
            onNavigateBack = {}
        )
    }
}

@Preview(name = "Paywall — yearly selected", showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun PaywallYearlyPreview() {
    NearByTheme {
        PaywallContent(
            weeklyPrice = "$3.99",
            yearlyPrice = "$39.99",
            savePercent = 81,
            trialDays = 3,
            errorMessage = null,
            isPurchasing = false,
            selectedPlanIndex = 1,
            onSelectPlan = {},
            onPurchase = {},
            onRestore = {},
            onNavigateBack = {}
        )
    }
}
