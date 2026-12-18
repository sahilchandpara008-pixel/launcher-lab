package com.cinehome.entertainment.launcher.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.cinehome.entertainment.launcher.discovery.MainScreen
import com.cinehome.entertainment.launcher.launcher.LauncherIntroScreen
import com.cinehome.entertainment.launcher.onboarding.OnboardingEntryScreen
import com.cinehome.entertainment.launcher.splash.SplashRoute

@Composable
fun CineHomeNavHost(
    navController: NavHostController = rememberNavController()
) {
    val appFlow: AppFlowViewModel = hiltViewModel()

    fun replaceWith(route: String, current: String) {
        navController.navigate(route) {
            popUpTo(current) { inclusive = true }
            launchSingleTop = true
        }
    }

    NavHost(navController = navController, startDestination = Routes.SPLASH) {

        composable(Routes.SPLASH) {
            SplashRoute(onFinished = { destination -> replaceWith(destination, Routes.SPLASH) })
        }

        composable(Routes.LAUNCHER_INTRO) {
            LauncherIntroScreen(
                onContinue = {
                    appFlow.markLauncherIntroSeen { replaceWith(Routes.ONBOARDING, Routes.LAUNCHER_INTRO) }
                }
            )
        }

        composable(Routes.ONBOARDING) {
            OnboardingEntryScreen(
                onSkip = {
                    appFlow.completeOnboarding { replaceWith(Routes.MAIN, Routes.ONBOARDING) }
                }
            )
        }

        composable(Routes.MAIN) {
            MainScreen(
                onRestartSetup = {
                    appFlow.resetSetup { replaceWith(Routes.SPLASH, Routes.MAIN) }
                }
            )
        }
    }
}
