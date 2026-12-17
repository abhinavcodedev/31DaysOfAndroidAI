package com.android.androidai.data.ai

import com.google.firebase.ai.type.Schema

val noteSchema = Schema.obj(
    mapOf(
        "readable" to Schema.boolean("false if the photo is too blurry or dark to read"),
        "kind" to Schema.enumeration(listOf("bill", "invite", "whiteboard", "handwritten", "other")),
        "title" to Schema.string("A short title, under 8 words"),
        "text" to Schema.string("All the text in the photo, in its original language"),
        "date" to Schema.string("The main date as YYYY-MM-DD, or null", nullable = true),
        "amount" to Schema.double("The total to pay, or null", nullable = true),
        "todos" to Schema.array(Schema.string(), "Things the reader must do. Empty if none"),
        "unsure" to Schema.array(Schema.string(), "Words or numbers you could not read clearly")
    )
)
