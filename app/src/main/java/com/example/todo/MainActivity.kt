package com.example.todo

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

// ---------------------------------------------------------------- Data

enum class Category(val label: String, val color: Color) {
    Personal("Pribadi", Color(0xFF6C8EF5)),
    Work("Kerja", Color(0xFF0F9D8A)),
    Shopping("Belanja", Color(0xFFE59A3B)),
    Study("Belajar", Color(0xFF9B6BE0))
}

enum class StatusFilter(val label: String) {
    All("Semua"), Active("Belum selesai"), Done("Selesai")
}

data class Todo(
    val id: Long,
    val title: String,
    val done: Boolean = false,
    val category: Category = Category.Personal,
    val dueDate: Long? = null // tengah malam UTC dari tanggal tenggat
)

private val Application.dataStore by preferencesDataStore(name = "todo")
private val TODOS_KEY = stringPreferencesKey("todos")

private fun encode(list: List<Todo>): String =
    JSONArray().apply {
        list.forEach {
            put(
                JSONObject()
                    .put("id", it.id)
                    .put("title", it.title)
                    .put("done", it.done)
                    .put("category", it.category.name)
                    .put("due", it.dueDate ?: JSONObject.NULL)
            )
        }
    }.toString()

private fun decode(raw: String): List<Todo> {
    val arr = JSONArray(raw)
    return List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        Todo(
            id = o.getLong("id"),
            title = o.getString("title"),
            done = o.optBoolean("done", false),
            category = runCatching { Category.valueOf(o.optString("category")) }
                .getOrDefault(Category.Personal),
            dueDate = if (o.isNull("due")) null else o.getLong("due")
        )
    }
}

class TodoViewModel(app: Application) : AndroidViewModel(app) {
    private val store = app.dataStore
    private var nextId = 1L
    val todos = mutableStateListOf<Todo>()

    init {
        viewModelScope.launch {
            val raw = store.data.first()[TODOS_KEY] ?: return@launch
            val saved = runCatching { decode(raw) }.getOrDefault(emptyList())
            todos.addAll(saved)
            nextId = (saved.maxOfOrNull { it.id } ?: 0L) + 1
        }
    }

    private fun save() {
        val snapshot = todos.toList()
        viewModelScope.launch { store.edit { it[TODOS_KEY] = encode(snapshot) } }
    }

    fun add(title: String, category: Category, dueDate: Long?) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        todos.add(0, Todo(nextId++, clean, category = category, dueDate = dueDate))
        save()
    }

    fun update(id: Long, title: String, category: Category, dueDate: Long?) {
        val clean = title.trim()
        val i = todos.indexOfFirst { it.id == id }
        if (i < 0 || clean.isEmpty()) return
        todos[i] = todos[i].copy(title = clean, category = category, dueDate = dueDate)
        save()
    }

    fun toggle(id: Long) {
        val i = todos.indexOfFirst { it.id == id }
        if (i >= 0) {
            todos[i] = todos[i].copy(done = !todos[i].done)
            save()
        }
    }

    fun remove(id: Long) {
        todos.removeAll { it.id == id }
        save()
    }

    fun clearDone() {
        todos.removeAll { it.done }
        save()
    }
}

// ---------------------------------------------------------------- Tanggal

private val idLocale = Locale("id", "ID")

private fun todayUtcMillis(): Long =
    LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun formatDue(ms: Long): String {
    val date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
    val today = LocalDate.now()
    return when (date) {
        today -> "Hari ini"
        today.plusDays(1) -> "Besok"
        else -> date.format(DateTimeFormatter.ofPattern("d MMM", idLocale))
    }
}

// ---------------------------------------------------------------- Tema

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    background = Color(0xFFF5F7F8),
    onBackground = Color(0xFF16222B),
    surface = Color.White,
    onSurface = Color(0xFF16222B),
    surfaceVariant = Color(0xFFE6ECEE),
    onSurfaceVariant = Color(0xFF5B6B75),
    error = Color(0xFFD64545)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4FD1C0),
    onPrimary = Color(0xFF00201C),
    background = Color(0xFF0E1417),
    onBackground = Color(0xFFE6EEF0),
    surface = Color(0xFF172025),
    onSurface = Color(0xFFE6EEF0),
    surfaceVariant = Color(0xFF243138),
    onSurfaceVariant = Color(0xFF9DB0B8),
    error = Color(0xFFFF8A80)
)

@Composable
fun TodoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}

// ---------------------------------------------------------------- Activity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TodoTheme { TodoScreen() }
        }
    }
}

// ---------------------------------------------------------------- Layar utama

@Composable
fun TodoScreen(vm: TodoViewModel = viewModel()) {
    var status by remember { mutableStateOf(StatusFilter.All) }
    var categoryFilter by remember { mutableStateOf<Category?>(null) }
    var sheetOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Todo?>(null) }

    val visible = vm.todos
        .filter {
            val okStatus = when (status) {
                StatusFilter.All -> true
                StatusFilter.Active -> !it.done
                StatusFilter.Done -> it.done
            }
            okStatus && (categoryFilter == null || it.category == categoryFilter)
        }
        .sortedWith(compareBy<Todo>({ it.done }, { it.dueDate ?: Long.MAX_VALUE }))
    val doneCount = vm.todos.count { it.done }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editing = null
                    sheetOpen = true
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Tugas baru", fontWeight = FontWeight.SemiBold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(20.dp)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 24.dp,
                bottom = padding.calculateBottomPadding() + 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Header(done = doneCount, total = vm.todos.size) }
            item {
                ChipRow {
                    StatusFilter.entries.forEach { f ->
                        Chip(f.label, status == f) { status = f }
                    }
                }
            }
            item {
                ChipRow {
                    Chip("Semua kategori", categoryFilter == null) { categoryFilter = null }
                    Category.entries.forEach { c ->
                        Chip(c.label, categoryFilter == c) { categoryFilter = c }
                    }
                }
            }
            if (visible.isEmpty()) {
                item { EmptyState(status, categoryFilter, hasAny = vm.todos.isNotEmpty()) }
            }
            items(visible, key = { it.id }) { todo ->
                TodoRow(
                    todo = todo,
                    onToggle = { vm.toggle(todo.id) },
                    onEdit = {
                        editing = todo
                        sheetOpen = true
                    },
                    onDelete = { vm.remove(todo.id) },
                    modifier = Modifier.animateItem()
                )
            }
            if (doneCount > 0 && status != StatusFilter.Active) {
                item {
                    TextButton(onClick = vm::clearDone) {
                        Text("Hapus semua yang selesai", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (sheetOpen) {
        TaskSheet(
            initial = editing,
            onDismiss = { sheetOpen = false },
            onSave = { title, category, due ->
                val current = editing
                if (current == null) vm.add(title, category, due)
                else vm.update(current.id, title, category, due)
            }
        )
    }
}

// ---------------------------------------------------------------- Komponen

@Composable
private fun Header(done: Int, total: Int) {
    val target = if (total == 0) 0f else done.toFloat() / total
    val progress by animateFloatAsState(target, label = "progress")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Hari ini",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (total == 0) "Belum ada tugas" else "$done dari $total tugas selesai",
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ProgressRing(progress)
    }
}

@Composable
private fun ProgressRing(progress: Float) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val bar = MaterialTheme.colorScheme.primary
    Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 8.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = track, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = bar, startAngle = -90f, sweepAngle = 360f * progress, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            "${(progress * 100).toInt()}%",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun ChipRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(50),
        border = null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

@Composable
private fun TodoRow(
    todo: Todo,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            if (it == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else false
        }
    )
    val due = todo.dueDate
    val overdue = due != null && !todo.done && due < todayUtcMillis()

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f))
                    .padding(end = 22.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Hapus",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    ) {
        Surface(
            onClick = onEdit,
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(start = 8.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggle),
                    contentAlignment = Alignment.Center
                ) {
                    CheckCircle(checked = todo.done)
                }
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        todo.title,
                        fontSize = 16.sp,
                        textDecoration = if (todo.done) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (todo.done)
                            MaterialTheme.colorScheme.onSurfaceVariant
                        else
                            MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(todo.category.color)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            todo.category.label,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (due != null) {
                            Spacer(Modifier.width(14.dp))
                            Text(
                                if (overdue) "Lewat ${formatDue(due)}" else formatDue(due),
                                fontSize = 12.sp,
                                fontWeight = if (overdue) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (overdue)
                                    MaterialTheme.colorScheme.error
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckCircle(checked: Boolean) {
    val fill by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "fill"
    )
    val stroke by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        label = "stroke"
    )
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(fill)
            .border(2.dp, stroke, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun EmptyState(status: StatusFilter, category: Category?, hasAny: Boolean) {
    val (title, body) = when {
        !hasAny -> "Belum ada tugas" to "Ketuk Tugas baru untuk menambahkan yang pertama."
        status == StatusFilter.Done -> "Belum ada yang selesai" to "Ketuk lingkaran di tugas untuk menandainya selesai."
        status == StatusFilter.Active && category == null -> "Semua tugas selesai" to "Tambahkan tugas baru kapan saja."
        else -> "Tidak ada tugas di sini" to "Ubah filter atau tambahkan tugas baru."
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            body,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskSheet(
    initial: Todo?,
    onDismiss: () -> Unit,
    onSave: (String, Category, Long?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember { mutableStateOf(initial?.title ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: Category.Personal) }
    var due by remember { mutableStateOf(initial?.dueDate) }
    var showPicker by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }

    fun submit() {
        if (text.isNotBlank()) {
            onSave(text, category, due)
            onDismiss()
        }
    }

    LaunchedEffect(Unit) { if (initial == null) focus.requestFocus() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Text(
                if (initial == null) "Tugas baru" else "Edit tugas",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Apa yang mau diselesaikan?") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "Kategori",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            ChipRow {
                Category.entries.forEach { c ->
                    Chip(c.label, category == c) { category = c }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "Tenggat",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            val currentDue = due
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = { showPicker = true },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (currentDue == null) "Pilih tanggal" else formatDue(currentDue))
                }
                if (currentDue != null) {
                    TextButton(onClick = { due = null }) { Text("Hapus tenggat") }
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { submit() },
                enabled = text.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    if (initial == null) "Tambah tugas" else "Simpan perubahan",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showPicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = due)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    due = pickerState.selectedDateMillis
                    showPicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
