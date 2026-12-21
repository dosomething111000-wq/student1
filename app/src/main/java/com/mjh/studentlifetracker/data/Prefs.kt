package com.mjh.studentlifetracker.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("slt_prefs", Context.MODE_PRIVATE)
    private val _lang = MutableStateFlow(sp.getString("lang", "bn") ?: "bn")
    private val _name = MutableStateFlow(sp.getString("name", "") ?: "")
    private val _goal = MutableStateFlow(sp.getInt("goal", 120))
    private val _focus = MutableStateFlow(sp.getInt("focus", 25))
    private val _brk = MutableStateFlow(sp.getInt("break", 5))

    val lang: StateFlow<String> = _lang
    val name: StateFlow<String> = _name
    val goalMin: StateFlow<Int> = _goal
    val focusMin: StateFlow<Int> = _focus
    val breakMin: StateFlow<Int> = _brk

    fun setLang(v: String) { sp.edit().putString("lang", v).apply(); _lang.value = v }
    fun setName(v: String) { sp.edit().putString("name", v).apply(); _name.value = v }
    fun setGoal(v: Int) { sp.edit().putInt("goal", v).apply(); _goal.value = v }
    fun setFocus(v: Int) { sp.edit().putInt("focus", v).apply(); _focus.value = v }
    fun setBreak(v: Int) { sp.edit().putInt("break", v).apply(); _brk.value = v }

    var seeded: Boolean
        get() = sp.getBoolean("seeded", false)
        set(v) { sp.edit().putBoolean("seeded", v).apply() }
}
