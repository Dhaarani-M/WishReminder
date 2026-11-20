package com.wishreminder.app.data

import android.content.Context
import org.json.JSONArray
import java.io.File

/** Stores occasions as a small JSON file in the app's private storage. */
object OccasionStore {
    private const val FILE_NAME = "occasions.json"

    private fun file(context: Context) = File(context.filesDir, FILE_NAME)

    @Synchronized
    fun load(context: Context): List<Occasion> {
        val f = file(context)
        if (!f.exists()) return emptyList()
        return try {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).map { Occasion.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun save(context: Context, items: List<Occasion>) {
        val arr = JSONArray()
        items.forEach { arr.put(it.toJson()) }
        val tmp = File(context.filesDir, "$FILE_NAME.tmp")
        tmp.writeText(arr.toString())
        tmp.renameTo(file(context))
    }

    @Synchronized
    fun upsert(context: Context, item: Occasion) {
        val list = load(context).toMutableList()
        val idx = list.indexOfFirst { it.id == item.id }
        if (idx >= 0) list[idx] = item else list.add(item)
        save(context, list)
    }

    @Synchronized
    fun delete(context: Context, id: String) {
        save(context, load(context).filterNot { it.id == id })
    }
}
