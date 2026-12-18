package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.AiMode
import com.example.data.repository.AiRepository
import com.example.data.repository.ImageAspectOption
import com.example.data.repository.ImageSizeOption
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "AiViewModel"

@Immutable
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val hasAttachment: Boolean = false
)

sealed interface AiChatUiState {
    data object Idle : AiChatUiState
    data object Loading : AiChatUiState
    data class Streaming(val partialText: String) : AiChatUiState
    data class Error(val message: String) : AiChatUiState
}

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap, val prompt: String) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

class AiViewModel(
    private val aiRepository: AiRepository = AiRepository()
) : ViewModel() {

    private val _selectedMode = MutableStateFlow(AiMode.CHAT)
    val selectedMode: StateFlow<AiMode> = _selectedMode.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _chatState = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
    val chatState: StateFlow<AiChatUiState> = _chatState.asStateFlow()

    private val _imageState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val imageState: StateFlow<ImageGenUiState> = _imageState.asStateFlow()

    private val _selectedAspect = MutableStateFlow(ImageAspectOption.SQUARE)
    val selectedAspect: StateFlow<ImageAspectOption> = _selectedAspect.asStateFlow()

    private val _selectedSize = MutableStateFlow(ImageSizeOption.SIZE_1K)
    val selectedSize: StateFlow<ImageSizeOption> = _selectedSize.asStateFlow()

    private val _attachedFileName = MutableStateFlow<String?>(null)
    val attachedFileName: StateFlow<String?> = _attachedFileName.asStateFlow()

    private val _attachedTextSnippet = MutableStateFlow<String?>(null)
    val attachedTextSnippet: StateFlow<String?> = _attachedTextSnippet.asStateFlow()

    private val _attachedBitmap = MutableStateFlow<Bitmap?>(null)
    val attachedBitmap: StateFlow<Bitmap?> = _attachedBitmap.asStateFlow()

    private val rawHistory = mutableListOf<Content>()

    fun setMode(mode: AiMode) {
        _selectedMode.value = mode
    }

    fun setAspect(option: ImageAspectOption) {
        _selectedAspect.value = option
    }

    fun setSize(option: ImageSizeOption) {
        _selectedSize.value = option
    }

    fun attachTextContext(fileName: String, snippet: String) {
        _attachedFileName.value = fileName
        _attachedTextSnippet.value = snippet.take(12_000)
        _attachedBitmap.value = null
    }

    fun attachImageContext(fileName: String, bitmap: Bitmap) {
        _attachedFileName.value = fileName
        _attachedBitmap.value = bitmap
        _attachedTextSnippet.value = null
    }

    fun clearAttachment() {
        _attachedFileName.value = null
        _attachedTextSnippet.value = null
        _attachedBitmap.value = null
    }

    fun resetConversation() {
        _messages.value = emptyList()
        rawHistory.clear()
        _chatState.value = AiChatUiState.Idle
    }

    fun sendPrompt(userInput: String) {
        val clean = userInput.trim()
        if (clean.isEmpty()) return

        val mode = _selectedMode.value
        val fileName = _attachedFileName.value
        val snippet = _attachedTextSnippet.value
        val bitmap = _attachedBitmap.value

        val modePrefix = when (mode) {
            AiMode.SUMMARIZE -> "Summarize the following concisely with bullet points:\n\n"
            AiMode.CODE -> "Explain, audit, and suggest concrete improvements for this code/config:\n\n"
            AiMode.VISION -> "Describe key details, layout, and extract any readable text:\n\n"
            else -> ""
        }

        val effectivePrompt = buildString {
            append(modePrefix)
            append(clean)
            if (!fileName.isNullOrBlank() && !snippet.isNullOrBlank()) {
                append("\n\n--- Attached File: $fileName ---\n")
                append(snippet)
            }
        }

        _messages.value = _messages.value + ChatMessage(
            isUser = true,
            text = if (fileName != null) "[$fileName] $clean" else clean,
            hasAttachment = fileName != null
        )
        _chatState.value = AiChatUiState.Loading

        viewModelScope.launch {
            try {
                val reply = aiRepository.sendChatStream(
                    history = rawHistory.toList(),
                    userPrompt = effectivePrompt,
                    attachedImage = bitmap,
                    useQuickMode = mode == AiMode.QUICK,
                    useDeepMode = mode == AiMode.DEEP,
                    onPartial = { partial ->
                        _chatState.value = AiChatUiState.Streaming(partial)
                    }
                )
                if (reply.isNotBlank()) {
                    rawHistory.add(content("user") { text(clean) })
                    rawHistory.add(content("model") { text(reply) })
                    _messages.value = _messages.value + ChatMessage(isUser = false, text = reply)
                    _chatState.value = AiChatUiState.Idle
                } else {
                    _chatState.value = AiChatUiState.Error("Model returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _chatState.value = AiChatUiState.Error("AI request timed out. Try Quick mode or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _chatState.value = AiChatUiState.Error(
                    e.localizedMessage ?: "AI request failed. Check connection and try again."
                )
            }
        }
    }

    fun generateImage(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        _imageState.value = ImageGenUiState.Loading
        viewModelScope.launch {
            try {
                val bitmap = aiRepository.generateImage(
                    prompt = clean,
                    aspect = _selectedAspect.value,
                    size = _selectedSize.value
                )
                if (bitmap != null) {
                    _imageState.value = ImageGenUiState.Success(bitmap, clean)
                } else {
                    _imageState.value = ImageGenUiState.Error("No image was returned by the model.")
                }
            } catch (e: TimeoutCancellationException) {
                _imageState.value = ImageGenUiState.Error("Image generation timed out after 60 seconds.")
            } catch (e: QuotaExceededException) {
                _imageState.value = ImageGenUiState.Error("Rate limit or quota reached. Please try again later.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageState.value = ImageGenUiState.Error(
                    e.localizedMessage ?: "Image generation failed."
                )
            }
        }
    }

    companion object {
        fun provideFactory(): ViewModelProvider.Factory = viewModelFactory {
            initializer { AiViewModel() }
        }
    }
}
