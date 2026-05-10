package com.fittrack.data.ai

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "FitTrackAI"

// ── Shared timing tracker across all provider instances ──

object AiTiming {
    private const val BASE_ESTIMATE_MS = 30_000L // 30 seconds fallback

    var callCount = 0
        private set
    private var totalElapsed = 0L

    fun record(elapsed: Long) {
        callCount++
        totalElapsed += elapsed
    }

    /** Weighted ETA: 70% historical avg + 30% base estimate */
    fun estimatedMs(): Long {
        return if (callCount > 0) {
            val historicalAvg = totalElapsed / callCount
            (historicalAvg * 7 + BASE_ESTIMATE_MS * 3) / 10
        } else {
            BASE_ESTIMATE_MS
        }
    }

    /** Pure historical average */
    fun averageMs(): Long {
        return if (callCount > 0) totalElapsed / callCount else 0
    }
}

// ── Provider interface ──

interface AiProvider {
    suspend fun generate(prompt: String): Result<String>

    companion object {
        private val PROVIDER_BASE_URLS = mapOf(
            "openai" to "https://api.openai.com",
            "deepseek" to "https://api.deepseek.com",
            "qwen" to "https://dashscope.aliyuncs.com/compatible-mode/v1",
            "zhipu" to "https://open.bigmodel.cn/api/paas/v4",
            "moonshot" to "https://api.moonshot.cn/v1",
            "ollama" to "http://localhost:11434"
        )

        fun create(provider: String, apiKey: String, model: String, baseUrl: String = ""): AiProvider {
            val resolvedBaseUrl = if (baseUrl.isNotEmpty()) {
                baseUrl
            } else {
                PROVIDER_BASE_URLS[provider] ?: ""
            }
            return when (provider) {
                "openai", "deepseek", "qwen", "zhipu", "moonshot", "ollama" ->
                    OpenAIProvider(apiKey, model, resolvedBaseUrl)
                "custom" ->
                    OpenAIProvider(apiKey, model, baseUrl)
                else ->
                    GeminiProvider(apiKey, model)
            }
        }
    }
}

// ── Gemini ──

class GeminiProvider(
    private val apiKey: String,
    private val model: String = "gemini-2.5-pro"
) : AiProvider {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun generate(prompt: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
            Log.i(TAG, "Gemini request (promptLen=${prompt.length})…")

            val json = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().apply {
                        put("text", prompt)
                    }))
                }))
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.7)
                    put("maxOutputTokens", 2000)
                })
            }
            val request = Request.Builder()
                .url(url)
                .post(json.toString().toRequestBody(jsonMediaType))
                .build()
            val start = System.currentTimeMillis()
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return@withContext Result.failure(Exception("Empty response"))
            val elapsed = System.currentTimeMillis() - start
            AiTiming.record(elapsed)
            val avg = AiTiming.averageMs()
            Log.i(TAG, "Gemini responded in ${elapsed}ms (avg ${avg}ms, ${AiTiming.callCount} calls) body=${body.length}B")

            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("HTTP ${response.code}: $body"))
            }
            val resp = JSONObject(body)
            val text = resp.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")
                ?.optJSONArray("parts")?.optJSONObject(0)?.optString("text") ?: "No response"
            Result.success(text)
        } catch (e: Exception) {
            Log.e(TAG, "Gemini API error", e)
            Result.failure(e)
        }
    }
}

// ── OpenAI-compatible ──

class OpenAIProvider(
    private val apiKey: String,
    private val model: String = "gpt-5.2",
    private val baseUrl: String = "https://api.openai.com"
) : AiProvider {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun generate(prompt: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val apiUrl = "$baseUrl/v1/chat/completions"
            Log.i(TAG, "OpenAI request to: $apiUrl, model=$model (promptLen=${prompt.length})")

            val json = JSONObject().apply {
                put("model", model)
                put("messages", JSONArray().put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                }))
                put("max_tokens", 2000)
            }
            val request = Request.Builder()
                .url(apiUrl)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(json.toString().toRequestBody(jsonMediaType))
                .build()
            val start = System.currentTimeMillis()
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return@withContext Result.failure(Exception("Empty response"))
            val elapsed = System.currentTimeMillis() - start
            AiTiming.record(elapsed)
            val avg = AiTiming.averageMs()
            Log.i(TAG, "OpenAI responded in ${elapsed}ms (avg ${avg}ms, ${AiTiming.callCount} calls) body=${body.length}B")

            if (!response.isSuccessful) {
                Log.e(TAG, "OpenAI HTTP ${response.code}: ${body.take(200)}")
                return@withContext Result.failure(Exception("HTTP ${response.code}: ${body.take(200)}"))
            }
            val resp = JSONObject(body)
            val text = resp.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
                ?.optString("content") ?: "No response"
            Result.success(text)
        } catch (e: Exception) {
            Log.e(TAG, "OpenAI API error", e)
            Result.failure(e)
        }
    }
}
