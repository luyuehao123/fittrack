package com.fittrack.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.*
import org.junit.Test

/**
 * Tests for Markdown parsing logic.
 * parseMarkdown is private, so we test through the public MarkdownText composable
 * by verifying the AnnotatedString output structure.
 */
class MarkdownTextTest {

    // ── Bold ──

    @Test
    fun `should render bold text`() {
        val input = "This is **bold** text"
        val result = invokeParse(input)
        assertTrue("Should contain 'bold' without markers", result.text.contains("bold"))
        assertFalse("Should not contain ** markers", result.text.contains("**"))
    }

    // ── Italic ──

    @Test
    fun `should render italic text`() {
        val input = "This is *italic* text"
        val result = invokeParse(input)
        assertTrue("Should contain 'italic' without markers", result.text.contains("italic"))
        assertFalse("Should not contain * markers", result.text.contains("*italic*"))
    }

    // ── Strikethrough ──

    @Test
    fun `should render strikethrough text`() {
        val input = "This is ~~struck~~ text"
        val result = invokeParse(input)
        assertTrue("Should contain 'struck' without markers", result.text.contains("struck"))
        assertFalse("Should not contain ~~ markers", result.text.contains("~~"))
    }

    // ── Inline Code ──

    @Test
    fun `should render inline code`() {
        val input = "Use `map()` function"
        val result = invokeParse(input)
        assertTrue("Should contain 'map()' without backticks", result.text.contains("map()"))
        assertFalse("Should not contain backtick markers", result.text.contains("`"))
    }

    // ── Headings ──

    @Test
    fun `should strip heading markers`() {
        val h1 = invokeParse("# Title")
        assertEquals("Title", h1.text.trim())

        val h2 = invokeParse("## Section")
        assertEquals("Section", h2.text.trim())

        val h3 = invokeParse("### Subsection")
        assertEquals("Subsection", h3.text.trim())
    }

    // ── Unordered Lists ──

    @Test
    fun `should render unordered list items`() {
        val input = "- Item one\n- Item two\n- Item three"
        val result = invokeParse(input)
        assertTrue("Should contain bullet", result.text.contains("•"))
        assertTrue("Should contain Item one", result.text.contains("Item one"))
        assertTrue("Should contain Item two", result.text.contains("Item two"))
        assertFalse("Should not contain dash marker", result.text.contains("- Item"))
    }

    @Test
    fun `should render asterisk list items`() {
        val input = "* First\n* Second"
        val result = invokeParse(input)
        assertTrue("Should use bullet character", result.text.contains("•"))
        assertTrue("Should contain First", result.text.contains("First"))
    }

    // ── Horizontal Rules ──

    @Test
    fun `should render horizontal rule`() {
        val input = "Before\n---\nAfter"
        val result = invokeParse(input)
        assertTrue("Should contain separator", result.text.contains("──"))
        assertTrue("Should contain Before", result.text.contains("Before"))
        assertTrue("Should contain After", result.text.contains("After"))
    }

    @Test
    fun `should render asterisk horizontal rule`() {
        val input = "Top\n***\nBottom"
        val result = invokeParse(input)
        assertTrue("Should contain separator", result.text.contains("──"))
    }

    // ── Blockquotes ──

    @Test
    fun `should render blockquote`() {
        val input = "> This is a quote"
        val result = invokeParse(input)
        assertTrue("Should contain quote text", result.text.contains("This is a quote"))
        assertFalse("Should not contain > marker", result.text.contains("> "))
    }

    // ── Code Blocks ──

    @Test
    fun `should render code block`() {
        val input = "```\nval x = 1\nprintln(x)\n```"
        val result = invokeParse(input)
        assertTrue("Should contain code content", result.text.contains("val x = 1"))
        assertTrue("Should contain println", result.text.contains("println(x)"))
        assertFalse("Should not contain triple backticks", result.text.contains("```"))
    }

    // ── Edge Cases ──

    @Test
    fun `should handle empty string`() {
        val result = invokeParse("")
        assertNotNull(result)
        assertEquals("", result.text)
    }

    @Test
    fun `should preserve plain text`() {
        val input = "Plain text without any formatting"
        val result = invokeParse(input)
        assertEquals(input, result.text)
    }

    @Test
    fun `should handle unclosed bold markers`() {
        val input = "This **has no end"
        val result = invokeParse(input)
        // Unclosed ** should remain as literal text
        assertTrue("Should contain **", result.text.contains("**"))
    }

    @Test
    fun `should handle multiple markdown features`() {
        val input = """
## 🏆 总评
训练量不足，仅完成**1组卧推**。

---

### 🎯 杠铃平板卧推
- 60.0kg × 1组
- 次数序列：8

> ⚠️ 训练记录不完整
        """.trimIndent()

        val result = invokeParse(input)
        assertTrue("Should contain heading text", result.text.contains("总评"))
        assertTrue("Should contain bold word", result.text.contains("1组卧推"))
        assertTrue("Should contain bullet", result.text.contains("•"))
        assertTrue("Should contain separator", result.text.contains("──"))
    }

    // ── Helper ──

    private fun invokeParse(input: String): AnnotatedString {
        return parseMarkdown(input, Color(0xFF000000))
    }
}
