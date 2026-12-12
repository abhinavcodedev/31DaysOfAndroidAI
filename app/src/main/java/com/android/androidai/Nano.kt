package com.android.androidai

import android.content.Context
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.summarization.Summarization
import com.google.mlkit.genai.summarization.SummarizerOptions
import com.google.mlkit.genai.summarization.SummarizerOptions.InputType
import com.google.mlkit.genai.summarization.SummarizerOptions.Language
import com.google.mlkit.genai.summarization.SummarizerOptions.OutputType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.guava.await

enum class NanoStatus(val label: String) {
    AVAILABLE("Ready on this phone"),
    DOWNLOADABLE("Supported. Downloads on first use"),
    DOWNLOADING("Supported. Downloading now"),
    UNAVAILABLE("Not supported here. Use the cloud"),
}

suspend fun checkNano(context: Context): NanoStatus {
    val summarizer = Summarization.getClient(
        SummarizerOptions.builder(context)
            .setInputType(InputType.ARTICLE)
            .setOutputType(OutputType.ONE_BULLET)
            .setLanguage(Language.ENGLISH)
            .build()
    )
    return try {
        when (summarizer.checkFeatureStatus().await()) {
            FeatureStatus.AVAILABLE -> NanoStatus.AVAILABLE
            FeatureStatus.DOWNLOADABLE -> NanoStatus.DOWNLOADABLE
            FeatureStatus.DOWNLOADING -> NanoStatus.DOWNLOADING
            else -> NanoStatus.UNAVAILABLE
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        NanoStatus.UNAVAILABLE
    } finally {
        summarizer.close()
    }
}
