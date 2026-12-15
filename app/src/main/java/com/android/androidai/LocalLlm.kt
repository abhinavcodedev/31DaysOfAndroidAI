package com.android.androidai

import android.content.Context
import android.os.SystemClock
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

data class ReplyStats(
    val firstTokenMs: Long,
    val tokensPerSecond: Double,
)

val CHAT = SamplerConfig(topK = 40, topP = 0.95, temperature = 0.7)
val GREEDY = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.1)

class LocalLlm(private val context: Context) {
    private var engine: Engine? = null
    private var chat: Conversation? = null
    var backend = "none"
        private set

    /** Forgets the history. The model stays. Offloaded to IO thread to prevent ANR. */
    suspend fun newChat(sampler: SamplerConfig = CHAT) = withContext(Dispatchers.IO) {
        try {
            chat?.close()
        } catch (_: Exception) {}
        chat = checkNotNull(engine).createConversation(
            ConversationConfig(
                systemInstruction = Contents.of(
                    "Answer briefly and exactly as asked."
                ),
                samplerConfig = sampler,
            )
        )
    }

    suspend fun load(model: File): Long =
        withContext(Dispatchers.IO) {
            require(model.exists()) { "No model at ${model.path}" }
            val start = SystemClock.elapsedRealtime()
            val choices = listOf(
                "GPU" to Backend.GPU(),
                "CPU" to Backend.CPU(),
            )
            for ((name, choice) in choices) {
                val candidate = Engine(
                    EngineConfig(
                        modelPath = model.path,
                        backend = choice,
                        cacheDir = context.cacheDir.path,
                    )
                )
                try {
                    candidate.initialize()
                    engine = candidate
                    backend = name
                    break
                } catch (e: Exception) {
                    runCatching { candidate.close() }
                }
            }
            checkNotNull(engine) { "Didn't load on GPU or CPU" }
            newChat()
            SystemClock.elapsedRealtime() - start
        }

    /** Streams the reply, piece by piece. */
    fun send(text: String): Flow<String> =
        checkNotNull(chat).sendMessageAsync(text)
            .map { it.toString() }
            .flowOn(Dispatchers.IO)

    /** Closes conversation and engine off the main thread. */
    suspend fun close() = withContext(Dispatchers.IO) {
        try {
            chat?.close()
        } catch (_: Exception) {}
        chat = null
        try {
            engine?.close()
        } catch (_: Exception) {}
        engine = null
    }
}

suspend fun LocalLlm.sendMeasured(
    text: String,
    onPiece: (String) -> Unit,
): ReplyStats {
    val sent = SystemClock.elapsedRealtime()
    var first = 0L
    var chars = 0
    send(text).collect { piece ->
        if (first == 0L) first = SystemClock.elapsedRealtime()
        chars += piece.length
        onPiece(piece)
    }
    val decodeSeconds =
        (SystemClock.elapsedRealtime() - first)
            .coerceAtLeast(1) / 1000.0
    return ReplyStats(
        firstTokenMs = first - sent,
        tokensPerSecond = (chars / 4.0) / decodeSeconds,
    )
}
