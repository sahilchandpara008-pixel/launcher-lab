package com.reelhome.app.discovery

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.reelhome.app.launcher.HomeRole
import com.reelhome.app.launcher.rememberHomeRoleRequest
import com.reelhome.app.designsystem.components.CinePrimaryButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.reelhome.app.designsystem.components.CineEmptyState
import com.reelhome.app.designsystem.components.CineSecondaryButton
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineBackground
import com.reelhome.app.designsystem.theme.CineSurface
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary
import java.time.LocalTime

private enum class MainTab(val route: String, val label: String, val icon: ImageVector) {
    HOME("tab_home", "Home", Icons.Rounded.Home),
    EXPLORE("tab_explore", "Explore", Icons.Rounded.Explore),
    SEARCH("tab_search", "Search", Icons.Rounded.Search),
    WATCHLIST("tab_watchlist", "Watchlist", Icons.Rounded.Bookmark),
    PROFILE("tab_profile", "Profile", Icons.Rounded.Person)
}

@Composable
fun MainScreen(onRestartSetup: () -> Unit) {
    val tabsNav = rememberNavController()
    val backStackEntry by tabsNav.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        containerColor = CineBackground,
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
            composable(MainTab.HOME.route) {
                CineEmptyState(
                    title = greeting(),
                    message = "Trending, Popular in India and picks for you arrive with movie data in Phase 4."
                )
            }
            composable(MainTab.EXPLORE.route) {
                CineEmptyState(
                    title = "Explore",
                    message = "Browse by genre, language and platform. Coming in Phase 4."
                )
            }
            composable(MainTab.SEARCH.route) {
                CineEmptyState(
                    title = "Search",
                    message = "Search movies, series and actors. Coming in Phase 5."
                )
            }
            composable(MainTab.WATCHLIST.route) {
                CineEmptyState(
                    title = "Your watchlist is empty",
                    message = "Titles you save will appear here. Saving arrives in Phase 5."
                )
            }
            composable(MainTab.PROFILE.route) {
                ProfileTab(onRestartSetup = onRestartSetup)
            }
        }
    }
}

@Composable
private fun ProfileTab(onRestartSetup: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Text("Profile", style = MaterialTheme.typography.headlineMedium, color = CineTextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            "Guest mode. Sign-in and sync arrive in Phase 7.",
            style = MaterialTheme.typography.bodyMedium,
            color = CineTextSecondary
        )
        Spacer(Modifier.height(28.dp))
        HomeScreenSection()
        Spacer(Modifier.weight(1f))
        CineSecondaryButton(text = "Restart setup", onClick = onRestartSetup)
    }
}

/** Shows whether ReelHome is the home screen; changing it is always the person's choice. */
@Composable
private fun HomeScreenSection() {
    val context = LocalContext.current
    var isHome by remember { mutableStateOf(HomeRole.isDefaultHome(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { isHome = HomeRole.isDefaultHome(context) }
    val requestHome = rememberHomeRoleRequest { isHome = it }

    Text("Home screen", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
    Spacer(Modifier.height(6.dp))
    Text(
        if (isHome) "ReelHome is your home screen." else "ReelHome isn't your home screen. Using it is optional.",
        style = MaterialTheme.typography.bodyMedium,
        color = CineTextSecondary
    )
    Spacer(Modifier.height(12.dp))
    if (isHome) {
        CineSecondaryButton(
            text = "Change home app",
            onClick = { runCatching { context.startActivity(HomeRole.homeSettingsIntent()) } }
        )
    } else {
        CinePrimaryButton(text = "Set as home screen", onClick = requestHome)
    }
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Late-night pick?"
}
