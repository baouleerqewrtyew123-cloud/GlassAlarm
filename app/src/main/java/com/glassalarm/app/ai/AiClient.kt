package com.glassalarm.app.ai

import com.glassalarm.app.data.AiConfig
import com.glassalarm.app.data.AiProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class AiVerdict(
    val passed: Boolean,
    val found: List<String>,
    val missing: List<String>,
    val message: String,
)

class AiException(message: String) : Exception(message)

object AiClient {

    /**
     * Builds the vision prompt. When [required] is set, only that item has to be visible for the
     * photo to pass; any other listed items that happen to be in the same frame are reported in
     * "found" and count as completed too. Without [required] every listed item is required.
     */
    fun buildPrompt(items: List<String>, required: String? = null): String {
        val list = items.joinToString(", ") { "\"$it\"" }
        val focus = required?.trim()?.takeIf { it.isNotEmpty() }
        val focusRule = if (focus != null) {
            "The item that must be visible for THIS photo to pass: \"$focus\". " +
                "If other listed items are also clearly visible in the same photo, include them in \"found\" too — they count as found as well. " +
                "Set passed=true only when \"$focus\" is clearly visible; otherwise passed=false and put \"$focus\" in \"missing\". "
        } else {
            "Use passed=false when any listed item is missing. "
        }
        return "You are verifying a wake-up mission photo for an alarm clock app. " +
            "Look carefully at the image and decide which of the listed household items are clearly visible. " +
            "Listed items: [$list]. " +
            focusRule +
            "Be strict: do not mark an item as found if you cannot identify it visually. " +
            "Extra objects are fine. If the image is blurry, too dark, or unrelated, passed must be false. " +
            "Reply with ONLY valid JSON, no markdown and no extra text, in this exact shape: " +
            "{\"passed\":true,\"found\":[\"item\"],\"missing\":[],\"message\":\"short reason\"}."
    }

    fun endpoint(config: AiConfig): String {
        val base = config.baseUrl.trim().trimEnd('/')
        return if (config.provider == AiProvider.GEMINI) {
            var url = if (base.contains(":generateContent")) {
                base
            } else {
                "$base/models/${config.model.trim()}:generateContent"
            }
            val key = URLEncoder.encode(config.apiKey.trim(), "UTF-8")
            url += if (url.contains("?")) "&key=$key" else "?key=$key"
            url
        } else {
            if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        }
    }

    fun buildOpenAiImageRequest(model: String, prompt: String, imageBase64: String): String {
        val content = JSONArray()
            .put(JSONObject().put("type", "text").put("text", prompt))
            .put(
                JSONObject().put("type", "image_url").put(
                    "image_url",
                    JSONObject().put("url", "data:image/jpeg;base64,$imageBase64"),
                ),
            )
        val messages = JSONArray().put(
            JSONObject().put("role", "user").put("content", content),
        )
        return JSONObject()
            .put("model", model)
            .put("messages", messages)
            .toString()
    }

    fun buildOpenAiTextRequest(model: String, prompt: String): String {
        val messages = JSONArray().put(
            JSONObject().put("role", "user").put("content", prompt),
        )
        return JSONObject()
            .put("model", model)
            .put("messages", messages)
            .toString()
    }

    fun buildGeminiImageRequest(prompt: String, imageBase64: String): String {
        val parts = JSONArray()
            .put(JSONObject().put("text", prompt))
            .put(
                JSONObject().put(
                    "inline_data",
                    JSONObject().put("mime_type", "image/jpeg").put("data", imageBase64),
                ),
            )
        val contents = JSONArray().put(JSONObject().put("parts", parts))
        return JSONObject()
            .put("contents", contents)
            .put(
                "generationConfig",
                JSONObject().put("temperature", 0.1).put("maxOutputTokens", 300),
            )
            .toString()
    }

    fun buildGeminiTextRequest(prompt: String): String {
        val parts = JSONArray().put(JSONObject().put("text", prompt))
        val contents = JSONArray().put(JSONObject().put("parts", parts))
        return JSONObject()
            .put("contents", contents)
            .put(
                "generationConfig",
                JSONObject().put("temperature", 0.0).put("maxOutputTokens", 20),
            )
            .toString()
    }

    fun parseOpenAiContent(response: String): String {
        val root = JSONObject(response)
        val choices = root.optJSONArray("choices")
        if (choices == null || choices.length() == 0) {
            throw AiException("Empty response from the provider")
        }
        val message = choices.optJSONObject(0)?.optJSONObject("message")
            ?: throw AiException("No message in the provider response")
        val content = message.opt("content")
        return when (content) {
            is String -> content
            is JSONArray -> buildString {
                for (i in 0 until content.length()) {
                    val part = content.optJSONObject(i) ?: continue
                    part.optString("text", "").takeIf { it.isNotEmpty() }?.let { append(it) }
                }
            }
            else -> message.optString("refusal", "")
        }.trim()
    }

    fun parseGeminiContent(response: String): String {
        val root = JSONObject(response)
        val candidates = root.optJSONArray("candidates")
        if (candidates == null || candidates.length() == 0) {
            val feedback = root.optJSONObject("promptFeedback")?.optString("blockReason", "")
            throw AiException(if (feedback.isNullOrBlank()) "Empty response from Gemini" else "Gemini blocked: $feedback")
        }
        val parts = candidates.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")
            ?: throw AiException("No content in the Gemini response")
        return buildString {
            for (i in 0 until parts.length()) {
                val text = parts.optJSONObject(i)?.optString("text", "") ?: ""
                if (text.isNotEmpty()) append(text)
            }
        }.trim()
    }

    fun parseVerdict(text: String, requiredItems: List<String>, required: String? = null): AiVerdict {
        val focusLower = required?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        var cleaned = text.trim()
        cleaned = cleaned.removePrefix("```json").removePrefix("```JSON").removePrefix("```")
        if (cleaned.endsWith("```")) cleaned = cleaned.removeSuffix("```")
        cleaned = cleaned.trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start >= 0 && end > start) {
            runCatching {
                val obj = JSONObject(cleaned.substring(start, end + 1))
                val passedFlag = obj.optBoolean("passed", false)
                val found = stringList(obj.optJSONArray("found"))
                val missingRaw = stringList(obj.optJSONArray("missing"))
                val foundLower = found.map { it.lowercase() }.toSet()
                val missing = if (missingRaw.isNotEmpty()) {
                    missingRaw
                } else {
                    requiredItems.filterNot { it.lowercase() in foundLower }
                }
                val passed = if (focusLower != null) {
                    // Focused check: only the current item is required. Other listed items that
                    // are missing must not fail a photo where the current item is clearly visible.
                    // Matching is tolerant to small naming differences like "cup" vs "cup or mug".
                    val focusFound = foundLower.any { f ->
                        f.isNotBlank() && (f == focusLower || f.contains(focusLower) || focusLower.contains(f))
                    }
                    val focusMissing = missingRaw.any { it.lowercase() == focusLower } && !focusFound
                    (passedFlag || focusFound) && !focusMissing
                } else {
                    passedFlag && missing.isEmpty()
                }
                val message = obj.optString("message", "").trim()
                return AiVerdict(
                    passed = passed,
                    found = found,
                    missing = missing,
                    message = message,
                )
            }
        }
        // Fallback for models that ignore JSON mode and reply with prose.
        val lowered = cleaned.lowercase()
        val passed = lowered.contains("\"passed\": true") ||
            lowered == "pass" ||
            lowered.startsWith("pass ") ||
            lowered.startsWith("pass,")
        return AiVerdict(
            passed = passed,
            found = emptyList(),
            missing = if (passed) {
                emptyList()
            } else if (focusLower != null) {
                listOf(required ?: focusLower)
            } else {
                requiredItems
            },
            message = cleaned.take(240),
        )
    }

    private fun stringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val value = array.optString(i, "").trim()
                if (value.isNotEmpty()) add(value)
            }
        }
    }

    suspend fun checkPhoto(
        config: AiConfig,
        items: List<String>,
        imageBase64: String,
        required: String? = null,
    ): AiVerdict = withContext(Dispatchers.IO) {
        validate(config)
        val prompt = buildPrompt(items, required)
        val responseText: String
        if (config.provider == AiProvider.GEMINI) {
            val body = buildGeminiImageRequest(prompt, imageBase64)
            responseText = postJson(endpoint(config), emptyMap(), body)
            parseVerdict(parseGeminiContent(responseText), items, required)
        } else {
            val body = buildOpenAiImageRequest(config.model.trim(), prompt, imageBase64)
            val headers = mutableMapOf("Authorization" to "Bearer ${config.apiKey.trim()}")
            if (config.provider == AiProvider.OPENROUTER) {
                headers["HTTP-Referer"] = "https://github.com/baouleerqewrtyew123-cloud/GlassAlarm"
                headers["X-Title"] = "GlassAlarm"
            }
            responseText = postJson(endpoint(config), headers, body)
            parseVerdict(parseOpenAiContent(responseText), items, required)
        }
    }

    suspend fun testConnection(config: AiConfig, prompt: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            validate(config)
            if (config.provider == AiProvider.GEMINI) {
                val response = postJson(endpoint(config), emptyMap(), buildGeminiTextRequest(prompt))
                parseGeminiContent(response).take(120)
            } else {
                val body = buildOpenAiTextRequest(config.model.trim(), prompt)
                val headers = mutableMapOf("Authorization" to "Bearer ${config.apiKey.trim()}")
                if (config.provider == AiProvider.OPENROUTER) {
                    headers["HTTP-Referer"] = "https://github.com/baouleerqewrtyew123-cloud/GlassAlarm"
                    headers["X-Title"] = "GlassAlarm"
                }
                val response = postJson(endpoint(config), headers, body)
                parseOpenAiContent(response).take(120)
            }
        }
    }

    private fun validate(config: AiConfig) {
        if (config.apiKey.isBlank()) throw AiException("API key is empty")
        if (config.model.isBlank()) throw AiException("Model is empty")
        if (config.baseUrl.isBlank()) throw AiException("Base URL is empty")
    }

    private fun postJson(url: String, headers: Map<String, String>, body: String): String {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 90_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                headers.forEach { (key, value) -> setRequestProperty(key, value) }
            }
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val short = text.replace(Regex("\\s+"), " ").take(260)
                throw IOException("HTTP $code${if (short.isNotBlank()) ": $short" else ""}")
            }
            return text
        } finally {
            runCatching { connection?.disconnect() }
        }
    }
}