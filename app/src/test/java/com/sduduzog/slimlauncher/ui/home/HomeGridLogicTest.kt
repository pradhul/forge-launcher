package com.sduduzog.slimlauncher.ui.home

import com.google.common.truth.Truth.assertThat
import com.sduduzog.slimlauncher.models.HomeApp
import org.junit.Test

class HomeGridLogicTest {
    private fun app(name: String, index: Int) = HomeApp(name, "pkg.$name", "Act", index, null, 0L)

    private fun names(slots: List<HomeSlot>): List<String> = slots.map {
        when (it) {
            is HomeSlot.App -> it.app.appName
            is HomeSlot.Empty -> "_"
        }
    }

    @Test
    fun bottomRowIsJustMoreSlots() {
        val six = (0 until 6).map { app("a$it", it) }
        assertThat(HomeGridLogic.apps(six)).hasSize(6)
        assertThat(HomeGridLogic.COLUMNS).isEqualTo(4)
        assertThat(HomeGridLogic.canAdd(4)).isTrue()
        assertThat(HomeGridLogic.canAdd(HomeGridLogic.MAX - 1)).isTrue()
        assertThat(HomeGridLogic.canAdd(HomeGridLogic.MAX)).isFalse()
    }

    @Test
    fun cellsCountFromTheBottomRowUp() {
        // cells 0..3 bottom row, 4..7 the row above it
        val six = listOf("a", "b", "c", "d", "e", "f").mapIndexed { i, n -> app(n, i) }
        assertThat(names(HomeGridLogic.visualSlots(six)))
            .containsExactly("e", "f", "_", "_", "a", "b", "c", "d").inOrder()
        assertThat(HomeGridLogic.cellsFromVisual(HomeGridLogic.visualSlots(six)).map { it.appName to it.sortingIndex })
            .containsExactly("a" to 0, "b" to 1, "c" to 2, "d" to 3, "e" to 4, "f" to 5).inOrder()
        assertThat(names(HomeGridLogic.visualSlots(listOf(app("a", 0), app("b", 1)))))
            .containsExactly("a", "b", "_", "_").inOrder()
        assertThat(HomeGridLogic.visualIndexOf(0, rows = 3)).isEqualTo(8)
        assertThat(HomeGridLogic.visualIndexOf(9, rows = 3)).isEqualTo(1)
        for (cell in 0 until 12) {
            assertThat(HomeGridLogic.cellOf(HomeGridLogic.visualIndexOf(cell, 3), 3)).isEqualTo(cell)
        }
    }

    @Test
    fun gapsBetweenIconsAreKept() {
        val apps = listOf(app("a", 1), app("b", 3), app("c", 6))
        assertThat(names(HomeGridLogic.visualSlots(apps)))
            .containsExactly("_", "_", "c", "_", "_", "a", "_", "b").inOrder()
        assertThat(names(HomeGridLogic.visualSlots(apps, rows = 3)))
            .containsExactly("_", "_", "_", "_", "_", "_", "c", "_", "_", "a", "_", "b").inOrder()
    }

    @Test
    fun dropIntoEmptyCellMovesOnlyThatIcon() {
        val apps = listOf(app("a", 0), app("b", 1), app("c", 2), app("d", 3), app("e", 4))
        val visual = HomeGridLogic.visualSlots(apps, rows = 2)
        // a is visual 4 (bottom-left); drop it on visual 3 (top-right, empty)
        val moved = HomeGridLogic.moveToCell(visual, 4, 3)
        assertThat(names(moved)).containsExactly("e", "_", "_", "a", "_", "b", "c", "d").inOrder()
        assertThat(HomeGridLogic.cellsFromVisual(moved).map { it.appName to it.sortingIndex })
            .containsExactly("b" to 1, "c" to 2, "d" to 3, "e" to 4, "a" to 7).inOrder()
        // Re-rendering the saved cells shows the same grid (no repacking).
        assertThat(names(HomeGridLogic.visualSlots(HomeGridLogic.cellsFromVisual(moved), rows = 2)))
            .isEqualTo(names(moved))
        // Empty keys stay unique so stable ids never collide.
        val keys = moved.filterIsInstance<HomeSlot.Empty>().map { it.key }
        assertThat(keys.toSet()).hasSize(keys.size)
    }

    @Test
    fun dropOntoAnotherIconSwapsThem() {
        val apps = listOf(app("a", 0), app("b", 1), app("c", 2), app("d", 3))
        val visual = HomeGridLogic.visualSlots(apps)
        val moved = HomeGridLogic.moveToCell(visual, 0, 3)
        assertThat(names(moved)).containsExactly("d", "b", "c", "a").inOrder()
        assertThat(HomeGridLogic.moveToCell(visual, 1, 1)).isSameInstanceAs(visual)
        val withGap = HomeGridLogic.visualSlots(listOf(app("a", 0)))
        assertThat(HomeGridLogic.moveToCell(withGap, 2, 0)).isSameInstanceAs(withGap)
    }

    @Test
    fun conflictsAndOutOfViewCellsFallToFirstFreeCell() {
        val apps = listOf(app("a", 0), app("b", 0), app("c", 30), app("d", -1))
        val slots = HomeGridLogic.visualSlots(apps, rows = 2)
        assertThat(slots.filterIsInstance<HomeSlot.App>().map { it.app.appName })
            .containsExactly("a", "b", "c", "d")
        val cells = HomeGridLogic.cellsFromVisual(slots).associate { it.appName to it.sortingIndex }
        assertThat(cells.getValue("a")).isEqualTo(0)
        assertThat(cells.values.toSet()).hasSize(4)
        assertThat(cells.values.all { it in 0 until 8 }).isTrue()
    }

    @Test
    fun firstFreeCellFillsBottomRowGapsFirst() {
        assertThat(HomeGridLogic.firstFreeCell(emptyList())).isEqualTo(0)
        assertThat(HomeGridLogic.firstFreeCell(listOf(app("a", 0), app("b", 2)))).isEqualTo(1)
        val full = (0 until HomeGridLogic.MAX).map { app("a$it", it) }
        assertThat(HomeGridLogic.firstFreeCell(full)).isEqualTo(-1)
    }

    @Test
    fun legacyCompactOrderKeepsTheSameLayout() {
        val nine = listOf("a", "b", "c", "d", "e", "f", "g", "h", "i").mapIndexed { i, n -> app(n, i) }
        val cells = HomeGridLogic.legacyToCells(nine)
        assertThat(cells.associate { it.appName to it.sortingIndex }).containsExactly(
            "a", 0, "b", 1, "c", 2, "d", 3,
            "e", 8, "f", 9, "g", 10, "h", 11,
            "i", 4
        )
        // Same picture the pre-v41 grid drew for these nine apps.
        assertThat(names(HomeGridLogic.visualSlots(cells)))
            .containsExactly("e", "f", "g", "h", "i", "_", "_", "_", "a", "b", "c", "d").inOrder()
        val six = nine.take(6)
        assertThat(names(HomeGridLogic.visualSlots(HomeGridLogic.legacyToCells(six))))
            .containsExactly("e", "f", "_", "_", "a", "b", "c", "d").inOrder()
        val three = listOf(app("x", 5), app("y", 9), app("z", 7))
        assertThat(HomeGridLogic.legacyToCells(three).map { it.appName to it.sortingIndex })
            .containsExactly("x" to 0, "z" to 1, "y" to 2).inOrder()
    }

    @Test
    fun bottomRowSitsFlushWithFixedRowHeight() {
        assertThat(HomeGridLogic.bottomAnchorPadding(500, 96)).isEqualTo(20)
        assertThat(HomeGridLogic.bottomAnchorPadding(480, 96)).isEqualTo(0)
        assertThat(HomeGridLogic.bottomAnchorPadding(0, 96)).isEqualTo(0)
        assertThat(HomeGridLogic.handleBottomMargin(48 * 3, 3f)).isEqualTo(144)
        assertThat(HomeGridLogic.handleBottomMargin(24 * 3, 3f)).isEqualTo(0)
        assertThat(HomeGridLogic.handleBottomMargin(0, 3f)).isEqualTo(0)
    }

    @Test
    fun addToEmptyHomeProducesAVisibleBottomRowSlot() {
        assertThat(HomeGridLogic.displaySlots(emptyList())).isEmpty()
        val afterAdd = listOf(app("Chrome", 0))
        val slots = HomeGridLogic.displaySlots(afterAdd)
        assertThat(slots).isNotEmpty()
        assertThat(slots.filterIsInstance<HomeSlot.App>().map { it.app.appName })
            .containsExactly("Chrome")
        val four = (0 until 4).map { app("a$it", it) }
        assertThat(HomeGridLogic.displaySlots(four).filterIsInstance<HomeSlot.App>()).hasSize(4)
        val five = four + app("a4", 4)
        val fiveSlots = HomeGridLogic.displaySlots(five)
        assertThat(fiveSlots.filterIsInstance<HomeSlot.App>()).hasSize(5)
        assertThat(names(fiveSlots).takeLast(4)).containsExactly("a0", "a1", "a2", "a3").inOrder()
    }

    @Test
    fun emptyInstalledCatalogDoesNotMarkHomeStale() {
        val home = listOf(app("Chrome", 0), app("Phone", 1))
        assertThat(HomeGridLogic.stale(home, emptyList())).isEmpty()
        assertThat(HomeGridLogic.displaySlots(home).filterIsInstance<HomeSlot.App>()).hasSize(2)
    }

    @Test
    fun membershipIsExactLauncherOnVisibleGrid() {
        val home = (0 until 3).map { app("a$it", it) }
        assertThat(HomeGridLogic.isOnHome(home, "pkg.a0", "Act", 0L)).isTrue()
        assertThat(HomeGridLogic.isOnHome(home, "pkg.a0", "Other", 0L)).isFalse()
        val staleHome = home + HomeApp("Gone", "pkg.gone", "Old", 3, null, 0L)
        val installed = listOf(
            com.sduduzog.slimlauncher.data.model.App("a0", "pkg.a0", "Act", 0L),
            com.sduduzog.slimlauncher.data.model.App("a1", "pkg.a1", "Act", 0L),
            com.sduduzog.slimlauncher.data.model.App("a2", "pkg.a2", "Act", 0L)
        )
        assertThat(HomeGridLogic.stale(staleHome, installed).map { it.packageName })
            .containsExactly("pkg.gone")
    }

    @Test
    fun extrasBeyondMaxAreNotOnHome() {
        val home = (0 until HomeGridLogic.MAX + 2).map { app("a$it", it) }
        val lastVisible = home[HomeGridLogic.MAX - 1]
        val overflow = home[HomeGridLogic.MAX]
        assertThat(
            HomeGridLogic.isOnHome(home, lastVisible.packageName, lastVisible.activityName, 0L)
        ).isTrue()
        assertThat(
            HomeGridLogic.isOnHome(home, overflow.packageName, overflow.activityName, 0L)
        ).isFalse()
    }

    @Test
    fun viewportRowsFitTheAvailableHeight() {
        assertThat(HomeGridLogic.viewportRows(0, 96)).isEqualTo(0)
        assertThat(HomeGridLogic.viewportRows(480, 96)).isEqualTo(5)
        assertThat(HomeGridLogic.viewportRows(50, 96)).isEqualTo(1)
        assertThat(HomeGridLogic.viewportRows(9600, 96)).isEqualTo(HomeGridLogic.MAX / HomeGridLogic.COLUMNS)
    }

    @Test
    fun fullHeightGridKeepsFirstFourOnTheBottomRow() {
        val six = listOf("a", "b", "c", "d", "e", "f").mapIndexed { i, n -> app(n, i) }
        val slots = HomeGridLogic.visualSlots(six, rows = 5)
        assertThat(slots).hasSize(20)
        assertThat(names(slots).takeLast(4)).containsExactly("a", "b", "c", "d").inOrder()
        assertThat(names(slots).takeLast(8))
            .containsExactly("e", "f", "_", "_", "a", "b", "c", "d").inOrder()
        assertThat(HomeGridLogic.cellsFromVisual(slots).map { it.appName })
            .containsExactly("a", "b", "c", "d", "e", "f").inOrder()
        val two = HomeGridLogic.visualSlots(listOf(app("a", 0), app("b", 1)), rows = 4)
        assertThat(two).hasSize(16)
        assertThat(names(two).takeLast(4)).containsExactly("a", "b", "_", "_").inOrder()
        assertThat(HomeGridLogic.displaySlots(emptyList(), rows = 5)).hasSize(20)
        assertThat(HomeGridLogic.displaySlots(emptyList())).isEmpty()
    }
}
