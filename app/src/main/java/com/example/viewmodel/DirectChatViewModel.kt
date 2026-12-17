package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.TalkStageRepository
import com.example.data.UiState
import com.example.data.unwrapFirestoreError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DirectChatViewModel(
    private val repository: TalkStageRepository,
    val threadId: String,
    val currentUserId: String
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val threadState: StateFlow<UiState<DirectThread?>> =
        repository.observeDirectThreads(currentUserId)
            .map<List<DirectThread>, UiState<DirectThread?>> { threads ->
                UiState.Success(threads.firstOrNull { it.id == threadId })
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing thread", root)
                emit(UiState.Error(root.message ?: "Unable to load conversation"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val messagesState: StateFlow<UiState<List<DirectMessage>>> =
        repository.observeDirectMessages(threadId, currentUserId)
            .map<List<DirectMessage>, UiState<List<DirectMessage>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing direct messages", root)
                emit(UiState.Error(root.message ?: "Unable to load messages"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun sendMessage(text: String, myName: String) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.sendDirectMessage(thread, myName, clean)
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to send whisper." }
        }
    }

    fun blockPartner(partnerId: String, partnerName: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.blockUser(partnerId, partnerName)
                .onSuccess {
                    _feedbackMessage.value = "$partnerName blocked."
                    onDone()
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not block user." }
        }
    }

    fun reportPartner(partnerId: String, reason: String) {
        viewModelScope.launch {
            repository.submitReport("user", partnerId, reason)
                .onSuccess { _feedbackMessage.value = "Safety report submitted." }
                .onFailure { _feedbackMessage.value = it.message ?: "Could not submit report." }
        }
    }

    private companion object {
        const val TAG = "DirectChatVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
