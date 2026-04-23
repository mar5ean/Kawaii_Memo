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
                    KawaiiMemoApp()
                }
            }
        }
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

class KawaiiMemoTask(
    val id: String = UUID.randomUUID().toString(),
    var title: String,
    var description: String = "",
    var date: LocalDate,
    var createdAt: LocalDateTime = LocalDateTime.now(),
    var updatedAt: LocalDateTime = LocalDateTime.now(),
    completed: Boolean = false
) {
    var completed by mutableStateOf(completed)
}

class KawaiiNote(
    val id: String = UUID.randomUUID().toString(),
    var content: String,
    var timestamp: LocalDateTime = LocalDateTime.now()
)

@Composable
fun KawaiiMemoApp() {
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
    val tasks = remember { mutableStateListOf<KawaiiMemoTask>() }
    val notes = remember { mutableStateListOf<KawaiiNote>() }
    var showAddDialog by remember { mutableStateOf(false) }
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
                    onClick = { showAddDialog = true },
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
                    0 -> TasksScreen(tasks)
                    1 -> TodayScreen(tasks)
                    2 -> NotesScreen(notes)
                }
            }
        }

        if (showAddDialog) {
            if (pagerState.currentPage == 0) {
                CreateTaskDialog(
                    onDismiss = { showAddDialog = false },
                    onSave = { 
                        tasks.add(it)
                        showAddDialog = false
                    }
                )
            } else if (pagerState.currentPage == 2) {
                CreateNoteDialog(
                    onDismiss = { showAddDialog = false },
                    onSave = { 
                        notes.add(it)
                        showAddDialog = false
                    }
                )
            }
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
fun TodayScreen(tasks: MutableList<KawaiiMemoTask>) {
    val today = LocalDate.now()
    val todayTasks = tasks.filter { it.date == today }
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
                title = currentTime.format(DateTimeFormatter.ofPattern("HH:mm")),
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
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(todayTasks) { task ->
                        TaskItemMini(task)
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
                Surface(
                    modifier = Modifier.size(80.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Transparent
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.daily_character),
                        contentDescription = "Kawaii Character",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
fun TasksScreen(tasks: MutableList<KawaiiMemoTask>) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Text(
            "Task List",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = (-1).sp
        )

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
                items(tasks) { task ->
                    TaskCardFull(task, onDelete = { tasks.remove(task) })
                }
            }
        }
    }
}

@Composable
fun NotesScreen(notes: MutableList<KawaiiNote>) {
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
                items(notes) { note ->
                    NoteCard(note, onDelete = { notes.remove(note) })
                }
            }
        }
    }
}

@Composable
fun NoteCard(note: KawaiiNote, onDelete: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    note.timestamp.format(DateTimeFormatter.ofPattern("HH:mm, dd MMM")),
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
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 2.sp
                )
            }
            content()
        }
    }
}

@Composable
fun TaskItemMini(task: KawaiiMemoTask) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = task.completed,
            onCheckedChange = { task.completed = it },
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
fun TaskCardFull(task: KawaiiMemoTask, onDelete: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(task.title, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)
                if (task.description.isNotBlank()) {
                    Text(task.description, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        task.date.format(DateTimeFormatter.ofPattern("EEEE, d MMM")),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Checkbox(
                checked = task.completed,
                onCheckedChange = { task.completed = it },
                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.secondary)
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f))
            }
        }
    }
}

@Composable
fun CreateTaskDialog(onDismiss: () -> Unit, onSave: (KawaiiMemoTask) -> Unit) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("New Task \u2728", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black) },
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
                onClick = { if (title.isNotBlank()) onSave(KawaiiMemoTask(title = title, description = description, date = LocalDate.now())) },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text("Add Task", fontWeight = FontWeight.Black)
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
fun CreateNoteDialog(onDismiss: () -> Unit, onSave: (KawaiiNote) -> Unit) {
    var content by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("New Note \uD83D\uDCDD", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black) },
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
                onClick = { if (content.isNotBlank()) onSave(KawaiiNote(content = content)) },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text("Save Note", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
            }
        }
    )
}
