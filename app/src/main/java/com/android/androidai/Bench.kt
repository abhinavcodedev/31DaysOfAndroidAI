package com.android.androidai

import android.content.Context
import android.os.Debug
import java.io.File

data class Bench(
    val name: String,
    val fileMb: Long,
    val loadMs: Long,
    val ramMb: Int,
    val passed: Int,
    val total: Int,
    val tokensPerSecond: Double,
    val backend: String,
)

fun pssMb(): Int = Debug.MemoryInfo()
    .also { Debug.getMemoryInfo(it) }.totalPss / 1024

suspend fun bench(
    context: Context,
    file: File,
    onProgress: (String) -> Unit = {}
): Bench {
    onProgress("Loading ${file.name}…")
    val llm = LocalLlm(context)
    val before = pssMb()
    val loadMs = llm.load(file)
    var peakRamMb = (pssMb() - before).coerceAtLeast(0)
    try {
        var passed = 0
        PROBES.forEachIndexed { index, probe ->
            onProgress("Benching ${file.name}… probe ${index + 1} of ${PROBES.size}")
            llm.newChat(GREEDY)
            val answer = StringBuilder()
            llm.sendMeasured(probe.question) { answer.append(it) }
            if (probe.mustContain.all { answer.contains(it, ignoreCase = true) }) {
                passed++
            }
            peakRamMb = maxOf(peakRamMb, (pssMb() - before).coerceAtLeast(0))
        }
        val speeds = List(3) { runIdx ->
            onProgress("Benching ${file.name}… speed test ${runIdx + 1} of 3")
            llm.newChat(GREEDY)
            val stats = llm.sendMeasured(SPEED_PROMPT) {}
            peakRamMb = maxOf(peakRamMb, (pssMb() - before).coerceAtLeast(0))
            stats.tokensPerSecond
        }.sorted()
        return Bench(
            name = file.name,
            fileMb = file.length() / 1_000_000,
            loadMs = loadMs,
            ramMb = peakRamMb,
            passed = passed,
            total = PROBES.size,
            tokensPerSecond = speeds[1],
            backend = llm.backend
        )
    } finally {
        llm.close()
    }
}
