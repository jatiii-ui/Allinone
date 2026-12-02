package com.example.allinone

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.allinone.data.*
import com.example.allinone.ui.InfoViewModel
import com.example.allinone.ui.TaskViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val db = AppDatabase.get(this)
        setContent { AllInOneApp(db) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllInOneApp(db: AppDatabase) {
    val context = LocalContext.current
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dark ->
            androidx.compose.material3.dynamicDarkColorScheme(context)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            androidx.compose.material3.dynamicLightColorScheme(context)
        dark -> androidx.compose.material3.darkColorScheme()
        else -> androidx.compose.material3.lightColorScheme()
    }

    MaterialTheme(colorScheme = colorScheme) {
        val tabs = listOf("Информация", "Дела", "Свободен")
        var selectedTab by rememberSaveable { mutableIntStateOf(0) }

        Scaffold(
            topBar = {
                Column {
                    CenterAlignedTopAppBar(
                        title = { Text("Всё в одном") },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                    PrimaryTabRow(selectedTabIndex = selectedTab) {
                        tabs.forEachIndexed { i, title ->
                            Tab(
                                selected = selectedTab == i,
                                onClick = { selectedTab = i },
                                text = { Text(title) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                when (selectedTab) {
                    0 -> InfoScreen(db.infoDao())
                    1 -> TasksScreen(db.taskDao())
                    2 -> FreeScreen(db.taskDao())
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreen(dao: InfoDao) {
    val vm: InfoViewModel = viewModel(factory = InfoViewModel.factory(dao))
    val entries by vm.entries.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        if (entries.isEmpty()) {
            EmptyState(
                icon = Icons.Default.Info,
                text = "Здесь будут ваши заметки и фото.\nНажмите «+», чтобы добавить."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(entries, key = { it.id }) { entry ->
                    InfoCard(entry) { vm.delete(entry) }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) { Icon(Icons.Default.Add, contentDescription = "Добавить") }
    }

    if (showAdd) {
        AddInfoDialog(
            onDismiss = { showAdd = false },
            onAdd = { text, uri -> vm.add(text, uri); showAdd = false }
        )
    }
}

@Composable
fun InfoCard(entry: InfoEntry, onDelete: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatDate(entry.createdAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Delete, "Удалить",
                        tint = MaterialTheme.colorScheme.error)
                }
            }
            entry.imageUri?.let {
                AsyncImage(
                    model = it,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .clip(MaterialTheme.shapes.medium),
                    contentScale = ContentScale.Crop
                )
            }
            if (entry.text.isNotBlank()) {
                Text(entry.text, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddInfoDialog(onDismiss: () -> Unit, onAdd: (String, String?) -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var uri by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { picked ->
        if (picked != null) {
            context.contentResolver.takePersistableUriPermission(
                picked, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            uri = picked.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новая запись") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Текст") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("image/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Photo, null); Spacer(Modifier.width(8.dp))
                    Text(if (uri == null) "Прикрепить фото" else "Фото выбрано")
                }
                uri?.let {
                    AsyncImage(
                        model = it,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().height(140.dp)
                            .clip(MaterialTheme.shapes.medium),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(text, uri) },
                enabled = text.isNotBlank() || uri != null
            ) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
fun TasksScreen(dao: TaskDao) {
    val vm: TaskViewModel = viewModel(factory = TaskViewModel.factory(dao))
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        if (tasks.isEmpty()) {
            EmptyState(Icons.Default.CheckCircle, "Список дел пуст.\nНажмите «+», чтобы добавить.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    ) {
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.RadioButtonUnchecked, null,
                                tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Text(task.title, Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge)
                            IconButton(onClick = { vm.delete(task) }) {
                                Icon(Icons.Default.Delete, "Удалить",
                                    tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) { Icon(Icons.Default.Add, "Добавить") }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Новое дело") },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Что нужно сделать?") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { vm.add(title); showAdd = false },
                    enabled = title.isNotBlank()
                ) { Text("Добавить") }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
fun FreeScreen(dao: TaskDao) {
    val vm: TaskViewModel = viewModel(factory = TaskViewModel.factory(dao))
    val tasks by vm.tasks.collectAsStateWithLifecycle()

    var minutes by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<Pair<TaskItem, Int>?>(null) }

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (result == null) {
            Spacer(Modifier.height(24.dp))
            Icon(Icons.Default.Timer, null,
                modifier = Modifier.size(84.dp),
                tint = MaterialTheme.colorScheme.primary)
            Text("Свободен", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Сколько у вас минут?",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = minutes,
                onValueChange = { s -> minutes = s.filter(Char::isDigit).take(4) },
                label = { Text("Минуты") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                ),
                modifier = Modifier.fillMaxWidth(0.7f)
            )

            Button(
                onClick = {
                    val n = minutes.toIntOrNull() ?: 0
                    if (tasks.isNotEmpty()) result = tasks.random() to n
                },
                enabled = minutes.toIntOrNull() != null && tasks.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(0.7f).height(56.dp)
            ) { Text("Свободен", style = MaterialTheme.typography.titleMedium) }

            if (tasks.isEmpty()) {
                Text(
                    "Сначала добавьте дела во вкладке «Дела»",
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val (task, mins) = result!!
            BoxAnimationTask(task, mins)
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = { result = null; minutes = "" }) {
                Icon(Icons.Default.Refresh, null)
                Spacer(Modifier.width(8.dp))
                Text("Ещё раз")
            }
        }
    }
}

@Composable
fun BoxAnimationTask(task: TaskItem, minutes: Int) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(task.id) { visible = true }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.15f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ), label = "scale"
    )
    val rotation by animateFloatAsState(
        targetValue = if (visible) 0f else -35f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "rot"
    )
    val alpha by animateFloatAsState(if (visible) 1f else 0f, label = "alpha")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationX = rotation
                this.alpha = alpha
            },
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            Modifier.fillMaxWidth().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Inbox, null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.height(12.dp))
            Text("У вас свободно $minutes мин.",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.height(8.dp))
            Text(
                task.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun EmptyState(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text(text, textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun formatDate(ts: Long): String =
    SimpleDateFormat("dd.MM.yyyy  HH:mm", Locale.getDefault()).format(Date(ts))
