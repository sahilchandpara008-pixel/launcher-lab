package com.reelhome.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.reelhome.app.core.DeepLinks
import com.reelhome.app.core.model.MediaType
import com.reelhome.app.core.model.Title
import com.reelhome.app.discovery.MainScreen
import com.reelhome.app.launcher.LauncherIntroScreen
import com.reelhome.app.movies.DetailsScreen
import com.reelhome.app.onboarding.OnboardingEntryScreen
import com.reelhome.app.onboarding.OnboardingScreen
import com.reelhome.app.onboarding.OnboardingSteps
import com.reelhome.app.onboarding.TasteProfileScreen
import com.reelhome.app.splash.SplashRoute

@Composable
fun ReelHomeNavHost(
    navController: NavHostController = rememberNavController()
) {
    val appFlow: AppFlowViewModel = hiltViewModel()

    fun replaceWith(route: String, current: String) {
        navController.navigate(route) {
            popUpTo(current) { inclusive = true }
            launchSingleTop = true
        }
    }

    fun goToMainClearingSetup() {
        navController.navigate(Routes.MAIN) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }

    val openTitle: (Title) -> Unit = { title -> navController.navigate(Routes.details(title.type, title.id)) }

    // Notification taps: open the title once the main screen is showing.
    val pending by DeepLinks.pendingTitleKey.collectAsStateWithLifecycle()
    val currentEntry by navController.currentBackStackEntryAsState()
    LaunchedEffect(pending, currentEntry?.destination?.route) {
        val key = pending ?: return@LaunchedEffect
        if (currentEntry?.destination?.route == Routes.MAIN) {
            val type = MediaType.from(key.substringBefore(':'))
            key.substringAfter(':').toLongOrNull()?.let { navController.navigate(Routes.details(type, it)) }
            DeepLinks.pendingTitleKey.value = null
        }
    }

    NavHost(navController = navController, startDestination = Routes.SPLASH) {

        composable(Routes.SPLASH) {
            SplashRoute(onFinished = { destination -> replaceWith(destination, Routes.SPLASH) })
        }

        composable(Routes.LAUNCHER_INTRO) {
            LauncherIntroScreen(
                onContinue = { appFlow.markLauncherIntroSeen { replaceWith(Routes.ONBOARDING, Routes.LAUNCHER_INTRO) } }
            )
        }

        composable(Routes.ONBOARDING) {
            OnboardingEntryScreen(
                onStart = { mode -> navController.navigate(Routes.quiz(mode)) },
                onSkip = { appFlow.completeOnboarding { goToMainClearingSetup() } }
            )
        }

        composable(
            Routes.QUIZ,
            arguments = listOf(
                navArgument("mode") { type = NavType.StringType; defaultValue = OnboardingSteps.MODE_QUICK },
                navArgument("edit") { type = NavType.BoolType; defaultValue = false }
            )
        ) { entry ->
            val editing = entry.arguments?.getBoolean("edit") ?: false
            OnboardingScreen(
                onFinished = {
                    if (editing) navController.popBackStack()
                    else navController.navigate(Routes.tasteProfile(fromQuiz = true))
                },
                onExit = { navController.popBackStack() }
            )
        }

        composable(
            Routes.TASTE_PROFILE,
            arguments = listOf(navArgument("fromQuiz") { type = NavType.BoolType; defaultValue = false })
        ) { entry ->
            val fromQuiz = entry.arguments?.getBoolean("fromQuiz") ?: false
            TasteProfileScreen(
                startLabel = if (fromQuiz) "Start exploring" else "Done",
                onStartExploring = {
                    if (fromQuiz) appFlow.completeOnboarding { goToMainClearingSetup() }
                    else navController.popBackStack()
                },
                onEdit = { navController.navigate(Routes.quiz(OnboardingSteps.MODE_FULL, edit = true)) }
            )
        }

        composable(Routes.MAIN) {
            MainScreen(
                onOpenTitle = openTitle,
                onOpenTasteProfile = { navController.navigate(Routes.tasteProfile(fromQuiz = false)) },
                onEditPreferences = { navController.navigate(Routes.quiz(OnboardingSteps.MODE_FULL, edit = true)) },
                onRestartSetup = { appFlow.resetSetup { replaceWith(Routes.SPLASH, Routes.MAIN) } }
            )
        }

        composable(
            Routes.DETAILS,
            arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("id") { type = NavType.StringType }
            )
        ) {
            DetailsScreen(
                onBack = { navController.popBackStack() },
                onOpenTitle = openTitle
            )
        }
    }
}
