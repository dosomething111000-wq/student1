@file:OptIn(ExperimentalMaterial3Api::class)

package com.mjh.studentlifetracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mjh.studentlifetracker.ui.*
import com.mjh.studentlifetracker.ui.vm.DashboardVM
import com.mjh.studentlifetracker.util.levelFrac
import com.mjh.studentlifetracker.util.levelOf
import java.util.Locale

@Composable
fun DashboardScreen(vm: DashboardVM, onSettings: () -> Unit, onStartFocus: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize()) {
        Header(tr("Home", "হোম"), actions = {
            IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, tr("Settings", "সেটিংস")) }
        })
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Greeting + level
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
                        Text("🎓", fontSize = 26.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("Welcome back,", "আসসালামু আলাইকুম,"), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                        Text(s.name.ifBlank { tr("Student", "শিক্ষার্থী") }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Surface(shape = RoundedCornerShape(50), color = cs.primaryContainer) {
                        Text(
                            "Lv ${n(levelOf(s.xp))} · ${n(s.xp)} XP",
                            Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Daily study goal
            item {
                SCard {
                    val frac = if (s.goalMin == 0) 0f else (s.todayMin.toFloat() / s.goalMin).coerceIn(0f, 1f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Ring(frac, 96.dp, 10.dp) { Text("${n((frac * 100).toInt())}%", fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(tr("Today's study goal", "আজকের পড়ার লক্ষ্য"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${n(s.todayMin)} / ${n(s.goalMin)} ${tr("min", "মিনিট")}", color = cs.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
                            Spacer(Modifier.height(6.dp))
                            Text("🔥 ${n(s.streak)} ${tr("day streak", "দিনের ধারা")}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onStartFocus, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Start focus", "ফোকাস শুরু করো"))
                    }
                }
            }

            // Next class
            item {
                SCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Event, null, tint = cs.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(tr("Next class", "পরবর্তী ক্লাস"), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            val nx = s.next
                            if (nx == null) {
                                Text(tr("No classes yet — add your routine", "এখনো ক্লাস নেই — রুটিন যোগ করো"))
                            } else {
                                Text(nx.subject, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${if (nx.isToday) tr("Today", "আজ") else dayName(nx.day, false)} · ${fmtMin(nx.startMin)}", color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Quick stats
            item {
                Column {
                    SectionTitle(tr("Quick statistics", "দ্রুত পরিসংখ্যান"))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(Modifier.weight(1f), Icons.Filled.School, n(s.classesToday), tr("Classes today", "আজকের ক্লাস"))
                        StatTile(
                            Modifier.weight(1f), Icons.Filled.Schedule,
                            n(String.format(Locale.US, "%.1f", s.todayMin / 60.0)) + " " + tr("hr", "ঘণ্টা"), tr("Study time", "পড়ার সময়")
                        )
                        StatTile(Modifier.weight(1f), Icons.Filled.Assignment, n(s.pending), tr("Pending tasks", "বাকি টাস্ক"))
                    }
                }
            }

            // Today's schedule
            item {
                SCard {
                    SectionTitle(tr("Today's schedule", "আজকের সূচি"))
                    if (s.schedule.isEmpty()) Hint(tr("Nothing scheduled today 🎉", "আজ কোনো ক্লাস নেই 🎉"))
                    s.schedule.forEach { r ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(SubjectBg[r.colorIdx % SubjectBg.size]))
                            Spacer(Modifier.width(10.dp))
                            Text("${fmtMin(r.startMin)} – ${fmtMin(r.endMin)}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.width(100.dp))
                            Text(r.title, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // Mood + focus check-in
            item {
                SCard {
                    SectionTitle(tr("Mood & focus check-in", "মুড ও ফোকাস চেক-ইন"))
                    val moods = listOf("😞", "😕", "😐", "🙂", "😄")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        moods.forEachIndexed { i, e ->
                            val sel = s.mood?.mood == i + 1
                            Box(
                                Modifier.clip(CircleShape).background(if (sel) cs.primaryContainer else Color.Transparent)
                                    .clickable { vm.setMood(i + 1) }.padding(8.dp)
                            ) { Text(e, fontSize = 28.sp) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(tr("How focused do you feel? (1–5)", "কতটা মনোযোগী লাগছে? (১–৫)"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    ChipRow((1..5).map { it to n(it) }, s.mood?.focus) { vm.setFocus(it) }
                }
            }
            item { Footer() }
        }
    }
}
