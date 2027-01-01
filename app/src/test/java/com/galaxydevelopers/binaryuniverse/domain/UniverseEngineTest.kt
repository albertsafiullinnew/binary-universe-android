package com.galaxydevelopers.binaryuniverse.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UniverseEngineTest {
    @Test
    fun firstTickCreatesOnlyCenterAndFourSideNeighbors() {
        val next = UniverseEngine.step(UniverseState.initial())
        assertEquals(5, next.cells.count { it.space })
        assertFalse(next.cells[0].space)
    }

    @Test
    fun secondTickUsesPreviousSnapshotAndCreatesDiamondOfThirteenCells() {
        val first = UniverseEngine.step(UniverseState.initial())
        val second = UniverseEngine.step(first)
        assertEquals(13, second.cells.count { it.space })
    }

    @Test
    fun turningSpaceOffClearsOtherLayers() {
        var state = UniverseState.initial()
        val center = state.selectedIndex
        state = UniverseEngine.setValue(state, center, Layer.MATTER, true)
        assertTrue(state.cells[center].matter)
        state = UniverseEngine.setValue(state, center, Layer.SPACE, false)
        assertEquals(CellState(), state.cells[center])
    }

    @Test
    fun groupsUseSideAdjacencyOnly() {
        val start = UniverseState.initial()
        var cells = start.cells.toMutableList()
        val c = start.selectedIndex
        cells[c] = cells[c].with(Layer.MATTER, true)
        cells[c + 1] = CellState(space = true, matter = true)
        cells[c + UniverseState.SIZE] = CellState(space = true, matter = true)
        cells[c + UniverseState.SIZE + 1] = CellState(space = true, matter = true)
        assertEquals(1, UniverseEngine.groups(cells, Layer.MATTER).size)
        cells[c + 1] = CellState(space = true)
        cells[c + UniverseState.SIZE] = CellState(space = true)
        assertEquals(2, UniverseEngine.groups(cells, Layer.MATTER).size)
    }
}
