package com.galaxydevelopers.binaryuniverse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.galaxydevelopers.binaryuniverse.data.UniverseStore
import com.galaxydevelopers.binaryuniverse.domain.HypothesisRule
import com.galaxydevelopers.binaryuniverse.domain.Layer
import com.galaxydevelopers.binaryuniverse.domain.SavedPattern
import com.galaxydevelopers.binaryuniverse.domain.UniverseEngine
import com.galaxydevelopers.binaryuniverse.domain.UniverseState
import kotlinx.coroutines.delay

private val Background = Color(0xFF090E17)
private val Panel = Color(0xFF131D2A)
private val PanelLight = Color(0xFF1B2939)
private val Muted = Color(0xFF91A4BA)
private val Accent = Color(0xFF7CE8D2)

private fun layerColor(layer: Layer): Color = when (layer) {
    Layer.SPACE -> Color(0xFF49D8C4)
    Layer.MATTER -> Color(0xFFFF826F)
    Layer.MASS -> Color(0xFFB49AFF)
    Layer.ENERGY -> Color(0xFFFFC76D)
}

private enum class AppTab(val title: String, val icon: String) {
    FIELD("Поле", "▦"),
    RULES("Правила", "⌘"),
    FIGURES("Фигуры", "◇"),
    LAB("Лаб", "⌁")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(9, 14, 23)
        window.navigationBarColor = android.graphics.Color.rgb(9, 14, 23)
        setContent {
            val scheme = darkColorScheme(
                primary = Accent,
                onPrimary = Color(0xFF06201C),
                secondary = Color(0xFFB49AFF),
                background = Background,
                surface = Panel,
                surfaceVariant = PanelLight,
                onBackground = Color(0xFFEAF1FA),
                onSurface = Color(0xFFEAF1FA),
                onSurfaceVariant = Muted
            )
            MaterialTheme(colorScheme = scheme) {
                UniverseApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UniverseApp() {
    val context = LocalContext.current
    var world by remember { mutableStateOf(UniverseStore.load(context)) }
    var patterns by remember { mutableStateOf(UniverseStore.loadPatterns(context)) }
    var tab by remember { mutableStateOf(AppTab.FIELD) }
    var running by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    var highlight by remember { mutableStateOf<Set<Int>>(emptySet()) }

    var sourceLayer by remember { mutableStateOf(Layer.SPACE) }
    var targetLayer by remember { mutableStateOf(Layer.MATTER) }
    var threshold by remember { mutableFloatStateOf(1f) }
    var ruleValue by remember { mutableStateOf(true) }

    LaunchedEffect(world) {
        UniverseStore.save(context, world)
    }
    LaunchedEffect(patterns) {
        UniverseStore.savePatterns(context, patterns)
    }
    LaunchedEffect(running, speed) {
        if (running) {
            while (true) {
                delay((700f / speed).toLong().coerceAtLeast(100L))
                world = UniverseEngine.step(world)
            }
        }
    }

    Scaffold(
        containerColor = Background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "BINARY UNIVERSE",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            letterSpacing = 1.5.sp
                        )
                        Text(
                            "ЛАБОРАТОРИЯ МОДЕЛИ",
                            color = Muted,
                            fontSize = 9.sp,
                            letterSpacing = 1.8.sp
                        )
                    }
                },
                actions = {
                    Text(
                        "v0.1",
                        modifier = Modifier.padding(end = 16.dp),
                        color = Accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Background)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                AppTab.values().forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Text(item.icon, fontSize = 18.sp) },
                        label = { Text(item.title, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Accent,
                            selectedTextColor = Accent,
                            indicatorColor = Color(0xFF203A3B),
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Background)
        ) {
            when (tab) {
                AppTab.FIELD -> FieldScreen(
                    world = world,
                    onWorldChange = { world = it },
                    running = running,
                    onRunningChange = { running = it },
                    speed = speed,
                    onSpeedChange = { speed = it },
                    highlight = highlight
                )
                AppTab.RULES -> RulesScreen(
                    world = world,
                    onWorldChange = { world = it },
                    sourceLayer = sourceLayer,
                    onSourceLayer = { sourceLayer = it },
                    targetLayer = targetLayer,
                    onTargetLayer = { targetLayer = it },
                    threshold = threshold,
                    onThreshold = { threshold = it },
                    ruleValue = ruleValue,
                    onRuleValue = { ruleValue = it }
                )
                AppTab.FIGURES -> FiguresScreen(
                    world = world,
                    onWorldChange = { world = it },
                    patterns = patterns,
                    onPatternsChange = { patterns = it },
                    onHighlight = { highlight = it }
                )
                AppTab.LAB -> LabScreen(world = world, patterns = patterns)
            }
        }
    }
}

@Composable
private fun LayerSelector(selected: Layer, onSelected: (Layer) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Layer.values().forEach { layer ->
            val active = selected == layer
            FilterChip(
                selected = active,
                onClick = { onSelected(layer) },
                label = { Text(layer.name, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = layerColor(layer).copy(alpha = 0.19f),
                    selectedLabelColor = layerColor(layer),
                    labelColor = Muted
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = active,
                    borderColor = PanelLight,
                    selectedBorderColor = layerColor(layer).copy(alpha = 0.75f)
                )
            )
        }
    }
}

@Composable
private fun FieldScreen(
    world: UniverseState,
    onWorldChange: (UniverseState) -> Unit,
    running: Boolean,
    onRunningChange: (Boolean) -> Unit,
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    highlight: Set<Int>
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("СОСТОЯНИЕ ПОЛЯ", color = Muted, fontSize = 10.sp, letterSpacing = 1.4.sp)
                Text("Такт " + world.tick, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(world.cells.count { it.space }.toString() + " / 169", color = Accent, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("пространственных ячеек", color = Muted, fontSize = 10.sp)
            }
        }

        LayerSelector(world.selectedLayer) {
            onWorldChange(world.copy(selectedLayer = it))
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .pointerInput(world.cells, world.selectedLayer, highlight) {
                    detectTapGestures { point ->
                        val cellSize = size.width / UniverseState.SIZE.toFloat()
                        val x = (point.x / cellSize).toInt().coerceIn(0, UniverseState.SIZE - 1)
                        val y = (point.y / cellSize).toInt().coerceIn(0, UniverseState.SIZE - 1)
                        val index = y * UniverseState.SIZE + x
                        onWorldChange(world.copy(selectedIndex = index))
                    }
                }
        ) {
            val cellSize = size.width / UniverseState.SIZE.toFloat()
            val inset = cellSize * 0.075f
            val selectedColor = layerColor(world.selectedLayer)
            for (index in world.cells.indices) {
                val x = (index % UniverseState.SIZE) * cellSize
                val y = (index / UniverseState.SIZE) * cellSize
                val cell = world.cells[index]
                val active = cell.has(world.selectedLayer)
                val fill = if (active) selectedColor.copy(alpha = 0.92f) else Color(0xFF172333)
                drawRoundRect(
                    color = fill,
                    topLeft = Offset(x + inset, y + inset),
                    size = Size(cellSize - inset * 2, cellSize - inset * 2),
                    cornerRadius = CornerRadius(cellSize * 0.12f)
                )
                if (cell.space && !active) {
                    drawRoundRect(
                        color = selectedColor.copy(alpha = 0.14f),
                        topLeft = Offset(x + inset, y + inset),
                        size = Size(cellSize - inset * 2, cellSize - inset * 2),
                        cornerRadius = CornerRadius(cellSize * 0.12f)
                    )
                }
                val markerLayers = Layer.values().filter { it != world.selectedLayer && cell.has(it) }
                markerLayers.forEachIndexed { markerIndex, layer ->
                    val markerX = x + cellSize * (0.22f + (markerIndex % 2) * 0.54f)
                    val markerY = y + cellSize * (0.23f + (markerIndex / 2) * 0.52f)
                    drawCircle(
                        color = layerColor(layer),
                        radius = cellSize * 0.065f,
                        center = Offset(markerX, markerY)
                    )
                }
                if (highlight.contains(index)) {
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(x + inset * 0.7f, y + inset * 0.7f),
                        size = Size(cellSize - inset * 1.4f, cellSize - inset * 1.4f),
                        cornerRadius = CornerRadius(cellSize * 0.13f),
                        style = Stroke(width = cellSize * 0.06f)
                    )
                }
                if (index == world.selectedIndex) {
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(x + inset * 0.5f, y + inset * 0.5f),
                        size = Size(cellSize - inset, cellSize - inset),
                        cornerRadius = CornerRadius(cellSize * 0.13f),
                        style = Stroke(width = cellSize * 0.045f)
                    )
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("ИНСПЕКТОР ЯЧЕЙКИ", color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp, modifier = Modifier.weight(1f))
                    Text(
                        "(" + (world.selectedIndex % UniverseState.SIZE) + ", " + (world.selectedIndex / UniverseState.SIZE) + ")",
                        color = Accent,
                        fontSize = 12.sp
                    )
                }
                val cell = world.cells[world.selectedIndex]
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Layer.values().forEach { layer ->
                        val on = cell.has(layer)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(PanelLight, RoundedCornerShape(9.dp))
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(layer.name.take(1), color = layerColor(layer), fontWeight = FontWeight.Bold)
                            Text(if (on) "1" else "0", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Button(
                    onClick = {
                        val current = world.cells[world.selectedIndex].has(world.selectedLayer)
                        onWorldChange(UniverseEngine.setValue(world, world.selectedIndex, world.selectedLayer, !current))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = layerColor(world.selectedLayer).copy(alpha = 0.22f),
                        contentColor = layerColor(world.selectedLayer)
                    )
                ) {
                    val current = world.cells[world.selectedIndex].has(world.selectedLayer)
                    Text(if (current) "Выключить " + world.selectedLayer.name else "Включить " + world.selectedLayer.name)
                }
                Text(
                    "Другие слои доступны только в ячейке, где SPACE = 1. Выключение SPACE очищает всю ячейку.",
                    color = Muted,
                    fontSize = 11.sp
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onWorldChange(UniverseEngine.step(world)) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF06201C))
            ) {
                Text("Следующий такт", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { onRunningChange(!running) },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, Accent.copy(alpha = 0.7f))
            ) {
                Text(if (running) "Пауза" else "▶ Запуск", color = Accent)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Скорость", color = Muted, fontSize = 12.sp)
            Slider(
                value = speed,
                onValueChange = onSpeedChange,
                valueRange = 0.5f..3f,
                steps = 4,
                modifier = Modifier.weight(1f)
            )
            Text(String.format("%.1f×", speed), color = Accent, fontSize = 12.sp)
        }
        OutlinedButton(
            onClick = { onRunningChange(false); onWorldChange(UniverseState.initial()) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Сбросить поле", color = Muted)
        }
        Text(
            "Поле 13×13 — текущий визуальный срез, а не утверждение о конечном размере пространства.",
            color = Muted,
            fontSize = 10.sp
        )
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun RulesScreen(
    world: UniverseState,
    onWorldChange: (UniverseState) -> Unit,
    sourceLayer: Layer,
    onSourceLayer: (Layer) -> Unit,
    targetLayer: Layer,
    onTargetLayer: (Layer) -> Unit,
    threshold: Float,
    onThreshold: (Float) -> Unit,
    ruleValue: Boolean,
    onRuleValue: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle("КОНСТРУКТОР ПРАВИЛ", "Сначала условия читают старое состояние, затем записывается новый такт.")
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("БАЗОВОЕ ПРАВИЛО · SPACE", color = layerColor(Layer.SPACE), fontWeight = FontWeight.Bold)
                Text(
                    "Если SPACE = 1, то в следующем такте SPACE = 1 у четырёх соседей по сторонам: слева, справа, сверху и снизу.",
                    color = Color(0xFFDCE7F4),
                    fontSize = 13.sp
                )
                Text("Это правило создаёт пространство. Оно не является правилом появления материи.", color = Muted, fontSize = 11.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("НОВАЯ ГИПОТЕЗА", color = Accent, fontWeight = FontWeight.Bold)
                Text("Источник: активный слой у соседей", color = Muted, fontSize = 11.sp)
                LayerSelector(sourceLayer, onSourceLayer)
                Text("Порог соседей: " + threshold.toInt().coerceIn(1, 4) + " из 4", color = Color.White, fontSize = 13.sp)
                Slider(
                    value = threshold,
                    onValueChange = onThreshold,
                    valueRange = 1f..4f,
                    steps = 2
                )
                Divider(color = PanelLight)
                Text("Что изменить в текущей ячейке", color = Muted, fontSize = 11.sp)
                LayerSelector(targetLayer, onTargetLayer)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Установить значение", color = Color.White, modifier = Modifier.weight(1f), fontSize = 13.sp)
                    FilterChip(
                        selected = ruleValue,
                        onClick = { onRuleValue(true) },
                        label = { Text("1") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Accent.copy(alpha = 0.2f))
                    )
                    Spacer(Modifier.width(6.dp))
                    FilterChip(
                        selected = !ruleValue,
                        onClick = { onRuleValue(false) },
                        label = { Text("0") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF704C52).copy(alpha = 0.4f))
                    )
                }
                Button(
                    onClick = {
                        val nextId = (world.rules.maxOfOrNull { it.id } ?: 0) + 1
                        val rule = HypothesisRule(
                            id = nextId,
                            source = sourceLayer,
                            threshold = threshold.toInt().coerceIn(1, 4),
                            target = targetLayer,
                            value = ruleValue
                        )
                        onWorldChange(world.copy(rules = world.rules + rule))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF06201C))
                ) {
                    Text("Добавить правило", fontWeight = FontWeight.Bold)
                }
                Text(
                    "Гипотезы применяются только к ячейкам, где SPACE уже был равен 1 в начале такта. При конфликте побеждает последнее включённое правило.",
                    color = Muted,
                    fontSize = 10.sp
                )
            }
        }
        Text("АКТИВНЫЕ ГИПОТЕЗЫ · " + world.rules.size, color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
        if (world.rules.isEmpty()) {
            EmptyState("Пока нет пользовательских правил", "Создай первое правило выше. Оно сохранится на устройстве.")
        } else {
            world.rules.forEach { rule ->
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(13.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("R" + rule.id, color = Accent, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                rule.source.name + " ≥ " + rule.threshold + " соседей → " + rule.target.name + " = " + if (rule.value) "1" else "0",
                                modifier = Modifier.weight(1f),
                                fontSize = 12.sp
                            )
                            Checkbox(
                                checked = rule.enabled,
                                onCheckedChange = { enabled ->
                                    onWorldChange(world.copy(rules = world.rules.map {
                                        if (it.id == rule.id) it.copy(enabled = enabled) else it
                                    }))
                                }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (rule.enabled) "Включено" else "Отключено", color = Muted, fontSize = 10.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                onWorldChange(world.copy(rules = world.rules.filterNot { it.id == rule.id }))
                            }) {
                                Text("Удалить", color = Color(0xFFFF8D83))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun FiguresScreen(
    world: UniverseState,
    onWorldChange: (UniverseState) -> Unit,
    patterns: List<SavedPattern>,
    onPatternsChange: (List<SavedPattern>) -> Unit,
    onHighlight: (Set<Int>) -> Unit
) {
    var selectedGroup by remember(world.selectedLayer, world.cells) { mutableIntStateOf(0) }
    val groups = remember(world.cells, world.selectedLayer) {
        UniverseEngine.groups(world.cells, world.selectedLayer)
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle("ФИГУРЫ И ПАТТЕРНЫ", "Связные группы считаются по четырём сторонам. Диагональное касание не объединяет фигуры.")
        LayerSelector(world.selectedLayer) {
            onWorldChange(world.copy(selectedLayer = it))
            onHighlight(emptySet())
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Найдено групп", color = Muted, modifier = Modifier.weight(1f))
            Text(groups.size.toString(), color = Accent, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        if (groups.isEmpty()) {
            EmptyState("В этом слое пока нет фигур", "Включи слой в нескольких ячейках на экране «Поле».")
        } else {
            groups.forEachIndexed { index, group ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable {
                        selectedGroup = index
                        onHighlight(group.toSet())
                    },
                    colors = CardDefaults.cardColors(
                        containerColor = if (selectedGroup == index) Color(0xFF1D3440) else Panel
                    ),
                    border = if (selectedGroup == index) BorderStroke(1.dp, Accent.copy(alpha = 0.7f)) else null,
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("◇", color = layerColor(world.selectedLayer), fontSize = 22.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Фигура " + (index + 1), fontWeight = FontWeight.Bold)
                            Text(group.size.toString() + " активных ячеек", color = Muted, fontSize = 11.sp)
                        }
                        Text(if (selectedGroup == index) "Выбрана" else "Выбрать", color = Accent, fontSize = 11.sp)
                    }
                }
            }
            Button(
                onClick = {
                    val group = groups.getOrNull(selectedGroup) ?: return@Button
                    val pattern = UniverseEngine.makePattern(
                        world.cells,
                        world.selectedLayer,
                        group,
                        "Фигура " + (patterns.size + 1)
                    )
                    onPatternsChange(patterns + pattern)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF06201C))
            ) {
                Text("Сохранить выбранную фигуру")
            }
        }
        Divider(color = PanelLight)
        Text("МОЯ КОЛЛЕКЦИЯ · " + patterns.size, color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
        if (patterns.isEmpty()) {
            EmptyState("Коллекция пока пуста", "Сохраняй найденные структуры и размещай их повторно.")
        } else {
            patterns.forEachIndexed { index, pattern ->
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(13.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(pattern.title, fontWeight = FontWeight.Bold)
                            Text(pattern.layer.name + " · " + pattern.points.size + " ячеек", color = Muted, fontSize = 10.sp)
                        }
                        TextButton(onClick = {
                            onWorldChange(UniverseEngine.placePattern(world, pattern))
                            onHighlight(emptySet())
                        }) { Text("Разместить", color = Accent) }
                        TextButton(onClick = {
                            onPatternsChange(patterns.filterIndexed { i, _ -> i != index })
                        }) { Text("×", color = Color(0xFFFF8D83), fontSize = 18.sp) }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun LabScreen(world: UniverseState, patterns: List<SavedPattern>) {
    val overlaps = world.cells.count { it.mass && it.energy }
    val groups = Layer.values().associateWith { UniverseEngine.groups(world.cells, it).size }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle("ЛАБОРАТОРИЯ", "Наблюдаемые показатели текущего состояния модели.")
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ТЕКУЩИЙ СРЕЗ", color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
                MetricRow("Такт", world.tick.toString(), Accent)
                MetricRow("Всего ячеек", world.cells.size.toString(), Color.White)
                MetricRow("Правил-гипотез", world.rules.size.toString(), Color.White)
                MetricRow("Сохранённых фигур", patterns.size.toString(), Color.White)
            }
        }
        Text("СЛОИ", color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
        Layer.values().forEach { layer ->
            val count = world.cells.count { it.has(layer) }
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(13.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).background(layerColor(layer), RoundedCornerShape(3.dp)))
                        Spacer(Modifier.width(8.dp))
                        Text(layer.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Text(count.toString(), color = layerColor(layer), fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .weight((count.coerceAtLeast(1)).toFloat())
                                .height(5.dp)
                                .background(layerColor(layer), RoundedCornerShape(5.dp))
                        )
                        Spacer(Modifier.width(3.dp))
                        Box(
                            Modifier
                                .weight((world.cells.size - count).coerceAtLeast(1).toFloat())
                                .height(5.dp)
                                .background(PanelLight, RoundedCornerShape(5.dp))
                        )
                    }
                    Text("Связных групп: " + (groups[layer] ?: 0), color = Muted, fontSize = 10.sp)
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("ПЕРЕСЕЧЕНИЕ MASS / ENERGY", color = Color(0xFFFFC76D), fontWeight = FontWeight.Bold)
                Text(overlaps.toString() + " ячеек имеют одновременно MASS = 1 и ENERGY = 1.", fontSize = 13.sp)
                Text(
                    "Движок не запрещает это состояние. Счётчик показывает результат эксперимента, а не навязывает гипотезу.",
                    color = Muted,
                    fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SectionTitle(title: String, description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        Text(description, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun MetricRow(label: String, value: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, modifier = Modifier.weight(1f), fontSize = 13.sp)
        Text(value, color = tint, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EmptyState(title: String, description: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(13.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(title, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(description, color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}
