package com.reelhome.app.launcher.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.widget.Toast
import com.reelhome.app.MainActivity
import com.reelhome.app.launcher.HomeRole

/** Starts [intent]; returns false (and optionally says so) when nothing can handle it. */
internal fun Context.startSafely(intent: Intent, quiet: Boolean = false): Boolean = try {
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (e: ActivityNotFoundException) {
    if (!quiet) Toast.makeText(this, "No app found for that", Toast.LENGTH_SHORT).show()
    false
} catch (e: SecurityException) {
    if (!quiet) Toast.makeText(this, "That isn't allowed on this device", Toast.LENGTH_SHORT).show()
    false
}

/** Opens the movie-discovery side of ReelHome. */
internal fun Context.openDiscovery() {
    startSafely(Intent(this, MainActivity::class.java))
}

internal fun Context.openClock() {
    startSafely(Intent(AlarmClock.ACTION_SHOW_ALARMS))
}

internal fun Context.openCalendar() {
    val todayUri = CalendarContract.CONTENT_URI.buildUpon()
        .appendPath("time")
        .appendPath(System.currentTimeMillis().toString())
        .build()
    val opened = startSafely(Intent(Intent.ACTION_VIEW, todayUri), quiet = true)
    if (!opened) {
        startSafely(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR))
    }
}

internal fun Context.openWallpaperPicker() {
    startSafely(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Choose wallpaper"))
}

internal fun Context.openHomeAppSettings() {
    startSafely(HomeRole.homeSettingsIntent())
}
