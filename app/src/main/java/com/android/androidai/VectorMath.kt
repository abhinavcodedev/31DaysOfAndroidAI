package com.android.androidai

import kotlin.math.sqrt

fun dot(a: FloatArray, b: FloatArray): Float {
    require(a.size == b.size) { "Vectors from different models: ${a.size} and ${b.size}" }
    var sum = 0f
    for (i in a.indices) sum += a[i] * b[i]
    return sum
}

/** Scale a vector to length 1. Then cosine similarity is just the dot product. */
fun normalize(v: FloatArray): FloatArray {
    val length = sqrt(dot(v, v))
    return if (length == 0f) v else FloatArray(v.size) { v[it] / length }
}

fun cosine(a: FloatArray, b: FloatArray) = dot(normalize(a), normalize(b))
