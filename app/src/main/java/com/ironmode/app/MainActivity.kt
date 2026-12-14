package com.ironmode.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ironmode.app.data.IronDatabase
import com.ironmode.app.data.WorkoutEntry
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Bg = Color(0xFF090B0F)
private val Panel = Color(0xFF151922)
private val Accent = Color(0xFFFF4D36)
private val Muted = Color(0xFF9299A7)
private val White = Color(0xFFF4F5F7)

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
                NavigationBar(containerColor = Panel) {
                    val tabs = listOf(Triple("Главная", Icons.Default.Home, 0), Triple("Зал", Icons.Default.FitnessCenter, 1),
                        Triple("История", Icons.Default.History, 2), Triple("Профиль", Icons.Default.Person, 3))
                    tabs.forEach { (label, icon, index) ->
                        NavigationBarItem(selected == index, { selected = index }, icon = { Icon(icon, label) },
                            label = { Text(label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = Accent,
                                indicatorColor = Accent.copy(alpha = .14f), unselectedIconColor = Muted, unselectedTextColor = Muted))
                    }
                }
            }
        ) { padding ->
            when (selected) {
                0 -> HomeScreen(entries, Modifier.padding(padding)) { selected = 1 }
                1 -> TrainScreen(Modifier.padding(padding), onAdd)
                2 -> HistoryScreen(entries, Modifier.padding(padding), onDelete)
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
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("IRON MODE", color = White, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                    Text("DISCIPLINE BUILDS STRENGTH", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
                }
                Box(Modifier.size(44.dp).background(Accent, CircleShape), Alignment.Center) { Icon(Icons.Default.Bolt, null, tint = Color.White) }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(
                androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF29202A), Color(0xFF171B25))),
                RoundedCornerShape(24.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("ТВОЯ СЛЕДУЮЩАЯ\nВЕРСИЯ СИЛЬНЕЕ", color = White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 27.sp)
                Text("Каждый подход имеет значение.", color = Muted, fontSize = 13.sp)
                Button(onGoTrain, colors = ButtonDefaults.buttonColors(containerColor = Accent), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Начать тренировку", fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("ТРЕНИРОВОК", workouts.toString(), Modifier.weight(1f))
                StatCard("ЗАПИСЕЙ", entries.size.toString(), Modifier.weight(1f))
                StatCard("ОБЪЁМ", "${totalVolume.toInt()} кг", Modifier.weight(1f))
            }
        }
        item { SectionTitle("ПОСЛЕДНИЕ ПОДХОДЫ") }
        if (entries.isEmpty()) item { EmptyCard("Здесь появится твоя история. Запиши первый подход в разделе «Зал».") }
        else items(entries.take(4)) { EntryCard(it) }
    }
}

@Composable
private fun TrainScreen(modifier: Modifier, onAdd: (WorkoutEntry) -> Unit) {
    var exercise by remember { mutableStateOf("Жим лёжа") }
    var weight by remember { mutableStateOf("60") }
    var reps by remember { mutableStateOf("8") }
    var sets by remember { mutableStateOf("3") }
    var saved by remember { mutableStateOf(false) }
    val exercises = listOf("Жим лёжа", "Приседания", "Становая тяга", "Тяга верхнего блока", "Жим гантелей",
        "Разведения гантелей", "Подъём на бицепс", "Разгибание на трицепс", "Жим ногами", "Тяга горизонтального блока")
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("ТРЕНИРОВКА", color = White, fontSize = 25.sp, fontWeight = FontWeight.Black)
            Text("Фиксируй каждый рабочий подход", color = Muted)
        }
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("УПРАЖНЕНИЕ", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                var expanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton({ expanded = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text(exercise, Modifier.weight(1f), color = White); Text("⌄", color = Accent)
                    }
                    DropdownMenu(expanded, { expanded = false }) {
                        exercises.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { exercise = it; expanded = false }) }
                    }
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
                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("СОХРАНИТЬ ЗАПИСЬ", fontWeight = FontWeight.Bold)
                }
                if (saved) Text("Запись сохранена ✓", color = Color(0xFF7ED9A2), fontSize = 12.sp)
            }
        }
        item { EmptyCard("Записывай фактический вес, повторы и подходы. История сохранится на телефоне.") }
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
private fun HistoryScreen(entries: List<WorkoutEntry>, modifier: Modifier, onDelete: (Long) -> Unit) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("ИСТОРИЯ", color = White, fontSize = 25.sp, fontWeight = FontWeight.Black); Text("${entries.size} записей", color = Muted) }
        if (entries.isEmpty()) item { EmptyCard("Пока нет записей. После первой тренировки здесь появится журнал.") }
        items(entries, key = { it.id }) { entry ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { EntryCard(entry) }
                IconButton({ onDelete(entry.id) }) { Icon(Icons.Default.Delete, "Удалить", tint = Muted) }
            }
        }
    }
}

@Composable
private fun ProfileScreen(entries: List<WorkoutEntry>, modifier: Modifier, onAsk: () -> Unit) {
    val volume = entries.sumOf { it.weight * it.reps * it.sets }.toInt()
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("ПРОФИЛЬ", color = White, fontSize = 25.sp, fontWeight = FontWeight.Black)
        EmptyCard("Твои данные и настройки будут собраны здесь. Все записи хранятся локально на устройстве.")
        StatCard("ОБЩИЙ ТРЕНИРОВОЧНЫЙ ОБЪЁМ", "$volume кг", Modifier.fillMaxWidth())
        Button(onAsk, Modifier.fillMaxWidth().height(58.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent), shape = RoundedCornerShape(16.dp)) {
            Icon(Icons.Default.Chat, null); Spacer(Modifier.width(10.dp)); Text("СПРОСИТЬ CHATGPT", fontWeight = FontWeight.Bold)
        }
        Text("Откроется ChatGPT. Можно спросить о программе, технике, восстановлении и питании.", color = Muted, fontSize = 12.sp)
        Text("IRON MODE  •  VERSION 1.0.0", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(16.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, lineHeight = 12.sp)
        Text(value, color = White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
    }
}
@Composable private fun SectionTitle(title: String) {
    Text(title, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
}
@Composable private fun EntryCard(entry: WorkoutEntry) {
    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(entry.exercise, color = White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text("${entry.weight} кг  ×  ${entry.reps} повторов  ×  ${entry.sets} подхода(ов)", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(SimpleDateFormat("dd.MM.yyyy  HH:mm", Locale.getDefault()).format(Date(entry.createdAt)), color = Muted, fontSize = 10.sp)
    }
}
@Composable private fun EmptyCard(message: String) {
    Text(message, Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(16.dp), color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
}
