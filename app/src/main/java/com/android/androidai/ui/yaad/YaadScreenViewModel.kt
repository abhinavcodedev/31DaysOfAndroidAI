package com.android.androidai.ui.yaad

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.androidai.AndroidAIApplication
import com.android.androidai.data.ai.PhotoResult
import com.android.androidai.data.ai.readPhoto
import com.android.androidai.data.db.Note
import com.android.androidai.data.util.savePhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

sealed interface YaadUiState {
    data object Idle : YaadUiState
    data object Reading : YaadUiState
    data class Review(
        val note: Note,
        val unsure: List<String>,
        val photoUri: Uri
    ) : YaadUiState
    data object Unreadable : YaadUiState
    data class Error(val reason: String) : YaadUiState
}

class YaadViewModel : ViewModel() {

    private val noteDao by lazy {
        AndroidAIApplication.instance.notesDb.notes()
    }

    val notes: StateFlow<List<Note>> = noteDao.all()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow<YaadUiState>(YaadUiState.Idle)
    val uiState: StateFlow<YaadUiState> = _uiState.asStateFlow()

    fun createTempPictureUri(context: Context): Uri {
        val tempFile = File(context.cacheDir, "temp_photo_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }

    fun processPhotoUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { YaadUiState.Reading }

            try {
                when (val result = readPhoto(context, uri)) {
                    is PhotoResult.Unreadable -> {
                        _uiState.update { YaadUiState.Unreadable }
                    }
                    is PhotoResult.Read -> {
                        _uiState.update {
                            YaadUiState.Review(
                                note = result.note,
                                unsure = result.unsure,
                                photoUri = uri
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    YaadUiState.Error(e.localizedMessage ?: "Failed to read photo.")
                }
            }
        }
    }

    fun updateReviewNote(note: Note) {
        val currentState = _uiState.value
        if (currentState is YaadUiState.Review) {
            _uiState.update {
                currentState.copy(note = note)
            }
        }
    }

    fun saveNote(note: Note) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                noteDao.insert(note)
                _uiState.update { YaadUiState.Idle }
            } catch (e: Exception) {
                _uiState.update { YaadUiState.Error("Database save failed: ${e.localizedMessage}") }
            }
        }
    }

    fun discardReview() {
        _uiState.update { YaadUiState.Idle }
    }

    fun retakePhoto() {
        _uiState.update { YaadUiState.Idle }
    }

    fun loadPreset(context: Context, preset: YaadPreset) {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val bitmap = YaadPresetGenerator.generatePresetBitmap(preset)
                val photoPath = savePhoto(context, bitmap)
                val uri = Uri.parse("file://$photoPath")
                processPhotoUri(context, uri)
            } catch (e: Exception) {
                _uiState.update { YaadUiState.Error("Failed to generate preset: ${e.localizedMessage}") }
            }
        }
    }
}
