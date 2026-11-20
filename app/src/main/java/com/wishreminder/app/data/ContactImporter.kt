package com.wishreminder.app.data

import android.content.ContentResolver
import android.content.Context
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Phone
import java.time.LocalDate

/** Imports birthdays and anniversaries saved in the phone's contacts. Requires READ_CONTACTS. */
object ContactImporter {

    data class ParsedDate(val day: Int, val month: Int, val year: Int?)

    /** Returns the number of newly added occasions. */
    fun import(context: Context): Int {
        val existing = OccasionStore.load(context)
        val keys = existing.map { key(it) }.toMutableSet()
        val usedLines = existing.map { it.message }.toMutableList()
        val settings = AppSettings(context)
        val added = mutableListOf<Occasion>()
        val cr = context.contentResolver

        val projection = arrayOf(
            ContactsContract.Data.CONTACT_ID,
            ContactsContract.Data.DISPLAY_NAME,
            Event.START_DATE,
            Event.TYPE,
        )
        val selection = "${ContactsContract.Data.MIMETYPE} = ? AND ${Event.TYPE} IN (?, ?)"
        val args = arrayOf(
            Event.CONTENT_ITEM_TYPE,
            Event.TYPE_BIRTHDAY.toString(),
            Event.TYPE_ANNIVERSARY.toString(),
        )

        val c = cr.query(ContactsContract.Data.CONTENT_URI, projection, selection, args, null)
            ?: return 0
        try {
            while (c.moveToNext()) {
                val contactId = c.getLong(0)
                val name = c.getString(1) ?: continue
                val raw = c.getString(2) ?: continue
                val parsed = parseDate(raw) ?: continue
                val type = if (c.getInt(3) == Event.TYPE_ANNIVERSARY)
                    OccasionType.ANNIVERSARY else OccasionType.BIRTHDAY
                val occasion = Occasion(
                    name = name,
                    phone = phoneFor(cr, contactId),
                    type = type,
                    day = parsed.day,
                    month = parsed.month,
                    year = parsed.year,
                    message = SweetLines.pickUnique(type, usedLines),
                    beforeMinutes = settings.defaultBeforeMinutes,
                    dayMinutes = settings.defaultDayMinutes,
                )
                if (keys.add(key(occasion))) {
                    added += occasion
                    usedLines += occasion.message
                }
            }
        } finally {
            c.close()
        }

        if (added.isNotEmpty()) OccasionStore.save(context, existing + added)
        return added.size
    }

    private fun key(o: Occasion) = "${o.name.trim().lowercase()}|${o.type}|${o.month}|${o.day}"

    private fun phoneFor(cr: ContentResolver, contactId: Long): String {
        val c = cr.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.NUMBER),
            "${Phone.CONTACT_ID} = ?",
            arrayOf(contactId.toString()),
            "${Phone.IS_SUPER_PRIMARY} DESC, ${Phone.IS_PRIMARY} DESC",
        ) ?: return ""
        return try {
            if (c.moveToFirst()) c.getString(0) ?: "" else ""
        } finally {
            c.close()
        }
    }

    /** Handles the formats contact apps use: yyyy-MM-dd, --MM-dd, yyyyMMdd, dd.MM.yyyy, dd/MM/yyyy. */
    fun parseDate(raw: String): ParsedDate? {
        val s = raw.trim()
        val patterns = listOf(
            Regex("""^(\d{4})-(\d{1,2})-(\d{1,2}).*""") to Triple(3, 2, 1),
            Regex("""^--(\d{1,2})-?(\d{1,2})$""") to Triple(2, 1, 0),
            Regex("""^(\d{4})(\d{2})(\d{2})$""") to Triple(3, 2, 1),
            Regex("""^(\d{1,2})[./](\d{1,2})[./](\d{4})$""") to Triple(1, 2, 3),
        )
        for ((regex, idx) in patterns) {
            val m = regex.matchEntire(s) ?: continue
            val g = m.groupValues
            val day = g[idx.first].toInt()
            val month = g[idx.second].toInt()
            // Some contact apps store 1604 or 0000 when the year is unknown.
            val year = if (idx.third == 0) null else g[idx.third].toInt().takeIf { it >= 1900 }
            val valid = runCatching { LocalDate.of(2000, month, day) }.isSuccess
            return if (valid) ParsedDate(day, month, year) else null
        }
        return null
    }
}
