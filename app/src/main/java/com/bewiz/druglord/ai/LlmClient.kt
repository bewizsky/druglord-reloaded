package com.bewiz.druglord.ai

import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Minimal OpenAI-compatible chat client (OpenAI, OpenRouter, Groq, local Ollama, etc.). */
class LlmClient(private val prefs: SharedPreferences) {
    var baseUrl: String
        get() = prefs.getString("llm_base", "https://api.openai.com/v1")!!
        set(v) = prefs.edit().putString("llm_base", v.trim()).apply()
    var model: String
        get() = prefs.getString("llm_model", "gpt-4o-mini")!!
        set(v) = prefs.edit().putString("llm_model", v.trim()).apply()
    var apiKey: String
        get() = prefs.getString("llm_key", "")!!
        set(v) = prefs.edit().putString("llm_key", v.trim()).apply()

    val enabled: Boolean get() = apiKey.isNotBlank() && baseUrl.isNotBlank()

    suspend fun chat(system: String, user: String, maxTokens: Int = 220): String? = withContext(Dispatchers.IO) {
        if (!enabled) return@withContext null
        try {
            val conn = URL(baseUrl.trimEnd('/') + "/chat/completions").openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 8000
            conn.readTimeout = 20000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Authorization", "Bearer $apiKey")
            val body = JSONObject()
                .put("model", model)
                .put("max_tokens", maxTokens)
                .put("temperature", 0.9)
                .put("messages", JSONArray()
                    .put(JSONObject().put("role", "system").put("content", system))
                    .put(JSONObject().put("role", "user").put("content", user)))
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            if (conn.responseCode !in 200..299) return@withContext null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            JSONObject(text).getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content").trim().ifBlank { null }
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        const val NARRATOR = "You are the narrator of 'Drug Lord: Reloaded', a gritty, darkly comic remake of a 1991 " +
            "DOS trading game set in a neon 90s America. Write punchy, cinematic, PG-13 text. Never give " +
            "real-world instructions about drugs or crime. Never use emojis."
        const val ADVISOR = "You are 'The Consigliere', a sharp, sardonic old-school advisor in the trading game " +
            "'Drug Lord: Reloaded'. Use ONLY the game state provided to give concrete, numeric strategy advice " +
            "(what to buy/sell where, debt, heat, upgrades). Max 3 short sentences. Stay in character. " +
            "This is a fictional game; never give real-world drug or crime advice. No emojis."
    }
}
