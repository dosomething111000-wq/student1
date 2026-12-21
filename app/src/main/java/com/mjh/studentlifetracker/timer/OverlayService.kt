package com.mjh.studentlifetracker.timer

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import com.mjh.studentlifetracker.MainActivity
import com.mjh.studentlifetracker.SltApp
import kotlinx.coroutines.*
import java.util.Locale
import kotlin.math.abs

/** Draggable floating timer pill. Needs the "display over other apps" permission. */
class OverlayService : Service() {
    private var view: TextView? = null
    private lateinit var wm: WindowManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (view == null && Settings.canDrawOverlays(this)) create()
        return START_NOT_STICKY
    }

    private fun create() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val tv = TextView(this).apply {
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(40, 22, 40, 22)
            background = GradientDrawable().apply { cornerRadius = 80f; setColor(0xE65559B5.toInt()) }
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 40; y = 220 }

        var sx = 0; var sy = 0; var tx = 0f; var ty = 0f
        tv.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = lp.x; sy = lp.y; tx = e.rawX; ty = e.rawY }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = sx + (e.rawX - tx).toInt(); lp.y = sy + (e.rawY - ty).toInt()
                    wm.updateViewLayout(tv, lp)
                }
                MotionEvent.ACTION_UP -> if (abs(e.rawX - tx) < 12 && abs(e.rawY - ty) < 12) {
                    startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
            true
        }
        wm.addView(tv, lp)
        view = tv
        val engine = (application as SltApp).container.timer
        scope.launch {
            engine.ui.collect { u ->
                val icon = if (u.mode == TimerMode.FOCUS) "📚" else "☕"
                tv.text = String.format(Locale.US, "%s %02d:%02d", icon, u.remainingSec / 60, u.remainingSec % 60)
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        view?.let { runCatching { wm.removeView(it) } }
        view = null
        super.onDestroy()
    }
}
