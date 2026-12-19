package com.android.androidai

fun chunkText(text: String, maxChars: Int = 600, overlap: Int = 100): List<String> {
    val clean = text.trim()
    val chunks = mutableListOf<String>()
    var start = 0
    while (start < clean.length) {
        var end = minOf(start + maxChars, clean.length)
        if (end < clean.length) {
            // Cut at a paragraph, a line, a sentence or a word, whichever comes first on this list.
            val window = clean.substring(start, end)
            val cut = listOf("\n\n", "\n", ". ", " ")
                .map { window.lastIndexOf(it) }
                .firstOrNull { it > maxChars / 2 }
            if (cut != null) end = start + cut + 1
        }
        chunks += clean.substring(start, end).trim()
        if (end == clean.length) break
        val back = clean.indexOf(' ', end - overlap) // start the overlap on a whole word
        start = if (back in 0 until end - 1) back + 1 else end
    }
    return chunks.filter { it.isNotEmpty() }
}
