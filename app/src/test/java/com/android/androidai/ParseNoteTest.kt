package com.android.androidai

import com.android.androidai.data.ai.PhotoResult
import com.android.androidai.data.ai.parseNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParseNoteTest {

    @Test
    fun testParseValidBillNote() {
        val json = """
            {
              "readable": true,
              "kind": "bill",
              "title": "Electric Bill",
              "text": "Metro Utility Account Statement",
              "date": "2026-12-18",
              "amount": 64.50,
              "todos": ["Pay $64.50 by Dec 18"],
              "unsure": ["account no."]
            }
        """.trimIndent()

        val result = parseNote(json, "/path/to/photo.jpg")
        assertTrue(result is PhotoResult.Read)

        val read = result as PhotoResult.Read
        assertEquals("bill", read.note.kind)
        assertEquals("Electric Bill", read.note.title)
        assertEquals("Metro Utility Account Statement", read.note.text)
        assertEquals("2026-12-18", read.note.date)
        assertEquals(64.50, read.note.amount!!, 0.001)
        assertEquals("Pay $64.50 by Dec 18", read.note.todos)
        assertEquals(listOf("account no."), read.unsure)
        assertEquals("/path/to/photo.jpg", read.note.photoPath)
    }

    @Test
    fun testParseUnreadablePhotoReturnsUnreadable() {
        val json = """
            {
              "readable": false,
              "kind": "other",
              "title": "",
              "text": "",
              "date": null,
              "amount": null,
              "todos": [],
              "unsure": []
            }
        """.trimIndent()

        val result = parseNote(json, null)
        assertTrue(result is PhotoResult.Unreadable)
    }

    @Test
    fun testParseInvalidDateAndZeroAmountAreDropped() {
        val json = """
            {
              "readable": true,
              "kind": "invite",
              "title": "Party",
              "text": "Join us for party",
              "date": "invalid-date-31-13-2026",
              "amount": 0.0,
              "todos": [],
              "unsure": []
            }
        """.trimIndent()

        val result = parseNote(json, null)
        assertTrue(result is PhotoResult.Read)

        val read = result as PhotoResult.Read
        assertNull(read.note.date)
        assertNull(read.note.amount)
    }

    @Test
    fun testParseJsonNullDoesNotTurnIntoStringNull() {
        val json = """
            {
              "readable": true,
              "kind": "whiteboard",
              "title": "Brainstorm",
              "text": "Whiteboard notes",
              "date": null,
              "amount": null,
              "todos": ["Review PRs"],
              "unsure": []
            }
        """.trimIndent()

        val result = parseNote(json, null)
        assertTrue(result is PhotoResult.Read)

        val read = result as PhotoResult.Read
        assertNull(read.note.date)
        assertNull(read.note.amount)
    }
}
