package com.wishreminder.app.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.wishreminder.app.CelebrationActivity
import com.wishreminder.app.MainActivity
import com.wishreminder.app.R
import com.wishreminder.app.data.Occasion
import com.wishreminder.app.data.OccasionType
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object Notifier {
    private const val CHANNEL_ID = "wish_popups"
    private const val OLD_CHANNEL_ID = "occasions"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.deleteNotificationChannel(OLD_CHANNEL_ID)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Birthday & anniversary pop-ups",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Pop-up reminders before and on the day"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 400, 200, 400)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }

    fun canUseFullScreen(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    fun notificationId(o: Occasion, kind: ReminderKind) = o.id.hashCode() * 4 + kind.ordinal

    fun cancel(context: Context, o: Occasion) {
        ReminderKind.entries.forEach {
            NotificationManagerCompat.from(context).cancel(notificationId(o, it))
        }
    }

    /**
     * @param autoSmsResult null when no auto SMS applies, otherwise whether it was sent
     */
    @SuppressLint("MissingPermission")
    fun notify(
        context: Context,
        o: Occasion,
        kind: ReminderKind,
        occurrence: LocalDate,
        autoSmsResult: Boolean?,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)

        val days = ChronoUnit.DAYS.between(LocalDate.now(), occurrence)
        val title = when (kind) {
            ReminderKind.DAY -> when (o.type) {
                OccasionType.BIRTHDAY -> "🎂 It's ${o.name}'s birthday today!"
                OccasionType.ANNIVERSARY -> "💍 It's ${o.name}'s anniversary today!"
            }
            ReminderKind.BEFORE -> {
                val whenText = if (days == 1L) "Tomorrow" else "In $days days"
                "${o.type.emoji} $whenText: ${o.name}'s ${o.type.label.lowercase()}"
            }
        }
        val status = when (autoSmsResult) {
            true -> "✅ Wish sent by SMS"
            false -> "⚠️ Auto SMS failed – tap to send"
            null -> null
        }
        val text = listOfNotNull(o.milestone(occurrence), status).joinToString(" · ")
            .ifEmpty { if (kind == ReminderKind.DAY) "Tap to send your wishes" else "Get ready to wish!" }
        val message = o.formattedMessage(occurrence)

        val tapIntent = if (kind == ReminderKind.DAY) {
            CelebrationActivity.intent(context, o.id)
        } else {
            MainActivity.openIntent(context, o.id)
        }
        val id = notificationId(o, kind)
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val tapPi = PendingIntent.getActivity(context, id, tapIntent, flags)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_cake)
            .setColor(0xFFC9A46A.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(
                if (kind == ReminderKind.DAY) NotificationCompat.CATEGORY_EVENT
                else NotificationCompat.CATEGORY_REMINDER
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(tapPi)
            .setAutoCancel(true)

        loadBitmap(o.avatarPath, 256)?.let { builder.setLargeIcon(it) }

        val latestPhoto = o.photos.maxByOrNull { it.addedAt }?.path
        val picture = if (kind == ReminderKind.DAY) loadBitmap(latestPhoto, 1024) else null
        if (picture != null) {
            builder.setStyle(NotificationCompat.BigPictureStyle().bigPicture(picture).setSummaryText(message))
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText("$text\n\n“$message”"))
        }

        if (kind == ReminderKind.DAY && canUseFullScreen(context)) {
            builder.setFullScreenIntent(tapPi, true)
        }

        if (o.phone.isNotBlank()) {
            val wa = PendingIntent.getActivity(
                context, "${o.id}|$kind|wa".hashCode(),
                Messaging.whatsAppIntent(context, o.phone, message), flags,
            )
            val sms = PendingIntent.getActivity(
                context, "${o.id}|$kind|sms".hashCode(),
                Messaging.smsIntent(o.phone, message), flags,
            )
            builder.addAction(0, "WhatsApp", wa)
            builder.addAction(0, "SMS", sms)
        }

        NotificationManagerCompat.from(context).notify(id, builder.build())
    }

    private fun loadBitmap(path: String?, maxSize: Int): Bitmap? {
        if (path == null) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / (sample * 2) >= maxSize) {
                sample *= 2
            }
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (e: Throwable) {
            null
        }
    }
}
