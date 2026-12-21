@file:Suppress("UNCHECKED_CAST")

package com.mjh.studentlifetracker.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import android.net.Uri
import com.mjh.studentlifetracker.AppContainer
import com.mjh.studentlifetracker.data.*
import com.mjh.studentlifetracker.timer.TimerUi
import com.mjh.studentlifetracker.util.ReminderScheduler
import com.mjh.studentlifetracker.util.computeStreak
import com.mjh.studentlifetracker.util.gradeLetter
import com.mjh.studentlifetracker.util.gradePoint
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

class VmFactory(private val c: AppContainer) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(DashboardVM::class.java) -> DashboardVM(c)
        modelClass.isAssignableFrom(RoutineVM::class.java) -> RoutineVM(c)
        modelClass.isAssignableFrom(TimerVM::class.java) -> TimerVM(c)
        modelClass.isAssignableFrom(TasksVM::class.java) -> TasksVM(c)
        modelClass.isAssignableFrom(ProgressVM::class.java) -> ProgressVM(c)
        modelClass.isAssignableFrom(SettingsVM::class.java) -> SettingsVM(c)
        else -> error("Unknown ViewModel: $modelClass")
    } as T
}

private fun todayDay() = LocalDate.now().toEpochDay()
private val Eagerly5 = SharingStarted.WhileSubscribed(5000)

// ======================= Dashboard =======================
data class NextClass(val subject: String, val startMin: Int, val colorIdx: Int, val day: Int, val isToday: Boolean)
data class ScheduleRow(val startMin: Int, val endMin: Int, val title: String, val colorIdx: Int)
data class DashState(
    val name: String = "", val todayMin: Int = 0, val goalMin: Int = 120,
    val next: NextClass? = null, val classesToday: Int = 0, val pending: Int = 0,
    val schedule: List<ScheduleRow> = emptyList(), val mood: MoodEntry? = null,
    val streak: Int = 0, val xp: Int = 0
)

private fun ClassSlot.toNext(byId: Map<Long, Subject>, day: Int, today: Boolean) =
    NextClass(byId[subjectId]?.name ?: "-", startMin, byId[subjectId]?.colorIdx ?: 0, day, today)

class DashboardVM(private val c: AppContainer) : ViewModel() {
    private val repo = c.repo

    val state: StateFlow<DashState> = combine(
        listOf<Flow<Any?>>(
            repo.subjects, repo.slots, repo.sessions, repo.tasks, repo.moods,
            repo.stats, c.prefs.name, c.prefs.goalMin, repo.habitLogs
        )
    ) { a ->
        val subjects = a[0] as List<Subject>
        val slots = a[1] as List<ClassSlot>
        val sessions = a[2] as List<StudySession>
        val tasks = a[3] as List<TaskItem>
        val moods = a[4] as List<MoodEntry>
        val stats = a[5] as UserStats?
        val name = a[6] as String
        val goal = a[7] as Int
        val logs = a[8] as List<HabitLog>

        val today = LocalDate.now()
        val td = today.toEpochDay()
        val dIdx = ReminderScheduler.dayIdx(today)
        val byId = subjects.associateBy { it.id }
        val nowMin = LocalTime.now().let { it.hour * 60 + it.minute }
        val todaySlots = slots.filter { it.day == dIdx }.sortedBy { it.startMin }
        val next: NextClass? = todaySlots.firstOrNull { it.startMin >= nowMin }?.toNext(byId, dIdx, true)
            ?: (1..7).firstNotNullOfOrNull { off ->
                val di = (dIdx + off) % 7
                slots.filter { it.day == di }.minByOrNull { it.startMin }?.toNext(byId, di, false)
            }
        val days = sessions.map { it.epochDay }.toSet() + logs.filter { it.done }.map { it.epochDay }
        DashState(
            name = name,
            todayMin = sessions.filter { it.epochDay == td }.sumOf { it.minutes },
            goalMin = goal, next = next, classesToday = todaySlots.size,
            pending = tasks.count { !it.done },
            schedule = todaySlots.map { ScheduleRow(it.startMin, it.endMin, byId[it.subjectId]?.name ?: "-", byId[it.subjectId]?.colorIdx ?: 0) },
            mood = moods.firstOrNull { it.epochDay == td },
            streak = computeStreak(days, td), xp = stats?.xp ?: 0
        )
    }.stateIn(viewModelScope, Eagerly5, DashState())

    fun setMood(m: Int) = save(m, state.value.mood?.focus ?: 3)
    fun setFocus(f: Int) = save(state.value.mood?.mood ?: 3, f)
    private fun save(m: Int, f: Int) { viewModelScope.launch { repo.saveMood(todayDay(), m, f) } }
}

// ======================= Routine =======================
data class SubjectAtt(val subject: Subject, val present: Int, val total: Int, val status: Int) {
    val pct: Int get() = if (total == 0) 0 else present * 100 / total
}
data class RoutineState(
    val subjects: List<Subject> = emptyList(), val slots: List<ClassSlot> = emptyList(),
    val att: List<SubjectAtt> = emptyList(), val notes: List<StudyNote> = emptyList(),
    val overallPct: Int = 0, val logDay: Long = todayDay()
)

class RoutineVM(c: AppContainer) : ViewModel() {
    private val repo = c.repo
    private val logDay = MutableStateFlow(todayDay())

    val state: StateFlow<RoutineState> = combine(repo.subjects, repo.slots, repo.attendance, repo.notes, logDay) { subjects, slots, att, notes, day ->
        val rows = subjects.map { s ->
            val l = att.filter { it.subjectId == s.id }
            val st = l.firstOrNull { it.epochDay == day }?.let { if (it.present) 1 else 0 } ?: -1
            SubjectAtt(s, l.count { it.present }, l.size, st)
        }
        val tp = rows.sumOf { it.present }
        val tt = rows.sumOf { it.total }
        RoutineState(subjects, slots, rows, notes, if (tt == 0) 0 else tp * 100 / tt, day)
    }.stateIn(viewModelScope, Eagerly5, RoutineState())

    fun shiftDay(d: Int) { logDay.value = (logDay.value + d).coerceAtMost(todayDay()) }
    fun addSubject(name: String, colorIdx: Int) { viewModelScope.launch { repo.addSubject(name, colorIdx) } }
    fun deleteSubject(s: Subject) { viewModelScope.launch { repo.deleteSubject(s) } }
    fun addSlot(s: ClassSlot) { viewModelScope.launch { repo.addSlot(s) } }
    fun deleteSlot(s: ClassSlot) { viewModelScope.launch { repo.deleteSlot(s) } }
    fun setAttendance(subjectId: Long, day: Long, status: Int) { viewModelScope.launch { repo.setAttendance(subjectId, day, status) } }
    fun addNote(n: StudyNote) { viewModelScope.launch { repo.addNote(n) } }
    fun deleteNote(n: StudyNote) { viewModelScope.launch { repo.deleteNote(n) } }
}

// ======================= Timer =======================
data class TimerScreenState(
    val t: TimerUi = TimerUi(), val subjects: List<Subject> = emptyList(),
    val todaySessions: Int = 0, val todayMin: Int = 0, val recent: List<StudySession> = emptyList()
)

class TimerVM(c: AppContainer) : ViewModel() {
    private val engine = c.timer
    val state: StateFlow<TimerScreenState> = combine(engine.ui, c.repo.subjects, c.repo.sessions) { t, subj, sess ->
        val td = todayDay()
        val ts = sess.filter { it.epochDay == td }
        TimerScreenState(t, subj, ts.size, ts.sumOf { it.minutes }, sess.sortedByDescending { it.startedAt }.take(5))
    }.stateIn(viewModelScope, Eagerly5, TimerScreenState())

    fun start() = engine.start()
    fun pause() = engine.pause()
    fun complete() = engine.complete()
    fun setPreset(min: Int) = engine.setPreset(min)
    fun toggleMode() = engine.toggleMode()
    fun setSubject(id: Long?) = engine.setSubject(id)
    fun setAmbient(on: Boolean) = engine.setAmbient(on)
}

// ======================= Tasks =======================
data class TasksState(
    val items: List<TaskItem> = emptyList(), val subjects: List<Subject> = emptyList(),
    val filter: String? = null, val done: Int = 0, val total: Int = 0
)

class TasksVM(c: AppContainer) : ViewModel() {
    private val repo = c.repo
    private val filter = MutableStateFlow<String?>(null)

    val state: StateFlow<TasksState> = combine(repo.tasks, repo.subjects, filter) { tasks, subjects, f ->
        val shown = tasks.filter { f == null || it.category == f }
            .sortedWith(compareBy<TaskItem>({ it.done }, { it.dueDay ?: Long.MAX_VALUE }, { -it.priority }))
        TasksState(shown, subjects, f, shown.count { it.done }, shown.size)
    }.stateIn(viewModelScope, Eagerly5, TasksState())

    fun setFilter(f: String?) { filter.value = f }
    fun add(t: TaskItem) { viewModelScope.launch { repo.addTask(t) } }
    fun toggle(t: TaskItem) { viewModelScope.launch { repo.toggleTask(t) } }
    fun delete(t: TaskItem) { viewModelScope.launch { repo.deleteTask(t) } }
}

// ======================= Grades & Habits =======================
data class GradeRow(val grade: Grade, val subjectName: String, val point: Double, val letter: String, val pct: Double)
data class TermGpa(val term: String, val gpa: Double)
data class HabitRow(val habit: Habit, val doneToday: Boolean, val last7: List<Boolean>, val todayImage: String?, val streak: Int)
data class ProgressState(
    val subjects: List<Subject> = emptyList(), val termGpas: List<TermGpa> = emptyList(),
    val selectedTerm: String? = null, val rows: List<GradeRow> = emptyList(), val cgpa: Double = 0.0,
    val habits: List<HabitRow> = emptyList(), val streak: Int = 0, val activeDays: Set<Long> = emptySet(),
    val xp: Int = 0, val badges: Set<String> = emptySet()
)

class ProgressVM(c: AppContainer) : ViewModel() {
    private val repo = c.repo
    private val selTerm = MutableStateFlow<String?>(null)

    val state: StateFlow<ProgressState> = combine(
        listOf<Flow<Any?>>(repo.grades, repo.subjects, repo.habits, repo.habitLogs, repo.sessions, repo.stats, repo.badges, selTerm)
    ) { a ->
        val grades = a[0] as List<Grade>
        val subjects = a[1] as List<Subject>
        val habits = a[2] as List<Habit>
        val logs = a[3] as List<HabitLog>
        val sessions = a[4] as List<StudySession>
        val stats = a[5] as UserStats?
        val badges = a[6] as List<BadgeUnlock>
        val picked = a[7] as String?

        val td = todayDay()
        val byId = subjects.associateBy { it.id }
        fun pct(g: Grade) = if (g.total <= 0) 0.0 else g.obtained / g.total * 100
        val terms = grades.sortedBy { it.id }.map { it.term }.distinct()
        val termGpas = terms.map { t -> TermGpa(t, grades.filter { it.term == t }.map { gradePoint(pct(it)) }.average()) }
        val sel = picked?.takeIf { it in terms } ?: terms.lastOrNull()
        val rows = grades.filter { it.term == sel }.map { GradeRow(it, byId[it.subjectId]?.name ?: "-", gradePoint(pct(it)), gradeLetter(pct(it)), pct(it)) }
        val active = sessions.map { it.epochDay }.toSet() + logs.filter { it.done }.map { it.epochDay }
        val habitRows = habits.map { h ->
            val hl = logs.filter { it.habitId == h.id }
            val doneDays = hl.filter { it.done }.map { it.epochDay }.toSet()
            HabitRow(h, td in doneDays, (6 downTo 0).map { (td - it) in doneDays }, hl.firstOrNull { it.epochDay == td }?.imagePath, computeStreak(doneDays, td))
        }
        ProgressState(
            subjects, termGpas, sel, rows, if (termGpas.isEmpty()) 0.0 else termGpas.map { it.gpa }.average(),
            habitRows, computeStreak(active, td), active, stats?.xp ?: 0, badges.map { it.badgeKey }.toSet()
        )
    }.stateIn(viewModelScope, Eagerly5, ProgressState())

    fun selectTerm(t: String) { selTerm.value = t }
    fun addGrade(g: Grade) { viewModelScope.launch { repo.addGrade(g) } }
    fun deleteGrade(g: Grade) { viewModelScope.launch { repo.deleteGrade(g) } }
    fun addHabit(name: String, icon: String) { viewModelScope.launch { repo.addHabit(name, icon) } }
    fun deleteHabit(h: Habit) { viewModelScope.launch { repo.deleteHabit(h) } }
    fun toggleHabit(id: Long) { viewModelScope.launch { repo.toggleHabit(id, todayDay()) } }
    fun attachImage(id: Long, uri: Uri) { viewModelScope.launch { repo.attachHabitImage(id, todayDay(), uri) } }
    fun removeImage(id: Long) { viewModelScope.launch { repo.removeHabitImage(id, todayDay()) } }
}

// ======================= Settings =======================
class SettingsVM(private val c: AppContainer) : ViewModel() {
    val prefs = c.prefs
    val reminders: StateFlow<List<Reminder>> = c.repo.reminders.stateIn(viewModelScope, Eagerly5, emptyList())
    fun addReminder(r: Reminder) { viewModelScope.launch { c.repo.addReminder(r) } }
    fun toggleReminder(r: Reminder, on: Boolean) { viewModelScope.launch { c.repo.setReminderEnabled(r, on) } }
    fun deleteReminder(r: Reminder) { viewModelScope.launch { c.repo.deleteReminder(r) } }
}
