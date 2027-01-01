package com.galaxydevelopers.binaryuniverse.domain

enum class Layer(val title: String) {
    SPACE("Пространство"),
    MATTER("Материя"),
    MASS("Масса"),
    ENERGY("Энергия")
}

data class CellState(
    val space: Boolean = false,
    val matter: Boolean = false,
    val mass: Boolean = false,
    val energy: Boolean = false
) {
    fun has(layer: Layer): Boolean = when (layer) {
        Layer.SPACE -> space
        Layer.MATTER -> matter
        Layer.MASS -> mass
        Layer.ENERGY -> energy
    }

    fun with(layer: Layer, value: Boolean): CellState {
        if (layer == Layer.SPACE && !value) return CellState()
        if (layer != Layer.SPACE && !space) return this
        return when (layer) {
            Layer.SPACE -> copy(space = value)
            Layer.MATTER -> copy(matter = value)
            Layer.MASS -> copy(mass = value)
            Layer.ENERGY -> copy(energy = value)
        }
    }
}

data class HypothesisRule(
    val id: Int,
    val source: Layer,
    val threshold: Int,
    val target: Layer,
    val value: Boolean,
    val enabled: Boolean = true
)

data class SavedPattern(
    val title: String,
    val layer: Layer,
    // Coordinates are relative to the upper-left corner of the pattern.
    val points: List<Pair<Int, Int>>
)

data class UniverseState(
    val cells: List<CellState>,
    val tick: Int = 0,
    val rules: List<HypothesisRule> = emptyList(),
    val selectedLayer: Layer = Layer.SPACE,
    val selectedIndex: Int = SIZE * (SIZE / 2) + SIZE / 2
) {
    companion object {
        const val SIZE = 13
        fun initial(): UniverseState {
            val cells = MutableList(SIZE * SIZE) { CellState() }
            cells[(SIZE / 2) * SIZE + SIZE / 2] = CellState(space = true)
            return UniverseState(cells = cells)
        }
    }
}

object UniverseEngine {
    fun setValue(state: UniverseState, index: Int, layer: Layer, value: Boolean): UniverseState {
        if (index !in state.cells.indices) return state
        val updated = state.cells.toMutableList()
        updated[index] = updated[index].with(layer, value)
        return state.copy(cells = updated)
    }

    fun step(state: UniverseState): UniverseState {
        val before = state.cells
        val after = before.toMutableList()

        // The base SPACE rule reads only the state at the beginning of this tick.
        for (index in before.indices) {
            if (!before[index].space) continue
            for (neighbor in neighbors(index)) {
                if (!before[neighbor].space) {
                    after[neighbor] = after[neighbor].with(Layer.SPACE, true)
                }
            }
        }

        // Every hypothesis also reads the same previous-tick snapshot.
        // Writes are applied in list order, so the last enabled conflicting rule wins.
        for (rule in state.rules) {
            if (!rule.enabled) continue
            for (index in before.indices) {
                if (!before[index].space) continue
                val activeNeighbors = neighbors(index).count { before[it].has(rule.source) }
                if (activeNeighbors >= rule.threshold.coerceIn(1, 4)) {
                    after[index] = after[index].with(rule.target, rule.value)
                }
            }
        }
        return state.copy(cells = after, tick = state.tick + 1)
    }

    fun neighbors(index: Int): List<Int> {
        if (index !in 0 until UniverseState.SIZE * UniverseState.SIZE) return emptyList()
        val x = index % UniverseState.SIZE
        val y = index / UniverseState.SIZE
        val result = ArrayList<Int>(4)
        if (x > 0) result.add(index - 1)
        if (x < UniverseState.SIZE - 1) result.add(index + 1)
        if (y > 0) result.add(index - UniverseState.SIZE)
        if (y < UniverseState.SIZE - 1) result.add(index + UniverseState.SIZE)
        return result
    }

    fun groups(cells: List<CellState>, layer: Layer): List<List<Int>> {
        val visited = BooleanArray(cells.size)
        val result = mutableListOf<List<Int>>()
        for (start in cells.indices) {
            if (visited[start] || !cells[start].has(layer)) continue
            val queue = ArrayDeque<Int>()
            val group = mutableListOf<Int>()
            queue.add(start)
            visited[start] = true
            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                group.add(current)
                for (next in neighbors(current)) {
                    if (!visited[next] && cells[next].has(layer)) {
                        visited[next] = true
                        queue.add(next)
                    }
                }
            }
            result.add(group)
        }
        return result
    }

    fun makePattern(cells: List<CellState>, layer: Layer, group: List<Int>, title: String): SavedPattern {
        if (group.isEmpty()) return SavedPattern(title, layer, emptyList())
        val xs = group.map { it % UniverseState.SIZE }
        val ys = group.map { it / UniverseState.SIZE }
        val minX = xs.minOrNull() ?: 0
        val minY = ys.minOrNull() ?: 0
        val points = group.map { (it % UniverseState.SIZE - minX) to (it / UniverseState.SIZE - minY) }
        return SavedPattern(title, layer, points)
    }

    fun placePattern(state: UniverseState, pattern: SavedPattern): UniverseState {
        if (pattern.points.isEmpty()) return state
        val width = (pattern.points.maxOfOrNull { it.first } ?: 0) + 1
        val height = (pattern.points.maxOfOrNull { it.second } ?: 0) + 1
        val startX = ((UniverseState.SIZE - width) / 2).coerceAtLeast(0)
        val startY = ((UniverseState.SIZE - height) / 2).coerceAtLeast(0)
        val updated = state.cells.toMutableList()
        for ((dx, dy) in pattern.points) {
            val x = startX + dx
            val y = startY + dy
            if (x !in 0 until UniverseState.SIZE || y !in 0 until UniverseState.SIZE) continue
            val index = y * UniverseState.SIZE + x
            updated[index] = updated[index].with(Layer.SPACE, true).with(pattern.layer, true)
        }
        return state.copy(cells = updated, selectedLayer = pattern.layer, selectedIndex = startY * UniverseState.SIZE + startX)
    }
}
