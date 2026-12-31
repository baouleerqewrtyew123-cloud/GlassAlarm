package com.glassalarm.app

import com.glassalarm.app.ai.AiClient
import com.glassalarm.app.data.AiConfig
import com.glassalarm.app.data.AiProvider
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiClientTest {

    @Test
    fun openAiEndpointAppendsChatCompletions() {
        val config = AiConfig(
            provider = AiProvider.OPENAI,
            baseUrl = "https://api.openai.com/v1/",
            model = "gpt-4o-mini",
            apiKey = "k",
        )
        assertEquals("https://api.openai.com/v1/chat/completions", AiClient.endpoint(config))
    }

    @Test
    fun openRouterEndpointKeepsBasePath() {
        val config = AiConfig(
            provider = AiProvider.OPENROUTER,
            baseUrl = "https://openrouter.ai/api/v1",
            model = "openai/gpt-4o-mini",
            apiKey = "k",
        )
        assertEquals("https://openrouter.ai/api/v1/chat/completions", AiClient.endpoint(config))
    }

    @Test
    fun geminiEndpointIncludesModelAndKey() {
        val config = AiConfig(
            provider = AiProvider.GEMINI,
            baseUrl = "https://generativelanguage.googleapis.com/v1beta",
            model = "gemini-2.0-flash",
            apiKey = "abc-123",
        )
        val url = AiClient.endpoint(config)
        assertTrue(url.startsWith("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent"))
        assertTrue(url.endsWith("?key=abc-123"))
    }

    @Test
    fun openAiImageRequestCarriesBase64Jpeg() {
        val body = AiClient.buildOpenAiImageRequest("gpt-4o-mini", "find a cup", "QUJD")
        val json = JSONObject(body)
        assertEquals("gpt-4o-mini", json.getString("model"))
        val content = json.getJSONArray("messages").getJSONObject(0).getJSONArray("content")
        assertEquals("find a cup", content.getJSONObject(0).getString("text"))
        val imageUrl = content.getJSONObject(1).getJSONObject("image_url").getString("url")
        assertEquals("data:image/jpeg;base64,QUJD", imageUrl)
    }

    @Test
    fun geminiImageRequestUsesInlineData() {
        val body = AiClient.buildGeminiImageRequest("find a cup", "QUJD")
        val parts = JSONObject(body).getJSONArray("contents").getJSONObject(0).getJSONArray("parts")
        assertEquals("find a cup", parts.getJSONObject(0).getString("text"))
        val inline = parts.getJSONObject(1).getJSONObject("inline_data")
        assertEquals("image/jpeg", inline.getString("mime_type"))
        assertEquals("QUJD", inline.getString("data"))
    }

    @Test
    fun parseOpenAiStringContent() {
        val response = """{"choices":[{"message":{"role":"assistant","content":"{\"passed\":true}"}}]}"""
        assertEquals("{\"passed\":true}", AiClient.parseOpenAiContent(response))
    }

    @Test
    fun parseOpenAiArrayContent() {
        val response = """{"choices":[{"message":{"content":[{"type":"text","text":"hello "},{"type":"text","text":"world"}]}}]}"""
        assertEquals("hello world", AiClient.parseOpenAiContent(response))
    }

    @Test
    fun parseGeminiContentJoinsParts() {
        val response = """{"candidates":[{"content":{"parts":[{"text":"{\"passed\":"},{"text":"true}"}]}}]}"""
        assertEquals("{\"passed\":true}", AiClient.parseGeminiContent(response))
    }

    @Test
    fun parseVerdictAcceptsMarkdownFence() {
        val verdict = AiClient.parseVerdict(
            "```json\n{\"passed\":true,\"found\":[\"cup\",\"keys\"],\"missing\":[],\"message\":\"ok\"}\n```",
            listOf("cup", "keys"),
        )
        assertTrue(verdict.passed)
        assertEquals(listOf("cup", "keys"), verdict.found)
        assertTrue(verdict.missing.isEmpty())
    }

    @Test
    fun parseVerdictRejectsMissingItemsEvenIfModelSaysPassed() {
        val verdict = AiClient.parseVerdict(
            "{\"passed\":true,\"found\":[\"cup\"],\"missing\":[],\"message\":\"only cup\"}",
            listOf("cup", "keys"),
        )
        assertFalse(verdict.passed)
        assertEquals(listOf("keys"), verdict.missing)
    }

    @Test
    fun parseVerdictReadsMissingList() {
        val verdict = AiClient.parseVerdict(
            "{\"passed\":false,\"found\":[\"cup\"],\"missing\":[\"keys\"],\"message\":\"keys not visible\"}",
            listOf("cup", "keys"),
        )
        assertFalse(verdict.passed)
        assertEquals(listOf("keys"), verdict.missing)
        assertEquals("keys not visible", verdict.message)
    }

    @Test
    fun parseVerdictFallsBackToProse() {
        val failed = AiClient.parseVerdict("FAIL: I cannot see the keys", listOf("keys"))
        assertFalse(failed.passed)
        assertEquals(listOf("keys"), failed.missing)

        val passed = AiClient.parseVerdict("PASS", listOf("cup"))
        assertTrue(passed.passed)
    }

    @Test
    fun buildPromptMentionsEveryItem() {
        val prompt = AiClient.buildPrompt(listOf("toothbrush", "cup or mug"))
        assertTrue(prompt.contains("toothbrush"))
        assertTrue(prompt.contains("cup or mug"))
        assertTrue(prompt.contains("passed=false"))
    }

    @Test
    fun buildPromptWithFocusRequiresOnlyTheFocusItem() {
        val prompt = AiClient.buildPrompt(listOf("leg", "chandelier"), required = "leg")
        assertTrue(prompt.contains("\"leg\""))
        assertTrue(prompt.contains("\"chandelier\""))
        assertTrue(prompt.contains("must be visible for THIS photo to pass: \"leg\""))
        assertTrue(prompt.contains("passed=false"))
    }

    @Test
    fun parseVerdictWithFocusPassesWhenFocusIsFoundEvenIfOthersAreMissing() {
        val verdict = AiClient.parseVerdict(
            "{\"passed\":true,\"found\":[\"leg\"],\"missing\":[\"chandelier\"],\"message\":\"leg only\"}",
            listOf("leg", "chandelier"),
            required = "leg",
        )
        assertTrue(verdict.passed)
    }

    @Test
    fun parseVerdictWithFocusFailsWhenFocusIsMissing() {
        val verdict = AiClient.parseVerdict(
            "{\"passed\":true,\"found\":[\"chandelier\"],\"missing\":[\"leg\"],\"message\":\"no leg\"}",
            listOf("leg", "chandelier"),
            required = "leg",
        )
        assertFalse(verdict.passed)
        assertEquals(listOf("leg"), verdict.missing)
    }

    @Test
    fun defaultOpenAiModelUsesRouterStyleId() {
        assertEquals(
            "openai/gpt-4o-mini",
            com.glassalarm.app.data.AiDefaults.model(AiProvider.OPENAI),
        )
    }
}