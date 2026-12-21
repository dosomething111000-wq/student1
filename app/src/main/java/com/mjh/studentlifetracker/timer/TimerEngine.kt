package com.mjh.studentlifetracker.timer

import android.content.Context
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import com.mjh.studentlifetracker.data.Prefs
import com.mjh.studentlifetracker.data.Repository
import com.mjh.studentlifetracker.util.Notifier
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class TimerMode { FOCUS, BREAK }

data class TimerUi(
    val mode: TimerMode = TimerMode.FOCUS,
    val totalSec: Int = 1500,
    val remainingSec: Int = 1500,
    val running: Boolean = false,
    val subjectId: Long? = null,
    val ambient: Boolean = false
)

/** App-wide singleton so the timer survives screen changes and also feeds the floating overlay. */
class TimerEngine(private val ctx: Context, private val repo: Repository, private val prefs: Prefs) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var focusSec = prefs.focusMin.value * 60
    private val _ui = MutableStateFlow(TimerUi(totalSec = focusSec, remainingSec = focusSec))
    val ui: StateFlow<TimerUi> = _ui.asStateFlow()
    private var job: Job? = null
    private var endAt = 0L

    fun setPreset(min: Int) {
        if (_ui.value.running || min <= 0) return
        focusSec = min * 60
        _ui.update { it.copy(mode = TimerMode.FOCUS, totalSec = focusSec, remainingSec = focusSec) }
    }

    fun toggleMode() {
        if (_ui.value.running) return
        if (_ui.value.mode == TimerMode.FOCUS) {
            val s = prefs.breakMin.value * 60
            _ui.update { it.copy(mode = TimerMode.BREAK, totalSec = s, remainingSec = s) }
        } else {
            _ui.update { it.copy(mode = TimerMode.FOCUS, totalSec = focusSec, remainingSec = focusSec) }
        }
    }

    fun setSubject(id: Long?) { _ui.update { it.copy(subjectId = id) } }

    fun setAmbient(on: Boolean) {
        _ui.update { it.copy(ambient = on) }
        if (_ui.value.running) { if (on) AmbientSound.start() else AmbientSound.stop() }
    }

    fun start() {
        val st = _ui.value
        if (st.running) return
        endAt = SystemClock.elapsedRealtime() + st.remainingSec * 1000L
        _ui.update { it.copy(running = true) }
        if (st.ambient && st.mode == TimerMode.FOCUS) AmbientSound.start()
        job = scope.launch {
            while (isActive) {
                val rem = ((endAt - SystemClock.elapsedRealtime() + 999) / 1000).toInt()
                if (rem <= 0) { onFinished(); break }
                _ui.update { it.copy(remainingSec = rem) }
                delay(250)
            }
        }
    }

    fun pause() {
        job?.cancel()
        AmbientSound.stop()
        _ui.update { it.copy(running = false) }
    }

    /** Ends early: saves the elapsed focus minutes (if >= 1) and resets. */
    fun complete() {
        val st = _ui.value
        job?.cancel()
        AmbientSound.stop()
        val elapsedMin = (st.totalSec - st.remainingSec) / 60
        if (st.mode == TimerMode.FOCUS && elapsedMin >= 1) {
            scope.launch { repo.recordSession(st.subjectId, elapsedMin, "FOCUS") }
        }
        _ui.value = st.copy(mode = TimerMode.FOCUS, totalSec = focusSec, remainingSec = focusSec, running = false)
    }

    private fun onFinished() {
        val st = _ui.value
        job?.cancel()
        AmbientSound.stop()
        val bn = prefs.lang.value == "bn"
        if (st.mode == TimerMode.FOCUS) {
            scope.launch { repo.recordSession(st.subjectId, st.totalSec / 60, "FOCUS") }
            Notifier.show(ctx, 9001, if (bn) "ফোকাস সেশন শেষ! 🎉" else "Focus session done! 🎉", if (bn) "এবার একটু বিরতি নাও।" else "Take a short break.")
        } else {
            Notifier.show(ctx, 9001, if (bn) "বিরতি শেষ" else "Break over", if (bn) "আবার পড়ায় ফেরো!" else "Time to focus again!")
        }
        try {
            ctx.getSystemService(Vibrator::class.java)
                .vibrate(VibrationEffect.createOneShot(600, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) { }
        val next = if (st.mode == TimerMode.FOCUS) TimerMode.BREAK else TimerMode.FOCUS
        val sec = if (next == TimerMode.FOCUS) focusSec else prefs.breakMin.value * 60
        _ui.value = st.copy(mode = next, totalSec = sec, remainingSec = sec, running = false)
    }
}
