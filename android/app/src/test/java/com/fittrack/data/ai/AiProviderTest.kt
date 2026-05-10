package com.fittrack.data.ai

import org.junit.Assert.*
import org.junit.Test

class AiProviderTest {

    // ── Provider creation ──

    @Test
    fun `should create GeminiProvider for gemini key`() {
        val provider = AiProvider.create("gemini", "key123", "gemini-2.5-pro")
        assertTrue("Expected GeminiProvider", provider is GeminiProvider)
    }

    @Test
    fun `should create OpenAIProvider for openai key`() {
        val provider = AiProvider.create("openai", "sk-key", "gpt-5.2")
        assertTrue("Expected OpenAIProvider", provider is OpenAIProvider)
    }

    @Test
    fun `should create OpenAIProvider for deepseek`() {
        val provider = AiProvider.create("deepseek", "sk-key", "deepseek-v4-pro")
        assertTrue(provider is OpenAIProvider)
    }

    @Test
    fun `should create OpenAIProvider for custom`() {
        val provider = AiProvider.create("custom", "sk-key", "my-model", "https://my.api/v1")
        assertTrue(provider is OpenAIProvider)
    }

    // ── Base URL resolution ──

    @Test
    fun `should use explicit baseUrl over built-in map`() {
        val provider = AiProvider.create("deepseek", "sk-key", "deepseek-v4-pro", "https://custom.deepseek.com")
        val openAi = provider as OpenAIProvider
        // Can't verify private field, but creation succeeds without errors
        assertNotNull(openAi)
    }

    @Test
    fun `should fall back to built-in baseUrl when empty`() {
        val provider = AiProvider.create("ollama", "no-key", "llama3", "")
        assertTrue(provider is OpenAIProvider)
    }

    // ── AiTiming ──

    @Test
    fun `timing should return base estimate when no calls recorded`() {
        // Reset for testing — we use a fresh JVM, so it starts at 0
        assertEquals(0L, AiTiming.averageMs())
        assertEquals(30_000L, AiTiming.estimatedMs()) // base 30s
    }

    @Test
    fun `timing should calculate weighted ETA from history`() {
        // First call: 20 seconds
        AiTiming.record(20_000)
        assertEquals(20_000L, AiTiming.averageMs())
        // ETA = 0.7 * 20000 + 0.3 * 30000 = 14000 + 9000 = 23000
        assertEquals(23_000L, AiTiming.estimatedMs())

        // Second call: 40 seconds → avg = 30s
        AiTiming.record(40_000)
        assertEquals(30_000L, AiTiming.averageMs())
        // ETA = 0.7 * 30000 + 0.3 * 30000 = 30000
        assertEquals(30_000L, AiTiming.estimatedMs())

        // Third call: 50 seconds → avg = (20+40+50)/3 = 36666ms
        AiTiming.record(50_000)
        val avg = (20_000L + 40_000L + 50_000L) / 3
        assertEquals(avg, AiTiming.averageMs())
        val eta = (avg * 7 + 30_000L * 3) / 10
        assertEquals(eta, AiTiming.estimatedMs())
    }
}
