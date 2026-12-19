package com.reelhome.app.launcher.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reelhome.app.launcher.data.AppEntry
import com.reelhome.app.launcher.data.HomeLayout
import com.reelhome.app.launcher.data.LauncherAppsRepository
import com.reelhome.app.launcher.data.LauncherLayoutRepository
import com.reelhome.app.launcher.data.LayoutOps
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val apps: List<AppEntry> = emptyList(),
    val appsByKey: Map<String, AppEntry> = emptyMap(),
    val layout: HomeLayout = HomeLayout()
)

sealed interface HomeEvent {
    /** Home pressed while already home: close panels, go to the first page. */
    data object HomePressed : HomeEvent
    data class Message(val text: String) : HomeEvent
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val appsRepository: LauncherAppsRepository,
    private val layoutRepository: LauncherLayoutRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        appsRepository.apps.filterNotNull(),
        layoutRepository.layout
    ) { apps, layout ->
        HomeUiState(
            loading = false,
            apps = apps,
            appsByKey = apps.associateBy { it.key },
            layout = layout
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private val _events = MutableSharedFlow<HomeEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<HomeEvent> = _events.asSharedFlow()

    init {
        // First run: fill the dock and first page with apps the person already uses.
        viewModelScope.launch {
            val apps = appsRepository.apps.filterNotNull().first()
            if (!layoutRepository.layout.first().initialized) {
                val dockPackages = appsRepository.defaultDockPackages()
                layoutRepository.update { LayoutOps.withDefaults(it, apps, dockPackages) }
            }
        }
        // Uninstalled apps disappear from the home screen and dock.
        viewModelScope.launch {
            appsRepository.removedPackages.collect { (packageName, serial) ->
                layoutRepository.update { LayoutOps.removePackage(it, packageName, serial) }
            }
        }
    }

    fun onHomePressed() {
        _events.tryEmit(HomeEvent.HomePressed)
    }

    fun launch(app: AppEntry) {
        if (!appsRepository.launch(app)) message("Couldn't open ${app.label}")
    }

    fun openAppInfo(app: AppEntry) {
        if (!appsRepository.openAppInfo(app)) message("Couldn't open app info")
    }

    fun uninstall(app: AppEntry) {
        if (!appsRepository.uninstall(app)) message("${app.label} can't be uninstalled from here")
    }

    fun addToHome(key: String) {
        viewModelScope.launch {
            val current = layoutRepository.layout.first()
            if (!current.isOnHome(key) && LayoutOps.firstFreeSlot(current) == null) {
                message("Your home pages are full")
            } else {
                layoutRepository.update { LayoutOps.addToHome(it, key) }
                if (!current.isOnHome(key)) message("Added to home screen")
            }
        }
    }

    fun removeFromHome(slot: Int) = edit { LayoutOps.removeFromHome(it, slot) }

    fun moveOnHome(from: Int, to: Int) = edit { LayoutOps.move(it, from, to) }

    fun addToDock(key: String) {
        viewModelScope.launch {
            val current = layoutRepository.layout.first()
            if (!current.isInDock(key) && current.dock.size >= LayoutOps.MAX_DOCK) {
                message("The dock holds ${LayoutOps.MAX_DOCK} apps. Remove one first.")
            } else {
                layoutRepository.update { LayoutOps.addToDock(it, key) }
            }
        }
    }

    fun removeFromDock(key: String) = edit { LayoutOps.removeFromDock(it, key) }

    fun setGrid(columns: Int, rows: Int) = edit { layout ->
        if (layout.slots.size > columns * rows * LayoutOps.MAX_PAGES) {
            message("Remove some shortcuts before choosing a smaller grid.")
            layout
        } else LayoutOps.setGrid(layout, columns, rows)
    }

    fun setPageCount(count: Int) = edit { LayoutOps.setPageCount(it, count) }

    fun setMovieWidget(enabled: Boolean) = edit { it.copy(showMovieWidget = enabled) }

    private fun edit(transform: (HomeLayout) -> HomeLayout) {
        viewModelScope.launch { layoutRepository.update(transform) }
    }

    private fun message(text: String) {
        _events.tryEmit(HomeEvent.Message(text))
    }
}
