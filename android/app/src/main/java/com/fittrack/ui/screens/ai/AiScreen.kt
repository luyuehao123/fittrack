package com.fittrack.ui.screens.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fittrack.FitTrackApplication
import com.fittrack.data.ai.AiTiming
import com.fittrack.domain.model.TrainingSession
import com.fittrack.ui.components.MarkdownText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiScreen() {
    val app = LocalContext.current.applicationContext as FitTrackApplication
    val repository = app.repository
    val pendingIds by app.aiAdvisor.pendingAnalysisIds.collectAsState()

    var allSessions by remember { mutableStateOf<List<TrainingSession>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // Refresh sessions periodically so newly-completed analysis appears
    LaunchedEffect(pendingIds) {
        val all = repository.getLocalRecentSessions(limit = 100)
        allSessions = all
        isLoading = false
    }

    // Sessions with AI feedback
    val aiSessions = remember(allSessions, pendingIds) {
        allSessions.filter { !it.ai_feedback.isNullOrEmpty() || it.id in pendingIds }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("训练分析") })
        }
    ) { paddingValues ->
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text("加载中...", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else if (aiSessions.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues).padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "🤖", fontSize = 48.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "暂无 AI 分析",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "完成训练后会自动生成 AI 分析",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "如未配置 AI，请前往设置页添加 API Key",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(aiSessions, key = { "ai_${it.id}" }) { session ->
                    if (session.id in pendingIds) {
                        PendingAnalysisCard(session = session)
                    } else {
                        AiAnalysisCard(session = session)
                    }
                }
            }
        }
    }
}

// ── Loading card shown while AI is generating ──

@Composable
private fun PendingAnalysisCard(session: TrainingSession) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alphaAnim by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulse-alpha"
    )

    val etaSec = AiTiming.estimatedMs() / 1000
    val etaText = when {
        AiTiming.callCount > 0 -> "预计还需 ${etaSec} 秒"
        else -> "预计 30-60 秒"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // ── Header ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = session.session_date,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = session.template_name.ifEmpty { "训练" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // ── Training details ──
            Spacer(modifier = Modifier.height(12.dp))
            val exercises = session.sets.groupBy { it.exercise_name ?: "未知动作" }
            exercises.forEach { (name, sets) ->
                val totalReps = sets.sumOf { it.reps_completed ?: 0 }
                val vol = sets.sumOf { (it.weight_kg ?: 0.0) * (it.reps_completed ?: 0) }.toInt()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${sets.size}组  ${totalReps}次  ${vol}kg",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // ── Loading indicator ──
            Spacer(modifier = Modifier.height(16.dp))
            Divider(modifier = Modifier.alpha(0.5f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "🤖",
                        modifier = Modifier.alpha(alphaAnim)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "AI 分析中…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.alpha(alphaAnim)
                    )
                }
                Text(
                    text = etaText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            )
        }
    }
}

// ── Completed analysis card ──

@Composable
private fun AiAnalysisCard(session: TrainingSession) {
    var adviceExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // ── Header: date (left) + theme (right, bold) ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = session.session_date,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = session.template_name.ifEmpty { "训练" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // ── Training details (always visible) ──
            Spacer(modifier = Modifier.height(12.dp))
            val exercises = session.sets.groupBy { it.exercise_name ?: "未知动作" }
            exercises.forEach { (name, sets) ->
                val totalReps = sets.sumOf { it.reps_completed ?: 0 }
                val vol = sets.sumOf { (it.weight_kg ?: 0.0) * (it.reps_completed ?: 0) }.toInt()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${sets.size}组  ${totalReps}次  ${vol}kg",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // ── AI advice (foldable) ──
            AnimatedVisibility(
                visible = adviceExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                    MarkdownText(
                        text = session.ai_feedback ?: "",
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // ── Expand/collapse button ──
            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                onClick = { adviceExpanded = !adviceExpanded },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(
                    text = if (adviceExpanded) "收起分析" else "展开分析",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = if (adviceExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.height(18.dp).width(18.dp)
                )
            }
        }
    }
}
