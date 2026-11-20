package com.wishreminder.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.wishreminder.app.data.AppSettings
import java.time.LocalDate

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (AppSettings(context).lastCheckDate != LocalDate.now().toString()) {
            ReminderEngine.runDailyCheck(context)
        }
        ReminderScheduler.scheduleNext(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.scheduleNext(context)
        ReminderEngine.catchUpIfNeeded(context)
    }
}
