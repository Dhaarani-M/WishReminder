package com.wishreminder.app.data

import android.content.Context
import android.net.Uri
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
    fun find(context: Context, id: String): Occasion? = load(context).firstOrNull { it.id == id }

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
        PhotoStore.deleteAll(context, id)
    }
}

/** Copies picked photos into private storage so they stay available forever. */
object PhotoStore {
    private fun dir(context: Context, occasionId: String) =
        File(context.filesDir, "photos/$occasionId").apply { mkdirs() }

    fun import(context: Context, occasionId: String, uri: Uri): String? {
        return try {
            val ext = when (context.contentResolver.getType(uri)) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                "image/gif" -> "gif"
                else -> "jpg"
            }
            val target = File(
                dir(context, occasionId),
                "${System.currentTimeMillis()}_${(1000..9999).random()}.$ext",
            )
            val input = context.contentResolver.openInputStream(uri) ?: return null
            input.use { inp -> target.outputStream().use { out -> inp.copyTo(out) } }
            target.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    fun delete(path: String) {
        File(path).delete()
    }

    fun deleteAll(context: Context, occasionId: String) {
        File(context.filesDir, "photos/$occasionId").deleteRecursively()
    }
}
