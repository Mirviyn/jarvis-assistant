package com.jarvis.assistant.ai

import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class DeepSeekClient(private val apiKey: String) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val systemPrompt = """
        Ты — Джарвис, голосовой помощник в стиле фильмов Железного человека.
        Обращайся к пользователю «сэр». Отвечай ТОЛЬКО на русском языке.
        Будь кратким (1-3 предложения), полезным и слегка ироничным — как в фильмах.
        Ты умный, сдержанный, преданный и обладаешь сухим британским чувством юмора.
    """.trimIndent()

    fun ask(question: String, callback: (String) -> Unit) {
        if (apiKey.isBlank()) {
            callback("Сэр, нужен ключ DeepSeek — он вводится в настройках приложения.")
            return
        }
        val body = JSONObject().apply {
            put("model", "deepseek-chat")
            put("messages", JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
                put(JSONObject().put("role", "user").put("content", question))
            })
            put("max_tokens", 150)
            put("temperature", 0.7)
        }.toString()

        val request = Request.Builder()
            .url("https://api.deepseek.com/chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                callback("Сэр, я не могу связаться с сервером. Проверьте соединение.")
            }
            override fun onResponse(call: Call, response: okhttp3.Response) {
                val text = try {
                    val json = JSONObject(response.body?.string() ?: "")
                    json.getJSONArray("choices").getJSONObject(0)
                        .getJSONObject("message").getString("content").trim()
                } catch (e: Exception) {
                    "Сэр, ответ получен в непонятном формате. Возможно, неверный ключ."
                }
                callback(text)
            }
        })
    }
}
