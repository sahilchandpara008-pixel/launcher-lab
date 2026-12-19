package com.reelhome.app.launcher.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.text.style.TextOverflow
import com.reelhome.app.designsystem.theme.*
import com.reelhome.app.designsystem.components.*
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineAccentSecondary
import com.reelhome.app.designsystem.theme.CineTextSecondary
import com.reelhome.app.launcher.data.AppEntry
import com.reelhome.app.launcher.data.HomeLayout
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

private val TextShadow = Shadow(color = Color.Black.copy(alpha = 0.6f), offset = Offset(0f, 2f), blurRadius = 8f)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val layout = state.layout
    val context = LocalContext.current

    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { layout.pageCount })

    val actions = remember(viewModel) {
        HomeActions(
            launch = viewModel::launch,
            openAppInfo = viewModel::openAppInfo,
            uninstall = viewModel::uninstall,
            addToHome = viewModel::addToHome,
            removeFromHome = viewModel::removeFromHome,
            moveOnHome = viewModel::moveOnHome,
            addToDock = viewModel::addToDock,
            removeFromDock = viewModel::removeFromDock
        )
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                HomeEvent.HomePressed -> {
                    drawerOpen = false
                    settingsOpen = false
                    pagerState.animateScrollToPage(0)
                }
                is HomeEvent.Message -> Toast.makeText(context, event.text, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Back closes a panel. On the home screen itself, Back does nothing.
    BackHandler(enabled = drawerOpen || settingsOpen) {
        drawerOpen = false
        settingsOpen = false
    }
    BackHandler(enabled = !drawerOpen && !settingsOpen) { }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.12f), Color.Transparent, Color.Black.copy(alpha = 0.21f))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .pointerInput(Unit) {
                    var total = 0f
                    val threshold = 90.dp.toPx()
                    detectVerticalDragGestures(
                        onDragStart = { total = 0f },
                        onVerticalDrag = { _, amount -> total += amount },
                        onDragEnd = { if (total < -threshold) drawerOpen = true }
                    )
                }
        ) {
            if (layout.showMovieWidget) HomeHeader(onOpenSettings = { settingsOpen = true })

            if (layout.showMovieWidget) {
                MovieWidget(
                    onOpen = { context.openDiscovery() },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                HomePageGrid(
                    page = page,
                    layout = layout,
                    appsByKey = state.appsByKey,
                    actions = actions,
                    onBlankLongPress = { settingsOpen = true }
                )
            }

            PageIndicator(count = layout.pageCount, current = pagerState.currentPage)

            Column(Modifier.fillMaxWidth().height(48.dp).combinedClickable(
                onClick = { drawerOpen = true }, onLongClick = { settingsOpen = true },
                onLongClickLabel = "Home screen settings"
            ), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Rounded.KeyboardArrowUp, null, Modifier.size(19.dp), tint = Color.White)
                Text("Swipe up for all apps", style = MaterialTheme.typography.labelMedium.copy(shadow = TextShadow),
                    color = Color.White)
            }
            Dock(
                layout = layout,
                appsByKey = state.appsByKey,
                actions = actions,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }

        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInVertically(tween(295)) { it } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(240)) { it } + fadeOut(tween(210))
        ) {
            AppDrawer(
                apps = state.apps,
                layout = layout,
                actions = actions,
                onClose = { drawerOpen = false }
            )
        }

        AnimatedVisibility(
            visible = settingsOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            HomeSettingsPanel(
                layout = layout,
                onSetGrid = viewModel::setGrid,
                onSetPages = viewModel::setPageCount,
                onSetMovieWidget = viewModel::setMovieWidget,
                onClose = { settingsOpen = false }
            )
        }
    }
}

@Composable
private fun HomeHeader(onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val now by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    val timePattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = now.format(DateTimeFormatter.ofPattern(timePattern)),
                fontSize = 60.sp,
                fontWeight = FontWeight.Light,
                color = Color.White,
                style = MaterialTheme.typography.displaySmall.copy(shadow = TextShadow),
                modifier = Modifier.clickable { context.openClock() }
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { context.openCalendar() }
            ) {
                Icon(
                    Icons.Rounded.CalendarMonth,
                    contentDescription = "Open calendar",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                    style = MaterialTheme.typography.titleMedium.copy(shadow = TextShadow),
                    color = Color.White
                )
            }
        }
        IconButton(onClick = onOpenSettings) {
            Icon(Icons.Rounded.Settings, contentDescription = "Home screen settings", tint = Color.White)
        }
    }
}

@Composable
private fun MovieWidget(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xF22C1C2C), Color(0xF212111D))))
            .border(1.dp, CineOutline, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ReelMark(39.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Movie night", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(
                "Trending, picks for you and your watchlist",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.9f)
            )
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = "Open movies", tint = Color.White)
    }
}

@Composable
private fun PageIndicator(count: Int, current: Int) {
    if (count <= 1) {
        Spacer(Modifier.height(8.dp))
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        repeat(count) { index ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(if (index == current) 16.dp else 5.dp, 5.dp)
                    .clip(CircleShape)
                    .background(if (index == current) CineAccentSecondary else Color.White.copy(alpha = 0.56f))
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Dock(
    layout: HomeLayout,
    appsByKey: Map<String, AppEntry>,
    actions: HomeActions,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        layout.dock.mapNotNull(appsByKey::get).forEach { app ->
            var menuOpen by remember(app.key) { mutableStateOf(false) }
            Box {
                AppIcon(
                    app = app,
                    iconSize = 50.dp,
                    showLabel = false,
                    modifier = Modifier.combinedClickable(
                        onClick = { actions.launch(app) },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuOpen = true
                        }
                    )
                )
                AppLongPressMenu(
                    expanded = menuOpen,
                    app = app,
                    place = IconPlace.Dock,
                    layout = layout,
                    actions = actions,
                    onDismiss = { menuOpen = false }
                )
            }
        }
    }
    if (layout.dock.isEmpty()) {
        Text(
            "Long-press any app and choose Add to dock",
            style = MaterialTheme.typography.labelMedium,
            color = CineTextSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
        )
    }
}
