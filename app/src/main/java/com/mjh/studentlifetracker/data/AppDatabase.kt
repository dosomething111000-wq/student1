package com.mjh.studentlifetracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

@Database(
    entities = [
        Subject::class, ClassSlot::class, Attendance::class, StudyNote::class, StudySession::class,
        TaskItem::class, Grade::class, Habit::class, HabitLog::class, MoodEntry::class,
        BadgeUnlock::class, UserStats::class, Reminder::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subjects(): SubjectDao
    abstract fun slots(): SlotDao
    abstract fun attendance(): AttendanceDao
    abstract fun notes(): NoteDao
    abstract fun sessions(): SessionDao
    abstract fun tasks(): TaskDao
    abstract fun grades(): GradeDao
    abstract fun habits(): HabitDao
    abstract fun moods(): MoodDao
    abstract fun meta(): MetaDao
    abstract fun reminders(): ReminderDao

    companion object {
        fun build(ctx: Context): AppDatabase =
            Room.databaseBuilder(ctx.applicationContext, AppDatabase::class.java, "slt.db")
                .addMigrations(*Migrations.ALL)
                .build()
    }
}

/**
 * Add real migrations here when the schema changes, e.g. bump `version` to 2 and:
 *
 * val MIGRATION_1_2 = object : Migration(1, 2) {
 *     override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
 *         db.execSQL("ALTER TABLE tasks ADD COLUMN note TEXT NOT NULL DEFAULT ''")
 *     }
 * }
 * val ALL = arrayOf(MIGRATION_1_2)
 */
object Migrations {
    val ALL: Array<Migration> = arrayOf()
}
