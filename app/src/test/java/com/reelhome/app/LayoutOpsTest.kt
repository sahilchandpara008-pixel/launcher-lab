package com.reelhome.app

import com.reelhome.app.launcher.data.HomeLayout
import com.reelhome.app.launcher.data.LayoutOps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LayoutOpsTest {

    @Test
    fun moveSwapsOccupiedCells() {
        val layout = HomeLayout(slots = mapOf(0 to "a", 1 to "b"))
        val moved = LayoutOps.move(layout, 0, 1)
        assertEquals("b", moved.slots[0])
        assertEquals("a", moved.slots[1])
    }

    @Test
    fun addToHomeUsesFirstFreeSlotAndGrowsPages() {
        val full = HomeLayout(pageCount = 1, slots = (0 until 20).associateWith { "k$it" })
        val added = LayoutOps.addToHome(full, "new")
        assertEquals("new", added.slots[20])
        assertEquals(2, added.pageCount)
    }

    @Test
    fun dockIsCapped() {
        var layout = HomeLayout()
        repeat(6) { layout = LayoutOps.addToDock(layout, "k$it") }
        assertEquals(LayoutOps.MAX_DOCK, layout.dock.size)
    }

    @Test
    fun removingPackageCleansHomeAndDock() {
        val layout = HomeLayout(slots = mapOf(0 to "com.x/.Main#0", 1 to "com.y/.Main#0"), dock = listOf("com.x/.Main#0"))
        val cleaned = LayoutOps.removePackage(layout, "com.x", 0)
        assertNull(cleaned.slots[0])
        assertEquals(emptyList<String>(), cleaned.dock)
    }

    @Test
    fun pagesCannotDropBelowUsed() {
        val layout = HomeLayout(pageCount = 3, slots = mapOf(25 to "a"))
        assertEquals(2, LayoutOps.setPageCount(layout, 1).pageCount)
    }
}
