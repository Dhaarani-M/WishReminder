package com.wishreminder.app.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.wishreminder.app.MainActivity
import com.wishreminder.app.R
import com.wishreminder.app.data.Occasion
import com.wishreminder.app.data.OccasionType

object Notifier {
    private const val CHANNEL_ID = "occasions"

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Birthday & anniversary reminders",
            NotificationManager.IMPORTANCE_HIGH,
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /**
     * @param daysAway 0 = today, 1 = tomorrow
     * @param autoSmsResult null when no auto SMS applies, otherwise whether it was sent
     */
    @SuppressLint("MissingPermission")
    fun notify(context: Context, o: Occasion, daysAway: Long, autoSmsResult: Boolean?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)

        val date = o.nextOccurrence()
        val years = o.yearsOn(date)
        val what = when (o.type) {
            OccasionType.BIRTHDAY -> if (years != null) "turns $years" else "Birthday"
            OccasionType.ANNIVERSARY ->
                if (years != null) "${Occasion.ordinal(years)} Anniversary" else "Anniversary"
        }
        val whenText = if (daysAway == 0L) "Today" else "Tomorrow"
        val title = "${o.type.emoji} $whenText: ${o.name} – $what"
        val status = when (autoSmsResult) {
            true -> "✅ Auto SMS sent."
            false -> "⚠️ Auto SMS failed – tap to send manually."
            null -> if (daysAway == 0L) "Tap to send your wishes." else "Don't forget to wish tomorrow!"
        }
        val message = o.formattedMessage(date)
        val base = o.id.hashCode() * 10

        val open = PendingIntent.getActivity(
            context, base,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_cake)
            .setContentTitle(title)
            .setContentText(status)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$status\n\n“$message”"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .setAutoCancel(true)

        if (o.phone.isNotBlank()) {
            val wa = PendingIntent.getActivity(
                context, base + 1,
                Messaging.whatsAppIntent(context, o.phone, message),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val sms = PendingIntent.getActivity(
                context, base + 2,
                Messaging.smsIntent(o.phone, message),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            builder.addAction(0, "WhatsApp", wa)
            builder.addAction(0, "SMS", sms)
        }

        NotificationManagerCompat.from(context).notify(base + daysAway.toInt(), builder.build())
    }
}
