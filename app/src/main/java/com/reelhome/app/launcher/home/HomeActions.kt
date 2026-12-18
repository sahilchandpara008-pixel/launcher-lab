package com.reelhome.app.launcher.home

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.reelhome.app.designsystem.theme.CineCard
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.launcher.data.AppEntry
import com.reelhome.app.launcher.data.HomeLayout
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background

/** Everything an icon can ask the launcher to do. */
class HomeActions(
    val launch: (AppEntry) -> Unit,
    val openAppInfo: (AppEntry) -> Unit,
    val uninstall: (AppEntry) -> Unit,
    val addToHome: (String) -> Unit,
    val removeFromHome: (Int) -> Unit,
    val moveOnHome: (Int, Int) -> Unit,
    val addToDock: (String) -> Unit,
    val removeFromDock: (String) -> Unit
)

/** Where a long-pressed icon lives decides which menu items make sense. */
sealed interface IconPlace {
    data class Home(val slot: Int) : IconPlace
    data object Dock : IconPlace
    data object Drawer : IconPlace
}

/** Long-press menu shared by home icons, dock icons and drawer icons. */
@Composable
fun AppLongPressMenu(
    expanded: Boolean,
    app: AppEntry,
    place: IconPlace,
    layout: HomeLayout,
    actions: HomeActions,
    onDismiss: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.background(CineCard)
    ) {
        // Every entry closes the menu first, then acts.
        if (place is IconPlace.Home) {
            MenuEntry("Remove from home") { onDismiss(); actions.removeFromHome(place.slot) }
        } else if (!layout.isOnHome(app.key)) {
            MenuEntry("Add to home screen") { onDismiss(); actions.addToHome(app.key) }
        }

        if (layout.isInDock(app.key)) {
            MenuEntry("Remove from dock") { onDismiss(); actions.removeFromDock(app.key) }
        } else {
            MenuEntry("Add to dock") { onDismiss(); actions.addToDock(app.key) }
        }

        MenuEntry("App info") { onDismiss(); actions.openAppInfo(app) }
        MenuEntry("Uninstall") { onDismiss(); actions.uninstall(app) }
    }
}

@Composable
private fun MenuEntry(label: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label, color = CineTextPrimary) },
        onClick = onClick
    )
}
