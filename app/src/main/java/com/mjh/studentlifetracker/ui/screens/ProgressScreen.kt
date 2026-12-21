@file:OptIn(ExperimentalMaterial3Api::class)

package com.mjh.studentlifetracker.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mjh.studentlifetracker.data.Grade
import com.mjh.studentlifetracker.ui.*
import com.mjh.studentlifetracker.ui.vm.ProgressState
import com.mjh.studentlifetracker.ui.vm.ProgressVM
import com.mjh.studentlifetracker.util.ALL_BADGES
import com.mjh.studentlifetracker.util.levelFrac
import com.mjh.studentlifetracker.util.levelOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

@Composable
fun ProgressScreen(vm: ProgressVM) {
    val s by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showGrade by remember { mutableStateOf(false) }
    var showHabit by remember { mutableStateOf(false) }
    var previewHabitId by remember { mutableStateOf<Long?>(null) }
    var pendingHabit by rememberSaveable { mutableStateOf<Long?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        val id = pendingHabit
        if (uri != null && id != null) vm.attachImage(id, uri)
    }

    Column(Modifier.fillMaxSize()) {
        Header(tr("Grades & Habits", "ফলাফল ও অভ্যাস"))
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(tr("Grades", "গ্রেড")) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(tr("Habits & Rewards", "অভ্যাস ও পুরস্কার")) })
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (tab == 0) gradesTab(s, vm, onAdd = { showGrade = true })
            else habitsTab(
                s, vm, onAdd = { showHabit = true },
                onPick = { id -> pendingHabit = id; picker.launch("image/*") },
                onPreview = { previewHabitId = it }
            )
            item { Footer() }
        }
    }

    // ---- add grade ----
    if (showGrade) {
        var term by remember { mutableStateOf(s.selectedTerm ?: "Term 1") }
        var subjectId by remember { mutableStateOf<Long?>(s.subjects.firstOrNull()?.id) }
        var obtained by remember { mutableStateOf("") }
        var total by remember { mutableStateOf("100") }
        val o = obtained.toDoubleOrNull()
        val t = total.toDoubleOrNull()
        FormDialog(
            tr("Add subject grade", "বিষয়ের গ্রেড যোগ করো"), { showGrade = false },
            onConfirm = { vm.addGrade(Grade(term = term.trim(), subjectId = subjectId!!, obtained = o!!, total = t!!)); showGrade = false },
            confirmEnabled = term.isNotBlank() && subjectId != null && o != null && t != null && t > 0 && o in 0.0..t
        ) {
            if (s.subjects.isEmpty()) Hint(tr("Add subjects first (Routine tab).", "আগে রুটিন ট্যাবে বিষয় যোগ করো।"))
            OutlinedTextField(term, { term = it }, singleLine = true, label = { Text(tr("Term / exam name", "টার্ম / পরীক্ষার নাম")) })
            if (s.termGpas.isNotEmpty()) ChipRow(s.termGpas.map { it.term to it.term }, term) { term = it }
            SubjectChips(s.subjects, subjectId, allowNone = false) { subjectId = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    obtained, { obtained = it.filter { c -> c.isDigit() || c == '.' }.take(6) }, Modifier.weight(1f), singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), label = { Text(tr("Marks", "প্রাপ্ত নম্বর")) }
                )
                OutlinedTextField(
                    total, { total = it.filter { c -> c.isDigit() || c == '.' }.take(6) }, Modifier.weight(1f), singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), label = { Text(tr("Out of", "পূর্ণমান")) }
                )
            }
        }
    }

    // ---- add habit ----
    if (showHabit) {
        var name by remember { mutableStateOf("") }
        var icon by remember { mutableStateOf("star") }
        FormDialog(
            tr("New habit", "নতুন অভ্যাস"), { showHabit = false },
            onConfirm = { vm.addHabit(name.trim(), icon); showHabit = false }, confirmEnabled = name.isNotBlank()
        ) {
            OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(tr("Habit name", "অভ্যাসের নাম")) })
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("star", "book", "edit", "sun", "abc", "fit").forEach { k ->
                    IconToggleButton(checked = icon == k, onCheckedChange = { icon = k }) { Icon(habitIcon(k), null) }
                }
            }
        }
    }

    // ---- photo preview ----
    previewHabitId?.let { id ->
        val row = s.habits.firstOrNull { it.habit.id == id }
        val path = row?.todayImage
        if (row == null || path == null) previewHabitId = null
        else AlertDialog(
            onDismissRequest = { previewHabitId = null },
            title = { Text(row.habit.name) },
            text = { FileImage(path, 2, Modifier.fillMaxWidth().heightIn(max = 380.dp).clip(RoundedCornerShape(12.dp))) },
            confirmButton = { TextButton(onClick = { previewHabitId = null }) { Text(tr("Close", "বন্ধ")) } },
            dismissButton = { TextButton(onClick = { vm.removeImage(id); previewHabitId = null }) { Text(tr("Remove photo", "ছবি সরাও")) } }
        )
    }
}

// ============================ Grades tab ============================
private fun LazyListScope.gradesTab(s: ProgressState, vm: ProgressVM, onAdd: () -> Unit) {
    item {
        SCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("GPA trend", "জিপিএ ট্রেন্ড"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(tr("Average across terms", "সব টার্মের গড়"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(n(String.format(Locale.US, "%.2f", s.cgpa)), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(10.dp))
            if (s.termGpas.isEmpty()) Hint(tr("Add grades to see your trend", "ট্রেন্ড দেখতে গ্রেড যোগ করো"))
            else LineChart(s.termGpas.map { it.gpa }, s.termGpas.map { it.term }, 5.0)
        }
    }
    item {
        SCard {
            SectionTitle(tr("Subject grades", "বিষয়ভিত্তিক গ্রেড"), tr("Add", "যোগ করো"), onAdd)
            if (s.termGpas.isNotEmpty()) {
                ChipRow(s.termGpas.map { it.term to it.term }, s.selectedTerm) { vm.selectTerm(it) }
                Spacer(Modifier.height(6.dp))
            }
            if (s.rows.isEmpty()) Hint(tr("No grades yet", "এখনো কোনো গ্রেড নেই"))
            s.rows.forEach { r ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.subjectName, fontWeight = FontWeight.Medium)
                        Text(
                            "${n(String.format(Locale.US, "%.1f", r.grade.obtained))}/${n(String.format(Locale.US, "%.0f", r.grade.total))} · ${n(String.format(Locale.US, "%.0f", r.pct))}%",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            "${r.letter} · ${n(String.format(Locale.US, "%.1f", r.point))}",
                            Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = { vm.deleteGrade(r.grade) }) { Icon(Icons.Filled.Delete, tr("Delete", "মুছুন")) }
                }
            }
        }
    }
}

// ============================ Habits tab ============================
private fun LazyListScope.habitsTab(
    s: ProgressState, vm: ProgressVM, onAdd: () -> Unit, onPick: (Long) -> Unit, onPreview: (Long) -> Unit
) {
    item {
        SCard {
            SectionTitle(tr("Daily habits", "দৈনিক অভ্যাস"), tr("Add", "যোগ করো"), onAdd)
            if (s.habits.isEmpty()) Hint(tr("No habits yet", "এখনো কোনো অভ্যাস নেই"))
            s.habits.forEach { h ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(habitIcon(h.habit.icon), null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(h.habit.name, fontWeight = FontWeight.Medium, maxLines = 1)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            h.last7.forEach { d ->
                                Box(Modifier.padding(end = 4.dp).size(10.dp).clip(CircleShape).background(if (d) Green else MaterialTheme.colorScheme.surfaceVariant))
                            }
                            if (h.streak > 0) Text("🔥${n(h.streak)}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (h.todayImage != null) {
                        FileImage(h.todayImage, 4, Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).clickable { onPreview(h.habit.id) })
                    } else {
                        IconButton(onClick = { onPick(h.habit.id) }) { Icon(Icons.Filled.AddAPhoto, tr("Attach photo", "ছবি যোগ করো")) }
                    }
                    IconButton(onClick = { vm.toggleHabit(h.habit.id) }) {
                        Icon(
                            if (h.doneToday) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                            tr("Done", "সম্পন্ন"), tint = if (h.doneToday) Green else MaterialTheme.colorScheme.outline
                        )
                    }
                    IconButton(onClick = { vm.deleteHabit(h.habit) }) { Icon(Icons.Filled.Delete, tr("Delete", "মুছুন")) }
                }
            }
        }
    }
    item {
        SCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🏅", fontSize = 30.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${tr("Level", "লেভেল")} ${n(levelOf(s.xp))}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${n(s.xp)} XP", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("🔥 ${n(s.streak)} ${tr("days", "দিন")}", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { levelFrac(s.xp) }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
        }
    }
    item { SCard { SectionTitle(tr("Monthly streak", "মাসিক স্ট্রিক")); MonthCalendar(s.activeDays) } }
    item {
        SCard {
            SectionTitle(tr("Achievements", "অর্জন"))
            ALL_BADGES.chunked(3).forEach { rowItems ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    rowItems.forEach { b ->
                        val on = b.key in s.badges
                        Column(Modifier.weight(1f).alpha(if (on) 1f else 0.35f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(b.emoji, fontSize = 30.sp)
                            Text(tr(b.en, b.bn), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text(tr(b.descEn, b.descBn), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun MonthCalendar(active: Set<Long>) {
    val cs = MaterialTheme.colorScheme
    var off by remember { mutableIntStateOf(0) }
    val ym = YearMonth.now().plusMonths(off.toLong())
    val lead = (ym.atDay(1).dayOfWeek.value + 1) % 7 // Saturday-first grid
    val rows = (lead + ym.lengthOfMonth() + 6) / 7
    val today = LocalDate.now().toEpochDay()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        IconButton(onClick = { off-- }) { Icon(Icons.Filled.ChevronLeft, null) }
        Text("${monthName(ym.monthValue - 1)} ${n(ym.year)}", fontWeight = FontWeight.Medium)
        IconButton(onClick = { off++ }, enabled = off < 0) { Icon(Icons.Filled.ChevronRight, null) }
    }
    Row(Modifier.fillMaxWidth()) {
        (0..6).forEach { Text(dayName(it), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant) }
    }
    repeat(rows) { r ->
        Row(Modifier.fillMaxWidth()) {
            repeat(7) { c ->
                val dn = r * 7 + c - lead + 1
                Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                    if (dn in 1..ym.lengthOfMonth()) {
                        val ed = ym.atDay(dn).toEpochDay()
                        val on = ed in active
                        Box(
                            Modifier.fillMaxSize().clip(CircleShape)
                                .background(if (on) cs.primary else if (ed == today) cs.primaryContainer else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) { Text(n(dn), style = MaterialTheme.typography.bodySmall, color = if (on) cs.onPrimary else cs.onSurface) }
                    }
                }
            }
        }
    }
}

/** Loads a locally stored image (app-private storage) downsampled to keep RAM low. */
@Composable
private fun FileImage(path: String, sample: Int, modifier: Modifier) {
    val bmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
        }
    }
    bmp?.let { Image(it, null, modifier, contentScale = ContentScale.Crop) }
}
