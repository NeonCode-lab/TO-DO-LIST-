package com.example.todo

import android.app.Application
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.time.Instant
import java.time.LocalDate
import java.time.Year
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- Data profil

private val Application.profileStore by preferencesDataStore(name = "profile")
private val NAME_KEY = stringPreferencesKey("name")
private val BIRTH_KEY = stringPreferencesKey("birth")
private val CELEBRATED_KEY = intPreferencesKey("celebrated_year")

private val profileLocale = Locale("id", "ID")

// Yang lahir 29 Februari dirayakan 28 Februari di tahun yang bukan kabisat.
private fun safeDate(year: Int, month: Int, day: Int): LocalDate =
    if (month == 2 && day == 29 && !Year.isLeap(year.toLong())) LocalDate.of(year, 2, 28)
    else LocalDate.of(year, month, day)

class ProfileViewModel(app: Application) : AndroidViewModel(app) {
    private val store = app.profileStore

    var name by mutableStateOf("")
        private set
    var birthDate by mutableStateOf<LocalDate?>(null)
        private set
    var lastCelebrated by mutableIntStateOf(0)
        private set
    var loaded by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            val prefs = store.data.first()
            name = prefs[NAME_KEY] ?: ""
            birthDate = prefs[BIRTH_KEY]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            lastCelebrated = prefs[CELEBRATED_KEY] ?: 0
            loaded = true
        }
    }

    fun updateName(value: String) {
        name = value
        viewModelScope.launch { store.edit { it[NAME_KEY] = value } }
    }

    fun updateBirthDate(date: LocalDate?) {
        birthDate = date
        viewModelScope.launch {
            store.edit { prefs ->
                if (date == null) {
                    prefs.remove(BIRTH_KEY)
                } else {
                    prefs[BIRTH_KEY] = date.toString()
                }
            }
        }
    }

    fun isBirthdayToday(): Boolean {
        val b = birthDate ?: return false
        val today = LocalDate.now()
        return safeDate(today.year, b.monthValue, b.dayOfMonth) == today
    }

    fun age(): Int? {
        val b = birthDate ?: return null
        return LocalDate.now().year - b.year
    }

    fun daysUntilBirthday(): Long? {
        val b = birthDate ?: return null
        val today = LocalDate.now()
        var next = safeDate(today.year, b.monthValue, b.dayOfMonth)
        if (next.isBefore(today)) next = safeDate(today.year + 1, b.monthValue, b.dayOfMonth)
        return ChronoUnit.DAYS.between(today, next)
    }

    // Hanya dicatat kalau memang hari ulang tahun, supaya pratinjau tidak menghabiskan jatah tahun ini.
    fun markCelebrated() {
        if (!isBirthdayToday()) return
        val year = LocalDate.now().year
        lastCelebrated = year
        viewModelScope.launch { store.edit { it[CELEBRATED_KEY] = year } }
    }
}

// ---------------------------------------------------------------- Layar profil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(vm: ProfileViewModel, onPreview: () -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    val birth = vm.birthDate
    val days = vm.daysUntilBirthday()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 32.dp)
    ) {
        Text(
            "Aku",
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Dipakai untuk ucapan ulang tahunmu. Tersimpan hanya di HP ini.",
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(28.dp))

        OutlinedTextField(
            value = vm.name,
            onValueChange = { vm.updateName(it) },
            placeholder = { Text("Namamu") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedBorderColor = MaterialTheme.colorScheme.primary
            ),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))

        Text(
            "Tanggal lahir",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = { showPicker = true },
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    if (birth == null) "Pilih tanggal lahir"
                    else birth.format(DateTimeFormatter.ofPattern("d MMMM yyyy", profileLocale))
                )
            }
            if (birth != null) {
                TextButton(onClick = { vm.updateBirthDate(null) }) { Text("Hapus") }
            }
        }

        if (birth != null && days != null) {
            Spacer(Modifier.height(16.dp))
            Text(
                if (days == 0L) "Hari ini ulang tahunmu!" else "$days hari lagi menuju ulang tahunmu",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onPreview,
            enabled = birth != null,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Lihat ucapan ulang tahun", fontWeight = FontWeight.SemiBold)
        }
        if (birth == null) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Isi tanggal lahir dulu untuk melihat ucapannya.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = birth?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
            yearRange = 1930..LocalDate.now().year
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        vm.updateBirthDate(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showPicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
