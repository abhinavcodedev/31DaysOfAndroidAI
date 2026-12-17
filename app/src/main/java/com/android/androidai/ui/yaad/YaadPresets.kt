package com.android.androidai.ui.yaad

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import kotlin.random.Random

enum class YaadPreset(
    val label: String,
    val icon: String,
    val description: String
) {
    ELECTRIC_BILL("Electric Bill", "🧾", "Bill with clear date, amount & account info"),
    WEDDING_INVITE("Wedding Invite", "💒", "Event invitation with date & venue"),
    WHITEBOARD("Whiteboard Notes", "🧠", "Meeting action items & sprint notes"),
    BLURRY_PHOTO("Blurry Photo", "🌫️", "Extremely blurry image (tests 'I can't read this')"),
    THUMB_OVER_BILL("Bill with Covered Total", "👍", "Bill with total covered by thumb (tests null amount)"),
    DOG_PHOTO("Dog Photo", "🐶", "Non-text photo of a pet (tests kind: other & no to-dos)")
}

object YaadPresetGenerator {

    fun generatePresetBitmap(preset: YaadPreset): Bitmap {
        val width = 800
        val height = 600
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply { isAntiAlias = true }

        when (preset) {
            YaadPreset.ELECTRIC_BILL -> drawBill(canvas, paint, width, height)
            YaadPreset.WEDDING_INVITE -> drawInvite(canvas, paint, width, height)
            YaadPreset.WHITEBOARD -> drawWhiteboard(canvas, paint, width, height)
            YaadPreset.BLURRY_PHOTO -> drawBlurry(canvas, paint, width, height)
            YaadPreset.THUMB_OVER_BILL -> drawThumbCoveredBill(canvas, paint, width, height)
            YaadPreset.DOG_PHOTO -> drawDog(canvas, paint, width, height)
        }

        return bitmap
    }

    private fun drawBill(canvas: Canvas, paint: Paint, width: Int, height: Int) {
        canvas.drawColor(Color.parseColor("#F8F9FA"))

        paint.color = Color.parseColor("#1E3A8A")
        canvas.drawRect(0f, 0f, width.toFloat(), 110f, paint)

        paint.color = Color.WHITE
        paint.textSize = 36f
        paint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("METRO ELECTRIC UTILITY", 40f, 70f, paint)

        paint.color = Color.WHITE
        canvas.drawRect(40f, 140f, (width - 40).toFloat(), (height - 40).toFloat(), paint)

        paint.color = Color.parseColor("#1F2937")
        paint.textSize = 28f
        paint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("ACCOUNT STATEMENT", 60f, 190f, paint)

        paint.textSize = 24f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText("Account No: 9842-1049-55", 60f, 240f, paint)
        canvas.drawText("Billing Date: 2026-12-18", 60f, 280f, paint)

        paint.color = Color.parseColor("#DC2626")
        paint.textSize = 32f
        paint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("AMOUNT DUE: $64.50", 60f, 350f, paint)

        paint.color = Color.parseColor("#991B1B")
        paint.textSize = 26f
        canvas.drawText("DUE DATE: 2026-12-28", 60f, 400f, paint)

        paint.color = Color.parseColor("#4B5563")
        paint.textSize = 22f
        canvas.drawText("• Pay online at metroelectric.com before deadline", 60f, 460f, paint)
        canvas.drawText("• Keep confirmation receipt for records", 60f, 500f, paint)
    }

    private fun drawInvite(canvas: Canvas, paint: Paint, width: Int, height: Int) {
        canvas.drawColor(Color.parseColor("#FFFBEB"))

        paint.color = Color.parseColor("#B45309")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f
        canvas.drawRect(30f, 30f, (width - 30).toFloat(), (height - 30).toFloat(), paint)

        paint.style = Paint.Style.FILL
        paint.textSize = 36f
        paint.typeface = Typeface.SERIF
        paint.color = Color.parseColor("#78350F")
        canvas.drawText("Together with their families", 180f, 120f, paint)

        paint.textSize = 48f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
        canvas.drawText("Anand & Meera", 230f, 210f, paint)

        paint.textSize = 28f
        paint.typeface = Typeface.SERIF
        canvas.drawText("invite you to celebrate their wedding", 140f, 290f, paint)

        paint.textSize = 32f
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.color = Color.parseColor("#B45309")
        canvas.drawText("Date: 2026-11-14", 250f, 380f, paint)
        canvas.drawText("Venue: Grand Ballroom, City Hotel", 140f, 440f, paint)

        paint.textSize = 24f
        paint.color = Color.parseColor("#92400E")
        canvas.drawText("RSVP by Oct 30 to +1 555-0198", 220f, 520f, paint)
    }

    private fun drawWhiteboard(canvas: Canvas, paint: Paint, width: Int, height: Int) {
        canvas.drawColor(Color.parseColor("#F3F4F6"))

        paint.color = Color.parseColor("#2563EB")
        paint.textSize = 36f
        paint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("SPRINT 14 ROADMAP & NOTES", 50f, 80f, paint)

        paint.strokeWidth = 4f
        canvas.drawLine(50f, 100f, 750f, 100f, paint)

        paint.color = Color.parseColor("#1E1B4B")
        paint.textSize = 28f
        canvas.drawText("Goals for this sprint:", 50f, 160f, paint)
        canvas.drawText("1. Room DB migration & schema testing", 80f, 210f, paint)
        canvas.drawText("2. Multimodal AI photo parsing", 80f, 260f, paint)

        paint.color = Color.parseColor("#DC2626")
        canvas.drawText("ACTION ITEMS:", 50f, 340f, paint)

        paint.color = Color.parseColor("#065F46")
        paint.textSize = 26f
        canvas.drawText("[ ] Review PR #42 by Friday", 80f, 390f, paint)
        canvas.drawText("[ ] Deploy staging build for QA", 80f, 440f, paint)
    }

    private fun drawBlurry(canvas: Canvas, paint: Paint, width: Int, height: Int) {
        val random = Random(42)
        canvas.drawColor(Color.parseColor("#374151"))

        paint.color = Color.parseColor("#4B5563")
        for (i in 0..100) {
            val cx = random.nextFloat() * width
            val cy = random.nextFloat() * height
            val radius = 20f + random.nextFloat() * 90f
            canvas.drawCircle(cx, cy, radius, paint)
        }
    }

    private fun drawThumbCoveredBill(canvas: Canvas, paint: Paint, width: Int, height: Int) {
        // Same bill as electric bill, but with a big dark oval (thumb) covering the TOTAL AMOUNT line!
        drawBill(canvas, paint, width, height)

        // Draw thumb obstruction over total amount area (x: 50..450, y: 310..380)
        paint.color = Color.parseColor("#78350F")
        paint.style = Paint.Style.FILL
        canvas.drawOval(40f, 310f, 480f, 380f, paint)

        paint.color = Color.parseColor("#F59E0B")
        paint.textSize = 24f
        paint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("👍 (THUMB COVERING TOTAL AMOUNT)", 60f, 350f, paint)
    }

    private fun drawDog(canvas: Canvas, paint: Paint, width: Int, height: Int) {
        canvas.drawColor(Color.parseColor("#FEF3C7"))

        // Draw simple dog silhouette art
        paint.color = Color.parseColor("#92400E")
        paint.style = Paint.Style.FILL

        // Head
        canvas.drawCircle((width / 2).toFloat(), 240f, 100f, paint)
        // Ears
        canvas.drawOval(260f, 160f, 320f, 290f, paint)
        canvas.drawOval(480f, 160f, 540f, 290f, paint)
        // Snout
        paint.color = Color.parseColor("#78350F")
        canvas.drawCircle((width / 2).toFloat(), 280f, 450f / 10f, paint)
        // Nose
        paint.color = Color.BLACK
        canvas.drawCircle((width / 2).toFloat(), 265f, 18f, paint)
        // Eyes
        canvas.drawCircle(360f, 210f, 12f, paint)
        canvas.drawCircle(440f, 210f, 12f, paint)

        // Text banner at bottom
        paint.color = Color.parseColor("#B45309")
        paint.textSize = 32f
        paint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("Golden Retriever Dog Photo", 200f, 480f, paint)
        paint.textSize = 22f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText("(No text, bill or dates present)", 250f, 520f, paint)
    }
}
