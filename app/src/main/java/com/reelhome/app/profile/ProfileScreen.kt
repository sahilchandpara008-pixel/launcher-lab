package com.reelhome.app.profile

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
import com.reelhome.app.monetization.PremiumOffer
import com.reelhome.app.monetization.PremiumRepository
import com.reelhome.app.notifications.NotificationScheduler
import com.reelhome.app.sync.SyncRepository
import com.reelhome.app.sync.SyncState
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
    val sync: SyncRepository,
    val premium: PremiumRepository,
    val ads: AdsManager
) : ViewModel() {
    val settings: StateFlow<AppSettings> = preferences.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())
    val profile: StateFlow<TasteProfile> = preferences.tasteProfile.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasteProfile())

    init {
        premium.refresh()
    }

    fun setNotifications(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setNotificationsEnabled(enabled)
            if (enabled) notifications.schedule() else notifications.cancel()
        }
    }

    fun syncNow() {
        viewModelScope.launch { sync.syncNow() }
    }

    fun clearHistory(onDone: () -> Unit) {
        viewModelScope.launch {
            library.clearEverything()
            onDone()
        }
    }

    /** Deletes the cloud account (if any) and every bit of personal data on the phone. */
    fun deleteEverything(onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val serverOk = sync.deleteAccount()
            library.clearEverything()
            preferences.clearPersonalData()
            notifications.cancel()
            onDone(serverOk)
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
    val syncState by viewModel.sync.state.collectAsStateWithLifecycle()
    val offer by viewModel.premium.offer.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()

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
        Text("Profile", style = MaterialTheme.typography.headlineMedium, color = CineTextPrimary)
        Text(
            if (settings.isPremium) "Premium · ad-free" else "Guest",
            style = MaterialTheme.typography.bodyMedium,
            color = CineTextSecondary
        )

        // Taste
        Card {
            Text("Your taste", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
            Text(
                if (profile.isEmpty) "No preferences yet."
                else profile.genreIds.take(4).joinToString { Genres.name(it) }.ifBlank { "Answers saved" },
                style = MaterialTheme.typography.bodyMedium,
                color = CineTextSecondary
            )
            Spacer(Modifier.height(10.dp))
            CineSecondaryButton("View taste profile", onOpenTasteProfile)
            Spacer(Modifier.height(8.dp))
            CineSecondaryButton("Edit preferences", onEditPreferences)
        }

        // Premium and ads
        Card {
            Text("Ads and Premium", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
            when {
                settings.isPremium -> Text("Thanks for going Premium. No ads anywhere.", color = CineTextSecondary)
                settings.adFreeUntil > now -> Text(
                    "Ad-free until ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(settings.adFreeUntil))}.",
                    color = CineTextSecondary
                )
                else -> Text("ReelHome is free with a few ads between rows. Your home screen never shows ads.", color = CineTextSecondary)
            }
            if (!settings.isPremium) {
                Spacer(Modifier.height(10.dp))
                when (val o = offer) {
                    is PremiumOffer.Available -> CinePrimaryButton("Go Premium · ${o.price}/${o.period}", onClick = {
                        context.findActivity()?.let { viewModel.premium.purchase(it) }
                    })
                    is PremiumOffer.Unavailable -> Text(o.reason, style = MaterialTheme.typography.labelMedium, color = CineTextSecondary)
                    PremiumOffer.Loading -> Unit
                }
                Spacer(Modifier.height(8.dp))
                CineSecondaryButton("Watch an ad for 2 ad-free hours", onClick = {
                    val activity = context.findActivity() ?: return@CineSecondaryButton
                    viewModel.ads.showRewardedForAdFreeTime(activity) { earned ->
                        Toast.makeText(
                            context,
                            if (earned) "Enjoy 2 ad-free hours" else "No ad is available right now. Try again later.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                })
            }
            if (viewModel.ads.privacyOptionsRequired) {
                Spacer(Modifier.height(8.dp))
                LinkText("Ad privacy choices") { context.findActivity()?.let { viewModel.ads.showPrivacyOptions(it) } }
            }
        }

        // Notifications
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Notifications", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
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

        // Account and sync
        Card {
            Text("Account and sync", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
            Text(
                when (val s = syncState) {
                    SyncState.NotConfigured -> "Everything is stored on this phone only."
                    SyncState.SignedOut -> "Guest mode. Sync your profile and watchlist to a private guest account."
                    SyncState.Working -> "Syncing..."
                    is SyncState.Synced -> "Last synced ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(s.at))}."
                    is SyncState.Failed -> "Sync failed: ${s.message}"
                },
                color = CineTextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
            if (viewModel.sync.isConfigured) {
                Spacer(Modifier.height(10.dp))
                CineSecondaryButton("Sync now", viewModel::syncNow)
            }
            Text(
                "Your list of installed apps and home-screen layout never leave this phone.",
                style = MaterialTheme.typography.labelMedium,
                color = CineTextSecondary,
                modifier = Modifier.padding(top = 10.dp)
            )
        }

        // Privacy
        Card {
            Text("Privacy", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
            LinkText("Privacy policy") { context.openUrl(BuildConfig.PRIVACY_POLICY_URL) }
            LinkText("Clear watch history and searches") {
                viewModel.clearHistory { Toast.makeText(context, "History cleared", Toast.LENGTH_SHORT).show() }
            }
            LinkText("Delete my account and data") { confirmDelete = true }
        }

        Card {
            Text("About", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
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
            title = { Text("Delete everything?") },
            text = {
                Text("This deletes your taste profile, watchlist, history and any synced guest account. It can't be undone. Purchases are not affected.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.deleteEverything { serverOk ->
                        Toast.makeText(
                            context,
                            if (serverOk) "Your data was deleted" else "Deleted on this phone. The server copy couldn't be reached; try again later.",
                            Toast.LENGTH_LONG
                        ).show()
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
        Text("Home screen", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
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
            .clip(RoundedCornerShape(16.dp))
            .background(CineCard)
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
            .padding(vertical = 10.dp)
    )
}
