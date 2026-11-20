package com.wishreminder.app.reminder

import android.content.Context
import com.wishreminder.app.data.AppSettings
import com.wishreminder.app.data.OccasionStore
import java.time.LocalDate
import java.time.LocalTime

object ReminderEngine {

    /** Notifies for today's and tomorrow's occasions and auto-sends SMS where enabled. */
    fun runDailyCheck(context: Context) {
        val today = LocalDate.now()
        var changed = false
        val updated = OccasionStore.load(context).map { o ->
            when (o.daysUntil(today)) {
                0L -> {
                    var current = o
                    val result: Boolean? = when {
                        !o.autoSms || o.phone.isBlank() -> null
                        o.lastAutoSmsYear == today.year -> true
                        else -> Messaging.sendSmsDirect(context, o.phone, o.formattedMessage(today))
                            .also { sent ->
                                if (sent) {
                                    current = o.copy(lastAutoSmsYear = today.year)
                                    changed = true
                                }
                            }
                    }
                    Notifier.notify(context, current, 0, result)
                    current
                }
                1L -> {
                    Notifier.notify(context, o, 1, null)
                    o
                }
                else -> o
            }
        }
        if (changed) OccasionStore.save(context, updated)
        AppSettings(context).lastCheckDate = today.toString()
    }

    /** Runs today's check if it was missed (phone off, app just installed, etc.). */
    fun catchUpIfNeeded(context: Context) {
        val s = AppSettings(context)
        val today = LocalDate.now().toString()
        val due = !LocalTime.now().isBefore(LocalTime.of(s.reminderHour, s.reminderMinute))
        if (s.lastCheckDate != today && due) runDailyCheck(context)
    }
}
