package com.reelhome.app.launcher.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import com.reelhome.app.designsystem.theme.*
import com.reelhome.app.designsystem.components.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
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

    val grid = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val anchors = remember(sections) {
        var start = 0
        sections.map { (label, entries) ->
            (label to start).also { start += entries.size + 1 }
        }
    }
    LaunchedEffect(trimmed) { grid.scrollToItem(0) }

    val launchAndClose: (AppEntry) -> Unit = { app ->
        actions.launch(app)
        onClose()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = CineBackground.copy(.98f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding().imePadding()
        ) {
            Column(Modifier.fillMaxWidth().pointerInput(onClose) {
                var distance = 0f
                detectVerticalDragGestures(
                    onDragStart = { distance = 0f },
                    onVerticalDrag = { _, dy -> distance += dy },
                    onDragEnd = { if (distance > 36.dp.toPx()) onClose() }
                )
            }) {
                IconButton(onClick = onClose, modifier = Modifier.align(Alignment.CenterHorizontally).height(29.dp)) {
                    Box(Modifier.width(40.dp).height(4.dp).background(Color.White.copy(.45f), CircleShape))
                }
                Row(Modifier.padding(start = 18.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Apps", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                    Spacer(Modifier.width(10.dp))
                    Capsule("${apps.size}")
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search ${apps.size} apps") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { filtered.firstOrNull()?.let(launchAndClose) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CineAccent,
                    unfocusedBorderColor = CineOutline,
                    focusedContainerColor = CineCard,
                    unfocusedContainerColor = CineCard,
                    cursorColor = CineAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            Row(Modifier.fillMaxWidth().weight(1f)) {
                LazyVerticalGrid(
                    state = grid,
                    columns = GridCells.Fixed(4),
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
                                    color = CineAccentSecondary,
                                    modifier = Modifier.padding(start = 12.dp, top = 14.dp, bottom = 6.dp)
                                )
                            }
                        }
                        items(sectionApps, key = { it.key }) { app ->
                            DrawerItem(app, layout, actions, onLaunch = launchAndClose)
                        }
                    }
                }
                if (trimmed.isEmpty() && anchors.isNotEmpty()) {
                    fun jump(y: Float, height: Int) {
                        val index = (y / height.coerceAtLeast(1) * anchors.size).toInt().coerceIn(anchors.indices)
                        scope.launch { grid.scrollToItem(anchors[index].second) }
                    }
                    Column(Modifier.width(32.dp).fillMaxHeight().padding(vertical = 10.dp)
                        .pointerInput(anchors) { detectTapGestures { jump(it.y, size.height) } }
                        .pointerInput(anchors) {
                            detectVerticalDragGestures { change, _ ->
                                change.consume()
                                jump(change.position.y, size.height)
                            }
                        }, horizontalAlignment = Alignment.CenterHorizontally) {
                        anchors.forEach { (letter, _) ->
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text(letter, color = CineTextSecondary, fontSize = 10.sp, lineHeight = 11.sp)
                            }
                        }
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
        AppIcon(app = app, iconSize = 45.dp)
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

