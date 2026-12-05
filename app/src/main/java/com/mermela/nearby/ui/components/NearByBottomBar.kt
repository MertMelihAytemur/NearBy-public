package com.mermela.nearby.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AirplaneTicket
import androidx.compose.material.icons.automirrored.outlined.AirplaneTicket
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Assistant
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Assistant
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import com.mermela.nearby.ui.navigation.AssistantRoute
import com.mermela.nearby.core.notifications.rememberAssistantNotificationStore
import com.mermela.nearby.ui.navigation.Route
import com.mermela.nearby.ui.theme.PrimaryBlue

private val AirbnbRausch = PrimaryBlue
private val InactiveGrey = Color(0xFF717171)
val LocalShellBottomPadding = compositionLocalOf { 0.dp }

@Stable
class BottomBarUiController {
    var hidden: Boolean by mutableStateOf(false)
}

val LocalBottomBarUiController = staticCompositionLocalOf { BottomBarUiController() }

sealed interface NavIcon {
    data class Vector(val image: ImageVector) : NavIcon
    data class Drawable(@DrawableRes val resId: Int) : NavIcon
}

sealed class NearByBottomNavItem(
    val route: Any,
    @StringRes val titleRes: Int,
    val selectedIcon: NavIcon,
    val unselectedIcon: NavIcon,
) {
    data object Assistant : NearByBottomNavItem(
        route = AssistantRoute,
        titleRes = com.mermela.nearby.R.string.bottom_nav_assistant,
        selectedIcon = NavIcon.Vector(Icons.Filled.Assistant),
        unselectedIcon = NavIcon.Vector(Icons.Outlined.Assistant),
    )

    data object Discover : NearByBottomNavItem(
        route = Route.Discover,
        titleRes = com.mermela.nearby.R.string.bottom_nav_discover,
        selectedIcon = NavIcon.Vector(Icons.Filled.Explore),
        unselectedIcon = NavIcon.Vector(Icons.Outlined.Explore),
    )

    data object Travel : NearByBottomNavItem(
        route = Route.TravelLibrary,
        titleRes = com.mermela.nearby.R.string.bottom_nav_travel,
        selectedIcon = NavIcon.Vector(Icons.AutoMirrored.Filled.AirplaneTicket),
        unselectedIcon = NavIcon.Vector(Icons.AutoMirrored.Outlined.AirplaneTicket),
    )

    data object Profile : NearByBottomNavItem(
        route = Route.Profile,
        titleRes = com.mermela.nearby.R.string.bottom_nav_profile,
        selectedIcon = NavIcon.Vector(Icons.Filled.AccountCircle),
        unselectedIcon = NavIcon.Vector(Icons.Outlined.AccountCircle),
    )
}

val nearByBottomNavItems: List<NearByBottomNavItem> = listOf(
    NearByBottomNavItem.Assistant,
    NearByBottomNavItem.Discover,
    NearByBottomNavItem.Travel,
    NearByBottomNavItem.Profile,
)

@Composable
fun NearByBottomBar(
    navController: NavController,
    modifier: Modifier = Modifier,
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val notificationStore = rememberAssistantNotificationStore()
    val hasUnread by notificationStore.unread.collectAsState()
    val onAssistant = currentDestination?.hierarchy?.any {
        it.hasRoute(AssistantRoute::class)
    } == true

    Surface(
        modifier = modifier,
        color = Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 14.dp,
    ) {
        Column(
            modifier = Modifier
                .background(Color.White)
                .navigationBarsPadding(),
        ) {
            HorizontalDivider(
                thickness = 1.dp,
                color = Color(0xFFEBEBEB),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                nearByBottomNavItems.forEach { item ->
                    val isSelected = currentDestination?.hierarchy?.any {
                        it.hasRoute(item.route::class)
                    } == true

                    val showBadge = item is NearByBottomNavItem.Assistant &&
                            hasUnread && !onAssistant

                    AirbnbBottomNavItem(
                        item = item,
                        isSelected = isSelected,
                        showBadge = showBadge,
                        onClick = {
                            if (!isSelected) {
                                navController.navigate(item.route) {
                                    popUpTo(AssistantRoute) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AirbnbBottomNavItem(
    item: NearByBottomNavItem,
    isSelected: Boolean,
    showBadge: Boolean,
    onClick: () -> Unit,
) {
    val color by animateColorAsState(
        targetValue = if (isSelected) AirbnbRausch else InactiveGrey,
        label = "color",
    )
    val interactionSource = remember { MutableInteractionSource() }

    val title = stringResource(item.titleRes)
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .padding(top = 10.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.wrapContentSize(),
            contentAlignment = Alignment.Center,
        ) {
            when (val navIcon = if (isSelected) item.selectedIcon else item.unselectedIcon) {
                is NavIcon.Vector -> Icon(
                    imageVector = navIcon.image,
                    contentDescription = title,
                    modifier = Modifier.size(24.dp),
                    tint = color,
                )

                is NavIcon.Drawable -> Icon(
                    painter = painterResource(navIcon.resId),
                    contentDescription = title,
                    modifier = Modifier.size(24.dp),
                    tint = color,
                )
            }
            if (showBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-2).dp)
                        .size(8.dp)
                        .background(AirbnbRausch, CircleShape),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = title,
            color = color,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
