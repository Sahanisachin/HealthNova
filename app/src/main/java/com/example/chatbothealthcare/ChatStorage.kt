package com.example.chatbothealthcare

import android.content.Context
import android.graphics.Bitmap
import com.google.gson.ExclusionStrategy
import com.google.gson.FieldAttributes
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import java.io.File

object ChatStorage {
    private const val FILE_NAME = "chat_history.json"
    private val gson = GsonBuilder()
        .setExclusionStrategies(object : ExclusionStrategy {
            override fun shouldSkipField(f: FieldAttributes): Boolean {
                return f.declaredClass == Bitmap::class.java
            }
            override fun shouldSkipClass(clazz: Class<*>): Boolean {
                return clazz == Bitmap::class.java
            }
        })
        .create()

    fun saveMessages(context: Context, messages: List<ChatMessage>) {
        try {
            // We don't save the bitmap to the JSON file as it's too large/complex for this simple implementation
            // The image field will be null when reloaded
            val json = gson.toJson(messages)
            context.openFileOutput(FILE_NAME, Context.MODE_PRIVATE).use {
                it.write(json.toByteArray())
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun loadMessages(context: Context): List<ChatMessage> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) {
            // Ensure file exists by saving an empty list or the default message
            saveMessages(context, emptyList())
            return emptyList()
        }

        return try {
            val json = file.readText()
            val type = object : TypeToken<List<ChatMessage>>() {}.type
            gson.fromJson(json, type)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}
