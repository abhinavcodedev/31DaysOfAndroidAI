package com.android.androidai

import kotlin.math.sqrt

/**
 * On-device, offline fallback vector embedding engine.
 * Converts text into numerical dense vectors ("Meaning as numbers") and computes
 * cosine similarity to match semantically similar concepts (e.g. "doctor" -> "dentist").
 */
object VectorSearchEngine {

    const val VECTOR_DIM = 64

    private val SEMANTIC_CLUSTERS = mapOf(
        // Health / Medical / Doctor cluster -> index 0
        setOf(
            "doctor", "dentist", "physician", "clinic", "hospital", "appointment",
            "checkup", "health", "medicine", "rx", "medical", "tooth", "teeth", "dr"
        ) to 0,

        // Finance / Bill / Payment cluster -> index 1
        setOf(
            "bill", "electric", "utility", "payment", "due", "amount", "money",
            "cost", "pay", "price", "account", "fee", "receipt", "invoice", "statement", "dollar", "usd"
        ) to 1,

        // Events / Celebrations / Invites cluster -> index 2
        setOf(
            "wedding", "invite", "party", "celebrate", "event", "ceremony",
            "ballroom", "rsvp", "gathering", "venue", "bride", "groom", "reception"
        ) to 2,

        // Work / Software / Project cluster -> index 3
        setOf(
            "sprint", "roadmap", "notes", "pr", "pull", "request", "qa",
            "deploy", "staging", "code", "review", "work", "meeting", "task", "todo", "action"
        ) to 3,

        // Food / Shopping / Groceries cluster -> index 4
        setOf(
            "food", "grocery", "groceries", "supermarket", "buy", "store",
            "dinner", "lunch", "breakfast", "eat", "market", "shop"
        ) to 4,

        // Time / Calendar / Schedule cluster -> index 5
        setOf(
            "friday", "monday", "tuesday", "wednesday", "thursday", "saturday",
            "sunday", "today", "tomorrow", "date", "schedule", "calendar", "time", "clock", "oclock"
        ) to 5
    )

    fun embed(text: String): FloatArray {
        val vector = FloatArray(VECTOR_DIM)
        if (text.isBlank()) return vector

        val tokens = tokenize(text)
        if (tokens.isEmpty()) return vector

        // 1. Semantic Cluster Projections
        for (token in tokens) {
            SEMANTIC_CLUSTERS.forEach { (cluster, dimIndex) ->
                if (cluster.contains(token) || cluster.any { token.contains(it) || it.contains(token) }) {
                    vector[dimIndex] += 1.8f
                }
            }
        }

        // 2. Continuous Subword Character N-Gram Hashing Projection
        for (token in tokens) {
            val weight = 1.0f / sqrt(token.length.toFloat()).coerceAtLeast(1.0f)
            val hash1 = (token.hashCode() and Int.MAX_VALUE) % (VECTOR_DIM - 6) + 6
            vector[hash1] += 1.0f * weight

            if (token.length >= 3) {
                for (i in 0..token.length - 3) {
                    val sub = token.substring(i, i + 3)
                    val hash2 = (sub.hashCode() and Int.MAX_VALUE) % (VECTOR_DIM - 6) + 6
                    vector[hash2] += 0.4f * weight
                }
            }
        }

        // 3. L2 Normalize vector to unit length
        return normalize(vector)
    }

    fun cosineSimilarity(v1: FloatArray, v2: FloatArray): Float {
        require(v1.size == v2.size) { "Vector dimensions must match (${v1.size} vs ${v2.size})" }
        return dot(normalize(v1), normalize(v2))
    }

    private fun tokenize(text: String): List<String> {
        return text.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split("\\s+".toRegex())
            .filter { it.isNotBlank() }
    }
}

class FallbackEmbedder : EmbedderInterface {
    override val modelId: String = "local_vector_engine:64"

    override suspend fun forSimilarity(text: String): FloatArray {
        return VectorSearchEngine.embed("task: sentence similarity | query: ${text.trim()}")
    }

    override suspend fun forQuery(text: String): FloatArray {
        return VectorSearchEngine.embed("task: search result | query: ${text.trim()}")
    }

    override suspend fun forDocument(title: String, text: String): FloatArray {
        return VectorSearchEngine.embed("title: ${title.ifBlank { "none" }} | text: ${text.trim()}")
    }

    override suspend fun close() {}
}
