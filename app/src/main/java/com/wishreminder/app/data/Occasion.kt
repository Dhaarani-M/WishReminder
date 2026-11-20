package com.wishreminder.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.Year
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.UUID

enum class OccasionType(val label: String, val emoji: String, val greeting: String) {
    BIRTHDAY("Birthday", "🎂", "Happy Birthday"),
    ANNIVERSARY("Anniversary", "💍", "Happy Anniversary");
}

data class Photo(val path: String, val year: Int, val addedAt: Long) {
    fun toJson(): JSONObject = JSONObject()
        .put("path", path)
        .put("year", year)
        .put("addedAt", addedAt)

    companion object {
        fun fromJson(o: JSONObject) = Photo(
            path = o.getString("path"),
            year = o.optInt("year", LocalDate.now().year),
            addedAt = o.optLong("addedAt", 0L),
        )
    }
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
    val avatarPath: String? = null,
    val photos: List<Photo> = emptyList(),
    val remindBefore: Boolean = true,
    val beforeDays: Int = 1,
    /** Minutes after midnight, e.g. 20:00 = 1200. */
    val beforeMinutes: Int = DEFAULT_BEFORE_MINUTES,
    val remindOnDay: Boolean = true,
    val dayMinutes: Int = DEFAULT_DAY_MINUTES,
) {
    val beforeTime: LocalTime get() = LocalTime.of(beforeMinutes / 60, beforeMinutes % 60)
    val dayTime: LocalTime get() = LocalTime.of(dayMinutes / 60, dayMinutes % 60)

    val initials: String
        get() = name.split(Regex("[\\s&,+]+"))
            .mapNotNull { w -> w.firstOrNull { it.isLetter() }?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifEmpty { type.emoji }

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

    /** "Turning 25" / "28th anniversary", or null when the year is unknown. */
    fun milestone(on: LocalDate = nextOccurrence()): String? {
        val y = yearsOn(on) ?: return null
        return when (type) {
            OccasionType.BIRTHDAY -> "Turning $y"
            OccasionType.ANNIVERSARY -> "${ordinal(y)} anniversary"
        }
    }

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
        if (avatarPath != null) put("avatarPath", avatarPath)
        put("photos", JSONArray().apply { photos.forEach { put(it.toJson()) } })
        put("remindBefore", remindBefore)
        put("beforeDays", beforeDays)
        put("beforeMinutes", beforeMinutes)
        put("remindOnDay", remindOnDay)
        put("dayMinutes", dayMinutes)
    }

    companion object {
        const val DEFAULT_BEFORE_MINUTES = 20 * 60
        const val DEFAULT_DAY_MINUTES = 9 * 60

        private val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

        fun timeLabel(minutes: Int): String =
            LocalTime.of(minutes / 60, minutes % 60).format(timeFormat)

        fun daysLabel(days: Int): String = when (days) {
            1 -> "1 day"
            7 -> "1 week"
            else -> "$days days"
        }

        fun fromJson(o: JSONObject): Occasion {
            val photosJson = o.optJSONArray("photos")
            val photos = if (photosJson == null) emptyList() else
                (0 until photosJson.length()).map { Photo.fromJson(photosJson.getJSONObject(it)) }
            return Occasion(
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
                avatarPath = if (o.has("avatarPath")) o.getString("avatarPath") else null,
                photos = photos,
                remindBefore = o.optBoolean("remindBefore", true),
                beforeDays = o.optInt("beforeDays", 1),
                beforeMinutes = o.optInt("beforeMinutes", DEFAULT_BEFORE_MINUTES),
                remindOnDay = o.optBoolean("remindOnDay", true),
                dayMinutes = o.optInt("dayMinutes", DEFAULT_DAY_MINUTES),
            )
        }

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
