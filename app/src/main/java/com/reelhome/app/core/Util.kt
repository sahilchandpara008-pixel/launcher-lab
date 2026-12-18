package com.reelhome.app.core

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import com.reelhome.app.core.model.Title
import kotlinx.coroutines.flow.MutableStateFlow

fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

fun Context.openUrl(url: String) {
    try {
        CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(this, Uri.parse(url))
    } catch (e: ActivityNotFoundException) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e2: ActivityNotFoundException) {
            Toast.makeText(this, "No browser found", Toast.LENGTH_SHORT).show()
        }
    }
}

fun Context.shareTitle(title: Title) {
    val link = if (title.isDemo) "" else "\nhttps://www.themoviedb.org/${title.type.path}/${title.id}"
    val text = "Check out ${title.name}${title.year?.let { " ($it)" } ?: ""} on ReelHome.$link"
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, "Share ${title.name}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** A title key handed over by a notification tap, consumed by the nav graph. */
object DeepLinks {
    val pendingTitleKey = MutableStateFlow<String?>(null)
}

fun formatRuntime(minutes: Int?): String? = minutes?.takeIf { it > 0 }?.let {
    if (it >= 60) "${it / 60}h ${it % 60}m" else "${it}m"
}
