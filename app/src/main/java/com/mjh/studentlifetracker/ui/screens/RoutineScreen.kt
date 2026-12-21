@file:OptIn(ExperimentalMaterial3Api::class)

package com.mjh.studentlifetracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mjh.studentlifetracker.data.ClassSlot
import com.mjh.studentlifetracker.data.StudyNote
import com.mjh.studentlifetracker.ui.*
import com.mjh.studentlifetracker.ui.vm.RoutineVM
import com.mjh.studentlifetracker.util.ReminderScheduler
import java.time.LocalDate

@Composable
fun RoutineScreen(vm: RoutineVM) {
    val s by vm.state.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var selDay by remember { mutableIntStateOf(ReminderScheduler.dayIdx(LocalDate.now())) }
    var showSlot by remember { mutableStateOf(false) }
    var showSubjects by remember { mutableStateOf(false) }
    var showNote by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Header(tr("Routine & Attendance", "ক্লাস রুটিন ও উপস্থিতি"), actions = {
            IconButton(onClick = { showSubjects = true }) { Icon(Icons.Filled.Book, tr("Subjects", "বিষয়")) }
        })
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // ---- weekly routine ----
            item {
                SCard {
                    SectionTitle(tr("Weekly routine", "সাপ্তাহিক রুটিন"), tr("Add", "যোগ করো")) {
                        if (s.subjects.isEmpty()) showSubjects = true else showSlot = true
                    }
                    ChipRow((0..6).map { it to dayName(it) }, selDay) { selDay = it }
                    val daySlots = s.slots.filter { it.day == selDay }
                    if (daySlots.isEmpty()) Hint(tr("No classes on this day", "এই দিনে কোনো ক্লাস নেই"))
                    daySlots.forEach { sl ->
                        val subj = s.subjects.firstOrNull { it.id == sl.subjectId }
                        val ci = (subj?.colorIdx ?: 0) % SubjectBg.size
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp))
                                .background(SubjectBg[ci]).padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(subj?.name ?: "-", fontWeight = FontWeight.Bold, color = OnPastel)
                                Text(
                                    "${fmtMin(sl.startMin)} – ${fmtMin(sl.endMin)}" + if (sl.room.isNotBlank()) " · ${sl.room}" else "",
                                    style = MaterialTheme.typography.bodySmall, color = OnPastel
                                )
                            }
                            IconButton(onClick = { vm.deleteSlot(sl) }) { Icon(Icons.Filled.Close, tr("Delete", "মুছুন"), tint = OnPastel) }
                        }
                    }
                }
            }

            // ---- attendance ----
            item {
                SCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Ring(s.overallPct / 100f, 76.dp, 8.dp, color = Green) {
                            Text("${n(s.overallPct)}%", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(tr("Attendance tracker", "উপস্থিতি ট্র্যাকার"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(tr("Overall attendance", "সামগ্রিক উপস্থিতি"), color = cs.onSurfaceVariant)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        IconButton(onClick = { vm.shiftDay(-1) }) { Icon(Icons.Filled.ChevronLeft, null) }
                        Text(dateText(s.logDay), fontWeight = FontWeight.Medium)
                        IconButton(onClick = { vm.shiftDay(1) }, enabled = s.logDay < LocalDate.now().toEpochDay()) { Icon(Icons.Filled.ChevronRight, null) }
                    }
                    if (s.att.isEmpty()) Hint(tr("Add subjects to track attendance", "উপস্থিতি ট্র্যাক করতে বিষয় যোগ করো"))
                    s.att.forEach { a ->
                        val low = a.total > 0 && a.pct < 75
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(a.subject.name, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                Text(
                                    "${n(a.present)}/${n(a.total)} · ${n(a.pct)}%",
                                    style = MaterialTheme.typography.bodySmall, color = if (low) cs.error else cs.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { a.pct / 100f },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = if (low) cs.error else Green
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = a.status == 1,
                                    onClick = { vm.setAttendance(a.subject.id, s.logDay, if (a.status == 1) -1 else 1) },
                                    label = { Text(tr("Present", "উপস্থিত")) }
                                )
                                FilterChip(
                                    selected = a.status == 0,
                                    onClick = { vm.setAttendance(a.subject.id, s.logDay, if (a.status == 0) -1 else 0) },
                                    label = { Text(tr("Absent", "অনুপস্থিত")) }
                                )
                            }
                        }
                    }
                }
            }

            // ---- exam / revision notes ----
            item {
                SCard {
                    SectionTitle(tr("Exam & revision notes", "পরীক্ষা ও রিভিশন নোট"), tr("Add", "যোগ করো")) { showNote = true }
                    if (s.notes.isEmpty()) Hint(tr("No notes yet", "এখনো কোনো নোট নেই"))
                    s.notes.forEach { note ->
                        val subj = s.subjects.firstOrNull { it.id == note.subjectId }?.name
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                            Text(if (note.kind == "EXAM") "📝" else "🔁", Modifier.padding(end = 8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(note.title, fontWeight = FontWeight.Medium)
                                if (note.body.isNotBlank()) Text(note.body, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                if (subj != null) Text(subj, style = MaterialTheme.typography.labelSmall, color = cs.primary)
                            }
                            IconButton(onClick = { vm.deleteNote(note) }) { Icon(Icons.Filled.Delete, tr("Delete", "মুছুন")) }
                        }
                    }
                }
            }
            item { Footer() }
        }
    }

    // ---------------- dialogs ----------------
    if (showSubjects) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSubjects = false },
            title = { Text(tr("Subjects", "বিষয়সমূহ")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    s.subjects.forEach { sub ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(sub.name, Modifier.weight(1f))
                            IconButton(onClick = { vm.deleteSubject(sub) }) { Icon(Icons.Filled.Delete, tr("Delete", "মুছুন")) }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(name, { name = it }, Modifier.weight(1f), singleLine = true, label = { Text(tr("New subject", "নতুন বিষয়")) })
                        IconButton(onClick = {
                            if (name.isNotBlank()) { vm.addSubject(name.trim(), s.subjects.size); name = "" }
                        }) { Icon(Icons.Filled.Add, tr("Add", "যোগ করো")) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSubjects = false }) { Text(tr("Done", "ঠিক আছে")) } }
        )
    }

    if (showSlot) {
        var subjectId by remember { mutableStateOf<Long?>(s.subjects.firstOrNull()?.id) }
        var day by remember { mutableIntStateOf(selDay) }
        var start by remember { mutableIntStateOf(8 * 60) }
        var end by remember { mutableIntStateOf(9 * 60) }
        var room by remember { mutableStateOf("") }
        FormDialog(
            tr("Add class", "ক্লাস যোগ করো"), { showSlot = false },
            onConfirm = {
                vm.addSlot(ClassSlot(subjectId = subjectId!!, day = day, startMin = start, endMin = end, room = room.trim()))
                showSlot = false
            },
            confirmEnabled = subjectId != null && end > start
        ) {
            SubjectChips(s.subjects, subjectId, allowNone = false) { subjectId = it }
            ChipRow((0..6).map { it to dayName(it) }, day) { day = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { pickTime(ctx, start) { start = it } }, Modifier.weight(1f)) { Text(tr("From ", "শুরু ") + fmtMin(start)) }
                OutlinedButton(onClick = { pickTime(ctx, end) { end = it } }, Modifier.weight(1f)) { Text(tr("To ", "শেষ ") + fmtMin(end)) }
            }
            OutlinedTextField(room, { room = it }, singleLine = true, label = { Text(tr("Room (optional)", "রুম (ঐচ্ছিক)")) })
        }
    }

    if (showNote) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var kind by remember { mutableStateOf("EXAM") }
        var subjectId by remember { mutableStateOf<Long?>(null) }
        FormDialog(
            tr("Add note", "নোট যোগ করো"), { showNote = false },
            onConfirm = {
                vm.addNote(StudyNote(subjectId = subjectId, title = title.trim(), body = body.trim(), kind = kind))
                showNote = false
            },
            confirmEnabled = title.isNotBlank()
        ) {
            ChipRow(listOf("EXAM" to tr("Exam", "পরীক্ষা"), "REVISION" to tr("Revision", "রিভিশন")), kind) { kind = it }
            OutlinedTextField(title, { title = it }, singleLine = true, label = { Text(tr("Title", "শিরোনাম")) })
            OutlinedTextField(body, { body = it }, label = { Text(tr("Details", "বিস্তারিত")) })
            SubjectChips(s.subjects, subjectId) { subjectId = it }
        }
    }
}
