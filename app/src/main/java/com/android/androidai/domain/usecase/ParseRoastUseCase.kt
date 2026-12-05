package com.android.androidai.domain.usecase

import com.android.androidai.domain.model.ParsedRoast

class ParseRoastUseCase {
    operator fun invoke(text: String): ParsedRoast {
        return parseRoastResponse(text)
    }
}

fun parseRoastResponse(text: String): ParsedRoast {
    var roast: String? = null
    var fix: String? = null
    var score: Int? = null

    val lines = text.lines()
    val fixLines = mutableListOf<String>()
    var currentSection: String? = null

    for (line in lines) {
        val trimmed = line.trim()
        val lower = trimmed.lowercase()

        when {
            lower.startsWith("roast:") -> {
                roast = trimmed.substringAfter(":").trim()
                currentSection = "roast"
            }
            lower.startsWith("fix:") -> {
                val contentAfterFix = trimmed.substringAfter(":").trim()
                if (contentAfterFix.isNotEmpty()) {
                    fixLines.add(contentAfterFix)
                }
                currentSection = "fix"
            }
            lower.startsWith("score:") -> {
                val scoreStr = trimmed.substringAfter(":").trim().takeWhile { it.isDigit() }
                score = scoreStr.toIntOrNull()
                currentSection = "score"
            }
            else -> {
                if ((currentSection == "fix") && !lower.startsWith("score:")) {
                    fixLines.add(line)
                } else if ((currentSection == "roast") && roast != null && !lower.startsWith("fix:")) {
                    roast += "\n$line"
                }
            }
        }
    }

    if (fixLines.isNotEmpty()) {
        fix = fixLines.joinToString("\n").trim()
    }

    val isParsed = roast != null && (fix != null || score != null)
    return ParsedRoast(
        roast = roast,
        fix = fix,
        score = score?.coerceIn(0, 10),
        rawText = text,
        isParsed = isParsed
    )
}
