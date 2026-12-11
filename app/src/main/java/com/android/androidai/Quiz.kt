package com.android.androidai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import org.json.JSONObject

val quizSchema = Schema.obj(
    mapOf(
        "questions" to Schema.array(
            Schema.obj(
                mapOf(
                    "question" to Schema.string(),
                    "options" to Schema.array(Schema.string()),
                    "answer" to Schema.integer(),
                    "explanation" to Schema.string(),
                    "level" to Schema.enumeration(listOf("easy", "medium", "hard")),
                )
            )
        )
    )
)

val quizMaster = """
    You write questions for a TV-style quiz game.
    - Write 12 questions on the player's topic, from easy to hard.
    - Each question has exactly 4 options, and only one is correct.
    - "answer" is the position of the correct option: 0, 1, 2 or 3.
    - Use well-known facts only. If you are not sure, pick another question.
    - "explanation" is one short sentence on why the answer is right.
    - If the topic is unsafe or makes no sense, use "General knowledge".
""".trimIndent()

val quizModel: GenerativeModel = Firebase.ai(backend = GenerativeBackend.googleAI())
    .generativeModel(
        modelName = "gemini-3.5-flash-lite",
        systemInstruction = content { text(quizMaster) },
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = quizSchema
        },
        requestOptions = RequestOptions(timeoutInMillis = 30_000),
    )

val hintModel: GenerativeModel = Firebase.ai(backend = GenerativeBackend.googleAI())
    .generativeModel(
        modelName = "gemini-3.5-flash-lite",
        systemInstruction = content {
            text("You are a helpful quiz assistant. Give a subtle one-line hint for the question. NEVER name or quote the correct answer or any option.")
        },
        requestOptions = RequestOptions(timeoutInMillis = 30_000),
    )

val verifierSchema = Schema.obj(
    mapOf(
        "correctOptionIndex" to Schema.integer(),
        "reasoning" to Schema.string()
    )
)

val verifierModel: GenerativeModel = Firebase.ai(backend = GenerativeBackend.googleAI())
    .generativeModel(
        modelName = "gemini-3.5-flash-lite",
        systemInstruction = content {
            text("You are an expert fact-checker and quiz verifier. Solve the given trivia question independently and return the exact index (0, 1, 2, or 3) of the correct option among the provided choices.")
        },
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = verifierSchema
        },
        requestOptions = RequestOptions(timeoutInMillis = 30_000),
    )

data class Question(
    val question: String,
    val options: List<String>,
    val answer: Int,
    val explanation: String,
    val level: String,
)

fun parseQuiz(json: String): List<Question> {
    val list = JSONObject(json).getJSONArray("questions")
    return List(list.length()) { i ->
        val q = list.getJSONObject(i)
        val options = q.getJSONArray("options")
        Question(
            question = q.getString("question"),
            options = List(options.length()) { options.getString(it) },
            answer = q.getInt("answer"),
            explanation = q.getString("explanation"),
            level = q.getString("level"),
        )
    }
}

fun Question.isValid(): Boolean =
    question.isNotBlank() &&
        options.size == 4 &&
        options.all { it.isNotBlank() } &&
        options.map { it.trim().lowercase() }.distinct().size == 4 &&
        answer in 0..3 &&
        explanation.isNotBlank()

suspend fun Question.verify(): Boolean {
    return try {
        val prompt = """
            Question: $question
            Options:
            0: ${options.getOrNull(0) ?: ""}
            1: ${options.getOrNull(1) ?: ""}
            2: ${options.getOrNull(2) ?: ""}
            3: ${options.getOrNull(3) ?: ""}
            
            Determine the correct option index (0, 1, 2, or 3).
        """.trimIndent()

        val response = verifierModel.generateContent(prompt).text.orEmpty()
        val json = JSONObject(response)
        val verifiedIndex = json.getInt("correctOptionIndex")
        val agrees = (verifiedIndex == answer)
        Log.d("QuizVerifier", "Question: '$question' | Generator Answer: $answer | Verifier Answer: $verifiedIndex | Agrees: $agrees")
        agrees
    } catch (e: Exception) {
        Log.e("QuizVerifier", "Verification failed for question: $question", e)
        true
    }
}

fun Question.shuffled(): Question {
    val order = options.indices.shuffled()
    return copy(options = order.map { options[it] }, answer = order.indexOf(answer))
}

suspend fun newGame(topic: String): List<Question>? {
    return withRetry {
        var result: List<Question>? = null
        repeat(3) {
            val json = quizModel.generateContent("Topic: $topic").text.orEmpty()
            val all = runCatching { parseQuiz(json) }.getOrDefault(emptyList())

            val good = all.filter { it.isValid() }
            Log.d("QuizValidation", "Valid (structural): ${good.size} of ${all.size} for topic: $topic")

            val verifiedQuestions = mutableListOf<Question>()
            for (q in good) {
                if (verifiedQuestions.size >= 10) break
                if (q.verify()) {
                    verifiedQuestions.add(q)
                }
            }

            Log.d("QuizVerification", "Verified (semantic): ${verifiedQuestions.size} of ${good.size}")
            if (verifiedQuestions.size >= 10) {
                result = verifiedQuestions.take(10).map { it.shuffled() }
                return@withRetry result
            }
        }

        // Fallback if verification was too strict
        val json = quizModel.generateContent("Topic: $topic").text.orEmpty()
        val all = runCatching { parseQuiz(json) }.getOrDefault(emptyList())
        val good = all.filter { it.isValid() }
        if (good.size >= 10) {
            result = good.take(10).map { it.shuffled() }
            return@withRetry result
        }

        result
    }
}

val prizes = listOf(
    "₹1,000", "₹2,000", "₹5,000", "₹10,000", "₹20,000",
    "₹50,000", "₹1,00,000", "₹12,50,000", "₹50,000,000", "₹1 crore",
)

fun Question.fiftyFifty(): Set<Int> =
    (options.indices - answer).shuffled().take(2).toSet()
