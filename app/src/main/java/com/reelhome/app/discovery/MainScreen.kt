package com.reelhome.app.discovery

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
            NavigationBar(containerColor = CineSurface) {
                MainTab.entries.forEach { tab ->
                    val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            tabsNav.navigate(tab.route) {
                                popUpTo(tabsNav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = CineAccent,
                            indicatorColor = CineAccent,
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
            modifier = Modifier.padding(innerPadding)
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
