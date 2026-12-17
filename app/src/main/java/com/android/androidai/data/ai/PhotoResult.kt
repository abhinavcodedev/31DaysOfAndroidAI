package com.android.androidai.data.ai

import android.content.Context
import android.net.Uri
import com.android.androidai.data.db.Note
import com.android.androidai.data.util.loadPhoto
import com.android.androidai.data.util.savePhoto
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

sealed interface PhotoResult {
    data class Read(val note: Note, val unsure: List<String>) : PhotoResult
    data object Unreadable : PhotoResult
}

fun parseNote(json: String, photoPath: String?): PhotoResult {
    val o = JSONObject(json)
    if (!o.getBoolean("readable") || o.getString("text").isBlank()) return PhotoResult.Unreadable

    // isNull first: optString() would turn a JSON null into the text "null".
    val date = if (o.isNull("date")) null else o.getString("date")
    val amount = if (o.isNull("amount")) null else o.getDouble("amount")

    val note = Note(
        kind = o.getString("kind"),
        title = o.getString("title").ifBlank { "Untitled" },
        text = o.getString("text"),
        date = date?.takeIf { runCatching { LocalDate.parse(it) }.isSuccess },
        amount = amount?.takeIf { it > 0 },
        todos = o.getJSONArray("todos").strings().joinToString("\n"),
        photoPath = photoPath,
    )
    return PhotoResult.Read(note, o.getJSONArray("unsure").strings())
}

fun JSONArray.strings(): List<String> = List(length()) { getString(it) }

suspend fun readPhoto(context: Context, uri: Uri): PhotoResult {
    val photo = loadPhoto(context, uri)
    val json = askAboutPhoto(photo).text.orEmpty()
    return parseNote(json, savePhoto(context, photo))
}
