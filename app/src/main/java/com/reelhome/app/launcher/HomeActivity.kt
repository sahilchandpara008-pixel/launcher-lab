package com.reelhome.app.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.reelhome.app.designsystem.theme.ReelHomeTheme
import com.reelhome.app.launcher.home.HomeScreen
import com.reelhome.app.launcher.home.HomeViewModel
import dagger.hilt.android.AndroidEntryPoint

/**
 * The home-screen activity (CATEGORY_HOME). Android only shows it when the
 * person has chosen ReelHome as their home app. It never shows ads.
 */
@AndroidEntryPoint
class HomeActivity : ComponentActivity() {

    private val viewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            ReelHomeTheme {
                HomeScreen(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val held = HomeRole.isDefaultHome(this)
        com.reelhome.app.analytics.Campaign.observeHome(held)
        if (!held) finish()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Home pressed while already on the home screen.
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomePressed()
        }
    }
}
