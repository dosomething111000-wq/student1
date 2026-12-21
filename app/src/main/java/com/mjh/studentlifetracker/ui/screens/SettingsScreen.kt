@file:OptIn(ExperimentalMaterial3Api::class)

package com.mjh.studentlifetracker.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mjh.studentlifetracker.data.Reminder
import com.mjh.studentlifetracker.ui.*
import com.mjh.studentlifetracker.ui.vm.SettingsVM

@Composable
fun SettingsScreen(vm: SettingsVM, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val prefs = vm.prefs
    val lang by prefs.lang.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf(prefs.name.value) }
    var goal by remember { mutableStateOf(prefs.goalMin.value.toString()) }
    var focus by remember { mutableStateOf(prefs.focusMin.value.toString()) }
    var brk by remember { mutableStateOf(prefs.breakMin.value.toString()) }
    var showAdd by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        Header(tr("Settings", "সেটিংস"), onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SCard {
                    SectionTitle(tr("Profile & language", "প্রোফাইল ও ভাষা"))
                    ChipRow(listOf("bn" to "বাংলা", "en" to "English"), lang) { prefs.setLang(it) }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        name, { name = it; prefs.setName(it.trim()) }, Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text(tr("Your name", "তোমার নাম")) }
                    )
                }
            }
            item {
                SCard {
                    SectionTitle(tr("Study targets (minutes)", "পড়ার লক্ষ্য (মিনিট)"))
                    NumField(goal, tr("Daily study goal", "দৈনিক পড়ার লক্ষ্য"), { goal = it }) { it.toIntOrNull()?.takeIf { v -> v in 10..720 }?.let(prefs::setGoal) }
                    Spacer(Modifier.height(8.dp))
                    NumField(focus, tr("Default focus length", "ডিফল্ট ফোকাস সময়"), { focus = it }) { it.toIntOrNull()?.takeIf { v -> v in 1..180 }?.let(prefs::setFocus) }
                    Spacer(Modifier.height(8.dp))
                    NumField(brk, tr("Break length", "বিরতির সময়"), { brk = it }) { it.toIntOrNull()?.takeIf { v -> v in 1..60 }?.let(prefs::setBreak) }
                    Text(
                        tr("Focus/break changes apply from the next timer reset.", "ফোকাস/বিরতির পরিবর্তন পরের টাইমার রিসেট থেকে কার্যকর হবে।"),
                        style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
            item {
                SCard {
                    SectionTitle(tr("Study reminders", "পড়ার রিমাইন্ডার"), tr("Add", "যোগ করো")) { showAdd = true }
                    if (reminders.isEmpty()) Hint(tr("No reminders yet", "এখনো কোনো রিমাইন্ডার নেই"))
                    reminders.forEach { r ->
                        val daysText = if (r.daysMask == 127) tr("Every day", "প্রতিদিন")
                        else (0..6).filter { (r.daysMask and (1 shl it)) != 0 }.map { dayName(it) }.joinToString(", ")
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${fmtMin(r.hour * 60 + r.minute)} · ${r.title}", fontWeight = FontWeight.Medium)
                                Text(daysText, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                            Switch(checked = r.enabled, onCheckedChange = { vm.toggleReminder(r, it) })
                            IconButton(onClick = { vm.deleteReminder(r) }) { Icon(Icons.Filled.Delete, tr("Delete", "মুছুন")) }
                        }
                    }
                }
            }
            item {
                SCard {
                    SectionTitle(tr("Permissions", "অনুমতি"))
                    if (Build.VERSION.SDK_INT >= 31) {
                        OutlinedButton(
                            onClick = {
                                ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
                            }, Modifier.fillMaxWidth()
                        ) { Text(tr("Allow exact alarms", "এক্সাক্ট অ্যালার্মের অনুমতি")) }
                        Spacer(Modifier.height(8.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                        }, Modifier.fillMaxWidth()
                    ) { Text(tr("Notification settings", "নোটিফিকেশন সেটিংস")) }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
                        }, Modifier.fillMaxWidth()
                    ) { Text(tr("Allow floating timer overlay", "ভাসমান টাইমারের অনুমতি")) }
                }
            }
            item { Footer() }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var time by remember { mutableIntStateOf(20 * 60) }
        var mask by remember { mutableIntStateOf(127) }
        val defTitle = tr("Study time", "পড়ার সময়")
        FormDialog(
            tr("New reminder", "নতুন রিমাইন্ডার"), { showAdd = false },
            onConfirm = {
                vm.addReminder(Reminder(title = title.trim().ifBlank { defTitle }, hour = time / 60, minute = time % 60, daysMask = mask))
                showAdd = false
            },
            confirmEnabled = mask != 0
        ) {
            OutlinedTextField(title, { title = it }, singleLine = true, label = { Text(defTitle) })
            OutlinedButton(onClick = { pickTime(ctx, time) { time = it } }) { Text(fmtMin(time)) }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0..6).forEach { d ->
                    FilterChip(
                        selected = (mask and (1 shl d)) != 0,
                        onClick = { mask = mask xor (1 shl d) },
                        label = { Text(dayName(d)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NumField(value: String, label: String, onText: (String) -> Unit, onValid: (String) -> Unit) {
    OutlinedTextField(
        value, { v -> val f = v.filter { it.isDigit() }.take(3); onText(f); onValid(f) },
        Modifier.fillMaxWidth(), singleLine = true, label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}
