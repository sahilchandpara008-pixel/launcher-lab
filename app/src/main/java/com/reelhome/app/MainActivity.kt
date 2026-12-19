package com.reelhome.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.reelhome.app.core.DeepLinks
import com.reelhome.app.designsystem.theme.ReelHomeTheme
import com.reelhome.app.monetization.AdsManager
import com.reelhome.app.navigation.ReelHomeNavHost
import com.reelhome.app.notifications.EXTRA_OPEN_TITLE
import com.reelhome.app.monetization.AdPolicyLoader
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var ads: AdsManager
    @Inject lateinit var adPolicyLoader: AdPolicyLoader

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        // Consent first; the ads SDK only starts once consent allows it.
        // No ad is ever shown at startup.
        ads.gatherConsent(this)
        lifecycleScope.launch { adPolicyLoader.load() }

        setContent {
            ReelHomeTheme {
                ReelHomeNavHost()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent?.getStringExtra(EXTRA_OPEN_TITLE)?.let { DeepLinks.pendingTitleKey.value = it }
    }
}
