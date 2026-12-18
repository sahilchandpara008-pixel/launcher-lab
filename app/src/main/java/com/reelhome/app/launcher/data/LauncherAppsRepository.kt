package com.reelhome.app.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** One launchable activity, in the main profile or a work profile. */
data class AppEntry(
    /** Stable id: "package/Class#userSerial". Used to save positions. */
    val key: String,
    val label: String,
    val packageName: String,
    val component: ComponentName,
    val user: UserHandle,
    val userSerial: Long,
    val icon: ImageBitmap,
    val isWorkProfile: Boolean
)

/**
 * Lists installed apps through the public LauncherApps API and keeps the list
 * up to date as apps are installed, updated or removed. Everything stays on
 * the device: this list is never uploaded.
 */
@Singleton
class LauncherAppsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val changes = MutableStateFlow(0)
    private val _removedPackages = MutableSharedFlow<Pair<String, Long>>(extraBufferCapacity = 16)

    /** Package fully uninstalled (not an update), with the profile's serial number. */
    val removedPackages: SharedFlow<Pair<String, Long>> = _removedPackages.asSharedFlow()

    /** Sorted app list. Null until the first load finishes. */
    val apps: StateFlow<List<AppEntry>?> = changes
        .map { loadApps() }
        .flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.Eagerly, null)

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            if (packageName != null && user != null) {
                _removedPackages.tryEmit(packageName to userManager.getSerialNumberForUser(user))
            }
            refresh()
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) = refresh()

        override fun onPackageChanged(packageName: String?, user: UserHandle?) = refresh()

        override fun onPackagesAvailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) = refresh()

        override fun onPackagesUnavailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) = refresh()
    }

    init {
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
    }

    fun refresh() {
        changes.update { it + 1 }
    }

    private fun loadApps(): List<AppEntry> {
        val iconPx = (56 * context.resources.displayMetrics.density).roundToInt().coerceAtLeast(96)
        val myUser = Process.myUserHandle()
        return userManager.userProfiles.flatMap { user ->
            val serial = userManager.getSerialNumberForUser(user)
            launcherApps.getActivityList(null, user).mapNotNull { info ->
                runCatching {
                    AppEntry(
                        key = "${info.componentName.flattenToString()}#$serial",
                        label = info.label?.toString().orEmpty().ifBlank { info.componentName.packageName },
                        packageName = info.componentName.packageName,
                        component = info.componentName,
                        user = user,
                        userSerial = serial,
                        icon = info.getBadgedIcon(0).toBitmap(iconPx, iconPx).asImageBitmap(),
                        isWorkProfile = user != myUser
                    )
                }.getOrNull()
            }
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    fun launch(app: AppEntry): Boolean = runCatching {
        launcherApps.startMainActivity(app.component, app.user, null, null)
    }.isSuccess

    fun openAppInfo(app: AppEntry): Boolean = runCatching {
        launcherApps.startAppDetailsActivity(app.component, app.user, null, null)
    }.isSuccess

    /** Hands off to Android's own uninstall confirmation. */
    fun uninstall(app: AppEntry): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.isSuccess

    /** Default phone, messages, browser and camera apps, for a first-run dock. */
    fun defaultDockPackages(): List<String> {
        val pm = context.packageManager
        fun resolve(intent: Intent): String? =
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName
                ?.takeUnless { it == "android" } // "android" = no default chosen yet
        return listOfNotNull(
            resolve(Intent(Intent.ACTION_DIAL)),
            resolve(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))),
            resolve(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.example.com"))),
            resolve(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
        ).distinct()
    }
}
