package com.mjh.studentlifetracker.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorIdx: Int = 0,
    val teacher: String = ""
)

/** day: 0 = Saturday ... 6 = Friday */
@Entity(
    tableName = "class_slots",
    foreignKeys = [ForeignKey(entity = Subject::class, parentColumns = ["id"], childColumns = ["subjectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("subjectId")]
)
data class ClassSlot(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val day: Int,
    val startMin: Int,
    val endMin: Int,
    val room: String = ""
)

@Entity(
    tableName = "attendance",
    foreignKeys = [ForeignKey(entity = Subject::class, parentColumns = ["id"], childColumns = ["subjectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["subjectId", "epochDay"], unique = true)]
)
data class Attendance(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val epochDay: Long,
    val present: Boolean
)

/** kind: EXAM or REVISION */
@Entity(tableName = "notes")
data class StudyNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long? = null,
    val title: String,
    val body: String = "",
    val kind: String = "REVISION",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_sessions", indices = [Index("epochDay")])
data class StudySession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long? = null,
    val startedAt: Long,
    val minutes: Int,
    val epochDay: Long,
    val mode: String = "FOCUS"
)

/** category: ASSIGNMENT, CHAPTER, ORAL, WRITTEN — priority: 0 low, 1 medium, 2 high */
@Entity(tableName = "tasks")
data class TaskItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subjectId: Long? = null,
    val category: String = "ASSIGNMENT",
    val priority: Int = 1,
    val dueDay: Long? = null,
    val done: Boolean = false,
    val doneAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "grades",
    foreignKeys = [ForeignKey(entity = Subject::class, parentColumns = ["id"], childColumns = ["subjectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("subjectId")]
)
data class Grade(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val term: String,
    val subjectId: Long,
    val obtained: Double,
    val total: Double
)

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String = "star",
    val archived: Boolean = false
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [ForeignKey(entity = Habit::class, parentColumns = ["id"], childColumns = ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["habitId", "epochDay"], unique = true)]
)
data class HabitLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val epochDay: Long,
    val done: Boolean,
    val imagePath: String? = null
)

@Entity(tableName = "moods")
data class MoodEntry(@PrimaryKey val epochDay: Long, val mood: Int, val focus: Int)

@Entity(tableName = "badges")
data class BadgeUnlock(@PrimaryKey val badgeKey: String, val unlockedAt: Long)

@Entity(tableName = "stats")
data class UserStats(@PrimaryKey val id: Int = 1, val xp: Int = 0)

/** daysMask: bit0 = Saturday ... bit6 = Friday (127 = every day) */
@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val hour: Int,
    val minute: Int,
    val daysMask: Int = 127,
    val enabled: Boolean = true
)
