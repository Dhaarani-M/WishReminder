package com.wishreminder.app.data

import org.json.JSONObject
import java.time.LocalDate
import java.time.Year
import java.time.temporal.ChronoUnit
import java.util.UUID

enum class OccasionType(val label: String, val emoji: String, val defaultMessage: String) {
    BIRTHDAY(
        "Birthday", "🎂",
        "Happy Birthday {name}! 🎂🎉 Wishing you a wonderful year ahead filled with joy and success."
    ),
    ANNIVERSARY(
        "Anniversary", "💍",
        "Happy {nth} Anniversary {name}! 💐 Wishing you many more years of love and happiness together."
    );
}

data class Occasion(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String,
    val type: OccasionType,
    val day: Int,
    val month: Int,
    val year: Int? = null,
    val message: String,
    val autoSms: Boolean = false,
    val lastAutoSmsYear: Int = 0,
) {
    /** The occasion date in [y]; 29 Feb falls back to 28 Feb in non-leap years. */
    fun dateIn(y: Int): LocalDate {
        val d = if (month == 2 && day == 29 && !Year.isLeap(y.toLong())) 28 else day
        return LocalDate.of(y, month, d)
    }

    fun nextOccurrence(from: LocalDate = LocalDate.now()): LocalDate {
        val thisYear = dateIn(from.year)
        return if (thisYear.isBefore(from)) dateIn(from.year + 1) else thisYear
    }

    fun daysUntil(from: LocalDate = LocalDate.now()): Long =
        ChronoUnit.DAYS.between(from, nextOccurrence(from))

    fun yearsOn(date: LocalDate): Int? = year?.let { date.year - it }?.takeIf { it > 0 }

    fun formattedMessage(on: LocalDate = nextOccurrence()): String =
        format(message, name, yearsOn(on))

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("phone", phone)
        put("type", type.name)
        put("day", day)
        put("month", month)
        if (year != null) put("year", year)
        put("message", message)
        put("autoSms", autoSms)
        put("lastAutoSmsYear", lastAutoSmsYear)
    }

    companion object {
        fun fromJson(o: JSONObject) = Occasion(
            id = o.getString("id"),
            name = o.getString("name"),
            phone = o.optString("phone", ""),
            type = runCatching { OccasionType.valueOf(o.getString("type")) }
                .getOrDefault(OccasionType.BIRTHDAY),
            day = o.getInt("day"),
            month = o.getInt("month"),
            year = if (o.has("year")) o.getInt("year") else null,
            message = o.optString("message", ""),
            autoSms = o.optBoolean("autoSms", false),
            lastAutoSmsYear = o.optInt("lastAutoSmsYear", 0),
        )

        /** Replaces {name}, {years} and {nth} placeholders. */
        fun format(template: String, name: String, years: Int?): String =
            template
                .replace("{name}", name)
                .replace("{years}", years?.toString() ?: "")
                .replace("{nth}", years?.let { ordinal(it) } ?: "")
                .replace(Regex(" {2,}"), " ")
                .trim()

        fun ordinal(n: Int): String {
            val suffix = if (n % 100 in 11..13) "th" else when (n % 10) {
                1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th"
            }
            return "$n$suffix"
        }
    }
}
