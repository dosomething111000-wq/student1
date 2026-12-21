package com.mjh.studentlifetracker.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.mjh.studentlifetracker.MainActivity
import com.mjh.studentlifetracker.R
import com.mjh.studentlifetracker.SltApp
import com.mjh.studentlifetracker.data.AppDatabase
import com.mjh.studentlifetracker.data.Reminder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

object Notifier {
    const val CHANNEL = "study_reminders"

    fun createChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Study reminders", NotificationManager.IMPORTANCE_HIGH)
        )
    }

    fun show(ctx: Context, id: Int, title: String, text: String) {
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = android.app.Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            ctx.getSystemService(NotificationManager::class.java).notify(id, n)
        } catch (_: Exception) { }
    }
}

object ReminderScheduler {
    /** 0 = Saturday ... 6 = Friday */
    fun dayIdx(d: LocalDate): Int = (d.dayOfWeek.value + 1) % 7

    fun nextTrigger(r: Reminder, from: ZonedDateTime = ZonedDateTime.now()): Long? {
        for (off in 0..7) {
            val date = from.toLocalDate().plusDays(off.toLong())
            if ((r.daysMask and (1 shl dayIdx(date))) == 0) continue
            val t = date.atTime(r.hour, r.minute).atZone(from.zone)
            if (t.isAfter(from)) return t.toInstant().toEpochMilli()
        }
        return null
    }

    private fun pending(ctx: Context, r: Reminder, flags: Int): PendingIntent? {
        val i = Intent(ctx, AlarmReceiver::class.java).putExtra("id", r.id).putExtra("title", r.title)
        return PendingIntent.getBroadcast(ctx, r.id.toInt(), i, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    fun schedule(ctx: Context, r: Reminder) {
        cancel(ctx, r)
        if (!r.enabled) return
        val at = nextTrigger(r) ?: return
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = pending(ctx, r, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun cancel(ctx: Context, r: Reminder) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        pending(ctx, r, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it); it.cancel() }
    }

    suspend fun rescheduleAll(ctx: Context, db: AppDatabase) {
        db.reminders().enabledList().forEach { schedule(ctx, it) }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val id = i.getLongExtra("id", -1L)
        val title = i.getStringExtra("title") ?: ""
        val app = ctx.applicationContext as SltApp
        val bn = app.container.prefs.lang.value == "bn"
        Notifier.show(ctx, id.toInt(), if (bn) "পড়ার সময়!" else "Study time!", title)
        val pr = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.db.reminders().byId(id)?.let { ReminderScheduler.schedule(app, it) }
            } finally { pr.finish() }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        if (i.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = ctx.applicationContext as SltApp
        val pr = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { ReminderScheduler.rescheduleAll(app, app.container.db) } finally { pr.finish() }
        }
    }
}

/** Runs every ~6h: re-arms alarms (self-healing) and nudges in the evening if today's goal isn't met. */
class DailyWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as SltApp
        val c = app.container
        ReminderScheduler.rescheduleAll(app, c.db)
        val hour = LocalTime.now().hour
        if (hour in 18..21) {
            val today = LocalDate.now().toEpochDay()
            val min = c.db.sessions().all().first().filter { it.epochDay == today }.sumOf { it.minutes }
            if (min < c.prefs.goalMin.value) {
                val bn = c.prefs.lang.value == "bn"
                Notifier.show(
                    app, 7001,
                    if (bn) "আজকের লক্ষ্য বাকি আছে" else "Today's goal is pending",
                    if (bn) "একটি ফোকাস সেশন শুরু করো!" else "Start a focus session!"
                )
            }
        }
        return Result.success()
    }
}
