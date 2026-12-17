package com.android.androidai.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.android.androidai.data.util.loadPhoto
import com.google.firebase.ai.type.ContentModality
import java.io.ByteArrayOutputStream

data class SizeResult(
    val maxSide: Int,
    val kb: Int,
    val imageTokens: Int?,
    val ms: Long,
    val json: String
)

suspend fun compareSizes(context: Context, uri: Uri): List<SizeResult> =
    listOf(384, 1024, 2048).map { side ->
        val photo = loadPhoto(context, uri, side)
        val bytes = ByteArrayOutputStream().also {
            photo.compress(Bitmap.CompressFormat.JPEG, 80, it)
        }
        val start = System.nanoTime()
        val reply = askAboutPhoto(photo)
        SizeResult(
            maxSide = side,
            kb = bytes.size() / 1024,
            imageTokens = reply.usageMetadata?.promptTokensDetails
                ?.firstOrNull { it.modality == ContentModality.IMAGE }?.tokenCount,
            ms = (System.nanoTime() - start) / 1_000_000,
            json = reply.text.orEmpty(),
        )
    }
