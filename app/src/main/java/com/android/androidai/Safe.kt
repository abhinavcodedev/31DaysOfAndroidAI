package com.android.androidai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

sealed interface AiError {
    val message: String
    val retry: Boolean
}

data class Temporary(
    override val message: String,
) : AiError {
    override val retry = true
}

data class Permanent(
    override val message: String,
) : AiError {
    override val retry = false
}

fun Throwable.toAiError(): AiError = when {
    this is IOException || cause is IOException -> Temporary("No internet. Connect and tap Retry.")
    this is QuotaExceededException -> Temporary("Lots of people here. Trying again…")
    this is ServerException -> Temporary("The AI is busy. Trying again…")
    this is RequestTimeoutException -> Temporary("Taking too long. Check your internet.")
    this is PromptBlockedException -> Permanent("That was blocked. Try other words.")
    this is ResponseStoppedException -> Permanent("The AI stopped early. Try again.")
    this is InvalidAPIKeyException || this is ServiceDisabledException -> Permanent("App isn't set up right. Update it.")
    else -> Permanent("Something went wrong. Tap Retry.")
}

fun checkOnline() {
    try {
        val context = AndroidAIApplication.instance
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.activeNetwork
        val capabilities = cm?.getNetworkCapabilities(network)
        val hasInternet = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        if (!hasInternet) {
            throw IOException("No internet. Connect and tap Retry.")
        }
    } catch (e: Exception) {
        if (e is IOException) throw e
    }
}

suspend fun <T> withRetry(
    times: Int = 3,
    block: suspend () -> T,
): T {
    checkOnline()
    var wait = 1_000L
    repeat(times - 1) {
        try {
            return block()
        } catch (e: Throwable) {
            if (e is CancellationException || !e.toAiError().retry) throw e
            delay((wait + Random.nextLong(250)).milliseconds)
            checkOnline()
            wait *= 2
        }
    }
    return block()
}

val safeModel: GenerativeModel by lazy {
    Firebase
        .ai(backend = GenerativeBackend.googleAI())
        .generativeModel(
            modelName = "gemini-3.5-flash-lite",
            requestOptions = RequestOptions(
                timeoutInMillis = 30_000,
            ),
        )
}

sealed interface UiState {
    data object Idle : UiState
    data object Loading : UiState
    data class Reply(val text: String) : UiState
    data class Error(val message: String) : UiState
}
