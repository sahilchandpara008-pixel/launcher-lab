package com.reelhome.app.profile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.reelhome.app.designsystem.theme.*
import com.reelhome.app.designsystem.components.*
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.reelhome.app.BuildConfig
import com.reelhome.app.core.findActivity
import com.reelhome.app.core.openUrl
import com.reelhome.app.core.model.Genres
import com.reelhome.app.data.library.LibraryRepository
import com.reelhome.app.data.preferences.AppSettings
import com.reelhome.app.data.preferences.TasteProfile
import com.reelhome.app.data.preferences.UserPreferencesRepository
import com.reelhome.app.designsystem.components.CinePrimaryButton
import com.reelhome.app.designsystem.components.CineSecondaryButton
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineCard
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary
import com.reelhome.app.launcher.HomeRole
import com.reelhome.app.launcher.rememberHomeRoleRequest
import com.reelhome.app.monetization.AdsManager
import com.reelhome.app.notifications.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val preferences: UserPreferencesRepository,
    private val library: LibraryRepository,
    private val notifications: NotificationScheduler,
    val ads: AdsManager
) : ViewModel() {
    val settings: StateFlow<AppSettings> = preferences.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())
    val profile: StateFlow<TasteProfile> = preferences.tasteProfile.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasteProfile())

    fun setNotifications(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setNotificationsEnabled(enabled)
            if (enabled) notifications.schedule() else notifications.cancel()
        }
    }

    fun clearHistory(onDone: () -> Unit) {
        viewModelScope.launch {
            library.clearHistory()
            onDone()
        }
    }

    fun clearDiscoveryData(onDone: () -> Unit) {
        viewModelScope.launch {
            com.reelhome.app.analytics.Campaign.choose(false)
            com.reelhome.app.analytics.Usage.choose(false)
            library.clearEverything()
            preferences.clearPersonalData()
            notifications.cancel()
            onDone()
        }
    }
}

@Composable
fun ProfileScreen(
    onOpenTasteProfile: () -> Unit,
    onEditPreferences: () -> Unit,
    onRestartSetup: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setNotifications(granted)
        if (!granted) Toast.makeText(context, "Notifications stay off. You can allow them in Android settings.", Toast.LENGTH_LONG).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        PageHeading("Profile")
        Text(
            "Your taste profile and watchlist stay on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = CineTextSecondary
        )

        // Taste
        Card {
            ReelMark(50.dp)
            Spacer(Modifier.height(8.dp))
            Text("Your taste", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
            Text(
                if (profile.isEmpty) "No preferences yet."
                else profile.genreIds.take(4).joinToString { Genres.name(it) }.ifBlank { "Answers saved" },
                style = MaterialTheme.typography.bodyMedium,
                color = CineTextSecondary
            )
            Spacer(Modifier.height(10.dp))
            CinePrimaryButton("View taste profile", onOpenTasteProfile)
            Spacer(Modifier.height(8.dp))
            CineSecondaryButton("Edit preferences", onEditPreferences)
        }

        Card {
            SettingHeading(Icons.Rounded.PlayCircle, "Ads")
            val adsAllowed by viewModel.ads.adsAllowed.collectAsStateWithLifecycle()
            androidx.compose.runtime.LaunchedEffect(adsAllowed) {
                if (adsAllowed) viewModel.ads.prepareAds()
            }
            val policy by viewModel.ads.policy.collectAsStateWithLifecycle()
            val privacyRequired by viewModel.ads.privacyOptionsRequired.collectAsStateWithLifecycle()
            Text(
                "ReelHome is free with ads. Your phone’s home screen stays ad-free.",
                style = MaterialTheme.typography.bodyMedium,
                color = CineTextSecondary
            )
            if (settings.adFreeUntil > System.currentTimeMillis()) {
                val expiry = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                    .format(Date(settings.adFreeUntil))
                Text("Ads paused until $expiry", color = CineTextPrimary)
            } else if (adsAllowed && policy.enabled && policy.rewardedEnabled) {
                Spacer(Modifier.height(10.dp))
                val minutes = policy.rewardedAdFreeMs / 60_000
                val duration = if (minutes % 60 == 0L) {
                    if (minutes == 60L) "1 hour" else "${minutes / 60} hours"
                } else "$minutes minutes"
                CineSecondaryButton("Watch an ad to pause ads for $duration", onClick = {
                    val activity = context.findActivity() ?: return@CineSecondaryButton
                    viewModel.ads.showRewardedForAdFreeTime(activity) { earned ->
                        Toast.makeText(context,
                            if (earned) "Ads paused for $duration" else "Ad unavailable or skipped.",
                            Toast.LENGTH_SHORT).show()
                    }
                })
            }
            if (privacyRequired) {
                Spacer(Modifier.height(8.dp))
                LinkText("Ad privacy choices") { context.findActivity()?.let { viewModel.ads.showPrivacyOptions(it) } }
            }
        }

        // Notifications
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SettingHeading(Icons.Rounded.Notifications, "Notifications")
                    Text("At most one alert a day, for the topics you chose.", color = CineTextSecondary,
                        style = MaterialTheme.typography.bodyMedium)
                }
                Switch(
                    checked = settings.notificationsEnabled,
                    onCheckedChange = { wantOn ->
                        val needsPrompt = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        if (wantOn && needsPrompt) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else viewModel.setNotifications(wantOn)
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = CineAccent)
                )
            }
        }

        // Home screen
        HomeScreenCard()

        // Privacy
        Card {
            SettingHeading(Icons.Rounded.Shield, "Privacy")
            val usageOn by com.reelhome.app.analytics.Usage.enabled.collectAsStateWithLifecycle()
            val usageOffered by com.reelhome.app.analytics.Usage.offered.collectAsStateWithLifecycle()
            if (usageOffered || usageOn) {
                Text("Optional usage statistics", color = CineTextPrimary)
                Text("Share action names, event times, random event IDs and app version with ReelHome to improve the app. No titles or search text. This is separate from Meta ads.", color = CineTextSecondary)
                androidx.compose.material3.Switch(checked = usageOn, onCheckedChange = {
                    com.reelhome.app.analytics.Usage.choose(it)
                })
            }
            com.reelhome.app.analytics.MeasurementChoice()
            LinkText("Privacy policy") { context.openUrl(BuildConfig.PRIVACY_POLICY_URL) }
            LinkText("Clear watch history and searches") {
                viewModel.clearHistory { Toast.makeText(context, "History cleared", Toast.LENGTH_SHORT).show() }
            }
            LinkText("Clear discovery data") { confirmDelete = true }
        }

        Card {
            SettingHeading(Icons.Rounded.Info, "About")
            Text(
                "ReelHome ${BuildConfig.VERSION_NAME}\n\nMovie data and images from TMDB. This product uses the TMDB API but is not endorsed or certified by TMDB. Streaming availability from JustWatch.",
                style = MaterialTheme.typography.bodyMedium,
                color = CineTextSecondary
            )
        }

        Spacer(Modifier.height(12.dp))
        CineSecondaryButton("Restart setup", onRestartSetup)
        Spacer(Modifier.height(24.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Clear discovery data?") },
            text = {
                Text("This removes your taste profile, watchlist, reactions, viewing and search history on this phone and turns off alerts. Your home screen layout stays the same.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.clearDiscoveryData {
                        Toast.makeText(context, "Discovery data cleared", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Delete", color = CineAccent) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun HomeScreenCard() {
    val context = LocalContext.current
    var isHome by remember { mutableStateOf(HomeRole.isDefaultHome(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { isHome = HomeRole.isDefaultHome(context) }
    val requestHome = rememberHomeRoleRequest { isHome = it }
    Card {
        SettingHeading(Icons.Rounded.Home, "Home screen")
        Text(
            if (isHome) "ReelHome is your home screen." else "ReelHome isn't your home screen. Using it is optional.",
            style = MaterialTheme.typography.bodyMedium,
            color = CineTextSecondary
        )
        Spacer(Modifier.height(10.dp))
        if (isHome) {
            CineSecondaryButton("Change home app", onClick = { runCatching { context.startActivity(HomeRole.homeSettingsIntent()) } })
        } else {
            CinePrimaryButton("Set as home screen", onClick = requestHome)
        }
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Spacer(Modifier.height(16.dp))
    Column(
        Modifier
            .fillMaxWidth()
            .cinePanel()
            .padding(16.dp)
    ) { content() }
}

@Composable
private fun LinkText(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = CineAccent,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp)
    )
}
