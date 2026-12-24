package com.reelhome.app.launcher

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

/**
 * Everything about becoming the default home app goes through Android's own UI:
 * the RoleManager dialog on Android 10+, or the system Home settings screen on 8-9.
 * Nothing here imitates a system dialog or asks again on its own.
 */
object HomeRole {

    fun isDefaultHome(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun requestIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return homeSettingsIntent()
    }

    /** System screen where the user picks (or switches back) the default home app. */
    fun homeSettingsIntent(): Intent = Intent(Settings.ACTION_HOME_SETTINGS)
}

/**
 * Returns a function that opens Android's home-app chooser. [onResult] receives
 * whether ReelHome is the default home app once the user comes back.
 */
@Composable
fun rememberHomeRoleRequest(onResult: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val latestOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val held = HomeRole.isDefaultHome(context)
        com.reelhome.app.analytics.Campaign.observeHome(held)
        latestOnResult(held)
    }
    return remember(context, launcher) {
        {
            if (HomeRole.isDefaultHome(context)) {
                latestOnResult(true)
            } else {
                com.reelhome.app.analytics.Campaign.observeHome(false)
                runCatching { launcher.launch(HomeRole.requestIntent(context)) }
                    .onFailure { latestOnResult(false) }
            }
        }
    }
}
