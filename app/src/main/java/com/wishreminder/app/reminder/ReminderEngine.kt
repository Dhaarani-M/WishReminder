package com.wishreminder.app.reminder

import android.content.Context
import com.wishreminder.app.data.AppSettings
import com.wishreminder.app.data.Occasion
import com.wishreminder.app.data.OccasionStore
import java.time.LocalDate
import java.time.LocalDateTime

enum class ReminderKind { BEFORE, DAY }

data class Trigger(
    val occasion: Occasion,
    val kind: ReminderKind,
    val occurrence: LocalDate,
    val at: LocalDateTime,
) {
    val key: String get() = "${occasion.id}|$kind|$occurrence"
}

object ReminderEngine {

    /** Reminder moments for the next two occurrences of [o]. */
    fun triggersFor(o: Occasion, today: LocalDate): List<Trigger> {
        val next = o.nextOccurrence(today)
        val occurrences = listOf(next, o.dateIn(next.year + 1))
        val result = mutableListOf<Trigger>()
        for (occ in occurrences) {
            if (o.remindOnDay) {
                result += Trigger(o, ReminderKind.DAY, occ, occ.atTime(o.dayTime))
            }
            if (o.remindBefore && o.beforeDays > 0) {
                val at = occ.minusDays(o.beforeDays.toLong()).atTime(o.beforeTime)
                result += Trigger(o, ReminderKind.BEFORE, occ, at)
            }
        }
        return result
    }

    /** Shows every reminder whose time has come and that hasn't popped up yet. */
    fun processDue(context: Context) {
        val settings = AppSettings(context)
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val fired = settings.firedKeys.toMutableSet()
        val list = OccasionStore.load(context).toMutableList()
        var listChanged = false

        for (i in list.indices) {
            for (t in triggersFor(list[i], today)) {
                val inWindow = when (t.kind) {
                    ReminderKind.DAY -> t.occurrence == today
                    ReminderKind.BEFORE -> today.isBefore(t.occurrence)
                }
                if (t.at.isAfter(now) || !inWindow || t.key in fired) continue
                fired += t.key

                var current = list[i]
                var smsResult: Boolean? = null
                if (t.kind == ReminderKind.DAY && current.autoSms && current.phone.isNotBlank()) {
                    if (current.lastAutoSmsYear == today.year) {
                        smsResult = true
                    } else {
                        val sent = Messaging.sendSmsDirect(
                            context, current.phone, current.formattedMessage(today)
                        )
                        smsResult = sent
                        if (sent) {
                            current = current.copy(lastAutoSmsYear = today.year)
                            list[i] = current
                            listChanged = true
                        }
                    }
                }
                Notifier.notify(context, current, t.kind, t.occurrence, smsResult)
            }
        }

        if (listChanged) OccasionStore.save(context, list)
        val oldest = today.minusDays(10)
        settings.firedKeys = fired.filter { key ->
            runCatching { !LocalDate.parse(key.substringAfterLast('|')).isBefore(oldest) }
                .getOrDefault(false)
        }.toSet()
    }

    /** Fires due reminders and schedules the next alarm. */
    fun sync(context: Context) {
        processDue(context)
        ReminderScheduler.scheduleNext(context)
    }
}
