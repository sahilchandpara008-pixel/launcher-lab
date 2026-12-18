package com.reelhome.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.reelhome.app.MainActivity
import com.reelhome.app.R
import com.reelhome.app.core.model.FeedSection
import com.reelhome.app.core.model.Title
import com.reelhome.app.data.catalog.CatalogRepository
import com.reelhome.app.data.library.LibraryRepository
import com.reelhome.app.data.preferences.UserPreferencesRepository
import com.reelhome.app.recommendations.RecommendationEngine
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

const val EXTRA_OPEN_TITLE = "open_title_key"
private const val CHANNEL_ID = "reelhome_picks"
private const val WORK_NAME = "reelhome_daily_alerts"

/** Schedules at most one alert a day. Only runs when the person turned alerts on. */
@Singleton
class NotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun schedule() {
        val request = PeriodicWorkRequestBuilder<DailyAlertWorker>(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInitialDelay(6, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    fun canPost(): Boolean =
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Picks and new releases", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "New releases, trending titles and picks you asked for"
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    fun post(title: Title, heading: String) {
        if (!canPost()) return
        ensureChannel()
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_OPEN_TITLE, title.key)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(
            context, title.key.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(heading)
            .setContentText(title.name + (title.year?.let { " ($it)" } ?: ""))
            .setStyle(NotificationCompat.BigTextStyle().bigText("${title.name}\n${title.overview.take(160)}"))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(title.key.hashCode(), notification)
        } catch (e: SecurityException) {
            // Permission was revoked after scheduling; skip quietly.
        }
    }
}

/** Picks one title matching the alert topics the person chose and posts it. */
@HiltWorker
class DailyAlertWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val catalog: CatalogRepository,
    private val preferences: UserPreferencesRepository,
    private val library: LibraryRepository,
    private val scheduler: NotificationScheduler
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = preferences.settings.first()
        if (!settings.notificationsEnabled || !scheduler.canPost()) return Result.success()

        val profile = preferences.currentTasteProfile()
        val topics = profile.notificationTopics.ifEmpty { listOf("personalized") }
        val already = preferences.notifiedTitles.first()

        return try {
            val (title, heading) = pick(topics, profile, already) ?: return Result.success()
            scheduler.post(title, heading)
            preferences.markNotified(title.key)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private suspend fun pick(
        topics: List<String>,
        profile: com.reelhome.app.data.preferences.TasteProfile,
        already: Set<String>
    ): Pair<Title, String>? {
        for (topic in topics) {
            val candidate: Pair<Title, String>? = when (topic) {
                "new_releases" -> catalog.section(FeedSection.UPCOMING).firstOrNull { it.key !in already }
                    ?.let { it to "Coming soon" }
                "trending" -> catalog.section(FeedSection.TRENDING_TODAY).firstOrNull { it.key !in already }
                    ?.let { it to "Trending today" }
                "new_episodes" -> library.watchlistNow().firstOrNull { it.type.path == "tv" && it.key !in already }
                    ?.let { it to "From your watchlist" }
                "personalized", "actors" -> {
                    val pool = catalog.section(FeedSection.TRENDING_TODAY) + catalog.section(FeedSection.POPULAR_IN_INDIA)
                    RecommendationEngine.rank(pool, profile, library.signals(), already, limit = 5)
                        .firstOrNull()?.let { it.title to "Picked for you" }
                }
                else -> null
            }
            if (candidate != null) return candidate
        }
        return null
    }
}
