package com.example.launcherlab

import android.app.role.RoleManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.OnUserEarnedRewardListener
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import java.util.concurrent.Executors

/**
 * The whole launcher lives in this one screen:
 *  1. a status row with the "Set as home app" button (RoleManager)
 *  2. a sample content feed (invented titles, no real data)
 *  3. a grid of installed apps
 *  4. three AdMob formats:
 *       - banner at the bottom of the screen
 *       - interstitial on every 3rd feed-card tap
 *       - rewarded ad to unlock the "locked" feed cards
 *
 * Ads are only requested from things the user taps inside this screen.
 * Nothing is tied to the Home button itself.
 */
class HomeActivity : AppCompatActivity() {

    private lateinit var roleManager: RoleManager
    private lateinit var statusText: TextView
    private lateinit var setHomeButton: Button
    private lateinit var adView: AdView
    private lateinit var feedAdapter: FeedAdapter

    private val appAdapter = AppAdapter { launchApp(it) }
    private val executor = Executors.newSingleThreadExecutor()

    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var feedTaps = 0
    private val unlocked = mutableSetOf<String>()

    // Launches the system "Set as default home app?" dialog and waits for it to close.
    private val roleRequest =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            refreshRoleState()
        }

    // A home screen has nowhere to go "back" to, so Back is swallowed while we hold the role.
    private val blockBack = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            // Intentionally empty.
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        roleManager = getSystemService(RoleManager::class.java)
        statusText = findViewById(R.id.statusText)
        setHomeButton = findViewById(R.id.setHomeButton)
        adView = findViewById(R.id.adView)

        onBackPressedDispatcher.addCallback(this, blockBack)

        setHomeButton.setOnClickListener { requestHomeRole() }
        findViewById<Button>(R.id.homeSettingsButton).setOnClickListener {
            // Opens the system screen where the default home app is chosen.
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }

        setUpFeed()
        setUpAppGrid()
        setUpAds()
    }

    override fun onResume() {
        super.onResume()
        adView.resume()
        refreshRoleState()
        loadApps() // picks up installs and uninstalls
    }

    override fun onPause() {
        adView.pause()
        super.onPause()
    }

    override fun onDestroy() {
        adView.destroy()
        executor.shutdown()
        super.onDestroy()
    }

    // ---------------------------------------------------------------- home role

    private fun requestHomeRole() {
        if (!roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
            Toast.makeText(this, R.string.role_unavailable, Toast.LENGTH_LONG).show()
            return
        }
        roleRequest.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
    }

    private fun refreshRoleState() {
        val isHome = roleManager.isRoleHeld(RoleManager.ROLE_HOME)
        statusText.setText(if (isHome) R.string.status_is_home else R.string.status_not_home)
        setHomeButton.visibility = if (isHome) View.GONE else View.VISIBLE
        blockBack.isEnabled = isHome
    }

    // --------------------------------------------------------------------- feed

    private fun setUpFeed() {
        val items = listOf(
            FeedItem("Midnight Signal", "Thriller · sample", Color.parseColor("#8E24AA"), false),
            FeedItem("Chai & Chaos", "Comedy · sample", Color.parseColor("#EF6C00"), false),
            FeedItem("The Last Platform", "Drama · sample", Color.parseColor("#1565C0"), false),
            FeedItem("Monsoon Letters", "Romance · sample", Color.parseColor("#2E7D32"), false),
            FeedItem("Orbit 9", "Sci-fi · sample", Color.parseColor("#AD1457"), true),
            FeedItem("Gully Gold", "Sports · sample", Color.parseColor("#00838F"), true)
        )
        feedAdapter = FeedAdapter(
            items = items,
            isUnlocked = { it.title in unlocked },
            onClick = { onFeedTapped(it) }
        )
        findViewById<RecyclerView>(R.id.feedList).apply {
            layoutManager =
                LinearLayoutManager(this@HomeActivity, LinearLayoutManager.HORIZONTAL, false)
            adapter = feedAdapter
        }
    }

    private fun onFeedTapped(item: FeedItem) {
        // Locked card: offer a rewarded ad. The user chooses to watch it.
        if (item.locked && item.title !in unlocked) {
            showRewarded(item)
            return
        }

        // Open card: every 3rd tap shows an interstitial first, if one is ready.
        feedTaps++
        val ad = interstitial
        if (feedTaps % 3 == 0 && ad != null) {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    interstitial = null
                    loadInterstitial()
                    openCard(item)
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    interstitial = null
                    loadInterstitial()
                    openCard(item)
                }
            }
            ad.show(this)
        } else {
            openCard(item)
        }
    }

    private fun openCard(item: FeedItem) {
        Toast.makeText(this, getString(R.string.feed_tapped, item.title), Toast.LENGTH_SHORT)
            .show()
    }

    // ----------------------------------------------------------------- app grid

    private fun setUpAppGrid() {
        findViewById<RecyclerView>(R.id.appGrid).apply {
            layoutManager = GridLayoutManager(this@HomeActivity, 4)
            adapter = appAdapter
        }
    }

    private fun loadApps() {
        executor.execute {
            val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            @Suppress("DEPRECATION")
            val resolved = packageManager.queryIntentActivities(query, 0)
            val apps = resolved
                .filter { it.activityInfo.packageName != packageName } // hide ourselves
                .map {
                    AppEntry(
                        label = it.loadLabel(packageManager).toString(),
                        packageName = it.activityInfo.packageName,
                        activityName = it.activityInfo.name,
                        icon = it.loadIcon(packageManager)
                    )
                }
                .sortedBy { it.label.lowercase() }
            runOnUiThread { appAdapter.submit(apps) }
        }
    }

    private fun launchApp(app: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(app.packageName, app.activityName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, R.string.launch_failed, Toast.LENGTH_SHORT).show()
        }
    }

    // ---------------------------------------------------------------------- ads

    private fun setUpAds() {
        // Mark this phone as a test device when a hash is configured, so real
        // ad units return test ads here. Must be set before any ad is requested.
        val testDevice = getString(R.string.admob_test_device_id)
        if (testDevice.isNotEmpty()) {
            MobileAds.setRequestConfiguration(
                RequestConfiguration.Builder()
                    .setTestDeviceIds(listOf(testDevice))
                    .build()
            )
        }

        MobileAds.initialize(this)
        adView.loadAd(AdRequest.Builder().build())
        loadInterstitial()
        loadRewarded()
    }

    private fun loadInterstitial() {
        InterstitialAd.load(
            this,
            getString(R.string.interstitial_unit),
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitial = null
                    Log.w(TAG, "Interstitial failed to load: ${error.message}")
                }
            }
        )
    }

    private fun loadRewarded() {
        RewardedAd.load(
            this,
            getString(R.string.rewarded_unit),
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewarded = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewarded = null
                    Log.w(TAG, "Rewarded ad failed to load: ${error.message}")
                }
            }
        )
    }

    private fun showRewarded(item: FeedItem) {
        val ad = rewarded
        if (ad == null) {
            Toast.makeText(this, R.string.ad_not_ready, Toast.LENGTH_SHORT).show()
            loadRewarded()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewarded = null
                loadRewarded()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewarded = null
                loadRewarded()
            }
        }
        ad.show(this, OnUserEarnedRewardListener {
            // Called only when the user watched enough of the ad to earn the reward.
            unlocked.add(item.title)
            feedAdapter.notifyDataSetChanged()
            Toast.makeText(this, getString(R.string.unlocked, item.title), Toast.LENGTH_SHORT)
                .show()
        })
    }

    companion object {
        private const val TAG = "LauncherLab"
    }
}
