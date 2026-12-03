package com.openultron.mobile

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class Brain(private val prefs: Prefs) {

    data class Msg(val role: String, val content: String)
    private data class Provider(val url: String, val key: String, val model: String)

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun systemPrompt(): String {
        val who = if (prefs.userName.isNotBlank()) " The user's name is ${prefs.userName}." else ""
        return "You are Ultron, a sharp, concise voice assistant. Answer in one to three short " +
            "sentences unless asked for more. Use plain text only: no markdown, no lists, no emojis.$who"
    }

    /** Tries NVIDIA first, then OpenRouter. Returns reply text or a readable error. */
    suspend fun ask(history: List<Msg>): String = withContext(Dispatchers.IO) {
        val providers = buildList {
            if (prefs.nvidiaKey.isNotBlank())
                add(Provider("https://integrate.api.nvidia.com/v1/chat/completions", prefs.nvidiaKey, prefs.nvidiaModel))
            if (prefs.openrouterKey.isNotBlank())
                add(Provider("https://openrouter.ai/api/v1/chat/completions", prefs.openrouterKey, prefs.openrouterModel))
        }
        if (providers.isEmpty()) return@withContext "Add an API key in settings first."

        val errors = mutableListOf<String>()
        for (p in providers) {
            try {
                return@withContext call(p, history)
            } catch (e: Exception) {
                errors += "${p.model}: ${e.message}"
            }
        }
        "All providers failed. " + errors.joinToString(" | ")
    }

    private fun call(p: Provider, history: List<Msg>): String {
        val msgs = JSONArray().put(JSONObject().put("role", "system").put("content", systemPrompt()))
        history.takeLast(12).forEach {
            msgs.put(JSONObject().put("role", it.role).put("content", it.content))
        }
        val body = JSONObject()
            .put("model", p.model)
            .put("messages", msgs)
            .put("max_tokens", 400)
            .put("temperature", 0.6)
            .toString()

        val req = Request.Builder()
            .url(p.url)
            .header("Authorization", "Bearer ${p.key}")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).execute().use { r ->
            val text = r.body?.string().orEmpty()
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            val content = JSONObject(text)
                .getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").optString("content")
            val clean = Regex("(?s)<think>.*?</think>").replace(content, "").trim()
            if (clean.isBlank()) throw IOException("empty reply")
            return clean
        }
    }
}
