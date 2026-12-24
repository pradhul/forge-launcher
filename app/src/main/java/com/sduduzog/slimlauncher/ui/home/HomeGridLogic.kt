package com.sduduzog.slimlauncher.ui.home

import com.sduduzog.slimlauncher.data.model.App
import com.sduduzog.slimlauncher.models.HomeApp

sealed class HomeSlot {
    data class App(val app: HomeApp) : HomeSlot()
    data class Empty(val key: Int) : HomeSlot()
}

/**
 * Home is one 4-column grid. The bottom row is just more slots — there is
 * no separate dock.
 *
 * Since v41 each app's [HomeApp.sortingIndex] is its *cell*: cells are
 * counted from the bottom row upward, left to right within a row, so cells
 * 0..3 are the bottom row, 4..7 the row above it, and so on. Empty cells
 * between icons are kept, so an icon stays exactly where it was dropped.
 */
object HomeGridLogic {
    const val COLUMNS = AppDrawerGrid.PHONE_COLUMNS
    const val MAX = 40
    const val DEFAULT_COUNT = 8
    const val ROW_DP = 96

    /** Navigation-bar insets at or above this are a 3-button bar, not a gesture pill. */
    const val BUTTON_NAV_MIN_DP = 32

    fun viewportRows(heightPx: Int, rowHeightPx: Int, columns: Int = COLUMNS): Int {
        if (heightPx <= 0 || rowHeightPx <= 0) return 0
        return (heightPx / rowHeightPx).coerceAtLeast(1).coerceAtMost(MAX / columns)
    }

    /**
     * Top padding that pushes whole rows down so the bottom row sits flush
     * with the bottom of the grid instead of leaving the remainder under it.
     */
    fun bottomAnchorPadding(contentHeightPx: Int, rowHeightPx: Int, columns: Int = COLUMNS): Int {
        val rows = viewportRows(contentHeightPx, rowHeightPx, columns)
        if (rows <= 0) return 0
        return (contentHeightPx - rows * rowHeightPx).coerceAtLeast(0)
    }

    /**
     * Extra bottom margin for the drawer handle. A gesture pill is thin, so
     * the handle may share its strip (as before); a 3-button bar is tall and
     * would cover the handle and the bottom row, so lift above it.
     */
    fun handleBottomMargin(navInsetPx: Int, density: Float): Int {
        return if (navInsetPx >= BUTTON_NAV_MIN_DP * density) navInsetPx else 0
    }

    fun canAdd(currentCount: Int): Boolean = currentCount < MAX

    fun <T> apps(favourites: List<T>): List<T> = favourites.take(MAX)

    /**
     * True only if this exact launcher is in the visible home grid
     * (including the bottom row). Package-only matches are not enough —
     * leftover dock rows and sibling activities must not count.
     */
    fun isOnHome(
        home: List<HomeApp>,
        packageName: String,
        activityName: String,
        userSerial: Long
    ): Boolean {
        return apps(home).any {
            it.packageName == packageName &&
                it.activityName == activityName &&
                it.userSerial == userSerial
        }
    }

    /**
     * Home rows whose launcher is no longer installed. Never wipes the
     * grid when the installed catalog is empty — that is a load failure,
     * not "every app was uninstalled."
     */
    fun stale(home: List<HomeApp>, installed: List<App>): List<HomeApp> {
        if (home.isEmpty() || installed.isEmpty()) return emptyList()
        val live = installed.map { Triple(it.packageName, it.activityName, it.userSerial) }.toSet()
        return home.filter { Triple(it.packageName, it.activityName, it.userSerial) !in live }
    }

    /** Cells the home RecyclerView should show. Empty home → empty list. */
    fun displaySlots(home: List<HomeApp>, rows: Int = 0): List<HomeSlot> =
        visualSlots(apps(home), rows = rows)

    /** Visual (reading-order) index of [cell] in a grid of [rows] rows. */
    fun visualIndexOf(cell: Int, rows: Int, columns: Int = COLUMNS): Int =
        (rows - 1 - cell / columns) * columns + cell % columns

    /** Cell of the visual (reading-order) index [visual] in a grid of [rows] rows. */
    fun cellOf(visual: Int, rows: Int, columns: Int = COLUMNS): Int =
        (rows - 1 - visual / columns) * columns + visual % columns

    /** Rows needed to show every stored cell (at least enough for the app count). */
    fun neededRows(apps: List<HomeApp>, columns: Int = COLUMNS): Int {
        if (apps.isEmpty()) return 0
        val maxRows = MAX / columns
        val byCell = apps.maxOf { if (it.sortingIndex in 0 until MAX) it.sortingIndex / columns + 1 else 0 }
        val byCount = (apps.size + columns - 1) / columns
        return maxOf(byCell, byCount, 1).coerceAtMost(maxRows)
    }

    /**
     * Cell → app for a grid of [rows] rows. Apps whose stored cell is free and
     * inside the grid keep it. Duplicates, negative cells and cells above the
     * viewport move to the first free cell from the bottom, so nothing vanishes
     * while there is room.
     */
    fun placements(apps: List<HomeApp>, rows: Int, columns: Int = COLUMNS): Map<Int, HomeApp> {
        val cells = (rows * columns).coerceAtMost(MAX)
        if (cells <= 0) return emptyMap()
        val placed = LinkedHashMap<Int, HomeApp>()
        val deferred = mutableListOf<HomeApp>()
        for (app in apps.sortedBy { it.sortingIndex }) {
            val cell = app.sortingIndex
            if (cell in 0 until cells && cell !in placed) placed[cell] = app else deferred += app
        }
        var next = 0
        for (app in deferred) {
            while (next < cells && next in placed) next++
            if (next >= cells) break
            placed[next] = app
        }
        return placed
    }

    /**
     * Cells for a bottom-anchored 4-column grid in reading order. When [rows]
     * is 0 the grid is just tall enough for the stored cells.
     */
    fun visualSlots(apps: List<HomeApp>, columns: Int = COLUMNS, rows: Int = 0): List<HomeSlot> {
        val list = apps.take(MAX)
        val r = if (rows > 0) rows.coerceAtMost(MAX / columns) else neededRows(list, columns)
        if (r <= 0) return emptyList()
        val placed = placements(list, r, columns)
        val total = r * columns
        return List(total) { visual ->
            val app = placed[cellOf(visual, r, columns)]
            if (app != null) HomeSlot.App(app.copy(sortingIndex = cellOf(visual, r, columns)))
            else HomeSlot.Empty(visual)
        }
    }

    /** Apps with [HomeApp.sortingIndex] set to the cell they occupy in [slots]. */
    fun cellsFromVisual(slots: List<HomeSlot>, columns: Int = COLUMNS): List<HomeApp> {
        if (slots.isEmpty()) return emptyList()
        val rows = (slots.size + columns - 1) / columns
        return slots.mapIndexedNotNull { visual, slot ->
            (slot as? HomeSlot.App)?.app?.copy(sortingIndex = cellOf(visual, rows, columns))
        }.sortedBy { it.sortingIndex }
    }

    /**
     * Drop the icon at visual [from] onto visual [to]: into an empty cell it
     * simply moves there; onto another icon the two swap. Nothing else moves.
     */
    fun moveToCell(slots: List<HomeSlot>, from: Int, to: Int): List<HomeSlot> {
        if (from !in slots.indices || to !in slots.indices || from == to) return slots
        if (slots[from] !is HomeSlot.App) return slots
        val next = slots.toMutableList()
        next[from] = slots[to].let { if (it is HomeSlot.Empty) HomeSlot.Empty(from) else it }
        next[to] = slots[from]
        return next
    }

    /** First free cell from the bottom row upward, or -1 when the grid is full. */
    fun firstFreeCell(apps: List<HomeApp>, max: Int = MAX): Int {
        val used = apps.map { it.sortingIndex }.toSet()
        return (0 until max).firstOrNull { it !in used } ?: -1
    }

    /**
     * Convert pre-v41 data (a compact order where the first [columns] apps are
     * the bottom row and the rest fill rows above it in reading order) into
     * cells, so the existing layout looks the same after the upgrade.
     */
    fun legacyToCells(apps: List<HomeApp>, columns: Int = COLUMNS): List<HomeApp> {
        val ordered = apps.sortedBy { it.sortingIndex }.take(MAX)
        val n = ordered.size
        if (n <= columns) return ordered.mapIndexed { i, app -> app.copy(sortingIndex = i) }
        val above = n - columns
        val aboveRows = (above + columns - 1) / columns
        return ordered.mapIndexed { p, app ->
            if (p < columns) {
                app.copy(sortingIndex = p)
            } else {
                val k = p - columns
                val rowFromBottom = aboveRows - k / columns
                app.copy(sortingIndex = rowFromBottom * columns + k % columns)
            }
        } + apps.sortedBy { it.sortingIndex }.drop(MAX)
    }

    fun withIndices(apps: List<HomeApp>): List<HomeApp> {
        return apps.mapIndexed { index, app -> app.copy(sortingIndex = index) }
    }
}
