package com.fittrack.ui.screens.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fittrack.FitTrackApplication
import com.fittrack.domain.model.SetRecord
import com.fittrack.domain.model.TrainingSession
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen() {
    val app = LocalContext.current.applicationContext as FitTrackApplication
    val repository = app.repository

    var sessions by remember { mutableStateOf<List<TrainingSession>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    var currentYearMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var deletingSession by remember { mutableStateOf<TrainingSession?>(null) }

    LaunchedEffect(Unit) {
        sessions = repository.getLocalRecentSessions(limit = 200)
        isLoading = false
    }

    val sessionsByDate = sessions.groupBy { it.session_date }
    val trainingDates = sessionsByDate.keys

    val currentMonth = currentYearMonth
    val daysInMonth = currentMonth.lengthOfMonth()
    val firstDay = currentMonth.atDay(1)
    val firstDayOffset = (firstDay.dayOfWeek.value % 7)

    val dayHeaders = listOf("日", "一", "二", "三", "四", "五", "六")

    val monthSessions = sessions.filter {
        it.session_date.startsWith(currentMonth.toString())
    }
    val monthTotalSessions = monthSessions.size
    val monthTotalSets = monthSessions.sumOf { it.sets.size }
    val monthTotalVolume = monthSessions.sumOf { session ->
        session.sets.sumOf {
            (it.weight_kg ?: 0.0) * (it.reps_completed ?: 0) *
                if (it.exercise_name?.contains("单臂") == true) 2.0 else 1.0
        }
    }.toInt()

    val selectedDaySessions = selectedDate?.let { date ->
        sessions.filter { it.session_date == date }
    } ?: emptyList()

    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("训练历史") }
            )
        }
    ) { paddingValues ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "month_selector") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { currentYearMonth = currentMonth.minusMonths(1) }) {
                            Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "上月")
                        }
                        Text(
                            text = "${currentMonth.year}年${currentMonth.monthValue}月",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { currentYearMonth = currentMonth.plusMonths(1) }) {
                            Icon(Icons.Default.KeyboardArrowRight, contentDescription = "下月")
                        }
                    }
                }

                item(key = "calendar_header") {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        dayHeaders.forEach { day ->
                            Text(
                                text = day,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                val totalCells = firstDayOffset + daysInMonth
                val rows = (totalCells + 6) / 7
                for (row in 0 until rows) {
                    item(key = "calendar_row_$row") {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (col in 0..6) {
                                val cellIndex = row * 7 + col
                                val day = cellIndex - firstDayOffset + 1
                                if (day in 1..daysInMonth) {
                                    val dateStr = "${currentMonth.year}-${String.format("%02d", currentMonth.monthValue)}-${String.format("%02d", day)}"
                                    val hasTraining = dateStr in trainingDates
                                    val isSelected = dateStr == selectedDate

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .then(
                                                if (isSelected) Modifier.background(MaterialTheme.colorScheme.primary)
                                                else Modifier
                                            )
                                            .clickable {
                                                selectedDate = if (isSelected) null else dateStr
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$day",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (LocalDate.now().dayOfMonth == day) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                    else if (LocalDate.now().dayOfMonth == day) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (hasTraining) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                            else MaterialTheme.colorScheme.primary
                                                        )
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Box(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                item(key = "month_stats") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Text(
                            text = "本月训练 $monthTotalSessions 次 · $monthTotalSets 组 · 总容量 ${monthTotalVolume}kg",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                item(key = "selected_day_header") {
                    if (selectedDate != null) {
                        Text(
                            text = "$selectedDate 训练详情",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                items(selectedDaySessions, key = { "session_${it.id}" }) { session ->
                    ExpandableSessionCard(
                        session = session,
                        onLongClick = { deletingSession = session }
                    )
                }
            }
        }
    }

    // Delete confirmation dialog
    deletingSession?.let { session ->
        AlertDialog(
            onDismissRequest = { deletingSession = null },
            title = { Text("确认删除", fontWeight = FontWeight.Bold) },
            text = { Text("确定要删除「${session.template_name.ifEmpty { "训练" }}」(${session.session_date}) 这条记录吗？") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            repository.deleteSession(session.id)
                            sessions = repository.getLocalRecentSessions(limit = 200)
                        }
                        deletingSession = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { deletingSession = null }) { Text("取消") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpandableSessionCard(session: TrainingSession, onLongClick: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    val totalVolume = session.sets.sumOf {
        (it.weight_kg ?: 0.0) * (it.reps_completed ?: 0) *
            if (it.exercise_name?.contains("单臂") == true) 2.0 else 1.0
    }.toInt()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { expanded = !expanded },
                onLongClick = onLongClick
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = session.template_name.ifEmpty { "训练" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = session.session_date,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${session.duration_minutes ?: 0} 分钟",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (expanded) "收起" else "展开",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${session.sets.size}组",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "容量: ${totalVolume}kg",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Divider()
                    Spacer(modifier = Modifier.height(8.dp))

                    val exercises = session.sets.groupBy { it.exercise_name ?: "未知动作" }
                    exercises.forEach { (name, sets) ->
                        ExerciseDetail(name = name, sets = sets)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseDetail(name: String, sets: List<SetRecord>) {
    Column {
        Text(
            text = name.replace("（热身）", "").replace("（正式）", ""),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        sets.forEach { set ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                Text(
                    text = "  第${set.set_number}组",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.width(64.dp)
                )
                Text(
                    text = "${set.weight_kg ?: 0.0} kg",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.width(80.dp)
                )
                Text(
                    text = "× ${set.reps_completed ?: 0} 次",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.width(80.dp)
                )
                if (!set.self_eval.isNullOrEmpty()) {
                    Text(
                        text = set.self_eval,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
