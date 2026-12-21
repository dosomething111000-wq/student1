package com.mjh.studentlifetracker

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.mjh.studentlifetracker.data.AppDatabase
import com.mjh.studentlifetracker.data.Prefs
import com.mjh.studentlifetracker.data.Repository
import com.mjh.studentlifetracker.timer.TimerEngine
import com.mjh.studentlifetracker.util.DailyWorker
import com.mjh.studentlifetracker.util.Notifier
import com.mjh.studentlifetracker.util.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/** Manual dependency container (no Hilt needed). */
class AppContainer(app: Application) {
    val prefs = Prefs(app)
    val db = AppDatabase.build(app)
    val repo = Repository(app, db, prefs)
    val timer = TimerEngine(app, repo, prefs)
}

class SltApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifier.createChannel(this)
        CoroutineScope(Dispatchers.IO).launch {
            container.repo.seedIfNeeded()
            ReminderScheduler.rescheduleAll(this@SltApp, container.db)
        }
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "slt_daily", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<DailyWorker>(6, TimeUnit.HOURS).build()
        )
    }
}
