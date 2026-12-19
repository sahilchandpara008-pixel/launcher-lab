package com.reelhome.app.launcher.home

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.reelhome.app.launcher.data.AppEntry
import com.reelhome.app.launcher.data.HomeLayout

/**
 * One home page. Tap opens an app. Long-press and release opens the icon menu.
 * Long-press and drag moves the icon; dropping on a taken cell swaps the two.
 */
@Composable
fun HomePageGrid(
    page: Int,
    layout: HomeLayout,
    appsByKey: Map<String, AppEntry>,
    actions: HomeActions,
    onBlankLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cells = layout.cellsPerPage
    val cellBounds = remember(page, layout.columns, layout.rows) { mutableStateMapOf<Int, Rect>() }
    var draggingSlot by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var menuSlot by remember { mutableStateOf<Int?>(null) }
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp)
    ) {
        for (row in 0 until layout.rows) {
            val rowSlots = (0 until layout.columns).map { page * cells + row * layout.columns + it }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .zIndex(if (draggingSlot in rowSlots) 1f else 0f)
            ) {
                for (slot in rowSlots) {
                    val app = layout.slots[slot]?.let(appsByKey::get)
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .onGloballyPositioned { cellBounds[slot] = it.boundsInRoot() }
                            .zIndex(if (draggingSlot == slot) 1f else 0f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (app == null) {
                            Box(Modifier.fillMaxSize().pointerInput(Unit) {
                                detectTapGestures(onLongPress = { onBlankLongPress() })
                            })
                        } else {
                            val iconSize = (maxHeight - 26.dp).coerceIn(36.dp, 56.dp)
                            val isDragging = draggingSlot == slot
                            Box {
                                AppIcon(
                                    app = app,
                                    iconSize = iconSize,
                                    modifier = Modifier
                                        .graphicsLayer {
                                            if (isDragging) {
                                                translationX = dragOffset.x
                                                translationY = dragOffset.y
                                                scaleX = 1.12f
                                                scaleY = 1.12f
                                            }
                                        }
                                        .alpha(if (isDragging) 0.9f else 1f)
                                        .pointerInput(slot, app.key) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val longPress = awaitLongPressOrCancellation(down.id)
                                                if (longPress == null) {
                                                    // Released before the long-press timeout: a tap,
                                                    // unless the pager took the gesture as a swipe.
                                                    val up = currentEvent.changes.firstOrNull { it.id == down.id }
                                                    if (up != null && up.changedToUp()) {
                                                        up.consume()
                                                        actions.launch(app)
                                                    }
                                                } else {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    draggingSlot = slot
                                                    dragOffset = Offset.Zero
                                                    var moved = false
                                                    val moveThreshold = viewConfiguration.touchSlop * 2
                                                    drag(longPress.id) { change ->
                                                        dragOffset += change.positionChange()
                                                        if (dragOffset.getDistance() > moveThreshold) moved = true
                                                        change.consume()
                                                    }
                                                    if (!moved) {
                                                        menuSlot = slot
                                                    } else {
                                                        val start = cellBounds[slot]?.center ?: Offset.Zero
                                                        val dropPoint = start + dragOffset
                                                        val target = cellBounds.entries
                                                            .firstOrNull { it.value.contains(dropPoint) }
                                                            ?.key
                                                        if (target != null && target != slot) {
                                                            actions.moveOnHome(slot, target)
                                                        }
                                                    }
                                                    draggingSlot = null
                                                    dragOffset = Offset.Zero
                                                }
                                            }
                                        }
                                )
                                AppLongPressMenu(
                                    expanded = menuSlot == slot,
                                    app = app,
                                    place = IconPlace.Home(slot),
                                    layout = layout,
                                    actions = actions,
                                    onDismiss = { menuSlot = null }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
