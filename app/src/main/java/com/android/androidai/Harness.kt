package com.android.androidai

import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import java.util.Locale
import kotlin.math.roundToInt

data class Task(
    val name: String,
    val prompt: String,
)

const val APP_DOMAIN_SUMMARY_TEXT =
    "Android AI development enables running Generative AI models directly on user devices as well as leveraging cloud-based Large Language Models. On-device models like Gemini Nano and LiteRT-LM models offer zero latency cost per request, work fully offline, and guarantee user privacy since prompt data never leaves the mobile device. However, on-device models are constrained by mobile hardware capabilities such as available System RAM, GPU compute shaders, and battery thermals. High memory pressure can cause Low Memory Kills or thermal throttling during long inference runs. In contrast, cloud AI backends powered by Firebase AI Logic and Gemini Flash process complex reasoning tasks with higher capacity, but introduce network latency and per-token operating costs. Implementing an intelligent routing harness measures performance metrics including Time to First Token (TTFT), decoding speed in tokens per second, total execution duration, and thermal status. By systematically benchmarking tasks like short-answer generation, text summarization, and structured JSON extraction, mobile applications can dynamically route requests to either local edge execution or cloud API endpoints based on empirical performance thresholds."

val TASKS = listOf(
    Task(
        "short",
        "In one sentence, what does a ViewModel do in Android?"
    ),
    Task(
        "summary",
        "Summarise in three bullets: $APP_DOMAIN_SUMMARY_TEXT"
    ),
    Task(
        "json",
        "Reply with only JSON with keys name, city, date: 'Priya flies to Pune on 14 March.'"
    ),
)

data class RunResult(
    val engine: String,
    val task: String,
    val ttftMs: Long?,
    val totalMs: Long,
    val tokensPerSecond: Double?,
    val outTokens: Int,
    val error: String?,
    val thermal: Int,
)

data class EngineReport(
    val engine: String,
    val prepareMs: Long,
    val runs: List<RunResult>,
)

fun <T : Comparable<T>> List<T>.pct(p: Double): T? =
    if (isEmpty()) null
    else sorted()[((size - 1) * p).roundToInt()]

data class Row(
    val engine: String,
    val task: String,
    val ttftMedian: Long?,
    val ttftP90: Long?,
    val tpsMedian: Double?,
    val totalMedian: Long?,
    val errors: Int,
    val runs: Int,
)

fun EngineReport.rows(): List<Row> =
    runs.groupBy { it.task }.map { (task, rs) ->
        val ok = rs.filter { it.error == null }
        Row(
            engine,
            task,
            ttftMedian = ok.mapNotNull { it.ttftMs }.pct(0.5),
            ttftP90 = ok.mapNotNull { it.ttftMs }.pct(0.9),
            tpsMedian = ok.mapNotNull { it.tokensPerSecond }.pct(0.5),
            totalMedian = ok.map { it.totalMs }.pct(0.5),
            errors = rs.size - ok.size,
            runs = rs.size,
        )
    }

fun List<EngineReport>.toCsv(): String =
    "engine,task,ttft_ms,total_ms,tokens_per_s," +
        "out_tokens,error,thermal\n" +
        flatMap { it.runs }.joinToString("\n") {
            "${it.engine},${it.task},${it.ttftMs ?: ""}," +
                "${it.totalMs}," +
                "${it.tokensPerSecond?.let { s -> String.format(Locale.US, "%.1f", s) } ?: ""}," +
                "${it.outTokens},${it.error ?: ""},${it.thermal}"
        }

suspend fun measure(
    context: Context,
    engine: InferenceEngine,
    task: Task,
): RunResult {
    val start = SystemClock.elapsedRealtime()
    var first = 0L
    var chars = 0
    var firstChars = 0
    val error = try {
        withTimeout(60_000) {
            engine.generate(task.prompt).collect { piece ->
                if (first == 0L) {
                    first = SystemClock.elapsedRealtime()
                    firstChars = piece.length
                }
                chars += piece.length
            }
        }
        null
    } catch (e: TimeoutCancellationException) {
        "timeout"
    } catch (e: CancellationException) {
        throw e // harness stopped: don't record it
    } catch (e: Exception) {
        e.javaClass.simpleName
    }
    val end = SystemClock.elapsedRealtime()
    val decodeS = (end - first).coerceAtLeast(1) / 1000.0
    return RunResult(
        engine = engine.name,
        task = task.name,
        ttftMs = if (first > 0) first - start else null,
        totalMs = end - start,
        tokensPerSecond = if (first > 0)
            ((chars - firstChars) / 4.0) / decodeS else null,
        outTokens = chars / 4,
        error = error,
        thermal = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            context.getSystemService(PowerManager::class.java)?.currentThermalStatus ?: 0
        } else {
            0
        },
    )
}

suspend fun runHarness(
    context: Context,
    engines: List<InferenceEngine>,
    runs: Int = 5,
    onProgress: (String) -> Unit = {},
): List<EngineReport> = engines.map { engine ->
    val t0 = SystemClock.elapsedRealtime()
    engine.prepare()
    val prepareMs = SystemClock.elapsedRealtime() - t0
    try {
        val results = mutableListOf<RunResult>()
        for (task in TASKS) {
            measure(context, engine, task) // warm-up: thrown away
            repeat(runs) { i ->
                onProgress(
                    "${engine.name} · ${task.name} · run ${i + 1} of $runs"
                )
                results += measure(context, engine, task)
            }
        }
        EngineReport(engine.name, prepareMs, results)
    } finally {
        engine.close()
    }
}
