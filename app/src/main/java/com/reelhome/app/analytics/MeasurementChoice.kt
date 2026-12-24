package com.reelhome.app.analytics

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import com.reelhome.app.BuildConfig

@Composable
internal fun MeasurementChoice() {
    if (!Campaign.available) return
    val choice by Campaign.choice.collectAsState()
    var visible by remember { mutableStateOf(false) }
    val browser = LocalUriHandler.current
    TextButton(onClick = { visible = true }) {
        Text("Meta ad measurement · " + if (choice == true) "On" else "Off (optional)",
            color = Color(0xFFFFAB9F))
    }
    if (visible) AlertDialog(
        onDismissRequest = { visible = false },
        title = { Text("Help measure our ads?") },
        text = {
            androidx.compose.foundation.layout.Column {
                Text("Allow ReelHome to share installs, app actions (including setting ReelHome as Home), advertising ID and device information with Meta to measure and improve Facebook and Instagram campaigns. We omit titles, searches and your installed app list from event details. This is optional. Change it anytime in Profile > Privacy.")
                TextButton(onClick = { runCatching { browser.openUri(BuildConfig.PRIVACY_POLICY_URL) } }) {
                    Text("Privacy policy")
                }
            }
        },
        confirmButton = { TextButton(onClick = { Campaign.choose(true); visible = false }) { Text("Allow") } },
        dismissButton = { TextButton(onClick = { Campaign.choose(false); visible = false }) { Text("Keep off") } }
    )
}
