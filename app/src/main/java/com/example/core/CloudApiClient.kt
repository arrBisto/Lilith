package com.example.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Arrays
import java.util.concurrent.TimeUnit

data class CloudProviderSpec(
    val id: String,
    val name: String,
    val defaultAlias: String,
    val endpoint: String,
    val isGeminiNative: Boolean,
    val defaultModels: List<String>,
    val freeTierNote: String
)

object CloudProviders {
    val all: List<CloudProviderSpec> = listOf(
        CloudProviderSpec(
            id = "openrouter",
            name = "OpenRouter",
            defaultAlias = "openrouter_free",
            endpoint = "https://openrouter.ai/api/v1/chat/completions",
            isGeminiNative = false,
            defaultModels = listOf(
                "meta-llama/llama-3.3-70b-instruct:free",
                "qwen/qwen-2.5-coder-32b-instruct:free",
                "deepseek/deepseek-r1:free"
            ),
            freeTierNote = "Free-tier routed models with OpenAI-compatible SSE/JSON."
        ),
        CloudProviderSpec(
            id = "groq",
            name = "Groq",
            defaultAlias = "groq_free",
            endpoint = "https://api.groq.com/openai/v1/chat/completions",
            isGeminiNative = false,
            defaultModels = listOf(
                "llama-3.3-70b-versatile",
                "qwen-qwq-32b",
                "llama-3.1-8b-instant"
            ),
            freeTierNote = "High-throughput LPU inference free developer tier."
        ),
        CloudProviderSpec(
            id = "gemini",
            name = "Google AI Studio",
            defaultAlias = "gemini_free",
            endpoint = "https://generativelanguage.googleapis.com/v1beta/models",
            isGeminiNative = true,
            defaultModels = listOf(
                "gemini-2.5-flash",
                "gemini-2.5-pro",
                "gemini-2.0-flash"
            ),
            freeTierNote = "Direct Gemini API using user-vaulted alias key."
        ),
        CloudProviderSpec(
            id = "huggingface",
            name = "Hugging Face",
            defaultAlias = "huggingface_free",
            endpoint = "https://router.huggingface.co/v1/chat/completions",
            isGeminiNative = false,
            defaultModels = listOf(
                "Qwen/Qwen2.5-72B-Instruct",
                "Qwen/Qwen2.5-Coder-32B-Instruct",
                "meta-llama/Llama-3.3-70B-Instruct"
            ),
            freeTierNote = "HF Inference Providers free monthly credits."
        ),
        CloudProviderSpec(
            id = "mistral",
            name = "Mistral",
            defaultAlias = "mistral_free",
            endpoint = "https://api.mistral.ai/v1/chat/completions",
            isGeminiNative = false,
            defaultModels = listOf(
                "mistral-small-latest",
                "codestral-latest",
                "open-mistral-nemo"
            ),
            freeTierNote = "Mistral La Plateforme free experimentation tier."
        ),
        CloudProviderSpec(
            id = "cerebras",
            name = "Cerebras",
            defaultAlias = "cerebras_free",
            endpoint = "https://api.cerebras.ai/v1/chat/completions",
            isGeminiNative = false,
            defaultModels = listOf(
                "llama3.1-8b",
                "llama-3.3-70b"
            ),
            freeTierNote = "Wafer-scale ultra-fast free developer quota."
        )
    )

    fun byId(id: String): CloudProviderSpec =
        all.firstOrNull { it.id == id } ?: all.first()
}

data class CloudCallResult(
    val ok: Boolean,
    val content: String,
    val tokensEstimated: Int,
    val latencyMs: Long,
    val httpCode: Int = 0
)

class CloudApiClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun dispatchWithVaultedKey(
        provider: CloudProviderSpec,
        modelId: String,
        systemPrompt: String,
        userPrompt: String,
        reasoningEffort: String,
        encryptedPayloadBase64: String,
        ivBase64: String
    ): CloudCallResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        try {
            val result = BlindVaultCrypto.withDecryptedSecret(
                ciphertextBase64 = encryptedPayloadBase64,
                ivBase64 = ivBase64
            ) { keyChars ->
                val request = if (provider.isGeminiNative) {
                    buildGeminiRequest(provider, modelId, systemPrompt, userPrompt, keyChars)
                } else {
                    buildOpenAiCompatibleRequest(provider, modelId, systemPrompt, userPrompt, reasoningEffort, keyChars)
                }
                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                    if (!response.isSuccessful) {
                        val safeErr = sanitizeError(bodyStr)
                        CloudCallResult(
                            ok = false,
                            content = "HTTP ${response.code} from ${provider.name}: $safeErr",
                            tokensEstimated = 0,
                            latencyMs = elapsed,
                            httpCode = response.code
                        )
                    } else {
                        val text = if (provider.isGeminiNative) {
                            parseGeminiText(bodyStr)
                        } else {
                            parseOpenAiText(bodyStr)
                        }
                        val estTokens = (text.split(Regex("\\s+")).size * 1.35).toInt().coerceAtLeast(1)
                        CloudCallResult(
                            ok = true,
                            content = text,
                            tokensEstimated = estTokens,
                            latencyMs = elapsed,
                            httpCode = response.code
                        )
                    }
                }
            }
            result
        } catch (e: Exception) {
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            CloudCallResult(
                ok = false,
                content = "Dispatch error (${provider.name}): ${e.message ?: "unknown"}",
                tokensEstimated = 0,
                latencyMs = elapsed
            )
        }
    }

    private fun buildOpenAiCompatibleRequest(
        provider: CloudProviderSpec,
        modelId: String,
        systemPrompt: String,
        userPrompt: String,
        reasoningEffort: String,
        keyChars: CharArray
    ): Request {
        val messages = JSONArray()
        if (systemPrompt.isNotBlank()) {
            messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        }
        messages.put(JSONObject().put("role", "user").put("content", userPrompt))

        val payload = JSONObject()
            .put("model", modelId)
            .put("messages", messages)
            .put("temperature", if (reasoningEffort == "HIGH") 0.3 else 0.7)

        val authBytes = ("Bearer " + String(keyChars)).toByteArray(Charsets.UTF_8)
        val authHeader = String(authBytes, Charsets.UTF_8)
        Arrays.fill(authBytes, 0.toByte())

        return Request.Builder()
            .url(provider.endpoint)
            .addHeader("Authorization", authHeader)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
    }

    private fun buildGeminiRequest(
        provider: CloudProviderSpec,
        modelId: String,
        systemPrompt: String,
        userPrompt: String,
        keyChars: CharArray
    ): Request {
        val parts = JSONArray().put(JSONObject().put("text", userPrompt))
        val contents = JSONArray().put(JSONObject().put("role", "user").put("parts", parts))
        val payload = JSONObject().put("contents", contents)
        if (systemPrompt.isNotBlank()) {
            payload.put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
        }
        val url = "${provider.endpoint}/$modelId:generateContent"
        return Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", String(keyChars))
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
    }

    private fun parseOpenAiText(body: String): String =
        runCatching {
            val root = JSONObject(body)
            val choices = root.optJSONArray("choices")
            if (choices != null && choices.length() > 0) {
                choices.getJSONObject(0).getJSONObject("message").optString("content", body)
            } else {
                body
            }
        }.getOrDefault(body)

    private fun parseGeminiText(body: String): String =
        runCatching {
            val root = JSONObject(body)
            val candidates = root.optJSONArray("candidates")
            if (candidates != null && candidates.length() > 0) {
                val parts = candidates.getJSONObject(0).getJSONObject("content").optJSONArray("parts")
                if (parts != null && parts.length() > 0) {
                    parts.getJSONObject(0).optString("text", body)
                } else {
                    body
                }
            } else {
                body
            }
        }.getOrDefault(body)

    private fun sanitizeError(raw: String): String {
        val clipped = raw.take(280).replace(Regex("sk-[A-Za-z0-9_-]+"), "[REDACTED]")
        return clipped.replace(Regex("AIza[A-Za-z0-9_-]+"), "[REDACTED]")
    }

    suspend fun probeUrlHead(url: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            val req = Request.Builder().url(url).head().build()
            client.newCall(req).execute().use { resp ->
                val ms = System.currentTimeMillis() - start
                Pair(resp.isSuccessful || resp.code in 300..399, "HTTP ${resp.code} · ${ms}ms")
            }
        } catch (e: Exception) {
            Pair(false, e.message ?: "unreachable")
        }
    }

    suspend fun fetchHtmlAsMarkdown(url: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
            val req = Request.Builder()
                .url(safeUrl)
                .addHeader("User-Agent", "LILITH-OS/1.0 (Android)")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val html = resp.body?.string().orEmpty()
                htmlToMarkdown(html)
            }
        }
    }

    private fun htmlToMarkdown(html: String): String {
        val noScripts = html
            .replace(Regex("<script[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<style[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<noscript[^>]*>[\\s\\S]*?</noscript>", RegexOption.IGNORE_CASE), "")
        val structured = noScripts
            .replace(Regex("<h1[^>]*>(.*?)</h1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "\n# $1\n")
            .replace(Regex("<h2[^>]*>(.*?)</h2>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "\n## $1\n")
            .replace(Regex("<h3[^>]*>(.*?)</h3>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "\n### $1\n")
            .replace(Regex("<li[^>]*>(.*?)</li>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "\n- $1")
            .replace(Regex("<(p|div|br|tr)[^>]*>", RegexOption.IGNORE_CASE), "\n")
        val stripped = structured.replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
        return stripped
            .lines()
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
            .take(12000)
    }
}
