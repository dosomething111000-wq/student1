@file:OptIn(ExperimentalMaterial3Api::class)

package com.mjh.studentlifetracker.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mjh.studentlifetracker.timer.OverlayService
import com.mjh.studentlifetracker.timer.TimerMode
import com.mjh.studentlifetracker.ui.*
import com.mjh.studentlifetracker.ui.vm.TimerVM
import java.util.Locale

@Composable
fun TimerScreen(vm: TimerVM) {
    val s by vm.state.collectAsStateWithLifecycle()
    val t = s.t
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var overlayOn by remember { mutableStateOf(false) }
    var showCustom by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Header(tr("Study & Focus Timer", "পড়াশোনা ও স্টাডি টাইমার"))
        LazyColumn(
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                val frac = if (t.totalSec == 0) 0f else t.remainingSec.toFloat() / t.totalSec
                Ring(frac, 250.dp, 14.dp, color = if (t.mode == TimerMode.FOCUS) cs.primary else Green) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (t.mode == TimerMode.FOCUS) "Pomodoro" else tr("Break", "বিরতি"),
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            n(String.format(Locale.US, "%02d:%02d", t.remainingSec / 60, t.remainingSec % 60)),
                            fontSize = 52.sp, fontWeight = FontWeight.Bold
                        )
                        Text(tr("Study timer", "স্টাডি টাইমার"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!t.running) {
                        Button(onClick = vm::start, Modifier.weight(1f)) {
                            Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(4.dp)); Text(tr("Start", "শুরু করুন"))
                        }
                    } else {
                        FilledTonalButton(onClick = vm::pause, Modifier.weight(1f)) {
                            Icon(Icons.Filled.Pause, null); Spacer(Modifier.width(4.dp)); Text(tr("Pause", "বিরতি"))
                        }
                    }
                    OutlinedButton(onClick = vm::complete, Modifier.weight(1f)) {
                        Icon(Icons.Filled.Check, null); Spacer(Modifier.width(4.dp)); Text(tr("Complete", "সম্পূর্ণ"))
                    }
                }
            }

            item {
                SCard {
                    Text(tr("Timer mode", "টাইমার মোড"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    val cur = if (t.mode == TimerMode.FOCUS && !t.running) t.totalSec / 60 else null
                    ChipRow(
                        listOf(25 to "Pomodoro 25", 50 to tr("Deep 50", "ডিপ ৫০"), 15 to tr("Short 15", "ছোট ১৫"), -1 to tr("Custom", "কাস্টম")),
                        cur
                    ) { if (it == -1) showCustom = true else vm.setPreset(it) }
                    TextButton(onClick = vm::toggleMode, enabled = !t.running) {
                        Text(if (t.mode == TimerMode.FOCUS) tr("Switch to break", "বিরতিতে যাও") else tr("Switch to focus", "ফোকাসে ফেরো"))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(tr("Study subject tag", "পড়ার বিষয়"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    SubjectChips(s.subjects, t.subjectId) { vm.setSubject(it) }
                }
            }

            item {
                SCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.GraphicEq, null, tint = cs.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(tr("Ambient sound (soft noise)", "অ্যাম্বিয়েন্ট সাউন্ড"), Modifier.weight(1f))
                        Switch(checked = t.ambient, onCheckedChange = vm::setAmbient)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.PictureInPicture, null, tint = cs.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(tr("Floating timer overlay", "ভাসমান টাইমার"), Modifier.weight(1f))
                        Switch(checked = overlayOn, onCheckedChange = { on ->
                            if (on) {
                                if (Settings.canDrawOverlays(ctx)) {
                                    ctx.startService(Intent(ctx, OverlayService::class.java)); overlayOn = true
                                } else {
                                    ctx.startActivity(
                                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            } else {
                                ctx.stopService(Intent(ctx, OverlayService::class.java)); overlayOn = false
                            }
                        })
                    }
                }
            }

            item {
                SCard {
                    SectionTitle(tr("Today", "আজ"))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(n(s.todaySessions), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(tr("Sessions", "সেশন"), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(n(s.todayMin), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(tr("Minutes", "মিনিট"), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        }
                    }
                    if (s.recent.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(tr("Recent sessions", "সাম্প্রতিক সেশন"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        s.recent.forEach { r ->
                            val name = s.subjects.firstOrNull { it.id == r.subjectId }?.name ?: tr("General", "সাধারণ")
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(name, Modifier.weight(1f))
                                Text("${n(r.minutes)} ${tr("min", "মিনিট")} · ${dateText(r.epochDay)}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            item { Footer() }
        }
    }

    if (showCustom) {
        var txt by remember { mutableStateOf("30") }
        val v = txt.toIntOrNull()
        FormDialog(
            tr("Custom focus time", "কাস্টম ফোকাস সময়"), { showCustom = false },
            onConfirm = { vm.setPreset(v!!); showCustom = false },
            confirmEnabled = v != null && v in 1..180
        ) {
            OutlinedTextField(txt, { txt = it.filter { c -> c.isDigit() }.take(3) }, singleLine = true, label = { Text(tr("Minutes (1–180)", "মিনিট (১–১৮০)")) })
        }
    }
}
