package com.fittrack.ui.screens.training

import android.content.Context
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fittrack.FitTrackApplication
import com.fittrack.data.repository.TrainingRepository
import com.fittrack.domain.model.PlanExercise
import com.fittrack.domain.model.SetRecord
import com.fittrack.ui.components.templateEmoji
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingScreen(
    templateName: String,
    exercises: List<PlanExercise>,
    repository: TrainingRepository,
    onTrainingComplete: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel = remember {
        TrainingViewModel(
            repository = repository,
            templateName = templateName,
            exercises = exercises,
            app = context.applicationContext as FitTrackApplication
        )
    }

    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    LaunchedEffect(uiState.isResting) {
        if (!uiState.isResting) return@LaunchedEffect
        while (true) {
            val elapsed = ((SystemClock.elapsedRealtime() - uiState.restStartTime) / 1000).toInt()
            if (elapsed >= uiState.totalRestSeconds) {
                // Vibration
                val vibrator = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vibratorManager.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
                }
                // Audio: custom workout beep (distinct from system notifications)
                try {
                    val sampleRate = 44100
                    val durationMs = 300
                    val frequency = 880.0 // A5 note, clear and attention-getting
                    val numSamples = (sampleRate * durationMs / 1000).toInt()
                    val samples = ShortArray(numSamples) { i ->
                        val angle = 2.0 * Math.PI * i / (sampleRate / frequency)
                        (Math.sin(angle) * Short.MAX_VALUE * 0.7).toInt().toShort()
                    }
                    val audioTrack = android.media.AudioTrack(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                        android.media.AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                        numSamples * 2,
                        android.media.AudioTrack.MODE_STATIC,
                        0
                    )
                    audioTrack.write(samples, 0, numSamples)
                    audioTrack.play()
                    // Release after playback
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        audioTrack.release()
                    }, durationMs + 100L)
                } catch (_: Exception) {}
                viewModel.skipRest()
                break
            }
            viewModel.onRestTick(elapsed)
            delay(200)
        }
    }

    // Cardio timer: count up while on a cardio exercise, auto-complete at target
    val currentExercise = exercises.getOrNull(uiState.currentExerciseIndex)
    val inCardio = currentExercise?.muscle_group == "cardio" && !uiState.isResting
    val targetMinutes = currentExercise?.let { (it.target_reps ?: it.default_reps).toIntOrNull() } ?: 0
    LaunchedEffect(inCardio, uiState.currentExerciseIndex) {
        if (!inCardio || targetMinutes <= 0) return@LaunchedEffect
        val startTime = SystemClock.elapsedRealtime()
        while (true) {
            val elapsed = ((SystemClock.elapsedRealtime() - startTime) / 1000).toInt()
            viewModel.setCardioElapsed(elapsed)
            if (elapsed >= targetMinutes * 60) {
                // Play custom beep
                try {
                    val sampleRate = 44100
                    val durationMs = 400
                    val frequency = 880.0
                    val numSamples = (sampleRate * durationMs / 1000).toInt()
                    val samples = ShortArray(numSamples) { i ->
                        val angle = 2.0 * Math.PI * i / (sampleRate / frequency)
                        (Math.sin(angle) * Short.MAX_VALUE * 0.7).toInt().toShort()
                    }
                    val audioTrack = android.media.AudioTrack(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                        android.media.AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                        numSamples * 2,
                        android.media.AudioTrack.MODE_STATIC,
                        0
                    )
                    audioTrack.write(samples, 0, numSamples)
                    audioTrack.play()
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        audioTrack.release()
                    }, durationMs + 100L)
                } catch (_: Exception) {}
                viewModel.onCompleteSet()
                break
            }
            delay(1000)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = { Text("训练 - $templateName") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                        }
                    },
                    actions = {
                        TextButton(onClick = { viewModel.showCompletion() }) {
                            Text("完成训练")
                        }
                    }
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
            ) {
                AnimatedContent(
                    targetState = uiState.isResting to uiState.currentExerciseIndex,
                    transitionSpec = {
                        val prevIndex = initialState.second
                        val targetIndex = targetState.second
                        if (prevIndex != targetIndex) {
                            // Exercise changed: slide in from right
                            (fadeIn(animationSpec = tween(200)) +
                                slideInHorizontally(animationSpec = tween(300)) { it / 4 })
                                .togetherWith(
                                    fadeOut(animationSpec = tween(150)) +
                                        slideOutHorizontally(animationSpec = tween(250)) { -it / 4 }
                                )
                        } else {
                            // Rest toggle: crossfade
                            fadeIn(animationSpec = tween(200))
                                .togetherWith(fadeOut(animationSpec = tween(200)))
                        }
                    },
                    label = "training_content"
                ) { (isResting, exerciseIndex) ->
                    val exercise = exercises.getOrNull(exerciseIndex)
                    if (isResting) {
                        RestTimerView(
                            restTimeRemaining = uiState.restTimeRemaining,
                            onSkipRest = { viewModel.skipRest() },
                            onAdjustRest = { viewModel.adjustRest(it) }
                        )
                    } else if (exercise != null) {
                        ExerciseInputView(
                            exercise = exercise,
                            currentSet = uiState.currentSetNumber,
                            weightInput = uiState.weightInput,
                            repsInput = uiState.repsInput,
                            selfEvalInput = uiState.selfEvalInput,
                            cardioElapsed = uiState.cardioElapsed,
                            onWeightChange = { viewModel.setWeightInput(it) },
                            onRepsChange = { viewModel.setRepsInput(it) },
                            onSelfEvalChange = { viewModel.setSelfEval(it) },
                            onCompleteSet = { viewModel.onCompleteSet() },
                            onSkipSet = { viewModel.onSkipSet() }
                        )
                    } else {
                        Text("没有训练内容")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (uiState.completedSets.isNotEmpty()) {
                    Text(
                        text = "已完成: ${uiState.completedSets.size}组",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.showCompletionDialog,
            enter = fadeIn(animationSpec = tween(300)) + scaleIn(
                initialScale = 0.85f,
                animationSpec = tween(300)
            ),
            exit = fadeOut(animationSpec = tween(200)) + scaleOut(
                targetScale = 0.85f,
                animationSpec = tween(200)
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f))
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                CompletionDialog(
                    templateName = templateName,
                    completedSets = uiState.completedSets,
                    onGoHome = { viewModel.onGoHome(onTrainingComplete) }
                )
            }
        }
    }
}

@Composable
private fun CompletionDialog(
    templateName: String,
    completedSets: List<SetRecord>,
    onGoHome: () -> Unit
) {
    val encouragements = listOf(
        "太棒了！",
        "坚持就是胜利！",
        "今天的汗水是明天的肌肉！",
        "又完成了一次蜕变！",
        "每一次训练都在变强！",
        "自律即自由！",
        "比你优秀的人比你还努力！"
    )
    val encouragement = remember { encouragements.random() }

    val totalSets = completedSets.size

    Card(
        modifier = Modifier.fillMaxWidth(),

        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = templateEmoji(templateName),
                fontSize = 36.sp,
                modifier = Modifier.size(56.dp),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = encouragement,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Text(
                text = templateName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Divider()

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$totalSets",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "完成组数",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onGoHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                /* shape = theme default (medium=12dp) */
            ) {
                Text("返回首页", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
fun RestTimerView(
    restTimeRemaining: Int,
    onSkipRest: () -> Unit,
    onAdjustRest: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "组间歇",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(24.dp))

        val minutes = restTimeRemaining / 60
        val seconds = restTimeRemaining % 60
        Text(
            text = String.format("%02d:%02d", minutes, seconds),
            fontSize = 72.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onAdjustRest(-15) }) {
                Icon(Icons.Default.Remove, contentDescription = "减15秒")
            }
            Text(
                text = "15s",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(onClick = { onAdjustRest(15) }) {
                Icon(Icons.Default.Add, contentDescription = "加15秒")
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onSkipRest,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            /* shape = theme default (medium=12dp) */
        ) {
            Text("跳过等待", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun ExerciseInputView(
    exercise: PlanExercise,
    currentSet: Int,
    weightInput: String,
    repsInput: String,
    selfEvalInput: String,
    cardioElapsed: Int,
    onWeightChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onSelfEvalChange: (String) -> Unit,
    onCompleteSet: () -> Unit,
    onSkipSet: () -> Unit
) {
    val isCardio = exercise.muscle_group == "cardio"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = exercise.exercise_name.replace("（热身）", "").replace("（正式）", ""),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        if (isCardio) {
            val targetMinutes = exercise.target_reps ?: exercise.default_reps
            val elapsedMin = cardioElapsed / 60
            val elapsedSec = cardioElapsed % 60
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "目标时间: $targetMinutes 分钟",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = String.format("%02d:%02d", elapsedMin, elapsedSec),
                fontSize = 72.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(48.dp))
            Button(
                onClick = onCompleteSet,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                /* shape = theme default (medium=12dp) */
            ) {
                Text("完成有氧")
            }
            return
        }

        val targetSets = exercise.target_sets ?: exercise.default_sets
        val targetReps = exercise.target_reps ?: exercise.default_reps
        val targetWeight = exercise.target_weight

        val displayWeight = when {
            targetWeight == null -> null
            exercise.exercise_name.contains("引体向上") -> {
                if (targetWeight == "0" || targetWeight == "") "自重"
                else "自重 + $targetWeight kg"
            }
            else -> targetWeight
        }

        val repsLabel = if (exercise.is_per_side) "次数 (每侧)" else "次数"

        Text(
            text = "第 $currentSet / $targetSets 组 | 目标: $targetReps 次",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (displayWeight != null) {
            Text(
                text = "目标重量: $displayWeight",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        val weightLabel = if (exercise.exercise_name.contains("引体向上")) "额外重量 (kg)" else "重量 (kg)"

        OutlinedTextField(
            value = weightInput,
            onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) onWeightChange(v) },
            label = { Text(weightLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = repsInput,
            onValueChange = { v -> if (v.isEmpty() || v.all { it.isDigit() }) onRepsChange(v) },
            label = { Text(repsLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = selfEvalInput,
            onValueChange = { v -> onSelfEvalChange(v) },
            label = { Text("自评 (可选)") },
            placeholder = { Text("轻松/吃力/状态不好...") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("轻松", "标准", "吃力").forEach { label ->
                SuggestionChip(
                    onClick = { onSelfEvalChange(label) },
                    label = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedButton(
                onClick = onSkipSet,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
            ) {
                Text("跳过")
            }

            Button(
                onClick = onCompleteSet,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                /* shape = theme default (medium=12dp) */
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("完成")
            }
        }
    }
}
