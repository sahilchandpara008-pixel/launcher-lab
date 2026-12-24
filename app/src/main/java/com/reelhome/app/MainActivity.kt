package com.reelhome.app

import com.reelhome.app.analytics.Action as CampaignAction
import com.reelhome.app.analytics.Campaign

import android.content.Intent
import android.graphics.Color
import androidx.activity.SystemBarStyle
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.reelhome.app.core.DeepLinks
import com.reelhome.app.designsystem.theme.ReelHomeTheme
import com.reelhome.app.monetization.AdsManager
import com.reelhome.app.navigation.ReelHomeNavHost
import com.reelhome.app.notifications.EXTRA_OPEN_TITLE
import com.reelhome.app.monetization.AdPolicyLoader
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var ads: AdsManager
    @Inject lateinit var adPolicyLoader: AdPolicyLoader

    private var consentRequested = false

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        Campaign.start(application)
        // The app uses a dark palette even when the phone is in light mode.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        if (savedInstanceState == null) handleIntent(intent)


        setContent {
            ReelHomeTheme {
                ReelHomeNavHost(onDiscoveryReady = {
                    if (!consentRequested && !isFinishing && !isDestroyed) {
                        consentRequested = true
                        ads.gatherConsent(this@MainActivity)
                    }
                })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Campaign.observeHome(com.reelhome.app.launcher.HomeRole.isDefaultHome(this))
    }

    override fun onStart() {
        super.onStart()
        adPolicyLoader.load()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent?.getStringExtra(EXTRA_OPEN_TITLE)?.let {
            if (DeepLinks.pendingTitleKey.value != it) Campaign.record(CampaignAction.ALERT)
            DeepLinks.pendingTitleKey.value = it
            intent.removeExtra(EXTRA_OPEN_TITLE)
        }
    }
}
