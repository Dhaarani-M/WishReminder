package com.wishreminder.app.data

import android.content.Context

class AppSettings(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("settings", Context.MODE_PRIVATE)

    var reminderHour: Int
        get() = prefs.getInt("hour", 9)
        set(v) = prefs.edit().putInt("hour", v).apply()

    var reminderMinute: Int
        get() = prefs.getInt("minute", 0)
        set(v) = prefs.edit().putInt("minute", v).apply()

    /** Country code (digits only) added to local numbers for WhatsApp links, e.g. "91". */
    var countryCode: String
        get() = prefs.getString("countryCode", "91") ?: "91"
        set(v) = prefs.edit().putString("countryCode", v.filter { it.isDigit() }).apply()

    /** ISO date of the last day the reminder check ran, to avoid duplicates. */
    var lastCheckDate: String
        get() = prefs.getString("lastCheckDate", "") ?: ""
        set(v) = prefs.edit().putString("lastCheckDate", v).apply()
}
