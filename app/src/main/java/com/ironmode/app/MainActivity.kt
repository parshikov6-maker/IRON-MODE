package com.ironmode.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.ironmode.app.data.FoodEntry
import com.ironmode.app.data.BodyMeasurement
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
            val foodDao = IronDatabase.get(this).foodDao()
            val measurementDao = IronDatabase.get(this).measurementDao()
            val foods by foodDao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
            val measurements by measurementDao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
            val scope = rememberCoroutineScope()
            IronModeApp(entries, foods, measurements,
                { scope.launch { dao.insert(it) } }, { scope.launch { dao.delete(it) } },
                { scope.launch { foodDao.insert(it) } }, { scope.launch { foodDao.delete(it) } },
                { scope.launch { measurementDao.insert(it) } }, { scope.launch { measurementDao.delete(it) } })
        }
    }
}

@Composable
private fun IronModeApp(entries: List<WorkoutEntry>, foods: List<FoodEntry>, measurements: List<BodyMeasurement>, onAdd: (WorkoutEntry) -> Unit, onDelete: (Long) -> Unit, onAddFood: (FoodEntry) -> Unit, onDeleteFood: (Long) -> Unit, onAddMeasurement: (BodyMeasurement) -> Unit, onDeleteMeasurement: (Long) -> Unit) {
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
                else -> ProfileScreen(entries, foods, measurements, Modifier.padding(padding), onAddFood, onDeleteFood, onAddMeasurement, onDeleteMeasurement) {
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
                StatCard("ОБЪЁМ", "${totalVolume.toInt()} кг", Modifier.weight(1f), Icons.Default.MonitorWeight)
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
    var showTechnique by remember { mutableStateOf(false) }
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
                OutlinedButton(onClick = { showTechnique = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Default.Info, null, tint = Accent)
                    Spacer(Modifier.width(8.dp))
                    Text("ТЕХНИКА ВЫПОЛНЕНИЯ", color = White, fontWeight = FontWeight.Bold)
                }
                if (showTechnique) ExerciseTechniqueDialog(exercise) { showTechnique = false }
                val previous = entries.firstOrNull { it.exercise == exercise }
                if (previous != null) {
                    Text("ПРОШЛЫЙ РЕЗУЛЬТАТ: ${previous.weight} кг × ${previous.reps} × ${previous.sets}", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
                        restSeconds = 90
                        timerRunning = true
                    } else saved = false
                }, Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text("СОХРАНИТЬ РЕЗУЛЬТАТ", fontWeight = FontWeight.Black)
                }
                if (saved) Text("Сохранено в журнал ✓ • таймер запущен", color = Green, fontSize = 12.sp)
                val previousBest = entries.filter { it.exercise == exercise }.maxOfOrNull { it.weight }
                val suggested = if (previousBest != null && previousBest >= 0) previousBest + if (exercise.contains("жим") || exercise.contains("Присед") || exercise.contains("тяга")) 2.5 else 1.0 else null
                if (suggested != null) Text("СЛЕДУЮЩАЯ ЦЕЛЬ: ${suggested} кг — прибавляй только при чистой технике и запасе повторов.", color = Lime, fontSize = 10.sp, lineHeight = 15.sp)
                val targetWeight = weight.replace(',', '.').toDoubleOrNull() ?: 0.0
                Column(Modifier.fillMaxWidth().background(Panel2, RoundedCornerShape(12.dp)).padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("РАЗМИНОЧНЫЕ ПОДХОДЫ", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    listOf(0.40, 0.60, 0.80).forEachIndexed { index, ratio ->
                        Text("${index + 1}. ${(targetWeight * ratio / 2.5).toInt() * 2.5} кг × ${listOf(8, 5, 3)[index]} повторений", color = White, fontSize = 11.sp)
                    }
                    Text("Разминка ориентировочная: начинай легче, если это первый подход или чувствуешь усталость.", color = Muted, fontSize = 9.sp)
                }
                PlateCalculator(targetWeight)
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
                            label = { Text("${sec / 60} мин") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Accent.copy(alpha = .22f), selectedLabelColor = White))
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
    var week by remember { mutableIntStateOf(1) }
    val phase = when (week) { in 1..4 -> "АДАПТАЦИЯ И ТЕХНИКА"; in 5..8 -> "НАКОПЛЕНИЕ ОБЪЁМА"; in 9..12 -> "РОСТ ИНТЕНСИВНОСТИ"; else -> "ЗАКРЕПЛЕНИЕ РЕЗУЛЬТАТА" }
    val focus = when (week) {
        4, 8, 12, 16 -> "Разгрузочная неделя: снизь объём на 30–40%, оставь 3–4 повтора в запасе."
        in 1..4 -> "Работай с запасом 2–3 повтора. Освой технику и подбери комфортные веса."
        in 5..8 -> "Добавляй повторы. Достиг верхней границы во всех подходах — прибавь небольшой вес."
        in 9..12 -> "Работай с запасом 1–2 повтора. Не форсируй прибавку любой ценой."
        else -> "Закрепляй веса. В последнюю неделю оцени прогресс без отказных максимумов."
    }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("ПЛАН • 16 НЕДЕЛЬ", color = White, fontSize = 26.sp, fontWeight = FontWeight.Black); Text("2 тренировки в неделю • системная прогрессия", color = Muted, fontSize = 12.sp) }
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("НЕДЕЛЯ " + week + " ИЗ 16", color = Lime, fontWeight = FontWeight.Black, fontSize = 18.sp); Text(phase, color = Muted, fontSize = 9.sp) }
                    Text((week * 100 / 16).toString() + "%", color = Accent, fontWeight = FontWeight.Black, fontSize = 20.sp)
                }
                LinearProgressIndicator(progress = { week / 16f }, modifier = Modifier.fillMaxWidth().height(7.dp), color = Accent, trackColor = Panel2)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { (1..16).forEach { w -> FilterChip(selected = week == w, onClick = { week = w }, label = { Text(w.toString(), fontSize = 8.sp) }, modifier = Modifier.weight(1f)) } }
                Text(focus, color = White, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
        item { PlanDay("A", "СИЛА", "Тренировка A", listOf("Приседания — 3 × 6–8", "Жим лёжа — 3 × 6–8", "Тяга горизонтального блока — 3 × 8–10", "Румынская тяга — 3 × 8–10", "Махи гантелями — 2 × 12–15", "Планка — 3 подхода")) { onStart() } }
        item { PlanDay("B", "ОБЪЁМ", "Тренировка B", listOf("Становая тяга — 3 × 5", "Жим гантелей на наклонной — 3 × 8–10", "Тяга верхнего блока — 3 × 8–12", "Жим ногами — 3 × 10–12", "Подъём на бицепс — 2 × 10–12", "Разгибание на трицепс — 2 × 10–12")) { onStart() } }
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ПРАВИЛО ПРОГРЕССИИ", color = Lime, fontWeight = FontWeight.Black, fontSize = 11.sp)
                Text("Выполнил верхнюю границу повторов во всех подходах с чистой техникой — добавь 2–2,5 кг в базе или 1–2 кг в изоляции. Не повышай вес, если ломается техника.", color = White, fontSize = 12.sp, lineHeight = 18.sp)
                Text("Оставляй 1–3 повтора в запасе. Недели 4, 8, 12 и 16 — разгрузочные.", color = Muted, fontSize = 11.sp)
            }
        }
        item { TechniqueLibrarySection() }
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
                StatCard("ОБЩИЙ ОБЪЁМ", "${volume.toInt()} кг", Modifier.weight(1f), Icons.Default.MonitorWeight)
                StatCard("УПРАЖНЕНИЙ", grouped.size.toString(), Modifier.weight(1f), Icons.Default.FitnessCenter)
            }
        }
        item {
            val trainedDates = entries.map { SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(it.createdAt)) }.toSet()
            val calendar = java.util.Calendar.getInstance()
            val dateKeys = (27 downTo 0).map { offset ->
                (calendar.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, -offset) }
            }
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                SectionTitle("КАЛЕНДАРЬ АКТИВНОСТИ • 28 ДНЕЙ")
                dateKeys.chunked(7).forEach { week ->
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        week.forEach { day ->
                            val key = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(day.time)
                            val active = key in trainedDates
                            Column(Modifier.weight(1f).aspectRatio(1f).background(if (active) Lime.copy(alpha = .22f) else Panel2, RoundedCornerShape(7.dp)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text(day.get(java.util.Calendar.DAY_OF_MONTH).toString(), color = if (active) Lime else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                if (active) Icon(Icons.Default.Check, null, tint = Lime, modifier = Modifier.size(11.dp))
                            }
                        }
                    }
                }
                Text("Подсвечены дни, в которые ты сохранял тренировочные записи.", color = Muted, fontSize = 9.sp)
            }
        }
        item {
            val xp = entries.size * 10 + entries.map { SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(it.createdAt)) }.distinct().size * 50
            val level = xp / 250 + 1
            val progressXp = xp % 250
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                SectionTitle("УРОВЕНЬ СПОРТСМЕНА")
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("LVL $level", color = Lime, fontSize = 27.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(8.dp))
                    Text("$xp XP • ещё ${250 - progressXp} XP до следующего уровня", color = Muted, fontSize = 9.sp)
                }
                LinearProgressIndicator(progress = { progressXp / 250f }, modifier = Modifier.fillMaxWidth().height(8.dp), color = Lime, trackColor = Panel2)
                Text("10 XP за каждую запись подхода, 50 XP за тренировочный день.", color = Muted, fontSize = 9.sp)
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
                            Text("${maxWeight} кг", color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                    Text("${best.value} кг", color = Lime, fontSize = 32.sp, fontWeight = FontWeight.Black)
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                SectionTitle("ДИНАМИКА ТРЕНИРОВОЧНОГО ОБЪЁМА")
                VolumeTrendChart(entries)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                SectionTitle("РЕКОРДЫ ПО УПРАЖНЕНИЯМ")
                entries.groupBy { it.exercise }.forEach { (name, rows) ->
                    val record = rows.maxByOrNull { it.weight * (1.0 + it.reps / 30.0) }!!
                    val estimated = record.weight * (1.0 + record.reps / 30.0)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(name, color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Лучший подход: ${record.weight} кг × ${record.reps}", color = Muted, fontSize = 9.sp)
                        }
                        Text("≈ ${estimated.toInt()} кг 1ПМ", color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                    Divider(color = Panel2)
                }
                if (entries.isEmpty()) Text("Запиши упражнения, чтобы открыть личные рекорды.", color = Muted, fontSize = 11.sp)
            }
        }
        item {
            val workoutDays = entries.map { SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(it.createdAt)) }.distinct().size
            val achievements = listOf(
                "ПЕРВЫЙ ШАГ" to (entries.isNotEmpty()),
                "10 ЗАПИСЕЙ" to (entries.size >= 10),
                "5 ТРЕНИРОВОК" to (workoutDays >= 5),
                "ОБЪЁМ 5 000 КГ" to (volume >= 5000)
            )
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("ДОСТИЖЕНИЯ")
                achievements.forEach { (title, unlocked) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (unlocked) Icons.Default.EmojiEvents else Icons.Default.Lock, null, tint = if (unlocked) Lime else Muted)
                        Text(title, Modifier.weight(1f).padding(start = 9.dp), color = if (unlocked) White else Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(if (unlocked) "ОТКРЫТО" else "ЗАКРЫТО", color = if (unlocked) Lime else Muted, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(entries: List<WorkoutEntry>, foods: List<FoodEntry>, measurements: List<BodyMeasurement>, modifier: Modifier,
    onAddFood: (FoodEntry) -> Unit, onDeleteFood: (Long) -> Unit, onAddMeasurement: (BodyMeasurement) -> Unit, onDeleteMeasurement: (Long) -> Unit, onAsk: () -> Unit) {
    val volume = entries.sumOf { it.weight * it.reps * it.sets }.toInt()
    val today = java.text.SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
    val todayFoods = foods.filter { java.text.SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(it.createdAt)) == today }
    val kcal = todayFoods.sumOf { it.calories }; val protein = todayFoods.sumOf { it.protein }; val fat = todayFoods.sumOf { it.fat }; val carbs = todayFoods.sumOf { it.carbs }
    var name by remember { mutableStateOf("") }; var cal by remember { mutableStateOf("") }; var p by remember { mutableStateOf("") }; var f by remember { mutableStateOf("") }; var carb by remember { mutableStateOf("") }
    var meal by remember { mutableStateOf("Обед") }; var w by remember { mutableStateOf("") }; var waist by remember { mutableStateOf("") }; var chest by remember { mutableStateOf("") }; var arm by remember { mutableStateOf("") }
    var foodSaved by remember { mutableStateOf(false) }; var measureSaved by remember { mutableStateOf(false) }
    var waterMl by rememberSaveable { mutableIntStateOf(0) }
    var steps by rememberSaveable { mutableIntStateOf(0) }
    val latest = measurements.firstOrNull()
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("ПИТАНИЕ И ТЕЛО", color = White, fontSize = 25.sp, fontWeight = FontWeight.Black)
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF342127), Panel)), RoundedCornerShape(18.dp)).padding(15.dp)) {
            Text("СТАРТОВАЯ ЦЕЛЬ", color = Lime, fontWeight = FontWeight.Black, fontSize = 11.sp)
            Text("2 200 ккал • Б 170 г • Ж 70 г • У 220 г", color = White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text("Ориентир на старт. Корректируй по средней динамике веса за 2–3 недели.", color = Muted, fontSize = 10.sp)
        }
        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            SectionTitle("АКТИВНОСТЬ СЕГОДНЯ")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ВОДА", color = White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text("${waterMl} / 2500 мл", color = Lime, fontSize = 18.sp, fontWeight = FontWeight.Black)
                }
                OutlinedButton(onClick = { waterMl = (waterMl + 250).coerceAtMost(5000) }) { Text("+250 мл") }
                TextButton(onClick = { waterMl = 0 }) { Text("Сброс", color = Muted) }
            }
            LinearProgressIndicator(progress = { (waterMl / 2500f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = Lime, trackColor = Panel2)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ШАГИ", color = White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text(steps.toString(), color = Lime, fontSize = 18.sp, fontWeight = FontWeight.Black)
                }
                OutlinedButton(onClick = { steps = (steps + 1000).coerceAtMost(50000) }) { Text("+1000") }
                TextButton(onClick = { steps = 0 }) { Text("Сброс", color = Muted) }
            }
            Text("Счётчики ручные и сбрасываются при закрытии приложения/новом дне. Цель шагов — 8 000.", color = Muted, fontSize = 9.sp)
        }
        SectionTitle("СЕГОДНЯ • ПИТАНИЕ")
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            MacroCard("ККАЛ", kcal.toString() + "/2200", "", Modifier.weight(1f))
            MacroCard("БЕЛОК", protein.toInt().toString() + "/170", "г", Modifier.weight(1f))
            MacroCard("ЖИРЫ", fat.toInt().toString() + "/70", "г", Modifier.weight(1f))
            MacroCard("УГЛЕВ.", carbs.toInt().toString() + "/220", "г", Modifier.weight(1f))
        }
        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ДОБАВИТЬ ЕДУ", color = White, fontWeight = FontWeight.Bold)
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Продукт / блюдо") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NumberField("ККАЛ", cal, { cal = it }, Modifier.weight(1f), KeyboardType.Number)
                NumberField("БЕЛКИ, Г", p, { p = it }, Modifier.weight(1f), KeyboardType.Decimal)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NumberField("ЖИРЫ, Г", f, { f = it }, Modifier.weight(1f), KeyboardType.Decimal)
                NumberField("УГЛЕВОДЫ, Г", carb, { carb = it }, Modifier.weight(1f), KeyboardType.Decimal)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { listOf("Завтрак", "Обед", "Ужин", "Перекус").forEach { item -> FilterChip(selected = meal == item, onClick = { meal = item }, label = { Text(item, fontSize = 8.sp) }) } }
            Button(onClick = {
                val calories = cal.toIntOrNull(); val proteinValue = p.replace(',', '.').toDoubleOrNull(); val fatValue = f.replace(',', '.').toDoubleOrNull(); val carbsValue = carb.replace(',', '.').toDoubleOrNull()
                if (name.isNotBlank() && calories != null && calories >= 0 && proteinValue != null && proteinValue >= 0 && fatValue != null && fatValue >= 0 && carbsValue != null && carbsValue >= 0) {
                    onAddFood(FoodEntry(title = name.trim(), calories = calories, protein = proteinValue, fat = fatValue, carbs = carbsValue, meal = meal))
                    name = ""; cal = ""; p = ""; f = ""; carb = ""; foodSaved = true
                } else foodSaved = false
            }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Icon(Icons.Default.Add, null); Text(" ДОБАВИТЬ В ДНЕВНИК") }
            if (foodSaved) Text("Запись добавлена ✓", color = Green, fontSize = 11.sp)
        }
        SectionTitle("СЪЕДЕНО СЕГОДНЯ")
        if (todayFoods.isEmpty()) EmptyCard("Пока нет записей. Добавь первый продукт.")
        todayFoods.forEach { food ->
            Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(food.title, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold); Text(food.meal + " • " + food.calories + " ккал • Б " + food.protein + " / Ж " + food.fat + " / У " + food.carbs, color = Muted, fontSize = 9.sp) }
                IconButton(onClick = { onDeleteFood(food.id) }) { Icon(Icons.Default.Delete, null, tint = Accent) }
            }
        }
        if (foods.isNotEmpty()) {
            SectionTitle("БЫСТРО ПОВТОРИТЬ БЛЮДО")
            foods.distinctBy { it.title }.take(8).forEach { savedFood ->
                OutlinedButton(
                    onClick = { onAddFood(savedFood.copy(id = 0, createdAt = System.currentTimeMillis())) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(11.dp)
                ) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                        Text(savedFood.title, color = White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text("${savedFood.calories} ккал • Б ${savedFood.protein} / Ж ${savedFood.fat} / У ${savedFood.carbs}", color = Muted, fontSize = 9.sp)
                    }
                    Icon(Icons.Default.Replay, null, tint = Accent)
                }
            }
        }
        Divider(color = Panel2)
        SectionTitle("ЗАМЕРЫ ТЕЛА")
        if (latest != null) {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(12.dp)) {
                Text("ПОСЛЕДНИЙ ЗАМЕР", color = Muted, fontSize = 9.sp)
                Text(latest.weight.toString() + " кг • талия " + latest.waist + " см", color = Lime, fontWeight = FontWeight.Bold)
                Text("Грудь " + latest.chest + " см • рука " + latest.arm + " см", color = White, fontSize = 11.sp)
            }
        }
        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("НОВЫЙ ЗАМЕР", color = White, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NumberField("ВЕС, КГ *", w, { w = it }, Modifier.weight(1f), KeyboardType.Decimal)
                NumberField("ТАЛИЯ, СМ", waist, { waist = it }, Modifier.weight(1f), KeyboardType.Decimal)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NumberField("ГРУДЬ, СМ", chest, { chest = it }, Modifier.weight(1f), KeyboardType.Decimal)
                NumberField("РУКА, СМ", arm, { arm = it }, Modifier.weight(1f), KeyboardType.Decimal)
            }
            Button(onClick = {
                val weight = w.replace(',', '.').toDoubleOrNull(); val waistValue = waist.replace(',', '.').toDoubleOrNull() ?: 0.0
                val chestValue = chest.replace(',', '.').toDoubleOrNull() ?: 0.0; val armValue = arm.replace(',', '.').toDoubleOrNull() ?: 0.0
                if (weight != null && weight in 35.0..300.0 && waistValue >= 0 && chestValue >= 0 && armValue >= 0) {
                    onAddMeasurement(BodyMeasurement(weight = weight, waist = waistValue, chest = chestValue, arm = armValue))
                    w = ""; waist = ""; chest = ""; arm = ""; measureSaved = true
                } else measureSaved = false
            }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Icon(Icons.Default.Add, null); Text(" СОХРАНИТЬ ЗАМЕР") }
            if (measureSaved) Text("Замер сохранён ✓", color = Green, fontSize = 11.sp)
        }
        measurements.take(8).forEach { m ->
            Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(m.weight.toString() + " кг • талия " + m.waist + " см", color = White, fontSize = 11.sp); Text(SimpleDateFormat("dd.MM.yy", Locale.getDefault()).format(Date(m.createdAt)), color = Muted, fontSize = 9.sp) }
                IconButton(onClick = { onDeleteMeasurement(m.id) }) { Icon(Icons.Default.Delete, null, tint = Accent) }
            }
        }
        StatCard("ОБЩИЙ ТРЕНИРОВОЧНЫЙ ОБЪЁМ", volume.toString() + " кг", Modifier.fillMaxWidth(), Icons.Default.Insights)
        Button(onAsk, Modifier.fillMaxWidth().height(54.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Icon(Icons.Default.Chat, null); Text(" СПРОСИТЬ CHATGPT", fontWeight = FontWeight.Black) }
        Text("Данные хранятся на телефоне. Дневник работает офлайн, ChatGPT открывается отдельно.", color = Muted, fontSize = 10.sp)
    }
}

private data class ExerciseTechnique(val setup: String, val movement: String, val breathing: String, val mistakes: String)

private val exerciseTechniques = mapOf(
    "Жим лёжа" to ExerciseTechnique(
        "Ляг на скамью: глаза под грифом, стопы плотно в пол. Сведи и опусти лопатки, сохрани естественный небольшой прогиб. Хват чуть шире плеч.",
        "Сними гриф, опускай подконтрольно к нижней части груди. Локти держи примерно под углом 45–70° к корпусу. Выжми вверх и немного назад, не отбивая гриф от груди.",
        "Вдох и фиксация корпуса перед опусканием; выдох после прохождения самой трудной части подъёма.",
        "Не отрывай таз, не заваливай запястья назад, не разводи локти строго в стороны и не отбивай штангу."
    ),
    "Приседания" to ExerciseTechnique(
        "Гриф устойчиво лежит на верхе спины, стопы примерно на ширине плеч, носки слегка наружу. Напряги пресс и держи спину нейтрально.",
        "Одновременно сгибай таз и колени, веди колени по направлению носков. Опускайся на контролируемую глубину, сохраняя всю стопу на полу, затем встань.",
        "Вдох и напряжение живота до спуска; сохраняй давление корпуса внизу, выдыхай при подъёме.",
        "Не своди колени внутрь, не отрывай пятки, не округляй поясницу и не гонись за глубиной ценой потери контроля."
    ),
    "Становая тяга" to ExerciseTechnique(
        "Стопы под грифом примерно на ширине таза. Наклонись, возьмись за гриф, согни колени и подведи голени к нему. Напряги широчайшие и корпус.",
        "Создай натяжение до отрыва. Толкай пол ногами, держи гриф близко к голеням и бёдрам. Встань без переразгибания поясницы; опускай гриф по той же траектории.",
        "Глубокий вдох и фиксация живота перед каждым повтором; выдох после завершения подъёма.",
        "Не дёргай гриф с пола, не округляй спину, не уводи его вперёд и не отклоняйся назад в верхней точке."
    ),
    "Жим гантелей на наклонной" to ExerciseTechnique(
        "Установи скамью примерно на 20–35°. Стопы на полу, лопатки собраны, гантели над верхней частью груди.",
        "Опускай гантели к уровню верхней груди с контролем, предплечья почти вертикальны. Выжимай вверх без удара гантелей друг о друга.",
        "Вдох при опускании, выдох при выжимании.",
        "Не ставь чрезмерный наклон, не прогибай поясницу чрезмерно и не опускай локти глубже комфортной амплитуды."
    ),
    "Тяга верхнего блока" to ExerciseTechnique(
        "Зафиксируй бёдра под валиками, стопы на полу. Возьми рукоять шире плеч, корпус слегка отклонён назад.",
        "Опускай локти вниз к бокам, веди рукоять к верхней части груди. Медленно вернись вверх, не теряя контроля лопаток.",
        "Выдох при тяге вниз, вдох при контролируемом возвращении.",
        "Не тяни за голову, не раскачивай корпус и не превращай движение в сгибание рук."
    ),
    "Тяга горизонтального блока" to ExerciseTechnique(
        "Сядь устойчиво, колени слегка согнуты, спина нейтральна. Возьми рукоять и расправь плечи без сутулости.",
        "Потяни рукоять к нижним рёбрам, ведя локти назад. Коротко сведи лопатки, затем плавно вытяни руки вперёд.",
        "Выдох во время тяги, вдох при возвращении.",
        "Не округляй поясницу, не раскачивайся всем корпусом и не поднимай плечи к ушам."
    ),
    "Жим ногами" to ExerciseTechnique(
        "Поставь стопы примерно на ширине плеч на платформе. Таз и поясница прижаты к спинке, колени направлены по носкам.",
        "Опускай платформу до глубины, на которой таз не подкручивается и поясница не отрывается. Выжимай платформу, не блокируя колени резко.",
        "Вдох при опускании, выдох при выжимании.",
        "Не опускай платформу так глубоко, чтобы округлялся таз, не своди колени и не отрывай пятки."
    ),
    "Румынская тяга" to ExerciseTechnique(
        "Стой устойчиво, колени слегка согнуты, гриф или гантели у бёдер. Напряги пресс и удерживай спину нейтрально.",
        "Отводи таз назад, скользя весом вдоль ног. Опускайся до сильного натяжения задней поверхности бедра без округления спины, затем подай таз вперёд.",
        "Вдох и фиксация корпуса перед наклоном; выдох при возвращении в стойку.",
        "Не превращай движение в присед, не округляй поясницу и не опускай вес ниже своей контролируемой амплитуды."
    ),
    "Подъём на бицепс" to ExerciseTechnique(
        "Встань устойчиво, локти рядом с корпусом, плечи опущены. Возьми гантели или рукоять без чрезмерного сгибания запястий.",
        "Согни локти, подними вес без движения плечами. Медленно опусти почти до полного разгибания, сохраняя контроль.",
        "Выдох при подъёме, вдох при опускании.",
        "Не раскачивай корпус, не бросай вес вниз и не уводи локти далеко вперёд."
    ),
    "Разгибание на трицепс" to ExerciseTechnique(
        "Встань перед блоком, локти прижаты к бокам, корпус слегка наклонён и устойчив. Запястья прямые.",
        "Разогни локти, опуская рукоять вниз. Внизу кратко напряги трицепс, затем медленно верни предплечья вверх, не двигая плечами.",
        "Выдох при разгибании, вдох при возвращении.",
        "Не раскачивайся, не разводи локти и не превращай упражнение в наклон корпуса."
    ),
    "Махи гантелями в стороны" to ExerciseTechnique(
        "Стой ровно, гантели у бёдер, локти слегка согнуты. Напряги пресс, плечи держи опущенными.",
        "Поднимай руки в стороны примерно до уровня плеч, ведя локтями. Опускай медленно, сохраняя небольшое сгибание локтей.",
        "Выдыхай при подъёме, вдыхай при опускании.",
        "Не раскачивайся, не поднимай плечи к ушам и не используй инерцию или слишком большой вес."
    ),
    "Сгибание ног" to ExerciseTechnique(
        "Настрой тренажёр так, чтобы ось вращения совпадала с коленным суставом. Валик лежит чуть выше пяток, таз устойчив.",
        "Согни ноги, подтягивая валик плавно. Задержись на мгновение и медленно разогни ноги, не бросая вес.",
        "Выдох при сгибании, вдох при возвращении.",
        "Не поднимай таз, не делай рывков и не сокращай амплитуду ради большего веса."
    ),
    "Разгибание ног" to ExerciseTechnique(
        "Настрой ось тренажёра по колену, валик расположи над подъёмом стопы. Спина и таз прижаты к сиденью.",
        "Разогни колени плавно, не ударяя в замок. Задержись на секунду и медленно опусти вес.",
        "Выдох при разгибании, вдох при опускании.",
        "Не дёргай вес, не отрывай таз и не бросай груз вниз."
    ),
    "Подъём на икры" to ExerciseTechnique(
        "Поставь переднюю часть стоп на платформу, пятки свободны. Держи колени мягкими и корпус устойчивым.",
        "Опусти пятки до комфортного растяжения, затем поднимись максимально высоко на носки. Сделай короткую паузу сверху.",
        "Выдох при подъёме, вдох при опускании.",
        "Не пружинь, не делай короткие быстрые повторения и не перекатывай стопы наружу."
    ),
    "Планка" to ExerciseTechnique(
        "Локти под плечами, предплечья на полу. Вытяни тело в одну линию, напряги пресс и ягодицы.",
        "Удерживай нейтральное положение таза и спокойно дыши. Заверши подход, когда теряется положение корпуса.",
        "Дыши ровно, не задерживай дыхание.",
        "Не провисай в пояснице, не задирай таз и не задерживай дыхание."
    )
)

@Composable
private fun TechniqueLibrarySection() {
    var expandedExercise by remember { mutableStateOf("Жим лёжа") }
    Column(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text("БИБЛИОТЕКА ТЕХНИКИ", color = Lime, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
        Text("Все 15 упражнений собраны здесь. Нажми на название, чтобы открыть подробную инструкцию.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        exerciseTechniques.forEach { (name, technique) ->
            Column(
                Modifier.fillMaxWidth().background(Panel2, RoundedCornerShape(13.dp)).padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(name, Modifier.weight(1f), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { expandedExercise = if (expandedExercise == name) "" else name }) {
                        Text(if (expandedExercise == name) "СВЕРНУТЬ" else "ОТКРЫТЬ", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
                if (expandedExercise == name) {
                    TechniqueSection("1. ИСХОДНОЕ ПОЛОЖЕНИЕ", technique.setup)
                    TechniqueSection("2. ВЫПОЛНЕНИЕ", technique.movement)
                    TechniqueSection("3. ДЫХАНИЕ", technique.breathing)
                    TechniqueSection("4. ЧАСТЫЕ ОШИБКИ", technique.mistakes)
                }
            }
        }
        Text("Работай без боли, начинай с умеренного веса и не жертвуй контролем ради килограммов.", color = Lime, fontSize = 10.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun ExerciseTechniqueDialog(exercise: String, onDismiss: () -> Unit) {
    val technique = exerciseTechniques[exercise]
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("ТЕХНИКА", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                Text(exercise, color = White, fontWeight = FontWeight.Black, fontSize = 19.sp)
            }
        },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TechniqueIllustration(exercise)
                if (technique == null) {
                    Text("Для этого упражнения пока нет отдельной инструкции.", color = Muted)
                } else {
                    TechniqueSection("1. ИСХОДНОЕ ПОЛОЖЕНИЕ", technique.setup)
                    TechniqueSection("2. ВЫПОЛНЕНИЕ", technique.movement)
                    TechniqueSection("3. ДЫХАНИЕ", technique.breathing)
                    TechniqueSection("4. ЧАСТЫЕ ОШИБКИ", technique.mistakes)
                }
                Text("Начинай с лёгкого веса. Двигайся без боли и сохраняй контроль на всём повторении.", color = Lime, fontSize = 11.sp, lineHeight = 16.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("ПОНЯТНО", color = Accent, fontWeight = FontWeight.Bold) }
        }
    )
}


@Composable
private fun TechniqueIllustration(exercise: String) {
    Column(Modifier.fillMaxWidth().background(Panel2, RoundedCornerShape(14.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Canvas(Modifier.fillMaxWidth().height(104.dp)) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.48f
            val stroke = 4.dp.toPx()
            drawCircle(Lime, 10.dp.toPx(), Offset(cx, cy - 25.dp.toPx()))
            drawLine(Lime, Offset(cx, cy - 14.dp.toPx()), Offset(cx, cy + 18.dp.toPx()), stroke)
            drawLine(Lime, Offset(cx, cy - 5.dp.toPx()), Offset(cx - 25.dp.toPx(), cy + 4.dp.toPx()), stroke)
            drawLine(Lime, Offset(cx, cy - 5.dp.toPx()), Offset(cx + 25.dp.toPx(), cy + 4.dp.toPx()), stroke)
            drawLine(Lime, Offset(cx, cy + 18.dp.toPx()), Offset(cx - 17.dp.toPx(), cy + 42.dp.toPx()), stroke)
            drawLine(Lime, Offset(cx, cy + 18.dp.toPx()), Offset(cx + 17.dp.toPx(), cy + 42.dp.toPx()), stroke)
            if (exercise.contains("Жим") || exercise.contains("Присед") || exercise.contains("Становая") || exercise.contains("тяга")) {
                drawLine(Accent, Offset(cx - 58.dp.toPx(), cy - 19.dp.toPx()), Offset(cx + 58.dp.toPx(), cy - 19.dp.toPx()), 5.dp.toPx())
                drawLine(Accent, Offset(cx - 58.dp.toPx(), cy - 29.dp.toPx()), Offset(cx - 58.dp.toPx(), cy - 9.dp.toPx()), 7.dp.toPx())
                drawLine(Accent, Offset(cx + 58.dp.toPx(), cy - 29.dp.toPx()), Offset(cx + 58.dp.toPx(), cy - 9.dp.toPx()), 7.dp.toPx())
            }
        }
        Text("СХЕМА ДВИЖЕНИЯ • УПРОЩЁННАЯ ИЛЛЮСТРАЦИЯ", color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TechniqueSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = .7.sp)
        Text(body, color = White, fontSize = 12.sp, lineHeight = 18.sp)
    }
}


@Composable
private fun PlateCalculator(totalWeight: Double) {
    val bar = 20.0
    val eachSide = ((totalWeight - bar).coerceAtLeast(0.0) / 2.0)
    val plates = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
    var remainder = eachSide
    val result = plates.map { plate ->
        val count = (remainder / plate).toInt()
        remainder -= count * plate
        plate to count
    }.filter { it.second > 0 }
    Column(Modifier.fillMaxWidth().background(Panel2, RoundedCornerShape(12.dp)).padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("КАЛЬКУЛЯТОР БЛИНОВ • ГРИФ 20 КГ", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Black)
        if (totalWeight < bar) Text("Вес меньше стандартного грифа 20 кг — проверь введённое значение.", color = Muted, fontSize = 10.sp)
        else if (remainder > 0.001) Text("На сторону: ${eachSide} кг. Нужны микроблины для точной сборки.", color = Muted, fontSize = 10.sp)
        else if (result.isEmpty()) Text("Только гриф 20 кг.", color = White, fontSize = 11.sp)
        else result.forEach { (plate, count) -> Text("$count × ${plate} кг на каждую сторону", color = White, fontSize = 11.sp) }
        Text("Учитывай фактический вес грифа в своём зале.", color = Muted, fontSize = 9.sp)
    }
}

@Composable
private fun VolumeTrendChart(entries: List<WorkoutEntry>) {
    val days = entries.groupBy { SimpleDateFormat("dd.MM", Locale.getDefault()).format(Date(it.createdAt)) }
        .entries.take(7).map { it.key to it.value.sumOf { row -> row.weight * row.reps * row.sets } }
    if (days.isEmpty()) {
        Text("График появится после первых тренировок.", color = Muted, fontSize = 11.sp)
        return
    }
    val max = days.maxOf { it.second }.coerceAtLeast(1.0)
    Canvas(Modifier.fillMaxWidth().height(130.dp)) {
        val step = size.width / (days.size + 1)
        val points = days.mapIndexed { index, item ->
            Offset(step * (index + 1), size.height - (item.second / max).toFloat() * (size.height - 18.dp.toPx()))
        }
        points.zipWithNext().forEach { (a, b) -> drawLine(Accent, a, b, strokeWidth = 4.dp.toPx()) }
        points.forEach { point -> drawCircle(Lime, radius = 5.dp.toPx(), center = point) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        days.forEach { (date, value) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(date, color = Muted, fontSize = 8.sp)
                Text(value.toInt().toString(), color = White, fontSize = 8.sp)
            }
        }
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
        Text("${entry.weight} кг  ×  ${entry.reps} повторов  ×  ${entry.sets} подхода(ов)", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(SimpleDateFormat("dd.MM.yyyy  HH:mm", Locale.getDefault()).format(Date(entry.createdAt)), color = Muted, fontSize = 9.sp)
    }
}
@Composable private fun EmptyCard(message: String) {
    Text(message, Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(16.dp), color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
}
