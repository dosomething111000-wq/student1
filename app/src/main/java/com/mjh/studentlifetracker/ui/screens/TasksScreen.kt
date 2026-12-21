@file:OptIn(ExperimentalMaterial3Api::class)

package com.mjh.studentlifetracker.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mjh.studentlifetracker.data.TaskItem
import com.mjh.studentlifetracker.ui.*
import com.mjh.studentlifetracker.ui.vm.TasksVM
import java.time.LocalDate

@Composable
private fun categories() = listOf(
    "ASSIGNMENT" to tr("Assignment", "অ্যাসাইনমেন্ট"),
    "CHAPTER" to tr("Syllabus chapter", "সিলেবাস অধ্যায়"),
    "ORAL" to tr("Oral prep", "মৌখিক প্রস্তুতি"),
    "WRITTEN" to tr("Written prep", "লিখিত প্রস্তুতি")
)

@Composable
fun TasksScreen(vm: TasksVM) {
    val s by vm.state.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    val cats = categories()
    val today = LocalDate.now().toEpochDay()
    val prioLabel = listOf(tr("Low", "কম"), tr("Medium", "মাঝারি"), tr("High", "উচ্চ"))
    val prioColor = listOf(Green, Color(0xFFE08A2E), Color(0xFFD9534F))

    Column(Modifier.fillMaxSize()) {
        Header(tr("Task Tracker", "টাস্ক ট্র্যাকার"), actions = {
            IconButton(onClick = { showAdd = true }) { Icon(Icons.Filled.Add, tr("Add task", "টাস্ক যোগ করো")) }
        })
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                SCard {
                    val frac = if (s.total == 0) 0f else s.done.toFloat() / s.total
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Completion", "সম্পন্নের হার"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${n(s.done)}/${n(s.total)} · ${n((frac * 100).toInt())}%", color = cs.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)))
                }
            }
            item {
                ChipRow(listOf<Pair<String?, String>>(null to tr("All", "সব")) + cats.map { it.first to it.second }, s.filter) { vm.setFilter(it) }
            }
            if (s.items.isEmpty()) item { Hint(tr("No tasks here. Tap + to add one.", "কোনো টাস্ক নেই। + চেপে যোগ করো।")) }
            items(s.items, key = { it.id }) { t ->
                val subj = s.subjects.firstOrNull { it.id == t.subjectId }?.name
                val overdue = !t.done && t.dueDay != null && t.dueDay < today
                SCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = t.done, onCheckedChange = { vm.toggle(t) })
                        Column(Modifier.weight(1f)) {
                            Text(
                                t.title, fontWeight = FontWeight.Medium,
                                textDecoration = if (t.done) TextDecoration.LineThrough else null,
                                color = if (t.done) cs.onSurfaceVariant else cs.onSurface
                            )
                            val meta = buildList {
                                add(cats.firstOrNull { it.first == t.category }?.second ?: "")
                                if (subj != null) add(subj)
                            }.joinToString(" · ")
                            Text(meta, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            if (t.dueDay != null) {
                                Text(
                                    tr("Due ", "জমা ") + dateText(t.dueDay),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (overdue) cs.error else cs.onSurfaceVariant
                                )
                            }
                        }
                        Surface(shape = RoundedCornerShape(50), color = prioColor[t.priority.coerceIn(0, 2)].copy(alpha = 0.18f)) {
                            Text(
                                prioLabel[t.priority.coerceIn(0, 2)], Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall, color = prioColor[t.priority.coerceIn(0, 2)]
                            )
                        }
                        IconButton(onClick = { vm.delete(t) }) { Icon(Icons.Filled.Delete, tr("Delete", "মুছুন")) }
                    }
                }
            }
            item { Footer() }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("ASSIGNMENT") }
        var prio by remember { mutableIntStateOf(1) }
        var subjectId by remember { mutableStateOf<Long?>(null) }
        var due by remember { mutableStateOf<Long?>(null) }
        FormDialog(
            tr("Add task", "টাস্ক যোগ করো"), { showAdd = false },
            onConfirm = {
                vm.add(TaskItem(title = title.trim(), subjectId = subjectId, category = cat, priority = prio, dueDay = due))
                showAdd = false
            },
            confirmEnabled = title.isNotBlank()
        ) {
            OutlinedTextField(title, { title = it }, singleLine = true, label = { Text(tr("Task title", "টাস্কের নাম")) })
            ChipRow(cats, cat) { cat = it }
            ChipRow(prioLabel.mapIndexed { i, l -> i to l }, prio) { prio = it }
            SubjectChips(s.subjects, subjectId) { subjectId = it }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { pickDate(ctx, due ?: today) { due = it } }) {
                    Icon(Icons.Filled.Event, null); Spacer(Modifier.width(6.dp))
                    Text(due?.let { dateText(it) } ?: tr("Due date", "শেষ তারিখ"))
                }
                if (due != null) TextButton(onClick = { due = null }) { Text(tr("Clear", "মুছো")) }
            }
        }
    }
}
