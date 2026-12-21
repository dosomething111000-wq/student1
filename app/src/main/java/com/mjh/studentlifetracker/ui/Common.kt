@file:OptIn(ExperimentalMaterial3Api::class)

package com.mjh.studentlifetracker.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mjh.studentlifetracker.data.Subject
import java.time.LocalDate
import java.util.Locale

// ---------------- language helpers ----------------
val LocalLang = compositionLocalOf { "bn" }

@Composable
fun tr(en: String, bn: String): String = if (LocalLang.current == "bn") bn else en

private const val BN_DIGITS = "০১২৩৪৫৬৭৮৯"
fun localize(s: String, lang: String): String =
    if (lang != "bn") s else buildString { s.forEach { append(if (it in '0'..'9') BN_DIGITS[it - '0'] else it) } }

@Composable
fun n(v: Any): String = localize(v.toString(), LocalLang.current)

private val DAYS_BN_S = listOf("শনি", "রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র")
private val DAYS_BN_F = listOf("শনিবার", "রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার")
private val DAYS_EN_S = listOf("Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri")
private val DAYS_EN_F = listOf("Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday")
private val MON_BN = listOf("জানু", "ফেব্রু", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টে", "অক্টো", "নভে", "ডিসে")
private val MON_EN = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** idx: 0 = Saturday ... 6 = Friday */
@Composable
fun dayName(idx: Int, short: Boolean = true): String {
    val bn = LocalLang.current == "bn"
    return if (bn) (if (short) DAYS_BN_S else DAYS_BN_F)[idx] else (if (short) DAYS_EN_S else DAYS_EN_F)[idx]
}

@Composable
fun monthName(i: Int): String = if (LocalLang.current == "bn") MON_BN[i] else MON_EN[i]

@Composable
fun dateText(epochDay: Long): String {
    val d = LocalDate.ofEpochDay(epochDay)
    val today = LocalDate.now()
    val base = "${n(d.dayOfMonth)} ${monthName(d.monthValue - 1)}"
    return when (d) {
        today -> tr("Today", "আজ") + " · " + base
        today.minusDays(1) -> tr("Yesterday", "গতকাল") + " · " + base
        else -> base + " " + n(d.year)
    }
}

@Composable
fun fmtMin(min: Int): String = n(String.format(Locale.US, "%02d:%02d", min / 60, min % 60))

fun pickTime(ctx: Context, initMin: Int, onPicked: (Int) -> Unit) {
    TimePickerDialog(ctx, { _, h, m -> onPicked(h * 60 + m) }, initMin / 60, initMin % 60, true).show()
}

fun pickDate(ctx: Context, initDay: Long, onPicked: (Long) -> Unit) {
    val d = LocalDate.ofEpochDay(initDay)
    DatePickerDialog(ctx, { _, y, m, dd -> onPicked(LocalDate.of(y, m + 1, dd).toEpochDay()) }, d.year, d.monthValue - 1, d.dayOfMonth).show()
}

fun habitIcon(key: String): ImageVector = when (key) {
    "book" -> Icons.Filled.MenuBook
    "edit" -> Icons.Filled.Edit
    "sun" -> Icons.Filled.WbSunny
    "abc" -> Icons.Filled.Translate
    "fit" -> Icons.Filled.FitnessCenter
    else -> Icons.Filled.Star
}

// ---------------- building blocks ----------------
@Composable
fun Header(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Surface(color = HeaderColor, contentColor = Color.White) {
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 8.dp).height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
            else Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
            actions()
        }
    }
}

@Composable
fun SCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) { Column(Modifier.padding(14.dp), content = content) }
}

@Composable
fun SectionTitle(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (action != null) TextButton(onClick = onAction) { Text(action) }
    }
}

@Composable
fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
fun Footer() {
    Text(
        "Developed by MJH",
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun StatTile(modifier: Modifier, icon: ImageVector, value: String, label: String) {
    Card(
        modifier, shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
fun Ring(
    progress: Float, boxSize: Dp, stroke: Dp,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = MaterialTheme.colorScheme.surfaceVariant,
    content: @Composable BoxScope.() -> Unit = {}
) {
    Box(Modifier.size(boxSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val tl = Offset(sw / 2, sw / 2)
            val sz = Size(this.size.width - sw, this.size.height - sw)
            drawArc(track, 0f, 360f, false, tl, sz, style = Stroke(sw))
            drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
        }
        content()
    }
}

@Composable
fun <T> ChipRow(options: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (v, label) ->
            FilterChip(selected = v == selected, onClick = { onSelect(v) }, label = { Text(label) })
        }
    }
}

@Composable
fun SubjectChips(subjects: List<Subject>, selected: Long?, allowNone: Boolean = true, onSelect: (Long?) -> Unit) {
    val none = tr("None", "নেই")
    val opts = buildList<Pair<Long?, String>> {
        if (allowNone) add(null to none)
        subjects.forEach { add(it.id to it.name) }
    }
    ChipRow(opts, selected, onSelect)
}

@Composable
fun FormDialog(
    title: String, onDismiss: () -> Unit, onConfirm: () -> Unit,
    confirmText: String = tr("Save", "সংরক্ষণ"), confirmEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp), content = content) },
        confirmButton = { TextButton(onClick = onConfirm, enabled = confirmEnabled) { Text(confirmText) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "বাতিল")) } }
    )
}

@Composable
fun LineChart(values: List<Double>, labels: List<String>, maxY: Double, modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            val w = size.width
            val h = size.height
            repeat(5) { i -> val y = h * i / 4f; drawLine(grid, Offset(0f, y), Offset(w, y), 1f) }
            if (values.isEmpty()) return@Canvas
            val pts = values.mapIndexed { i, v ->
                Offset(
                    if (values.size == 1) w / 2 else w * (0.04f + 0.92f * i / (values.size - 1)),
                    h - (v / maxY).toFloat().coerceIn(0f, 1f) * h
                )
            }
            val path = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
            val fill = Path().apply { addPath(path); lineTo(pts.last().x, h); lineTo(pts.first().x, h); close() }
            drawPath(fill, Brush.verticalGradient(listOf(line.copy(alpha = 0.25f), Color.Transparent)))
            drawPath(path, line, style = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            pts.forEach { drawCircle(line, 8f, it); drawCircle(Color.White, 3.5f, it) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}
