package com.example.chatbothealthcare

import android.app.Application
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.chatbothealthcare.data.repository.ChatRepository
import com.example.chatbothealthcare.data.repository.ChatResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ChatViewModel @JvmOverloads constructor(application: Application, private val repository: ChatRepository = ChatRepository()) : AndroidViewModel(application) {
    val messages = mutableStateListOf<ChatMessage>()
    val isSearching = mutableStateOf(false)
    val messageText = mutableStateOf("")
    var userProfile: UserProfile? = null
    var currentLanguage = "English"
    
    private var lastSendTime = 0L
    private var currentJob: Job? = null

    init {
        loadChat()
    }

    private fun loadChat() {
        val savedMessages = ChatStorage.loadMessages(getApplication())
        if (savedMessages.isEmpty()) {
            messages.add(ChatMessage("Hi! I'm Nova, your HealthNova AI assistant. How can I help you today?", false))
        } else {
            messages.addAll(savedMessages)
        }
    }

    private fun saveChat() {
        ChatStorage.saveMessages(getApplication(), messages.toList())
    }

    fun clearChat() {
        currentJob?.cancel()
        messages.clear()
        messages.add(ChatMessage("Chat cleared. I'm Nova, ready to assist with your health questions.", false))
        isSearching.value = false
        saveChat()
    }

    fun sendMessage(text: String, image: android.graphics.Bitmap?) {
        val trimmedText = text.trim()
        if ((trimmedText.isBlank() && image == null) || isSearching.value) return

        // 2-second cooldown to prevent spam
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastSendTime < 2000) {
            Log.d("ChatViewModel", "Spam prevented: cooldown active")
            return
        }
        lastSendTime = currentTime

        val userMsg = ChatMessage(trimmedText, true, image = image)
        messages.add(userMsg)
        messageText.value = ""
        isSearching.value = true
        saveChat()

        currentJob = viewModelScope.launch {
            try {
                val result = repository.sendMessage(messages.toList(), userProfile, currentLanguage)
                
                when (result) {
                    is ChatResult.Success -> {
                        // Streaming effect for premium feel
                        val streamingMsg = ChatMessage("", false)
                        messages.add(streamingMsg)
                        val index = messages.size - 1
                        
                        val response = result.data
                        val parts = response.split(" ")
                        var displayedText = ""
                        for (part in parts) {
                            displayedText += "$part "
                            messages[index] = messages[index].copy(text = displayedText.trim())
                            delay(15) 
                        }
                        saveChat()
                    }
                    is ChatResult.Error -> {
                        messages.add(ChatMessage(result.message, false, isError = true))
                        saveChat()
                    }
                    else -> {}
                }
            } catch (e: Exception) {
                Log.e("ChatViewModel", "Unexpected ViewModel Error", e)
                messages.add(ChatMessage("Error: ${e.localizedMessage ?: "Unknown error occurred"}", false, isError = true))
                saveChat()
            } finally {
                isSearching.value = false
            }
        }
    }
}
