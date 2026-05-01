package com.example.kawaii_memo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.animation.core.*
import androidx.annotation.DrawableRes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.graphicsLayer
import android.content.Context
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.TypeAdapter
import com.google.gson.reflect.TypeToken
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonWriter
import com.example.kawaii_memo.ui.theme.KawaiiMemoTheme
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KawaiiMemoTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    KawaiiMemoApp(this)
                }
            }
        }
    }
}

// Simple storage helpers for Kawaii Memo
object KawaiiStorage {
    private const val PREFS_NAME = "kawaii_memo_prefs"
    private const val TASKS_KEY = "tasks"
    private const val NOTES_KEY = "notes"

    private val gson: Gson = GsonBuilder()
        .registerTypeAdapter(LocalDate::class.java, object : TypeAdapter<LocalDate>() {
            override fun write(out: JsonWriter, value: LocalDate) { out.value(value.toString()) }
            override fun read(`in`: JsonReader): LocalDate = LocalDate.parse(`in`.nextString())
        })
        .registerTypeAdapter(LocalDateTime::class.java, object : TypeAdapter<LocalDateTime>() {
            override fun write(out: JsonWriter, value: LocalDateTime) { out.value(value.toString()) }
            override fun read(`in`: JsonReader): LocalDateTime = LocalDateTime.parse(`in`.nextString())
        })
        .create()

    fun saveTasks(context: Context, tasks: List<KawaiiMemoTask>) {
        val json = gson.toJson(tasks)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(TASKS_KEY, json).apply()
    }

    fun loadTasks(context: Context): List<KawaiiMemoTask> {
        val json = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(TASKS_KEY, null) ?: return emptyList()
        val type = object : TypeToken<List<KawaiiMemoTask>>() {}.type
        return gson.fromJson(json, type)
    }

    fun saveNotes(context: Context, notes: List<KawaiiNote>) {
        val json = gson.toJson(notes)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(NOTES_KEY, json).apply()
    }

    fun loadNotes(context: Context): List<KawaiiNote> {
        val json = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(NOTES_KEY, null) ?: return emptyList()
        val type = object : TypeToken<List<KawaiiNote>>() {}.type
        return gson.fromJson(json, type)
    }
}

sealed class BottomTab(
    val title: String,
    val icon: ImageVector
) {
    object Tasks : BottomTab("Tasks", Icons.Default.List)
    object Today : BottomTab("Home", Icons.Default.Home)
    object Notes : BottomTab("Notes", Icons.Default.Edit)
}

data class KawaiiMemoTask(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val date: LocalDate,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now(),
    val completed: Boolean = false
)

data class KawaiiNote(
    val id: String = UUID.randomUUID().toString(),
    val content: String,
    val timestamp: LocalDateTime = LocalDateTime.now()
)

@Composable
fun BouncingKawaiiCharacter(
    @DrawableRes drawableId: Int,
    modifier: Modifier = Modifier,
    size: Dp = 80.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "kawaii_animation")
    
    val dy by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = SineWaveEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bounce"
    )

    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = SineWaveEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val rotation by infiniteTransition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rotation"
    )

    Image(
        painter = painterResource(id = drawableId),
        contentDescription = "Kawaii Character",
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = dy * density
                scaleX = scale
                scaleY = scale
                rotationZ = rotation
            }
    )
}

private val SineWaveEasing = Easing { fraction ->
    kotlin.math.sin(fraction * kotlin.math.PI.toFloat() / 1f)
}

@Composable
fun KawaiiMemoApp(context: Context) {
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
    
    // Initialize lists from storage
    val tasks = remember { 
        mutableStateListOf<KawaiiMemoTask>().apply { 
            addAll(KawaiiStorage.loadTasks(context)) 
        } 
    }
    val notes = remember { 
        mutableStateListOf<KawaiiNote>().apply { 
            addAll(KawaiiStorage.loadNotes(context)) 
        } 
    }
    
    // Save data whenever it changes
    // Using a derived state to trigger saving on any list change
    LaunchedEffect(tasks.toList()) {
        KawaiiStorage.saveTasks(context, tasks)
    }
    LaunchedEffect(notes.toList()) {
        KawaiiStorage.saveNotes(context, notes)
    }

    val onTaskToggle: (KawaiiMemoTask) -> Unit = { task ->
        val index = tasks.indexOfFirst { it.id == task.id }
        if (index != -1) {
            tasks[index] = tasks[index].copy(completed = !tasks[index].completed)
        }
    }
    
    val onTaskDelete: (KawaiiMemoTask) -> Unit = { task ->
        tasks.removeIf { it.id == task.id }
    }
    
    val onNoteDelete: (KawaiiNote) -> Unit = { note ->
        notes.removeIf { it.id == note.id }
    }

    val onClearCompleted: () -> Unit = {
        tasks.removeIf { it.completed }
    }

    var showTaskDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<KawaiiMemoTask?>(null) }
    var editingNote by remember { mutableStateOf<KawaiiNote?>(null) }

    val scope = rememberCoroutineScope()

    Scaffold(
        bottomBar = {
            CustomBottomNavigation(pagerState.currentPage) { index ->
                scope.launch {
                    pagerState.animateScrollToPage(index)
                }
            }
        },
        floatingActionButton = {
            if (pagerState.currentPage != 1) {
                FloatingActionButton(
                    onClick = { 
                        if (pagerState.currentPage == 0) {
                            editingTask = null
                            showTaskDialog = true
                        } else {
                            editingNote = null
                            showNoteDialog = true
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add New")
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> TasksScreen(
                        tasks, 
                        onTaskToggle, 
                        onTaskDelete, 
                        onTaskEdit = { 
                            editingTask = it
                            showTaskDialog = true
                        },
                        onClearCompleted = onClearCompleted
                    )
                    1 -> TodayScreen(tasks, onTaskToggle)
                    2 -> NotesScreen(
                        notes, 
                        onNoteDelete,
                        onNoteEdit = {
                            editingNote = it
                            showNoteDialog = true
                        }
                    )
                }
            }
        }

        if (showTaskDialog) {
            TaskDialog(
                task = editingTask,
                onDismiss = { showTaskDialog = false },
                onSave = { title, description ->
                    if (editingTask == null) {
                        tasks.add(KawaiiMemoTask(title = title, description = description, date = LocalDate.now()))
                    } else {
                        val index = tasks.indexOfFirst { it.id == editingTask!!.id }
                        if (index != -1) {
                            tasks[index] = tasks[index].copy(title = title, description = description, updatedAt = LocalDateTime.now())
                        }
                    }
                    showTaskDialog = false
                }
            )
        }

        if (showNoteDialog) {
            NoteDialog(
                note = editingNote,
                onDismiss = { showNoteDialog = false },
                onSave = { content ->
                    if (editingNote == null) {
                        notes.add(KawaiiNote(content = content))
                    } else {
                        val index = notes.indexOfFirst { it.id == editingNote!!.id }
                        if (index != -1) {
                            notes[index] = notes[index].copy(content = content, timestamp = LocalDateTime.now())
                        }
                    }
                    showNoteDialog = false
                }
            )
        }
    }
}

@Composable
fun CustomBottomNavigation(
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val tabs = listOf(BottomTab.Tasks, BottomTab.Today, BottomTab.Notes)
    
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        shadowElevation = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = selectedIndex == index
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelect(index) }
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.title,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                        modifier = Modifier.size(if (isSelected) 32.dp else 26.dp)
                    )
                    if (isSelected) {
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TaskProgressBar(progress: Float) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Daily Progress",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                fontWeight = FontWeight.Bold
            )
            Text(
                "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape),
            color = MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
        )
    }
}

@Composable
fun TodayScreen(tasks: List<KawaiiMemoTask>, onTaskToggle: (KawaiiMemoTask) -> Unit) {
    val today = LocalDate.now()
    val todayTasks = tasks.filter { it.date == today }
    val progress = if (todayTasks.isEmpty()) 0f else todayTasks.count { it.completed }.toFloat() / todayTasks.size
    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    
    // Random status message logic
    val statusPairs = remember {
        listOf(
            "You're doing amazing! \u2728" to "Every small victory counts toward your dreams.",
            "Keep shining bright! \uD83C\uDF1F" to "Your unique light makes the world a better place.",
            "Focus on the good! \uD83C\uDF38" to "Even on cloudy days, there's a reason to smile.",
            "Believe in yourself! \uD83D\uDC96" to "You have the power to create the life you love.",
            "Small steps every day! \uD83C\uDF08" to "Progress is progress, no matter how tiny it is.",
            "Make today wonderful! \u2601\ufe0f" to "Take a deep breath and enjoy this beautiful moment.",
            "You are a star! \uD83D\uDE80" to "The sky isn't the limit, it's just the beginning!"
        )
    }
    val selectedStatus = remember { statusPairs.random() }
    
    LaunchedEffect(Unit) {
        while(true) {
            kotlinx.coroutines.delay(1000)
            currentTime = LocalTime.now()
        }
    }

    val greeting = when (currentTime.hour) {
        in 5..11 -> "Good Morning!"
        in 12..17 -> "Good Afternoon!"
        in 18..21 -> "Good Evening!"
        else -> "Sweet Dreams!"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            InfoCard(
                modifier = Modifier.weight(1.1f),
                title = currentTime.format(DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)),
                subtitle = "Current Time"
            )
            InfoCard(
                modifier = Modifier.weight(0.9f),
                title = today.dayOfMonth.toString(),
                subtitle = today.month.name.lowercase().replaceFirstChar { it.uppercase() }
            )
        }

        Spacer(Modifier.height(28.dp))

        KawaiiCard(
            modifier = Modifier.fillMaxWidth(),
            title = "Today's Tasks (${todayTasks.size})"
        ) {
            if (todayTasks.isEmpty()) {
                Box(modifier = Modifier.padding(40.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "No tasks for today! \uD83C\uDF38",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else {
                Column {
                    Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                        TaskProgressBar(progress)
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                        items(todayTasks, key = { it.id }) { task ->
                            TaskItemMini(task, onToggle = { onTaskToggle(task) })
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        KawaiiCard(
            modifier = Modifier.fillMaxWidth(),
            title = greeting
        ) {
            Row(
                modifier = Modifier.padding(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        selectedStatus.first,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        selectedStatus.second,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                BouncingKawaiiCharacter(
                    drawableId = R.drawable.daily_character,
                    size = 80.dp
                )
            }
        }
    }
}

@Composable
fun TasksScreen(
    tasks: List<KawaiiMemoTask>,
    onTaskToggle: (KawaiiMemoTask) -> Unit,
    onTaskDelete: (KawaiiMemoTask) -> Unit,
    onTaskEdit: (KawaiiMemoTask) -> Unit,
    onClearCompleted: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Task List",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = (-1).sp
            )
            
            if (tasks.any { it.completed }) {
                TextButton(onClick = onClearCompleted) {
                    Text("Clear Done", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        if (tasks.isEmpty()) {
            Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    "Nothing here yet... \u2728",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(tasks, key = { it.id }) { task ->
                    TaskCardFull(
                        task = task,
                        onToggle = { onTaskToggle(task) },
                        onDelete = { onTaskDelete(task) },
                        onEdit = { onTaskEdit(task) }
                    )
                }
            }
        }
    }
}

@Composable
fun NotesScreen(
    notes: List<KawaiiNote>, 
    onNoteDelete: (KawaiiNote) -> Unit,
    onNoteEdit: (KawaiiNote) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Text(
            "My Notes",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = (-1).sp
        )
        
        Spacer(Modifier.height(24.dp))
        
        if (notes.isEmpty()) {
            Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    "Write down your thoughts... \uD83D\uDCDD",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(notes, key = { it.id }) { note ->
                    NoteCard(note, onDelete = { onNoteDelete(note) }, onClick = { onNoteEdit(note) })
                }
            }
        }
    }
}

@Composable
fun NoteCard(note: KawaiiNote, onDelete: () -> Unit, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    note.timestamp.format(DateTimeFormatter.ofPattern("HH:mm, dd MMM", Locale.ENGLISH)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                note.content,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun InfoCard(modifier: Modifier = Modifier, title: String, subtitle: String) {
    Surface(
        modifier = modifier.height(110.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(30.dp),
        tonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = subtitle,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun KawaiiCard(
    modifier: Modifier = Modifier,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(32.dp),
        tonalElevation = 2.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    .padding(horizontal = 24.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 2.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Icon(
                        Icons.Default.Star, 
                        contentDescription = null, 
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            content()
        }
    }
}

@Composable
fun TaskItemMini(task: KawaiiMemoTask, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = task.completed,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.secondary,
                uncheckedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            )
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = task.title,
            style = TextStyle(
                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                fontSize = 16.sp
            ),
            color = if (task.completed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun TaskCardFull(task: KawaiiMemoTask, onToggle: () -> Unit, onDelete: () -> Unit, onEdit: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onEdit() },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    task.title, 
                    fontWeight = FontWeight.Bold, 
                    fontSize = 20.sp, 
                    color = MaterialTheme.colorScheme.onSurface,
                    style = TextStyle(textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None)
                )
                if (task.description.isNotBlank()) {
                    Text(task.description, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        task.date.format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.ENGLISH)),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Checkbox(
                checked = task.completed,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.secondary)
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f))
            }
        }
    }
}

@Composable
fun TaskDialog(
    task: KawaiiMemoTask? = null,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember { mutableStateOf(task?.title ?: "") }
    var description by remember { mutableStateOf(task?.description ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (task == null) "New Task \u2728" else "Edit Task \u2728", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("What to do?") },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = { Text("Notes (optional)") },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onSave(title, description) },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text(if (task == null) "Add Task" else "Save Changes", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
            }
        }
    )
}

@Composable
fun NoteDialog(
    note: KawaiiNote? = null,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var content by remember { mutableStateOf(note?.content ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (note == null) "New Note \uD83D\uDCDD" else "Edit Note \uD83D\uDCDD", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black) },
        text = {
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("Write your thoughts...") },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().height(150.dp)
            )
        },
        confirmButton = {
            Button(
                onClick = { if (content.isNotBlank()) onSave(content) },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text(if (note == null) "Save Note" else "Save Changes", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
            }
        }
    )
}
