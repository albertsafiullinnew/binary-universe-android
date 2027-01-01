package com.galaxydevelopers.binaryuniverse.data

import android.content.Context
import com.galaxydevelopers.binaryuniverse.domain.CellState
import com.galaxydevelopers.binaryuniverse.domain.HypothesisRule
import com.galaxydevelopers.binaryuniverse.domain.Layer
import com.galaxydevelopers.binaryuniverse.domain.SavedPattern
import com.galaxydevelopers.binaryuniverse.domain.UniverseState

object UniverseStore {
    private const val PREFS = "binary_universe_local"
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): UniverseState {
        val base = UniverseState.initial()
        val saved = prefs(context).getString("cells", null) ?: return base
        val decoded = saved.chunked(4).take(UniverseState.SIZE * UniverseState.SIZE).map { bits ->
            val hasSpace = bits.getOrNull(0) == '1'
            if (!hasSpace) CellState()
            else CellState(
                space = true,
                matter = bits.getOrNull(1) == '1',
                mass = bits.getOrNull(2) == '1',
                energy = bits.getOrNull(3) == '1'
            )
        }.toMutableList()
        while (decoded.size < UniverseState.SIZE * UniverseState.SIZE) decoded.add(CellState())
        val rules = prefs(context).getString("rules", "").orEmpty()
            .split(';').filter { it.isNotBlank() }.mapNotNull { row ->
                val p = row.split(',')
                runCatching {
                    HypothesisRule(
                        id = p[0].toInt(),
                        source = Layer.valueOf(p[1]),
                        threshold = p[2].toInt().coerceIn(1, 4),
                        target = Layer.valueOf(p[3]),
                        value = p[4].toBoolean(),
                        enabled = p[5].toBoolean()
                    )
                }.getOrNull()
            }
        val selectedLayer = runCatching {
            Layer.valueOf(prefs(context).getString("layer", Layer.SPACE.name) ?: Layer.SPACE.name)
        }.getOrDefault(Layer.SPACE)
        return base.copy(
            cells = decoded,
            tick = prefs(context).getInt("tick", 0),
            rules = rules,
            selectedLayer = selectedLayer,
            selectedIndex = prefs(context).getInt("selected_index", base.selectedIndex)
                .coerceIn(0, UniverseState.SIZE * UniverseState.SIZE - 1)
        )
    }

    fun save(context: Context, state: UniverseState) {
        val cells = state.cells.joinToString("") { cell ->
            (if (cell.space) "1" else "0") +
                (if (cell.matter) "1" else "0") +
                (if (cell.mass) "1" else "0") +
                (if (cell.energy) "1" else "0")
        }
        val rules = state.rules.joinToString(";") {
            listOf(it.id.toString(), it.source.name, it.threshold.toString(), it.target.name,
                it.value.toString(), it.enabled.toString()).joinToString(",")
        }
        prefs(context).edit()
            .putString("cells", cells)
            .putString("rules", rules)
            .putInt("tick", state.tick)
            .putString("layer", state.selectedLayer.name)
            .putInt("selected_index", state.selectedIndex)
            .apply()
    }

    fun loadPatterns(context: Context): List<SavedPattern> {
        val raw = prefs(context).getString("patterns", "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split('#').filter { it.isNotBlank() }.mapNotNull { row ->
            val fields = row.split('~')
            runCatching {
                val points = fields[2].split(';').filter { it.isNotBlank() }.map { pair ->
                    val xy = pair.split(':')
                    xy[0].toInt() to xy[1].toInt()
                }
                SavedPattern(fields[0], Layer.valueOf(fields[1]), points)
            }.getOrNull()
        }
    }

    fun savePatterns(context: Context, patterns: List<SavedPattern>) {
        val raw = patterns.joinToString("#") { pattern ->
            val title = pattern.title.replace("#", " ").replace("~", " ")
            val points = pattern.points.joinToString(";") { it.first.toString() + ":" + it.second.toString() }
            title + "~" + pattern.layer.name + "~" + points
        }
        prefs(context).edit().putString("patterns", raw).apply()
    }
}
