package com.example.todo

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.random.Random
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

// ---------------------------------------------------------------- Data

enum class NoteKind(val label: String) {
    Quote("Quote"), Wish("Harapan")
}

enum class PaperColor(val color: Color) {
    Yellow(Color(0xFFFFF1A8)),
    Pink(Color(0xFFFFD3DC)),
    Mint(Color(0xFFCFEFD9)),
    Sky(Color(0xFFCFE3F7))
}

data class WallNote(
    val id: Long,
    val kind: NoteKind,
    val text: String,
    val author: String = "",
    val paper: PaperColor = PaperColor.Yellow,
    val tilt: Float = 0f
)

private val Application.wallStore by preferencesDataStore(name = "wall")
private val WALL_KEY = stringPreferencesKey("notes")

private fun encodeNotes(list: List<WallNote>): String =
    JSONArray().apply {
        list.forEach {
            put(
                JSONObject()
                    .put("id", it.id)
                    .put("kind", it.kind.name)
                    .put("text", it.text)
                    .put("author", it.author)
                    .put("paper", it.paper.name)
                    .put("tilt", it.tilt.toDouble())
            )
        }
    }.toString()

private fun decodeNotes(raw: String): List<WallNote> {
    val arr = JSONArray(raw)
    return List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        WallNote(
            id = o.getLong("id"),
            kind = runCatching { NoteKind.valueOf(o.optString("kind")) }.getOrDefault(NoteKind.Quote),
            text = o.getString("text"),
            author = o.optString("author", ""),
            paper = runCatching { PaperColor.valueOf(o.optString("paper")) }.getOrDefault(PaperColor.Yellow),
            tilt = o.optDouble("tilt", 0.0).toFloat()
        )
    }
}

class WallViewModel(app: Application) : AndroidViewModel(app) {
    private val store = app.wallStore
    private var nextId = 1L
    val notes = mutableStateListOf<WallNote>()

    init {
        viewModelScope.launch {
            val raw = store.data.first()[WALL_KEY] ?: return@launch
            val saved = runCatching { decodeNotes(raw) }.getOrDefault(emptyList())
            notes.addAll(saved)
            nextId = (saved.maxOfOrNull { it.id } ?: 0L) + 1
        }
    }

    private fun save() {
        val snapshot = notes.toList()
        viewModelScope.launch { store.edit { it[WALL_KEY] = encodeNotes(snapshot) } }
    }

    private fun randomTilt(): Float {
        val t = Random.nextFloat() * 3f + 1f // 1 sampai 4 derajat
        return if (Random.nextBoolean()) t else -t
    }

    fun add(kind: NoteKind, text: String, author: String, paper: PaperColor) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        notes.add(0, WallNote(nextId++, kind, clean, author.trim(), paper, randomTilt()))
        save()
    }

    fun update(id: Long, kind: NoteKind, text: String, author: String, paper: PaperColor) {
        val clean = text.trim()
        val i = notes.indexOfFirst { it.id == id }
        if (i < 0 || clean.isEmpty()) return
        notes[i] = notes[i].copy(kind = kind, text = clean, author = author.trim(), paper = paper)
        save()
    }

    fun remove(id: Long) {
        notes.removeAll { it.id == id }
        save()
    }
}

// ---------------------------------------------------------------- Layar dinding

@Composable
fun WallScreen(vm: WallViewModel = viewModel()) {
    var sheetOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<WallNote?>(null) }

    val dark = isSystemInDarkTheme()
    val wallTop = if (dark) Color(0xFF2E2A26) else Color(0xFFEFE9DD)
    val wallBottom = if (dark) Color(0xFF1B1916) else Color(0xFFDCD3C1)
    val wallText = if (dark) Color(0xFFEDE6DA) else Color(0xFF3A342B)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(wallTop, wallBottom)))
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = {
                        editing = null
                        sheetOpen = true
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Tempel kertas", fontWeight = FontWeight.SemiBold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(20.dp)
                )
            }
        ) { padding ->
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = padding.calculateTopPadding() + 24.dp,
                    bottom = padding.calculateBottomPadding() + 104.dp
                ),
                verticalItemSpacing = 22.dp,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    WallHeader(count = vm.notes.size, textColor = wallText)
                }
                if (vm.notes.isEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 56.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Dinding masih kosong",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = wallText
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Tempel quote atau harapan pertamamu dengan tombol di bawah.",
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                color = wallText.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
                items(vm.notes, key = { it.id }) { note ->
                    PaperNote(
                        note = note,
                        onClick = {
                            editing = note
                            sheetOpen = true
                        },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    if (sheetOpen) {
        WallSheet(
            initial = editing,
            onDismiss = { sheetOpen = false },
            onSave = { kind, text, author, paper ->
                val current = editing
                if (current == null) vm.add(kind, text, author, paper)
                else vm.update(current.id, kind, text, author, paper)
            },
            onDelete = { editing?.let { vm.remove(it.id) } }
        )
    }
}

@Composable
private fun WallHeader(count: Int, textColor: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            "Dinding",
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (count == 0) "Quote dan harapan yang kamu tempel ada di sini."
            else "$count kertas menempel di dinding",
            fontSize = 15.sp,
            color = textColor.copy(alpha = 0.7f)
        )
    }
}

// ---------------------------------------------------------------- Kertas dan paku

@Composable
private fun PaperNote(note: WallNote, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ink = Color(0xFF2F2A24)
    val shape = RoundedCornerShape(2.dp)

    Box(modifier = modifier.rotate(note.tilt)) {
        Column(
            modifier = Modifier
                .padding(top = 8.dp)
                .shadow(6.dp, shape)
                .background(note.paper.color, shape)
                .clickable(onClick = onClick)
                .padding(start = 16.dp, end = 16.dp, top = 30.dp, bottom = 18.dp)
        ) {
            if (note.kind == NoteKind.Quote) {
                Text(
                    note.text,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 17.sp,
                    lineHeight = 24.sp,
                    color = ink
                )
                if (note.author.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "\u2014 ${note.author}",
                        fontSize = 13.sp,
                        color = ink.copy(alpha = 0.7f)
                    )
                }
            } else {
                Text(
                    "Harapan",
                    fontSize = 12.sp,
                    color = ink.copy(alpha = 0.6f)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    note.text,
                    fontFamily = FontFamily.Cursive,
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    color = ink
                )
            }
        }
        Nail(Modifier.align(Alignment.TopCenter).offset(y = 8.dp))
    }
}

@Composable
private fun Nail(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val center = Offset(size.width / 2, size.height / 2)
        drawCircle(
            color = Color.Black.copy(alpha = 0.28f),
            radius = 7.dp.toPx(),
            center = center + Offset(1.5.dp.toPx(), 2.5.dp.toPx())
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE3E6E9), Color(0xFF666C73)),
                center = center - Offset(2.dp.toPx(), 2.dp.toPx()),
                radius = 9.dp.toPx()
            ),
            radius = 6.5.dp.toPx(),
            center = center
        )
    }
}

// ---------------------------------------------------------------- Form tempel kertas

@Composable
private fun WallChip(label: String, selected: Boolean, onClick: () -> Unit) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WallSheet(
    initial: WallNote?,
    onDismiss: () -> Unit,
    onSave: (NoteKind, String, String, PaperColor) -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var kind by remember { mutableStateOf(initial?.kind ?: NoteKind.Quote) }
    var text by remember { mutableStateOf(initial?.text ?: "") }
    var author by remember { mutableStateOf(initial?.author ?: "") }
    var paper by remember { mutableStateOf(initial?.paper ?: PaperColor.Yellow) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
        focusedBorderColor = MaterialTheme.colorScheme.primary
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Text(
                if (initial == null) "Tempel kertas" else "Edit kertas",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoteKind.entries.forEach { k ->
                    WallChip(k.label, kind == k) { kind = k }
                }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = {
                    Text(if (kind == NoteKind.Quote) "Tulis quote yang kamu suka" else "Apa harapanmu?")
                },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            if (kind == NoteKind.Quote) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    placeholder = { Text("Dari siapa? (boleh dikosongkan)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "Warna kertas",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PaperColor.entries.forEach { p ->
                    val selected = p == paper
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(p.color)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape
                            )
                            .clickable { paper = p }
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    if (text.isNotBlank()) {
                        onSave(kind, text, if (kind == NoteKind.Quote) author else "", paper)
                        onDismiss()
                    }
                },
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
                    if (initial == null) "Tempel di dinding" else "Simpan perubahan",
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (initial != null) {
                TextButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cabut dari dinding", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
