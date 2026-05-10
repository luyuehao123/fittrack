package com.fittrack.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle

/**
 * Full Markdown-to-AnnotatedString renderer.
 * Supports: headings, bold, italic, strikethrough, code, code blocks,
 *           unordered lists, blockquotes, horizontal rules, line breaks.
 */
@Composable
fun MarkdownText(
    text: String,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    val annotated = remember(text) { parseMarkdown(text, color) }
    Text(text = annotated, modifier = modifier, style = style)
}

internal fun parseMarkdown(input: String, baseColor: Color): AnnotatedString {
    return buildAnnotatedString {
        val lines = input.split('\n')
        var inCodeBlock = false

        for ((idx, line) in lines.withIndex()) {
            // --- Code block toggle ---
            if (line.trimStart().startsWith("```")) {
                inCodeBlock = !inCodeBlock
                if (idx < lines.size - 1) append('\n')
                continue
            }

            if (inCodeBlock) {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = baseColor.copy(alpha = 0.12f)
                    )
                ) {
                    append(line)
                }
                if (idx < lines.size - 1) append('\n')
                continue
            }

            val trimmed = line.trimStart()

            when {
                // --- Horizontal rule ---
                trimmed.matches(Regex("^-{3,}$|^\\*{3,}$|^_{3,}$")) -> {
                    withStyle(SpanStyle(color = baseColor.copy(alpha = 0.35f))) {
                        append("──────────────────")
                    }
                }
                // ### Heading 3
                line.startsWith("### ") -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(parseInlineMarkdown(line.removePrefix("### "), baseColor))
                    }
                }
                // ## Heading 2
                line.startsWith("## ") -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(parseInlineMarkdown(line.removePrefix("## "), baseColor))
                    }
                }
                // # Heading 1
                line.startsWith("# ") -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(parseInlineMarkdown(line.removePrefix("# "), baseColor))
                    }
                }
                // > Blockquote
                line.startsWith("> ") -> {
                    withStyle(
                        SpanStyle(
                            color = baseColor.copy(alpha = 0.65f),
                            fontStyle = FontStyle.Italic
                        )
                    ) {
                        append("│ ")
                        append(parseInlineMarkdown(line.removePrefix("> "), baseColor))
                    }
                }
                // - or * Unordered list
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    val indent = line.length - trimmed.length
                    if (indent > 0) append(" ".repeat(indent))
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor.copy(alpha = 0.45f))) {
                        append("• ")
                    }
                    append(parseInlineMarkdown(trimmed.removePrefix("- ").removePrefix("* "), baseColor))
                }
                // Empty line
                line.isBlank() -> {
                    // just add a newline for spacing
                }
                else -> {
                    append(parseInlineMarkdown(line, baseColor))
                }
            }

            if (idx < lines.size - 1) append('\n')
        }
    }
}

// ── Inline parser (handles **, *, `, ~~) ──

private fun parseInlineMarkdown(input: String, baseColor: Color): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        while (i < input.length) {
            when {
                // **bold**
                input.startsWith("**", i) -> {
                    val end = input.indexOf("**", i + 2)
                    if (end > i + 2) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(input.substring(i + 2, end))
                        }
                        i = end + 2
                    } else {
                        append("**")
                        i += 2
                    }
                }
                // ~~strikethrough~~
                input.startsWith("~~", i) -> {
                    val end = input.indexOf("~~", i + 2)
                    if (end > i + 2) {
                        withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                            append(input.substring(i + 2, end))
                        }
                        i = end + 2
                    } else {
                        append("~~")
                        i += 2
                    }
                }
                // *italic* (not ** and not space after *)
                input.startsWith("*", i) &&
                    i + 1 < input.length &&
                    input[i + 1] != '*' &&
                    input[i + 1] != ' ' -> {
                    val end = input.indexOf("*", i + 1)
                    if (end > i + 1) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(input.substring(i + 1, end))
                        }
                        i = end + 1
                    } else {
                        append("*")
                        i++
                    }
                }
                // `inline code`
                input.startsWith("`", i) -> {
                    val end = input.indexOf("`", i + 1)
                    if (end > i + 1) {
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                background = baseColor.copy(alpha = 0.12f)
                            )
                        ) {
                            append(input.substring(i + 1, end))
                        }
                        i = end + 1
                    } else {
                        append("`")
                        i++
                    }
                }
                else -> {
                    append(input[i])
                    i++
                }
            }
        }
    }
}
