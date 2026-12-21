package com.mjh.studentlifetracker.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.mjh.studentlifetracker.util.ReminderScheduler
import com.mjh.studentlifetracker.util.computeStreak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

class Repository(private val ctx: Context, val db: AppDatabase, private val prefs: Prefs) {

    val subjects = db.subjects().all()
    val slots = db.slots().all()
    val attendance = db.attendance().all()
    val notes = db.notes().all()
    val sessions = db.sessions().all()
    val tasks = db.tasks().all()
    val grades = db.grades().all()
    val habits = db.habits().habits()
    val habitLogs = db.habits().logs()
    val moods = db.moods().all()
    val stats = db.meta().stats()
    val badges = db.meta().badges()
    val reminders = db.reminders().all()

    private fun today() = LocalDate.now().toEpochDay()

    suspend fun seedIfNeeded() {
        if (prefs.seeded) return
        val bn = prefs.lang.value == "bn"
        listOf("বাংলা" to "Bangla", "গণিত" to "Mathematics", "ইংরেজি" to "English", "পদার্থবিজ্ঞান" to "Physics", "রসায়ন" to "Chemistry")
            .forEachIndexed { i, (b, e) -> db.subjects().insert(Subject(name = if (bn) b else e, colorIdx = i)) }
        listOf(
            Triple("পড়া", "Reading", "book"), Triple("রিভিশন", "Revision", "edit"),
            Triple("সকালে ওঠা", "Wake up early", "sun"), Triple("শব্দভান্ডার", "Vocabulary", "abc")
        ).forEach { (b, e, ic) -> db.habits().insert(Habit(name = if (bn) b else e, icon = ic)) }
        prefs.seeded = true
    }

    // ---------- gamification ----------
    suspend fun addXp(n: Int) {
        val cur = db.meta().stats().first()?.xp ?: 0
        db.meta().upsertStats(UserStats(1, maxOf(0, cur + n)))
        if (n > 0) checkBadges()
    }

    suspend fun checkBadges() {
        val sess = db.sessions().all().first()
        val tasksDone = db.tasks().all().first().count { it.done }
        val xp = db.meta().stats().first()?.xp ?: 0
        val days = sess.map { it.epochDay }.toSet() + db.habits().logs().first().filter { it.done }.map { it.epochDay }
        val streak = computeStreak(days, today())
        val keys = buildList {
            if (sess.isNotEmpty()) add("first_focus")
            if (sess.size >= 10) add("focus_10")
            if (sess.sumOf { it.minutes } >= 600) add("hours_10")
            if (streak >= 3) add("streak_3")
            if (streak >= 7) add("streak_7")
            if (streak >= 30) add("streak_30")
            if (tasksDone >= 1) add("task_1")
            if (tasksDone >= 10) add("task_10")
            if (xp >= 500) add("xp_500")
            if (xp >= 2000) add("xp_2000")
        }
        val now = System.currentTimeMillis()
        keys.forEach { db.meta().insertBadge(BadgeUnlock(it, now)) }
    }

    // ---------- subjects / routine ----------
    suspend fun addSubject(name: String, colorIdx: Int, teacher: String = "") { db.subjects().insert(Subject(name = name, colorIdx = colorIdx, teacher = teacher)) }
    suspend fun deleteSubject(s: Subject) = db.subjects().delete(s)
    suspend fun addSlot(s: ClassSlot) { db.slots().insert(s) }
    suspend fun deleteSlot(s: ClassSlot) = db.slots().delete(s)

    /** status: 1 present, 0 absent, -1 clear */
    suspend fun setAttendance(subjectId: Long, day: Long, status: Int) {
        val dao = db.attendance()
        val prev = dao.find(subjectId, day)
        if (status == -1) dao.clear(subjectId, day)
        else dao.upsert(Attendance(prev?.id ?: 0, subjectId, day, status == 1))
        val wasP = prev?.present == true
        val isP = status == 1
        if (isP && !wasP) addXp(3) else if (!isP && wasP) addXp(-3)
    }

    suspend fun addNote(n: StudyNote) { db.notes().insert(n) }
    suspend fun deleteNote(n: StudyNote) = db.notes().delete(n)

    // ---------- timer ----------
    suspend fun recordSession(subjectId: Long?, minutes: Int, mode: String) {
        if (minutes <= 0) return
        db.sessions().insert(
            StudySession(
                subjectId = subjectId,
                startedAt = System.currentTimeMillis() - minutes * 60_000L,
                minutes = minutes, epochDay = today(), mode = mode
            )
        )
        addXp(minutes)
    }

    // ---------- tasks ----------
    suspend fun addTask(t: TaskItem) { db.tasks().insert(t) }
    suspend fun toggleTask(t: TaskItem) {
        val done = !t.done
        db.tasks().update(t.copy(done = done, doneAt = if (done) System.currentTimeMillis() else null))
        addXp(if (done) 10 else -10)
    }
    suspend fun deleteTask(t: TaskItem) = db.tasks().delete(t)

    // ---------- grades ----------
    suspend fun addGrade(g: Grade) { db.grades().insert(g) }
    suspend fun deleteGrade(g: Grade) = db.grades().delete(g)

    // ---------- habits ----------
    suspend fun addHabit(name: String, icon: String) { db.habits().insert(Habit(name = name, icon = icon)) }

    suspend fun deleteHabit(h: Habit) {
        withContext(Dispatchers.IO) { db.habits().imagePaths(h.id).forEach { File(it).delete() } }
        db.habits().delete(h.id)
    }

    suspend fun toggleHabit(habitId: Long, day: Long) {
        val cur = db.habits().logFor(habitId, day)
        val nowDone = !(cur?.done ?: false)
        db.habits().upsertLog((cur ?: HabitLog(habitId = habitId, epochDay = day, done = false)).copy(done = nowDone))
        addXp(if (nowDone) 5 else -5)
    }

    /** Copies + downsizes the picked image into app-private storage (filesDir/habit_images). */
    suspend fun attachHabitImage(habitId: Long, day: Long, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val cr = ctx.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
            var bmp = cr.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@withContext false
            val orient = cr.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
            val deg = when (orient) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (deg != 0f) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(deg) }, true)
            val dir = File(ctx.filesDir, "habit_images").apply { mkdirs() }
            val file = File(dir, "h${habitId}_$day.jpg")
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            val cur = db.habits().logFor(habitId, day) ?: HabitLog(habitId = habitId, epochDay = day, done = false)
            db.habits().upsertLog(cur.copy(imagePath = file.absolutePath))
            true
        } catch (e: Exception) { false }
    }

    suspend fun removeHabitImage(habitId: Long, day: Long) {
        val cur = db.habits().logFor(habitId, day) ?: return
        cur.imagePath?.let { p -> withContext(Dispatchers.IO) { File(p).delete() } }
        db.habits().upsertLog(cur.copy(imagePath = null))
    }

    // ---------- mood ----------
    suspend fun saveMood(day: Long, mood: Int, focus: Int) {
        val first = db.moods().get(day) == null
        db.moods().upsert(MoodEntry(day, mood, focus))
        if (first) addXp(2)
    }

    // ---------- reminders ----------
    suspend fun addReminder(r: Reminder) {
        val id = db.reminders().insert(r)
        ReminderScheduler.schedule(ctx, r.copy(id = id))
    }
    suspend fun setReminderEnabled(r: Reminder, on: Boolean) {
        val n = r.copy(enabled = on)
        db.reminders().update(n)
        if (on) ReminderScheduler.schedule(ctx, n) else ReminderScheduler.cancel(ctx, n)
    }
    suspend fun deleteReminder(r: Reminder) {
        ReminderScheduler.cancel(ctx, r)
        db.reminders().delete(r)
    }
}
