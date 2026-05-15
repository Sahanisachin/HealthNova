package com.example.chatbothealthcare

import android.graphics.Bitmap

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val image: Bitmap? = null,
    val isError: Boolean = false
)
