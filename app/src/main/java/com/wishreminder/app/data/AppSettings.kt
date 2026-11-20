package com.wishreminder.app.data

import android.content.Context
import java.time.LocalDate

class AppSettings(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Default "day before" reminder time for new celebrations (minutes after midnight). */
    var defaultBeforeMinutes: Int
        get() = prefs.getInt("beforeMinutes", Occasion.DEFAULT_BEFORE_MINUTES)
        set(v) = prefs.edit().putInt("beforeMinutes", v).apply()

    /** Default "on the day" reminder time for new celebrations (minutes after midnight). */
    var defaultDayMinutes: Int
        get() = prefs.getInt("dayMinutes", Occasion.DEFAULT_DAY_MINUTES)
        set(v) = prefs.edit().putInt("dayMinutes", v).apply()

    /** Country code (digits only) added to local numbers for WhatsApp links, e.g. "91". */
    var countryCode: String
        get() = prefs.getString("countryCode", "91") ?: "91"
        set(v) = prefs.edit().putString("countryCode", v.filter { it.isDigit() }).apply()

    /** Reminders that already popped up, as "id|KIND|occurrenceDate". */
    var firedKeys: Set<String>
        get() = HashSet(prefs.getStringSet("firedKeys", null) ?: emptySet())
        set(v) {
            prefs.edit().putStringSet("firedKeys", HashSet(v)).commit()
        }

    private var celebrated: Set<String>
        get() = HashSet(prefs.getStringSet("celebrated", null) ?: emptySet())
        set(v) {
            prefs.edit().putStringSet("celebrated", HashSet(v)).apply()
        }

    fun isCelebrated(id: String, date: LocalDate) = "$id|$date" in celebrated

    fun markCelebrated(id: String, date: LocalDate) {
        celebrated = celebrated.filter { it.endsWith("|$date") }.toSet() + "$id|$date"
    }
}
