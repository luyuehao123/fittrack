package com.fittrack.data.ai

import com.fittrack.data.repository.TrainingRepository
import com.fittrack.domain.model.TrainingSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class AiAdvisor(private val repository: TrainingRepository) {

    /** Session IDs currently being analyzed by AI */
    val pendingAnalysisIds = MutableStateFlow<Set<Int>>(emptySet())

    suspend fun generateFeedback(
        session: TrainingSession,
        provider: AiProvider,
        userGoal: String = "肌肥大"
    ): Result<String> {
        val allSessions = repository.getLocalRecentSessions(50)
        val history = allSessions
            .filter { it.id != session.id && it.template_name == session.template_name }
            .take(5)

        val prompt = buildPrompt(session, history, userGoal)
        android.util.Log.i("FitTrackAI", "=== FULL PROMPT (${prompt.length} chars) ===\n$prompt\n=== END PROMPT ===")

        pendingAnalysisIds.update { it + session.id }
        val result = provider.generate(prompt)
        pendingAnalysisIds.update { it - session.id }
        return result
    }

    private fun buildPrompt(
        session: TrainingSession,
        history: List<TrainingSession>,
        userGoal: String
    ): String {
        return """
你是一名专业的私人教练。训练理念：动作质量 > 重量；渐进超负荷通过加重/加组/加次/缩休息四种方式实现。

⚠️ 你即将收到一条训练记录——只分析这一条。历史数据仅供参考对比，不是分析对象。

────────────────────────────
▼ 分析目标 — 只分析这一条训练
────────────────────────────
模板: ${session.template_name}
日期: ${session.session_date}  时长: ${session.duration_minutes ?: 0}分钟
用户目标: $userGoal（肌肥大→关注容量&泵感 8-12次；增力→关注1RM&强度 3-6次；减脂→关注消耗&组间休息）

${exerciseSummary(session)}

【组间疲劳】
${fatiguePattern(session)}

【自评】
${selfEvalAnalysis(session)}

${estimated1RM(session)}

────────────────────────────
📊 历史参考 — 仅用于对比，不是分析对象
────────────────────────────
${buildStats(session, history)}

────────────────────────────
你需要回答：
────────────────────────────
1. 这条训练有没有进步信号？（某个动作重量/次数/控制突破？）
2. 有没有停滞或后退信号？（某个动作连续没进步？容量下滑？）
3. 有没有风险信号？（自评有疼痛？完成度差？）

输出格式：用 Markdown 结构化，重点信息加粗，避免大段文字。

格式模板：
## 🏆 总评
*一句话概括*，然后用 **粗体** 标出最关键变化：
- 容量：**+15%**（较好） 或 **-30%**（需关注）
- 如有 PR：**🎉 估计1RM破记录！**

---

### 🎯 动作名
- **{重量}kg × {组数}组**  |  次数：**12 → 10 → 8**
- *组间疲劳：轻微 / 明显*
- 分析：1-2句，问题+建议写在同一段
- 建议：**下次 {重量}kg × {组数}×{次数}**

---

## 📋 下次训练目标
- **动作**  **{重量}kg**  ×  {组数}组  ×  {次数}次

排版规则：
- 关键数据必须用 **粗体**（重量、次数、百分比、1RM、PR）
- 中性/背景信息用 *斜体*
- 每句不超过 30 字，长句拆成列表
- 动作之间用 `---` 分隔，不要挤在一起

禁止：
- "继续加油""表现不错""期待下次"等废话
- 模糊建议（"适当加重"）→ 写具体重量和次数
- 提及本次训练未包含的动作/器械
- 编造训练数据
- 不使用 Markdown 格式
- 混淆历史数据和本次数据
- 超过3行的纯文字段落 → 拆成列表或加粗体重点

⚠️ 容量比上次下降 20%+ → 提示训练过度可能
⚠️ 容量比上次上升 20%+ → 正常进步
⚠️ 自评含"疼/痛" → 建议降重查动作
        """.trimIndent()
    }

    private fun exerciseSummary(session: TrainingSession): String {
        val byExercise = session.sets.groupBy { it.exercise_name ?: "未知" }
        return byExercise.entries.joinToString("\n\n") { (name, sets) ->
            val weight = sets.firstOrNull()?.weight_kg ?: 0.0
            buildString {
                append("$name: ${weight}kg × ${sets.size}组")
                val repsList = sets.map { "${it.reps_completed ?: 0}次" }.joinToString(", ")
                append("\n  次数: $repsList")
                val selfEval = sets.mapNotNull { it.self_eval }.distinct()
                if (selfEval.isNotEmpty()) {
                    append("\n  自评: ${selfEval.joinToString(", ")}")
                }
            }
        }
    }

    private fun fatiguePattern(session: TrainingSession): String {
        val byExercise = session.sets.groupBy { it.exercise_name ?: "未知" }
        return byExercise.entries.joinToString("\n") { (name, sets) ->
            if (sets.size <= 1) {
                "$name: 仅1组，无疲劳数据"
            } else {
                val first = sets.first().reps_completed ?: 0
                val last = sets.last().reps_completed ?: 0
                val firstWeight = sets.first().weight_kg ?: 0.0
                val lastWeight = sets.last().weight_kg ?: 0.0
                val repDrop = first - last
                val weightChange = lastWeight - firstWeight
                buildString {
                    append("$name: 第1组 ${firstWeight}kg×$first → 最后组 ${lastWeight}kg×$last ")
                    if (repDrop > 0) append("(次数下降${repDrop})")
                    if (weightChange != 0.0) append("(重量${if (weightChange > 0) "+$weightChange" else "$weightChange"}kg)")
                    if (repDrop <= 0 && weightChange == 0.0) append("(无明显疲劳)")
                }
            }
        }
    }

    private fun selfEvalAnalysis(session: TrainingSession): String {
        val evals = session.sets.mapNotNull { it.self_eval }.distinct()
        if (evals.isEmpty()) return "（本次无自评记录，仅根据数据判断）"
        return buildString {
            append("自评标签: ${evals.joinToString(", ")}\n")
            if (evals.any { it.contains("痛") || it.contains("疼") || it.contains("难受") }) {
                append("⚠️ 检测到疼痛相关自评，需特别关注！")
            }
            if (evals.all { it.contains("轻松") }) {
                append("所有组均标记为轻松，可以考虑渐进加重。")
            }
            if (evals.any { it.contains("吃力") }) {
                append("有吃力标记，注意恢复和动作质量。")
            }
        }
    }

    private fun estimated1RM(session: TrainingSession): String {
        val best = session.sets
            .filter { it.weight_kg != null && it.reps_completed != null && it.reps_completed <= 10 }
            .maxByOrNull { it.weight_kg ?: 0.0 }
            ?: return ""

        val weight = best.weight_kg!! // Already checked for null via filter
        val reps = best.reps_completed!! // Already checked for null via filter
        val name = best.exercise_name ?: "未知"
        // Epley formula: 1RM = weight × (1 + reps/30)
        val estimated = (weight * (1.0 + reps / 30.0) * 10).toInt() / 10.0

        return "【估计1RM对比】\n$name 估计1RM: ${estimated}kg (基于 ${weight}kg × ${reps}次)"
    }

    private fun buildStats(session: TrainingSession, history: List<TrainingSession>): String {
        val curVol = session.sets.sumOf { (it.weight_kg ?: 0.0) * (it.reps_completed ?: 0) }
        if (history.isEmpty()) return "\n【注意】这是首次训练，无历史对比数据。"

        val avgVol = history.map { s -> s.sets.sumOf { (it.weight_kg ?: 0.0) * (it.reps_completed ?: 0) } }.average()
        val prevVol = history.firstOrNull()?.sets?.sumOf {
            (it.weight_kg ?: 0.0) * (it.reps_completed ?: 0)
        } ?: 0.0

        val sb = StringBuilder("\n【历史对比】(最近${history.size}次)")
        history.forEachIndexed { i, s ->
            val vol = s.sets.sumOf { (it.weight_kg ?: 0.0) * (it.reps_completed ?: 0) }
            sb.append("\n  ${i + 1}. ${s.session_date} ${s.template_name} ${s.sets.size}组 ${vol.toInt()}kg")
        }

        sb.append("\n\n本次容量: ${curVol.toInt()}kg")

        if (prevVol > 0) {
            val change = ((curVol - prevVol) / prevVol * 100).toInt()
            val sign = if (change >= 0) "+" else ""
            sb.append("  较上次: $sign${change}%")
        }

        if (avgVol > 0 && history.size >= 2) {
            val vsAvg = ((curVol - avgVol) / avgVol * 100).toInt()
            val sign = if (vsAvg >= 0) "+" else ""
            sb.append("  较均值: $sign${vsAvg}%")
            if (vsAvg <= -20) {
                sb.append("\n⚠️ 本次容量比平均低20%以上，需关注恢复状态。")
            }
        }

        return sb.toString()
    }
}
