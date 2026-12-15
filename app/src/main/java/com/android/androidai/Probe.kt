package com.android.androidai

data class Probe(
    val question: String,
    val mustContain: List<String>,
)

val PROBES = listOf(
    Probe("What is the capital of Australia? One word.", listOf("canberra")),
    Probe("What is 17 times 23? Only the number.", listOf("391")),
    Probe("How many days are in a leap year? Only the number.", listOf("366")),
    Probe("Translate 'thank you' into French.", listOf("merci")),
    Probe("Is Kotlin statically typed? Answer yes or no.", listOf("yes")),
    Probe("Reply with only this JSON: {\"ok\": true}", listOf("\"ok\"", "true")),
    Probe(
        "Which Android API runs deferrable background work that must survive a reboot? Two words or less.",
        listOf("workmanager")
    ),
    Probe("Spell the word Android backwards, letters only.", listOf("diordna")),
)

const val SPEED_PROMPT =
    "Explain in about 120 words how an Android app should handle a slow network."
