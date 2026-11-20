package com.wishreminder.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.wishreminder.app.data.OccasionStore
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {
    private const val ACTION_REMINDER = "com.wishreminder.app.REMINDER"

    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    /** Sets one alarm for the earliest upcoming reminder across all celebrations. */
    fun scheduleNext(context: Context) {
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val next = OccasionStore.load(context)
            .flatMap { ReminderEngine.triggersFor(it, today) }
            .map { it.at }
            .filter { it.isAfter(now) }
            .minOrNull()

        val pi = PendingIntent.getBroadcast(
            context, 1001,
            Intent(context, ReminderReceiver::class.java).setAction(ACTION_REMINDER),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val am = context.getSystemService(AlarmManager::class.java)
        if (next == null) {
            am.cancel(pi)
            return
        }
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        try {
            if (canScheduleExact(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }
}
