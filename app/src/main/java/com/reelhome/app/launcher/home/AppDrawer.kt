package com.reelhome.app.launcher.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineBackground
import com.reelhome.app.designsystem.theme.CineCard
import com.reelhome.app.designsystem.theme.CineTextSecondary
import com.reelhome.app.launcher.data.AppEntry
import com.reelhome.app.launcher.data.HomeLayout

/**
 * All apps, A to Z with letter headers, plus app search. This searches the
 * phone's apps only; movie search lives in the discovery app.
 */
@Composable
fun AppDrawer(
    apps: List<AppEntry>,
    layout: HomeLayout,
    actions: HomeActions,
    onClose: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val trimmed = query.trim()
    val filtered = remember(apps, trimmed) {
        if (trimmed.isEmpty()) apps else apps.filter { it.label.contains(trimmed, ignoreCase = true) }
    }
    val sections = remember(filtered) { filtered.groupBy { sectionLetter(it.label) } }

    val launchAndClose: (AppEntry) -> Unit = { app ->
        actions.launch(app)
        onClose()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = CineBackground.copy(alpha = 0.97f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close app drawer", tint = CineTextSecondary)
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search apps") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { filtered.firstOrNull()?.let(launchAndClose) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CineAccent,
                    unfocusedBorderColor = CineCard,
                    focusedContainerColor = CineCard,
                    unfocusedContainerColor = CineCard,
                    cursorColor = CineAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(layout.columns),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (filtered.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = if (apps.isEmpty()) "Loading apps..." else "No apps match \"$trimmed\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CineTextSecondary,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
                sections.forEach { (letter, sectionApps) ->
                    if (trimmed.isEmpty()) {
                        item(key = "header_$letter", span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.titleMedium,
                                color = CineAccent,
                                modifier = Modifier.padding(start = 12.dp, top = 14.dp, bottom = 6.dp)
                            )
                        }
                    }
                    items(sectionApps, key = { it.key }) { app ->
                        DrawerItem(app, layout, actions, onLaunch = launchAndClose)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerItem(
    app: AppEntry,
    layout: HomeLayout,
    actions: HomeActions,
    onLaunch: (AppEntry) -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .padding(vertical = 8.dp)
            .combinedClickable(
                onClick = { onLaunch(app) },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuOpen = true
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        AppIcon(app = app, iconSize = 50.dp)
        AppLongPressMenu(
            expanded = menuOpen,
            app = app,
            place = IconPlace.Drawer,
            layout = layout,
            actions = actions,
            onDismiss = { menuOpen = false }
        )
    }
}

private fun sectionLetter(label: String): String {
    val first = label.firstOrNull { !it.isWhitespace() } ?: return "#"
    return if (first.isLetter()) first.uppercaseChar().toString() else "#"
}

