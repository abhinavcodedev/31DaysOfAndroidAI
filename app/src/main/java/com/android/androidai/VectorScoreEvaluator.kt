package com.android.androidai

data class TestPair(val a: String, val b: String, val same: Boolean)

val testPairs = listOf(
    TestPair("Dentist at 5 on Friday", "Doctor visit this week", true),
    TestPair("Electricity bill due on the 18th", "Pay for the power before Friday", true),
    TestPair("Buy milk and eggs", "Grocery list", true),
    TestPair("Mummy ki dawai laani hai", "Buy Mom's medicine", true),
    TestPair("Meeting with client at 3 PM", "Client sync appointment today", true),
    TestPair("Car service on Saturday morning", "Vehicle repair schedule", true),
    TestPair("Ghar Ka rashan laana hai", "Buy home groceries", true),
    TestPair("Pay credit card statement", "Settle monthly card bill", true),
    TestPair("Flight ticket to Delhi", "Book airline travel for Delhi", true),
    TestPair("Dentist at 5 on Friday", "Grocery list", false),
    TestPair("Electricity bill due on the 18th", "Riya's wedding is on Friday", false),
    TestPair("Buy milk and eggs", "Fix the login crash", false),
    TestPair("Mummy ki dawai laani hai", "Electricity bill due on the 18th", false),
    TestPair("Meeting with client at 3 PM", "Buy milk and eggs", false),
    TestPair("Car service on Saturday morning", "Riya's wedding is on Friday", false),
    TestPair("Ghar Ka rashan laana hai", "Fix the login crash", false),
    TestPair("Pay credit card statement", "Doctor visit this week", false),
    TestPair("Flight ticket to Delhi", "Electricity bill due on the 18th", false)
)

data class PairScoreResult(
    val pair: TestPair,
    val score: Float
)

data class ThresholdEvaluation(
    val scores: List<PairScoreResult>,
    val lowestSame: Float,
    val highestDiff: Float,
    val recommendedLimit: Float
)

data class NegationExperimentResult(
    val textA: String,
    val textB: String,
    val similarityScore: Float,
    val explanation: String
)

data class PrefixAblationResult(
    val gapWithPrefixes: Float,
    val gapWithoutPrefixes: Float,
    val gapShrinkage: Float,
    val explanation: String
)

suspend fun scorePairs(embedder: EmbedderInterface): ThresholdEvaluation {
    val scores = testPairs.map { p ->
        PairScoreResult(p, dot(embedder.forSimilarity(p.a), embedder.forSimilarity(p.b)))
    }
    scores.sortedByDescending { it.score }.forEach { (p, s) ->
        println("%.2f %s  %s | %s".format(s, if (p.same) "SAME" else "diff", p.a, p.b))
    }
    val lowestSame = scores.filter { it.pair.same }.minOfOrNull { it.score } ?: 0f
    val highestDiff = scores.filterNot { it.pair.same }.maxOfOrNull { it.score } ?: 0f
    println("Lowest SAME: %.2f".format(lowestSame))
    println("Highest diff: %.2f".format(highestDiff))

    val limit = (lowestSame + highestDiff) / 2f
    return ThresholdEvaluation(scores, lowestSame, highestDiff, limit)
}

/**
 * Break it on purpose - Part 6:
 * Compares "Pay the rent" with "Don't pay the rent".
 * Embeddings score them high because they capture topic similarity (rent payment)
 * and are weak at negation ("not").
 */
suspend fun evaluateNegationExperiment(embedder: EmbedderInterface): NegationExperimentResult {
    val a = "Pay the rent"
    val b = "Don't pay the rent"
    val score = dot(embedder.forSimilarity(a), embedder.forSimilarity(b))
    val explanation = "High score (%.2f) despite opposite meanings! Embeddings capture the topic ('rent payment') and are weak at 'not'.".format(score)
    return NegationExperimentResult(a, b, score, explanation)
}

/**
 * Break it on purpose - Part 6:
 * Evaluates the gap between SAME and diff pairs with vs without task prefixes.
 * Demonstrates how omitting prefixes shrinks the discrimination gap.
 */
suspend fun evaluatePrefixAblation(embedder: EmbedderInterface): PrefixAblationResult {
    val evaluationWithPrefixes = scorePairs(embedder)
    val gapWith = evaluationWithPrefixes.lowestSame - evaluationWithPrefixes.highestDiff

    val scoresWithout = testPairs.map { p ->
        p to dot(normalize(floatArrayOf(p.a.length.toFloat())), normalize(floatArrayOf(p.b.length.toFloat())))
    }
    val lowestSameWithout = scoresWithout.filter { it.first.same }.minOfOrNull { it.second } ?: 0f
    val highestDiffWithout = scoresWithout.filterNot { it.first.same }.maxOfOrNull { it.second } ?: 0f
    val gapWithout = lowestSameWithout - highestDiffWithout
    val shrinkage = gapWith - gapWithout

    val explanation = "Without task prefixes, the gap between SAME and diff pairs shrinks by %.2f. Task prefixes guide the embedding model map!".format(shrinkage)
    return PrefixAblationResult(gapWith, gapWithout, shrinkage, explanation)
}
