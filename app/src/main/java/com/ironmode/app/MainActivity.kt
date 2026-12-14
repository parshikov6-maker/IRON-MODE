package com.ironmode.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ironmode.app.data.IronDatabase
import com.ironmode.app.data.WorkoutEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Bg = Color(0xFF080A0E)
private val Panel = Color(0xFF141922)
private val Panel2 = Color(0xFF1B222E)
private val Accent = Color(0xFFFF5038)
private val Lime = Color(0xFFC7F36B)
private val Muted = Color(0xFF8993A3)
private val White = Color(0xFFF4F6F8)
private val Green = Color(0xFF78D6A0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = IronDatabase.get(this).workoutDao()
        setContent {
            val entries by dao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
            val scope = rememberCoroutineScope()
            IronModeApp(entries, { scope.launch { dao.insert(it) } }, { scope.launch { dao.delete(it) } })
        }
    }
}

@Composable
private fun IronModeApp(entries: List<WorkoutEntry>, onAdd: (WorkoutEntry) -> Unit, onDelete: (Long) -> Unit) {
    var selected by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Bg, surface = Panel, onBackground = White, onSurface = White)) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Panel, tonalElevation = 0.dp) {
                    val tabs = listOf(
                        Triple("Обзор", Icons.Default.Dashboard, 0),
                        Triple("Тренировка", Icons.Default.FitnessCenter, 1),
                        Triple("План", Icons.Default.CalendarMonth, 2),
                        Triple("Прогресс", Icons.Default.Insights, 3),
                        Triple("Ещё", Icons.Default.Person, 4)
                    )
                    tabs.forEach { (label, icon, index) ->
                        NavigationBarItem(selected == index, { selected = index }, icon = { Icon(icon, label) },
                            label = { Text(label, fontSize = 9.sp, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = Accent,
                                indicatorColor = Accent.copy(alpha = .14f), unselectedIconColor = Muted, unselectedTextColor = Muted))
                    }
                }
            }
        ) { padding ->
            when (selected) {
                0 -> HomeScreen(entries, Modifier.padding(padding)) { selected = 1 }
                1 -> TrainScreen(Modifier.padding(padding), entries, onAdd)
                2 -> PlanScreen(Modifier.padding(padding)) { selected = 1 }
                3 -> ProgressScreen(entries, Modifier.padding(padding))
                else -> ProfileScreen(entries, Modifier.padding(padding)) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com/")))
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(entries: List<WorkoutEntry>, modifier: Modifier, onGoTrain: () -> Unit) {
    val totalVolume = entries.sumOf { it.weight * it.reps * it.sets }
    val workouts = entries.map { SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(it.createdAt)) }.distinct().size
    val latest = entries.firstOrNull()
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("IRON MODE", color = White, fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 1.8.sp)
                    Text("BUILD YOUR STRONGER SELF", color = Muted, fontSize = 9.sp, letterSpacing = 2.2.sp)
                }
                Box(Modifier.size(46.dp).background(Accent, RoundedCornerShape(15.dp)), Alignment.Center) {
                    Icon(Icons.Default.Bolt, null, tint = White, modifier = Modifier.size(28.dp))
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF3A2024), Color(0xFF191E29), Color(0xFF151922))), RoundedCornerShape(24.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Lime.copy(alpha = .14f), shape = RoundedCornerShape(50)) {
                        Text("РЕЖИМ АКТИВЕН", Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.ArrowOutward, null, tint = Muted)
                }
                Text("СИЛА НЕ ДАЁТСЯ.\nОНА ЗАРАБАТЫВАЕТСЯ.", color = White, fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.Black)
                Text("Две сильные тренировки в неделю. Системный прогресс. Никакой суеты.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                Button(onGoTrain, colors = ButtonDefaults.buttonColors(containerColor = Accent), shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(7.dp)); Text("НАЧАТЬ ТРЕНИРОВКУ", fontWeight = FontWeight.Black, letterSpacing = .7.sp)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                StatCard("ТРЕНИРОВОК", workouts.toString(), Modifier.weight(1f), Icons.Default.FitnessCenter)
                StatCard("ЗАПИСЕЙ", entries.size.toString(), Modifier.weight(1f), Icons.Default.ReceiptLong)
                StatCard("ОБЪЁМ", "\${totalVolume.toInt()} кг", Modifier.weight(1f), Icons.Default.MonitorWeight)
            }
        }
        item { SectionTitle("ПОСЛЕДНИЙ РЕЗУЛЬТАТ") }
        if (latest == null) item { EmptyCard("Запиши первый подход — здесь появится твой прогресс.") }
        else item { EntryCard(latest) }
        item { SectionTitle("ТВОЯ ПРОГРАММА") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniPlanCard("ДЕНЬ А", "СИЛА • ВЕРХ + НИЗ", "Жим · присед · тяги", Modifier.weight(1f))
                MiniPlanCard("ДЕНЬ Б", "ОБЪЁМ • ВСЁ ТЕЛО", "Наклонный жим · тяги · ноги", Modifier.weight(1f))
            }
        }
        item { Text("Данные хранятся на устройстве. Интернет для журнала не нужен.", color = Muted, fontSize = 10.sp) }
    }
}

@Composable
private fun TrainScreen(modifier: Modifier, entries: List<WorkoutEntry>, onAdd: (WorkoutEntry) -> Unit) {
    var exercise by remember { mutableStateOf("Жим лёжа") }
    var weight by remember { mutableStateOf("60") }
    var reps by remember { mutableStateOf("8") }
    var sets by remember { mutableStateOf("3") }
    var saved by remember { mutableStateOf(false) }
    var restSeconds by remember { mutableIntStateOf(90) }
    var timerRunning by remember { mutableStateOf(false) }
    val exercises = listOf("Жим лёжа", "Приседания", "Становая тяга", "Жим гантелей на наклонной", "Тяга верхнего блока",
        "Тяга горизонтального блока", "Жим ногами", "Румынская тяга", "Подъём на бицепс", "Разгибание на трицепс",
        "Махи гантелями в стороны", "Сгибание ног", "Разгибание ног", "Подъём на икры", "Планка")
    LaunchedEffect(timerRunning) {
        while (timerRunning && restSeconds > 0) {
            delay(1000)
            restSeconds -= 1
        }
        if (restSeconds == 0) timerRunning = false
    }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("ТРЕНИРОВКА", color = White, fontSize = 26.sp, fontWeight = FontWeight.Black)
            Text("Записывай рабочие веса и следи за отдыхом", color = Muted, fontSize = 12.sp)
        }
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle("УПРАЖНЕНИЕ")
                var expanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton({ expanded = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text(exercise, Modifier.weight(1f), color = White); Icon(Icons.Default.ExpandMore, null, tint = Accent)
                    }
                    DropdownMenu(expanded, { expanded = false }) {
                        exercises.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { exercise = it; expanded = false; saved = false }) }
                    }
                }
                val previous = entries.firstOrNull { it.exercise == exercise }
                if (previous != null) {
                    Text("ПРОШЛЫЙ РЕЗУЛЬТАТ: \${previous.weight} кг × \${previous.reps} × \${previous.sets}", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("ВЕС, КГ", weight, { weight = it }, Modifier.weight(1f), KeyboardType.Decimal)
                    NumberField("ПОВТОРЫ", reps, { reps = it }, Modifier.weight(1f), KeyboardType.Number)
                    NumberField("ПОДХОДЫ", sets, { sets = it }, Modifier.weight(1f), KeyboardType.Number)
                }
                Button(onClick = {
                    val w = weight.replace(',', '.').toDoubleOrNull()
                    val r = reps.toIntOrNull()
                    val s = sets.toIntOrNull()
                    if (w != null && w >= 0 && r != null && r > 0 && s != null && s > 0) {
                        onAdd(WorkoutEntry(exercise = exercise, weight = w, reps = r, sets = s)); saved = true
                    } else saved = false
                }, Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text("СОХРАНИТЬ РЕЗУЛЬТАТ", fontWeight = FontWeight.Black)
                }
                if (saved) Text("Сохранено в журнал ✓", color = Green, fontSize = 12.sp)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        SectionTitle("ТАЙМЕР ОТДЫХА")
                        Text(String.format(Locale.getDefault(), "%02d:%02d", restSeconds / 60, restSeconds % 60), color = White, fontSize = 34.sp, fontWeight = FontWeight.Black)
                    }
                    Icon(Icons.Default.Timer, null, tint = Accent, modifier = Modifier.size(32.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(60, 90, 120, 180).forEach { sec ->
                        FilterChip(selected = restSeconds == sec && !timerRunning, onClick = { timerRunning = false; restSeconds = sec },
                            label = { Text("\${sec / 60} мин") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Accent.copy(alpha = .22f), selectedLabelColor = White))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { timerRunning = !timerRunning }, Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = if (timerRunning) Panel2 else Accent)) {
                        Icon(if (timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow, null)
                        Text(if (timerRunning) "ПАУЗА" else "СТАРТ")
                    }
                    OutlinedButton(onClick = { timerRunning = false; restSeconds = 90 }) { Icon(Icons.Default.Refresh, null); Text("СБРОС") }
                }
                if (restSeconds == 0) Text("ОТДЫХ ЗАВЕРШЁН — ПОЕХАЛИ!", color = Lime, fontWeight = FontWeight.Black)
            }
        }
        item { Text("Подсказка: сохраняй подходы честно. Прогресс строится на повторяемых измерениях.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp) }
    }
}

@Composable
private fun PlanScreen(modifier: Modifier, onStart: () -> Unit) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("ПЛАН", color = White, fontSize = 26.sp, fontWeight = FontWeight.Black)
            Text("Две тренировки в неделю • всё тело", color = Muted, fontSize = 12.sp)
        }
        item { PlanDay("A", "СИЛА", "Понедельник / Вторник", listOf("Приседания — 3 × 6–8", "Жим лёжа — 3 × 6–8", "Тяга горизонтального блока — 3 × 8–10", "Румынская тяга — 3 × 8–10", "Махи гантелями — 2 × 12–15", "Планка — 3 подхода")) { onStart() } }
        item { PlanDay("B", "ОБЪЁМ", "Четверг / Пятница", listOf("Становая тяга — 3 × 5", "Жим гантелей на наклонной — 3 × 8–10", "Тяга верхнего блока — 3 × 8–12", "Жим ногами — 3 × 10–12", "Подъём на бицепс — 2 × 10–12", "Разгибание на трицепс — 2 × 10–12")) { onStart() } }
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ПРАВИЛО ПРОГРЕССИИ", color = Lime, fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.sp)
                Text("Когда выполняешь верхнюю границу повторов во всех подходах с чистой техникой — добавь 2–2,5 кг в базовых упражнениях или 1–2 кг в изоляции. Если техника ломается, вес не повышай.", color = White, fontSize = 12.sp, lineHeight = 18.sp)
                Text("Оставляй 1–3 повтора в запасе. Каждую 5-ю неделю снижай объём примерно на треть.", color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
            }
        }
    }
}

@Composable
private fun PlanDay(day: String, title: String, schedule: String, exercises: List<String>, onStart: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(Accent.copy(alpha = .16f), RoundedCornerShape(13.dp)), Alignment.Center) {
                Text(day, color = Accent, fontSize = 21.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text("ТРЕНИРОВКА $title", color = White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                Text(schedule, color = Muted, fontSize = 10.sp)
            }
        }
        exercises.forEachIndexed { index, exercise ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(String.format("%02d", index + 1), color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                Text(exercise, color = White, fontSize = 12.sp)
            }
        }
        OutlinedButton(onStart, Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Icon(Icons.Default.PlayArrow, null, tint = Accent); Text("ОТКРЫТЬ ЖУРНАЛ", color = White)
        }
    }
}

@Composable
private fun ProgressScreen(entries: List<WorkoutEntry>, modifier: Modifier) {
    val volume = entries.sumOf { it.weight * it.reps * it.sets }
    val best = entries.groupBy { it.exercise }.mapValues { (_, rows) -> rows.maxOf { it.weight } }.maxByOrNull { it.value }
    val grouped = entries.groupBy { it.exercise }.entries.sortedByDescending { it.value.size }.take(6)
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("ПРОГРЕСС", color = White, fontSize = 26.sp, fontWeight = FontWeight.Black)
            Text("Цифры не врут. Смотри, как растут результаты.", color = Muted, fontSize = 12.sp)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                StatCard("ОБЩИЙ ОБЪЁМ", "\${volume.toInt()} кг", Modifier.weight(1f), Icons.Default.MonitorWeight)
                StatCard("УПРАЖНЕНИЙ", grouped.size.toString(), Modifier.weight(1f), Icons.Default.FitnessCenter)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("ЛУЧШИЕ РАБОЧИЕ ВЕСА")
                if (grouped.isEmpty()) Text("Добавь первые записи, чтобы увидеть статистику.", color = Muted, fontSize = 12.sp)
                grouped.forEach { (name, rows) ->
                    val maxWeight = rows.maxOf { it.weight }
                    val maxAll = (grouped.maxOfOrNull { it.value.maxOf { row -> row.weight } } ?: 1.0).coerceAtLeast(1.0)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row {
                            Text(name, Modifier.weight(1f), color = White, fontSize = 11.sp)
                            Text("\${maxWeight} кг", color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(Modifier.fillMaxWidth().height(7.dp).background(Panel2, CircleShape)) {
                            Box(Modifier.fillMaxWidth((maxWeight / maxAll).toFloat().coerceIn(0f, 1f)).fillMaxHeight().background(Accent, CircleShape))
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("ЛИЧНЫЙ РЕКОРД")
                if (best == null) Text("Пока нет данных", color = Muted)
                else {
                    Text(best.key, color = Muted, fontSize = 12.sp)
                    Text("\${best.value} кг", color = Lime, fontSize = 32.sp, fontWeight = FontWeight.Black)
                }
            }
        }
        item { Text("Графики будут становиться информативнее по мере накопления истории.", color = Muted, fontSize = 10.sp) }
    }
}

@Composable
private fun ProfileScreen(entries: List<WorkoutEntry>, modifier: Modifier, onAsk: () -> Unit) {
    val volume = entries.sumOf { it.weight * it.reps * it.sets }.toInt()
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("ПРОФИЛЬ", color = White, fontSize = 26.sp, fontWeight = FontWeight.Black)
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF342127), Panel)), RoundedCornerShape(20.dp)).padding(17.dp)) {
            Text("ТВОЯ ЦЕЛЬ", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("СИЛЬНЕЕ. СУШЕ. ВЫНОСЛИВЕЕ.", color = White, fontSize = 17.sp, fontWeight = FontWeight.Black)
            Text("Сохраняй мышцы, постепенно снижай жировую массу и фиксируй силовые показатели.", color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
        }
        Text("ПИТАНИЕ • ОРИЕНТИР НА ДЕНЬ", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacroCard("КАЛОРИИ", "1 850", "ккал", Modifier.weight(1f))
            MacroCard("БЕЛОК", "170", "г", Modifier.weight(1f))
            MacroCard("ЖИРЫ", "65", "г", Modifier.weight(1f))
            MacroCard("УГЛЕВОДЫ", "160", "г", Modifier.weight(1f))
        }
        Text("Это стартовый ориентир. Корректируй калорийность по средней динамике веса за 2–3 недели.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
        StatCard("ОБЩИЙ ТРЕНИРОВОЧНЫЙ ОБЪЁМ", "$volume кг", Modifier.fillMaxWidth(), Icons.Default.Insights)
        Button(onAsk, Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent), shape = RoundedCornerShape(15.dp)) {
            Icon(Icons.Default.Chat, null); Spacer(Modifier.width(9.dp)); Text("СПРОСИТЬ CHATGPT", fontWeight = FontWeight.Black)
        }
        Text("Откроется ChatGPT. Никакого платного API и отдельной ИИ-подписки внутри приложения.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
        Spacer(Modifier.weight(1f))
        Text("IRON MODE  •  OFFLINE FIRST  •  V1.1", color = Muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
    }
}

@Composable
private fun NumberField(label: String, value: String, onValue: (String) -> Unit, modifier: Modifier, type: KeyboardType) {
    Column(modifier) {
        Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(value, onValue, Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = type), shape = RoundedCornerShape(12.dp))
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Column(modifier.background(Panel, RoundedCornerShape(16.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = Accent, modifier = Modifier.size(17.dp))
        Text(label, color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, lineHeight = 11.sp)
        Text(value, color = White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}
@Composable private fun MacroCard(label: String, value: String, unit: String, modifier: Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(13.dp)).padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Muted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
        Text(value, color = White, fontSize = 16.sp, fontWeight = FontWeight.Black)
        Text(unit, color = Accent, fontSize = 9.sp)
    }
}
@Composable private fun MiniPlanCard(day: String, title: String, details: String, modifier: Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(15.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(day, color = Accent, fontWeight = FontWeight.Black, fontSize = 10.sp)
        Text(title, color = White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        Text(details, color = Muted, fontSize = 9.sp, lineHeight = 13.sp)
    }
}
@Composable private fun SectionTitle(title: String) {
    Text(title, color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
}
@Composable private fun EntryCard(entry: WorkoutEntry) {
    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(entry.exercise, color = White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text("\${entry.weight} кг  ×  \${entry.reps} повторов  ×  \${entry.sets} подхода(ов)", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(SimpleDateFormat("dd.MM.yyyy  HH:mm", Locale.getDefault()).format(Date(entry.createdAt)), color = Muted, fontSize = 9.sp)
    }
}
@Composable private fun EmptyCard(message: String) {
    Text(message, Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(16.dp), color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
}
