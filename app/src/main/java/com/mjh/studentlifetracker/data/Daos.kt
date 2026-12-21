package com.mjh.studentlifetracker.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY id") fun all(): Flow<List<Subject>>
    @Insert suspend fun insert(s: Subject): Long
    @Delete suspend fun delete(s: Subject)
    @Query("SELECT COUNT(*) FROM subjects") suspend fun count(): Int
}

@Dao
interface SlotDao {
    @Query("SELECT * FROM class_slots ORDER BY day, startMin") fun all(): Flow<List<ClassSlot>>
    @Insert suspend fun insert(s: ClassSlot): Long
    @Delete suspend fun delete(s: ClassSlot)
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance") fun all(): Flow<List<Attendance>>
    @Query("SELECT * FROM attendance WHERE subjectId = :s AND epochDay = :d LIMIT 1") suspend fun find(s: Long, d: Long): Attendance?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(a: Attendance): Long
    @Query("DELETE FROM attendance WHERE subjectId = :s AND epochDay = :d") suspend fun clear(s: Long, d: Long)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY createdAt DESC") fun all(): Flow<List<StudyNote>>
    @Insert suspend fun insert(n: StudyNote): Long
    @Delete suspend fun delete(n: StudyNote)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM study_sessions") fun all(): Flow<List<StudySession>>
    @Insert suspend fun insert(s: StudySession): Long
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks") fun all(): Flow<List<TaskItem>>
    @Insert suspend fun insert(t: TaskItem): Long
    @Update suspend fun update(t: TaskItem)
    @Delete suspend fun delete(t: TaskItem)
}

@Dao
interface GradeDao {
    @Query("SELECT * FROM grades ORDER BY id") fun all(): Flow<List<Grade>>
    @Insert suspend fun insert(g: Grade): Long
    @Delete suspend fun delete(g: Grade)
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY id") fun habits(): Flow<List<Habit>>
    @Insert suspend fun insert(h: Habit): Long
    @Query("DELETE FROM habits WHERE id = :id") suspend fun delete(id: Long)
    @Query("SELECT * FROM habit_logs") fun logs(): Flow<List<HabitLog>>
    @Query("SELECT * FROM habit_logs WHERE habitId = :h AND epochDay = :d LIMIT 1") suspend fun logFor(h: Long, d: Long): HabitLog?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertLog(l: HabitLog): Long
    @Query("SELECT imagePath FROM habit_logs WHERE habitId = :h AND imagePath IS NOT NULL") suspend fun imagePaths(h: Long): List<String>
}

@Dao
interface MoodDao {
    @Query("SELECT * FROM moods") fun all(): Flow<List<MoodEntry>>
    @Query("SELECT * FROM moods WHERE epochDay = :d LIMIT 1") suspend fun get(d: Long): MoodEntry?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(m: MoodEntry)
}

@Dao
interface MetaDao {
    @Query("SELECT * FROM stats WHERE id = 1") fun stats(): Flow<UserStats?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertStats(s: UserStats)
    @Query("SELECT * FROM badges") fun badges(): Flow<List<BadgeUnlock>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertBadge(b: BadgeUnlock): Long
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY hour, minute") fun all(): Flow<List<Reminder>>
    @Query("SELECT * FROM reminders WHERE enabled = 1") suspend fun enabledList(): List<Reminder>
    @Query("SELECT * FROM reminders WHERE id = :id") suspend fun byId(id: Long): Reminder?
    @Insert suspend fun insert(r: Reminder): Long
    @Update suspend fun update(r: Reminder)
    @Delete suspend fun delete(r: Reminder)
}
