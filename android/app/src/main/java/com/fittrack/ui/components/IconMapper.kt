package com.fittrack.ui.components

import androidx.compose.ui.graphics.Color

/**
 * Maps training template name to an emoji.
 * Renders using the phone's system emoji font.
 */
fun templateEmoji(templateName: String): String {
    val name = templateName.lowercase()
    return when {
        "胸" in name || "chest" in name -> "🏋️"
        "背" in name || "back" in name  -> "🤸"
        "腿" in name || "leg" in name   -> "🦵"
        "肩" in name || "shoulder" in name -> "🏔️"
        "臂" in name || "arm" in name   -> "💪"
        "腹" in name || "abs" in name || "核心" in name -> "🔥"
        "全身" in name || "full" in name || "综合" in name -> "⚡"
        "热身" in name || "warm" in name -> "🌡️"
        else -> "💪"
    }
}

/**
 * Very light tint colors for the entire card background.
 * Replaces the circular badge — one layer, clean.
 */
private val cardTintColors = mapOf(
    "🏋️" to Color(0xFFEFF6FF),  // very faint blue for chest
    "🤸" to Color(0xFFF0FDF4),  // very faint green for back
    "🦵" to Color(0xFFFFF7ED),  // very faint orange for legs
    "🏔️" to Color(0xFFF5F3FF), // very faint purple for shoulders
    "💪" to Color(0xFFFFF1F9),  // very faint pink for arms
    "🔥" to Color(0xFFFEF2F2),  // very faint red for abs
    "⚡" to Color(0xFFFEFCE8),  // very faint yellow for full body
    "🌡️" to Color(0xFFEEF2FF), // very faint indigo for warmup
)

fun cardTintColor(templateName: String): Color {
    val emoji = templateEmoji(templateName)
    return cardTintColors[emoji] ?: Color(0xFFF8FAFC)
}
