package com.mjh.studentlifetracker.util

data class BadgeDef(
    val key: String, val en: String, val bn: String, val emoji: String,
    val descEn: String, val descBn: String
)

val ALL_BADGES = listOf(
    BadgeDef("first_focus", "First Focus", "প্রথম ফোকাস", "🎯", "Finish a focus session", "একটি ফোকাস সেশন শেষ করো"),
    BadgeDef("focus_10", "Focus Pro", "ফোকাস প্রো", "🔥", "10 focus sessions", "১০টি ফোকাস সেশন"),
    BadgeDef("hours_10", "10 Hour Club", "১০ ঘণ্টা ক্লাব", "⏱️", "Study 10 hours total", "মোট ১০ ঘণ্টা পড়া"),
    BadgeDef("streak_3", "3-Day Streak", "৩ দিনের ধারা", "🌱", "3 active days in a row", "টানা ৩ দিন"),
    BadgeDef("streak_7", "Weekly Warrior", "সাপ্তাহিক যোদ্ধা", "⚔️", "7 days in a row", "টানা ৭ দিন"),
    BadgeDef("streak_30", "Unstoppable", "অপ্রতিরোধ্য", "🏆", "30 days in a row", "টানা ৩০ দিন"),
    BadgeDef("task_1", "Task Starter", "টাস্ক শুরু", "✅", "Complete a task", "একটি টাস্ক শেষ করো"),
    BadgeDef("task_10", "Task Master", "টাস্ক মাস্টার", "📚", "Complete 10 tasks", "১০টি টাস্ক শেষ করো"),
    BadgeDef("xp_500", "XP 500", "এক্সপি ৫০০", "⭐", "Earn 500 XP", "৫০০ এক্সপি অর্জন করো"),
    BadgeDef("xp_2000", "XP 2000", "এক্সপি ২০০০", "🌟", "Earn 2000 XP", "২০০০ এক্সপি অর্জন করো")
)

fun levelOf(xp: Int): Int = xp / 200 + 1
fun levelFrac(xp: Int): Float = (xp % 200) / 200f

/** Bangladesh GPA scale (out of 5). */
fun gradePoint(pct: Double): Double = when {
    pct >= 80 -> 5.0
    pct >= 70 -> 4.0
    pct >= 60 -> 3.5
    pct >= 50 -> 3.0
    pct >= 40 -> 2.0
    pct >= 33 -> 1.0
    else -> 0.0
}

fun gradeLetter(pct: Double): String = when {
    pct >= 80 -> "A+"
    pct >= 70 -> "A"
    pct >= 60 -> "A-"
    pct >= 50 -> "B"
    pct >= 40 -> "C"
    pct >= 33 -> "D"
    else -> "F"
}

/** Consecutive active days ending today (or yesterday if today has no activity yet). */
fun computeStreak(days: Set<Long>, today: Long): Int {
    var d = today
    if (d !in days) d -= 1
    var c = 0
    while (d in days) { c++; d-- }
    return c
}
