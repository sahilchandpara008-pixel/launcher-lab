package com.reelhome.app.discovery

import com.reelhome.app.analytics.Action as CampaignAction
import com.reelhome.app.analytics.Campaign

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelhome.app.designsystem.theme.*
import com.reelhome.app.designsystem.components.*
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.scale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.reelhome.app.core.model.Title
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineBackground
import com.reelhome.app.designsystem.theme.CineSurface
import com.reelhome.app.designsystem.theme.CineTextSecondary
import com.reelhome.app.profile.ProfileScreen
import com.reelhome.app.search.SearchScreen
import com.reelhome.app.watchlist.WatchlistScreen

private enum class MainTab(val route: String, val label: String, val icon: ImageVector) {
    HOME("tab_home", "Home", Icons.Rounded.Home),
    EXPLORE("tab_explore", "Explore", Icons.Rounded.Explore),
    SEARCH("tab_search", "Search", Icons.Rounded.Search),
    WATCHLIST("tab_watchlist", "Watchlist", Icons.Rounded.Bookmark),
    PROFILE("tab_profile", "Profile", Icons.Rounded.Person)
}

/** The discovery app: five tabs. Title pages open on top through [onOpenTitle]. */
@Composable
fun MainScreen(
    onOpenTitle: (Title) -> Unit,
    onOpenTasteProfile: () -> Unit,
    onEditPreferences: () -> Unit,
    onRestartSetup: () -> Unit
) {
    val tabsNav = rememberNavController()
    val backStackEntry by tabsNav.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        containerColor = CineBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(containerColor = CineSurface, tonalElevation = 0.dp) {
                MainTab.entries.forEach { tab ->
                    val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (!selected) Campaign.record(when (tab) {
                                MainTab.HOME -> CampaignAction.HOME
                                MainTab.EXPLORE -> CampaignAction.EXPLORE
                                MainTab.SEARCH -> CampaignAction.SEARCH_TAB
                                MainTab.WATCHLIST -> CampaignAction.LIST
                                MainTab.PROFILE -> CampaignAction.PROFILE
                            })
                            tabsNav.navigate(tab.route) {
                                popUpTo(tabsNav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            val zoom by animateFloatAsState(if (selected) 1.1f else 1f, label = "Selected tab")
                            Icon(tab.icon, contentDescription = null, modifier = Modifier.scale(zoom))
                        },
                        label = { Text(tab.label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CineAccent,
                            selectedTextColor = CineAccent,
                            indicatorColor = CineAccent.copy(.15f),
                            unselectedIconColor = CineTextSecondary,
                            unselectedTextColor = CineTextSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = tabsNav,
            startDestination = MainTab.HOME.route,
            modifier = Modifier.padding(innerPadding).background(CineBackdrop),
            enterTransition = { fadeIn(tween(215)) + slideInVertically(tween(230)) { it / 32 } },
            exitTransition = { fadeOut(tween(125)) }
        ) {
            composable(MainTab.HOME.route) { HomeFeedScreen(onOpenTitle = onOpenTitle) }
            composable(MainTab.EXPLORE.route) { ExploreScreen(onOpenTitle = onOpenTitle) }
            composable(MainTab.SEARCH.route) { SearchScreen(onOpenTitle = onOpenTitle) }
            composable(MainTab.WATCHLIST.route) { WatchlistScreen(onOpenTitle = onOpenTitle) }
            composable(MainTab.PROFILE.route) {
                ProfileScreen(
                    onOpenTasteProfile = onOpenTasteProfile,
                    onEditPreferences = onEditPreferences,
                    onRestartSetup = onRestartSetup
                )
            }
        }
    }
}
