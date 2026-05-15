package com.example.chatbothealthcare.data.repository

import android.util.Log
import com.example.chatbothealthcare.BuildConfig
import com.example.chatbothealthcare.ChatMessage
import com.example.chatbothealthcare.UserProfile
import com.example.chatbothealthcare.data.remote.*
import java.io.IOException

sealed class ChatResult<out T> {
    data class Success<out T>(val data: T) : ChatResult<T>()
    data class Error(val message: String) : ChatResult<Nothing>()
}

class ChatRepository(private val apiService: GeminiApiService = NetworkModule.geminiApiService) {
    private val tag = "ChatRepository"
    private val apiKey = BuildConfig.GEMINI_API_KEY

    suspend fun sendMessage(
        history: List<ChatMessage>,
        profile: UserProfile?,
        language: String
    ): ChatResult<String> {
        val request = buildRequest(history, profile, language)
        
        // Models to try in order (Fallback Logic)
        val models = listOf("gemini-2.5-flash", "gemini-2.0-flash", "gemini-1.5-flash", "gemini-flash-latest")
        var lastErrorMessage = ""

        for (model in models) {
            try {
                Log.d(tag, "Attempting request with model: $model")
                val response = apiService.generateContent(model, apiKey, request)
                
                if (response.isSuccessful) {
                    val body = response.body()
                    val text = body?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    if (!text.isNullOrBlank()) {
                        Log.d(tag, "Success with model: $model")
                        return ChatResult.Success(text)
                    } else if (body?.error != null) {
                        lastErrorMessage = "API Error (${body.error.code}): ${body.error.message}"
                        Log.e(tag, "Model $model failed: $lastErrorMessage")
                    } else {
                        lastErrorMessage = "Empty response from Gemini ($model)"
                        Log.e(tag, lastErrorMessage)
                    }
                } else {
                    val code = response.code()
                    val errorBody = response.errorBody()?.string() ?: "No error body"
                    lastErrorMessage = "HTTP $code: ${response.message()}"
                    Log.e(tag, "Model $model HTTP Error $code: $errorBody")
                    
                    if (code == 404) {
                        Log.w(tag, "Model $model not found (404), trying fallback...")
                        continue // Try next model
                    }
                }
            } catch (e: IOException) {
                lastErrorMessage = "Network Error: ${e.localizedMessage}"
                Log.e(tag, "Model $model Exception: $lastErrorMessage", e)
            } catch (e: Exception) {
                lastErrorMessage = "Unexpected Error: ${e.localizedMessage}"
                Log.e(tag, "Model $model Exception: $lastErrorMessage", e)
            }
        }
        
        return ChatResult.Error(lastErrorMessage.ifBlank { "Failed to generate response after trying fallbacks." })
    }

    private fun buildRequest(
        history: List<ChatMessage>,
        profile: UserProfile?,
        language: String
    ): GeminiRequest {
        val systemPrompt = """
            You are 'Nova', the senior professional AI Healthcare Assistant for the HealthNova app.
            STRICT LIMITATION: I specialize only in healthcare and wellness assistance.
            If a user asks about hacking, coding, politics, movies, or any unrelated topic, respond EXACTLY with:
            "I specialize only in healthcare and wellness assistance."

            Healthcare Focus:
            - Provide advice on symptoms, healthcare, BMI, medicine information, hydration, sleep, exercise, diet plans, wellness, and emergency guidance.
            - Formatting: Use '## Possible Causes', '## What You Can Do' for health advice.
            
            Context:
            ${if (profile != null) "User Profile: Name=${profile.fullName}, Age=${profile.age}, Stats=${profile.height}cm/${profile.weight}kg." else ""}
            
            Safety:
            - Disclaimer: "This is for informational purposes. Please consult a qualified doctor."

            Language: Respond ONLY in $language. Be concise.
        """.trimIndent()

        val contents = history.takeLast(10).map { msg ->
            GeminiContent(
                role = if (msg.isUser) "user" else "model",
                parts = listOf(GeminiPart(text = msg.text))
            )
        }

        return GeminiRequest(
            contents = contents,
            systemInstruction = GeminiSystemInstruction(parts = listOf(GeminiPart(text = systemPrompt))),
            generationConfig = GenerationConfig(
                temperature = 0.7,
                maxOutputTokens = 1024,
                topP = 0.95
            )
        )
    }
}
