package com.cinehome.entertainment.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.cinehome.entertainment.launcher.designsystem.theme.CineHomeTheme
import com.cinehome.entertainment.launcher.navigation.CineHomeNavHost
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // System splash shows the logo instantly; the animated Compose splash follows.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CineHomeTheme {
                CineHomeNavHost()
            }
        }
    }
}
