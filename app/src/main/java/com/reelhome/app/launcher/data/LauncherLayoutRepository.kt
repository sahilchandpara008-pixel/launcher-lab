package com.reelhome.app.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.layoutDataStore: DataStore<Preferences> by preferencesDataStore(name = "launcher_layout")

/**
 * Home-screen layout. [slots] maps a global slot index to an app key, where
 * slot = page * (columns * rows) + row * columns + column.
 */
data class HomeLayout(
    val initialized: Boolean = false,
    val columns: Int = 4,
    val rows: Int = 5,
    val pageCount: Int = 2,
    val slots: Map<Int, String> = emptyMap(),
    val dock: List<String> = emptyList(),
    val showMovieWidget: Boolean = true
) {
    val cellsPerPage: Int get() = columns * rows
    fun isOnHome(key: String): Boolean = slots.containsValue(key)
    fun isInDock(key: String): Boolean = key in dock
}

/** Pure layout edits, kept separate so they're easy to test. */
object LayoutOps {
    const val MAX_DOCK = 4
    const val MAX_PAGES = 5
    val COLUMN_CHOICES = listOf(4, 5)
    val ROW_CHOICES = listOf(5, 6)

    private val POPULAR_PACKAGES = listOf(
        "com.whatsapp",
        "com.google.android.youtube",
        "com.instagram.android",
        "com.google.android.gm",
        "com.google.android.apps.maps",
        "com.google.android.apps.photos",
        "com.sec.android.gallery3d",
        "com.android.vending",
        "com.google.android.calendar",
        "com.samsung.android.calendar",
        "com.android.settings",
        "com.spotify.music"
    )

    fun withDefaults(layout: HomeLayout, apps: List<AppEntry>, dockPackages: List<String>): HomeLayout {
        val byPackage = apps.filterNot { it.isWorkProfile }.groupBy { it.packageName }
        val dock = dockPackages.mapNotNull { byPackage[it]?.firstOrNull()?.key }
            .distinct()
            .take(MAX_DOCK)
        val home = POPULAR_PACKAGES.mapNotNull { byPackage[it]?.firstOrNull()?.key }
            .filterNot { it in dock }
            .distinct()
            .take(layout.columns * 2)
        return layout.copy(
            initialized = true,
            dock = dock,
            slots = home.withIndex().associate { (index, key) -> index to key }
        )
    }

    fun firstFreeSlot(layout: HomeLayout): Int? =
        (0 until MAX_PAGES * layout.cellsPerPage).firstOrNull { it !in layout.slots }

    fun addToHome(layout: HomeLayout, key: String): HomeLayout {
        if (layout.isOnHome(key)) return layout
        val slot = firstFreeSlot(layout) ?: return layout
        return layout.copy(
            slots = layout.slots + (slot to key),
            pageCount = maxOf(layout.pageCount, slot / layout.cellsPerPage + 1)
        )
    }

    fun removeFromHome(layout: HomeLayout, slot: Int): HomeLayout =
        layout.copy(slots = layout.slots - slot)

    /** Drops an icon on another cell; if that cell is taken, the two swap. */
    fun move(layout: HomeLayout, from: Int, to: Int): HomeLayout {
        if (from == to) return layout
        val moving = layout.slots[from] ?: return layout
        val target = layout.slots[to]
        val updated = layout.slots.toMutableMap()
        updated.remove(from)
        updated[to] = moving
        if (target != null) updated[from] = target
        return layout.copy(slots = updated)
    }

    fun addToDock(layout: HomeLayout, key: String): HomeLayout {
        if (layout.isInDock(key) || layout.dock.size >= MAX_DOCK) return layout
        return layout.copy(dock = layout.dock + key)
    }

    fun removeFromDock(layout: HomeLayout, key: String): HomeLayout =
        layout.copy(dock = layout.dock - key)

    /** Changing the grid re-packs icons in their current order. */
    fun setGrid(layout: HomeLayout, columns: Int, rows: Int): HomeLayout {
        val cols = columns.coerceIn(COLUMN_CHOICES.first(), COLUMN_CHOICES.last())
        val rws = rows.coerceIn(ROW_CHOICES.first(), ROW_CHOICES.last())
        if (cols == layout.columns && rws == layout.rows) return layout
        val ordered = layout.slots.toSortedMap().values.toList()
        val cells = cols * rws
        val kept = ordered.take(MAX_PAGES * cells)
        val neededPages = if (kept.isEmpty()) 1 else (kept.size - 1) / cells + 1
        return layout.copy(
            columns = cols,
            rows = rws,
            slots = kept.withIndex().associate { (index, key) -> index to key },
            pageCount = maxOf(layout.pageCount, neededPages).coerceAtMost(MAX_PAGES)
        )
    }

    /** A page can only be removed when it is empty. */
    fun minPages(layout: HomeLayout): Int {
        val lastUsed = layout.slots.keys.maxOrNull() ?: return 1
        return lastUsed / layout.cellsPerPage + 1
    }

    fun setPageCount(layout: HomeLayout, count: Int): HomeLayout =
        layout.copy(pageCount = count.coerceIn(minPages(layout), MAX_PAGES))

    fun removePackage(layout: HomeLayout, packageName: String, userSerial: Long): HomeLayout {
        fun matches(key: String) =
            key.substringBefore('/') == packageName && key.substringAfterLast('#') == userSerial.toString()
        return layout.copy(
            slots = layout.slots.filterValues { !matches(it) },
            dock = layout.dock.filterNot(::matches)
        )
    }
}

/** Saves the home layout on the device only. */
@Singleton
class LauncherLayoutRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val layout: Flow<HomeLayout> = context.layoutDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.toLayout() }

    suspend fun update(transform: (HomeLayout) -> HomeLayout) {
        context.layoutDataStore.edit { prefs ->
            prefs.write(transform(prefs.toLayout()))
        }
    }

    private fun Preferences.toLayout(): HomeLayout = HomeLayout(
        initialized = this[INITIALIZED] ?: false,
        columns = (this[COLUMNS] ?: 4).coerceIn(4, 5),
        rows = (this[ROWS] ?: 5).coerceIn(5, 6),
        pageCount = (this[PAGES] ?: 2).coerceIn(1, LayoutOps.MAX_PAGES),
        slots = decodeSlots(this[SLOTS]),
        dock = this[DOCK]?.split(DOCK_SEPARATOR)?.filter { it.isNotBlank() } ?: emptyList(),
        showMovieWidget = this[MOVIE_WIDGET] ?: true
    )

    private fun MutablePreferences.write(layout: HomeLayout) {
        this[INITIALIZED] = layout.initialized
        this[COLUMNS] = layout.columns
        this[ROWS] = layout.rows
        this[PAGES] = layout.pageCount
        this[SLOTS] = layout.slots.entries.joinToString(SLOT_SEPARATOR) { "${it.key}=${it.value}" }
        this[DOCK] = layout.dock.joinToString(DOCK_SEPARATOR)
        this[MOVIE_WIDGET] = layout.showMovieWidget
    }

    private fun decodeSlots(raw: String?): Map<Int, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(SLOT_SEPARATOR).mapNotNull { entry ->
            val split = entry.indexOf('=')
            if (split <= 0) return@mapNotNull null
            val index = entry.substring(0, split).toIntOrNull() ?: return@mapNotNull null
            index to entry.substring(split + 1)
        }.toMap()
    }

    private companion object {
        const val SLOT_SEPARATOR = ";"
        const val DOCK_SEPARATOR = "|"
        val INITIALIZED = booleanPreferencesKey("initialized")
        val COLUMNS = intPreferencesKey("columns")
        val ROWS = intPreferencesKey("rows")
        val PAGES = intPreferencesKey("pages")
        val SLOTS = stringPreferencesKey("slots")
        val DOCK = stringPreferencesKey("dock")
        val MOVIE_WIDGET = booleanPreferencesKey("movie_widget")
    }
}
