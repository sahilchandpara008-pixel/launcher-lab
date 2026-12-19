package com.reelhome.app.launcher.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.reelhome.app.designsystem.theme.*
import com.reelhome.app.designsystem.components.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineBackground
import com.reelhome.app.designsystem.theme.CineCard
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary
import com.reelhome.app.launcher.data.HomeLayout
import com.reelhome.app.launcher.data.LayoutOps

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeSettingsPanel(
    layout: HomeLayout,
    onSetGrid: (columns: Int, rows: Int) -> Unit,
    onSetPages: (Int) -> Unit,
    onSetMovieWidget: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    Surface(modifier = Modifier.fillMaxSize(), color = CineBackground.copy(alpha = 0.98f)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Home settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CineTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close settings", tint = CineTextSecondary)
                }
            }
            Spacer(Modifier.height(20.dp))

            Row(Modifier.fillMaxWidth().cinePanel().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                ReelMark(46.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("ReelHome", style = MaterialTheme.typography.titleLarge, color = CineTextPrimary)
                    Text("${layout.columns} × ${layout.rows} grid   ·   ${layout.pageCount} pages",
                        style = MaterialTheme.typography.bodyMedium, color = CineTextSecondary)
                }
            }
            Spacer(Modifier.height(20.dp))
            SettingLabel("Grid columns")
            ChoiceRow(LayoutOps.COLUMN_CHOICES, layout.columns) { onSetGrid(it, layout.rows) }
            Spacer(Modifier.height(16.dp))

            SettingLabel("Grid rows")
            ChoiceRow(LayoutOps.ROW_CHOICES, layout.rows) { onSetGrid(layout.columns, it) }
            Spacer(Modifier.height(16.dp))

            SettingLabel("Home pages")
            Row(verticalAlignment = Alignment.CenterVertically) {
                val min = LayoutOps.minPages(layout)
                IconButton(onClick = { onSetPages(layout.pageCount - 1) }, enabled = layout.pageCount > min) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Fewer pages", tint = CineTextPrimary)
                }
                Text(
                    "${layout.pageCount}",
                    style = MaterialTheme.typography.titleLarge,
                    color = CineTextPrimary,
                    modifier = Modifier.width(32.dp)
                )
                IconButton(onClick = { onSetPages(layout.pageCount + 1) }, enabled = layout.pageCount < LayoutOps.MAX_PAGES) {
                    Icon(Icons.Rounded.Add, contentDescription = "More pages", tint = CineTextPrimary)
                }
            }
            Text(
                "A page can be removed once it's empty.",
                style = MaterialTheme.typography.labelMedium,
                color = CineTextSecondary
            )
            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SettingLabel("Movie widget")
                    Text(
                        "Shortcut to movie discovery on your home screen",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CineTextSecondary
                    )
                }
                Switch(
                    checked = layout.showMovieWidget,
                    onCheckedChange = onSetMovieWidget,
                    colors = SwitchDefaults.colors(checkedTrackColor = CineAccent)
                )
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = CineCard)
            LinkRow("Change wallpaper") { context.openWallpaperPicker() }
            LinkRow("Default home app") { context.openHomeAppSettings() }
            LinkRow("Open ReelHome movies") { context.openDiscovery() }
            HorizontalDivider(color = CineCard)

            Spacer(Modifier.height(20.dp))
            Text(
                "Tips: swipe up for all apps. Long-press an icon and drag to move it, or long-press and let go for app info, dock and uninstall. To go back to your old home screen, use Default home app.",
                style = MaterialTheme.typography.bodyMedium,
                color = CineTextSecondary
            )
        }
    }
}

@Composable
private fun SettingLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = CineTextPrimary)
    Spacer(Modifier.height(8.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceRow(choices: List<Int>, selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        choices.forEach { value ->
            FilterChip(
                selected = value == selected,
                onClick = { onSelect(value) },
                label = { Text("$value") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CineAccent,
                    selectedLabelColor = CineBackground,
                    labelColor = CineTextPrimary
                )
            )
        }
    }
}

@Composable
private fun LinkRow(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = CineTextPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp)
    )
}
