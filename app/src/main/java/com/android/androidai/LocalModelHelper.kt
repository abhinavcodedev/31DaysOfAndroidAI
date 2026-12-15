package com.android.androidai

import android.content.Context
import java.io.File

object LocalModelHelper {
    const val MODEL_FILE_NAME = "gemma.litertlm"

    fun getModelFile(context: Context): File {
        return File(context.getExternalFilesDir(null), MODEL_FILE_NAME)
    }

    fun isModelAvailable(context: Context): Boolean {
        return getModelFile(context).exists()
    }

    fun getAvailableModels(context: Context): List<File> {
        val dir = context.getExternalFilesDir(null) ?: return emptyList()
        val files = dir.listFiles { f -> f.extension == "litertlm" } ?: return emptyList()
        return files.sortedBy { it.length() }
    }
}
