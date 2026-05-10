package com.fittrack.ui.screens.training

import android.util.Log
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fittrack.FitTrackApplication
import com.fittrack.data.local.ExerciseSetHistoryEntity
import com.fittrack.data.repository.TrainingRepository
import com.fittrack.NotificationHelper
import com.fittrack.data.ai.AiProvider
import com.fittrack.domain.model.PlanExercise
import com.fittrack.domain.model.SetRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val TAG = "FitTrackAI"

data class TrainingUiState(
    val bodyweightKg: String = "75",
    val currentExerciseIndex: Int = 0,
    val currentSetNumber: Int = 1,
    val completedSets: List<SetRecord> = emptyList(),
    val startTime: Long = System.currentTimeMillis(),
    val showCompletionDialog: Boolean = false,
    val isFinishing: Boolean = false,
    val setHistory: Map<Int, ExerciseSetHistoryEntity> = emptyMap(),
    val weightInput: String = "",
    val repsInput: String = "",
    val selfEvalInput: String = "",
    val isResting: Boolean = false,
    val restTimeRemaining: Int = 0,
    val restStartTime: Long = 0L,
    val totalRestSeconds: Int = 0,
    val errorMessage: String? = null,
    val totalRestSecondsUsed: Int = 0,
    val restForTransition: Boolean = false,
    val cardioStartTime: Long = 0L,
    val cardioElapsed: Int = 0
)

class TrainingViewModel(
    private val repository: TrainingRepository,
    private val templateName: String,
    private val exercises: List<PlanExercise>,
    private val app: FitTrackApplication
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrainingUiState())
    val uiState: StateFlow<TrainingUiState> = _uiState.asStateFlow()

    private val historyDao = app.database.exerciseSetHistoryDao()
    private val settingsManager = app.settingsManager

    init {
        // Pre-fill with target values from first exercise (synchronous, no animation jump)
        exercises.firstOrNull()?.let { first ->
            _uiState.value = _uiState.value.copy(
                weightInput = first.target_weight ?: "",
                repsInput = first.target_reps ?: first.default_reps
            )
        }
        viewModelScope.launch {
            val bw = settingsManager.bodyweightKg.first()
            _uiState.value = _uiState.value.copy(bodyweightKg = bw)
        }
    }

    fun setWeightInput(v: String) { _uiState.value = _uiState.value.copy(weightInput = v) }
    fun setRepsInput(v: String) { _uiState.value = _uiState.value.copy(repsInput = v) }
    fun setSelfEval(v: String) { _uiState.value = _uiState.value.copy(selfEvalInput = v) }
    fun clearError() { _uiState.value = _uiState.value.copy(errorMessage = null) }

    fun showCompletion() {
        _uiState.value = _uiState.value.copy(showCompletionDialog = true)
    }

    private fun prefillForExercise(index: Int) {
        val exercise = exercises.getOrNull(index) ?: return
        viewModelScope.launch {
            val history = historyDao.getByExercise(exercise.exercise_name)
            val historyMap = history.associateBy { it.set_index }
            val setNum = _uiState.value.currentSetNumber
            val weight = prefillWeight(exercise, setNum, historyMap)
            val reps = prefillReps(exercise, setNum, historyMap)
            _uiState.value = _uiState.value.copy(
                setHistory = historyMap,
                weightInput = weight,
                repsInput = reps
            )
        }
    }

    private fun prefillWeight(exercise: PlanExercise, setIndex: Int, history: Map<Int, ExerciseSetHistoryEntity>): String {
        return history[setIndex]?.weight ?: (exercise.target_weight ?: "")
    }

    private fun prefillReps(exercise: PlanExercise, setIndex: Int, history: Map<Int, ExerciseSetHistoryEntity>): String {
        return history[setIndex]?.reps ?: (exercise.target_reps ?: exercise.default_reps)
    }

    fun onCompleteSet() {
        val state = _uiState.value
        val exercise = exercises.getOrNull(state.currentExerciseIndex) ?: return

        val isBodyweight = exercise.exercise_name.contains("引体向上") || exercise.exercise_name.contains("臂屈伸")
        val weight: Double? = if (isBodyweight) {
            val addedWeight = state.weightInput.toDoubleOrNull() ?: 0.0
            (state.bodyweightKg.toDoubleOrNull() ?: 75.0) + addedWeight
        } else {
            state.weightInput.toDoubleOrNull()
        }
        val reps = state.repsInput.toIntOrNull()

        val newStartTime = if (state.completedSets.isEmpty()) System.currentTimeMillis() else state.startTime

        val record = SetRecord(
            exercise_id = exercise.exercise_id,
            set_number = state.currentSetNumber,
            weight_kg = weight,
            reps_completed = reps,
            exercise_name = exercise.exercise_name,
            self_eval = state.selfEvalInput.ifEmpty { null }
        )
        val newCompleted = state.completedSets + record

        viewModelScope.launch {
            historyDao.upsert(
                ExerciseSetHistoryEntity(
                    exercise_name = exercise.exercise_name,
                    set_index = state.currentSetNumber,
                    weight = state.weightInput,
                    reps = state.repsInput,
                    self_eval = state.selfEvalInput
                )
            )
        }

        val targetSets = exercise.target_sets ?: exercise.default_sets
        if (state.currentSetNumber < targetSets) {
            val nextSet = state.currentSetNumber + 1
            _uiState.value = _uiState.value.copy(
                completedSets = newCompleted,
                startTime = newStartTime,
                currentSetNumber = nextSet,
                selfEvalInput = "",
                isResting = true,
                restTimeRemaining = exercise.default_rest_seconds,
                totalRestSeconds = exercise.default_rest_seconds,
                restStartTime = android.os.SystemClock.elapsedRealtime()
            )
            val hist = state.setHistory
            _uiState.value = _uiState.value.copy(
                weightInput = prefillWeight(exercise, nextSet, hist),
                repsInput = prefillReps(exercise, nextSet, hist)
            )
        } else if (state.currentExerciseIndex < exercises.size - 1) {
            prefillForExercise(state.currentExerciseIndex + 1)
            _uiState.value = _uiState.value.copy(
                completedSets = newCompleted,
                startTime = newStartTime,
                currentSetNumber = 1,
                selfEvalInput = "",
                isResting = true,
                restTimeRemaining = exercise.default_rest_seconds,
                totalRestSeconds = exercise.default_rest_seconds,
                restStartTime = android.os.SystemClock.elapsedRealtime(),
                restForTransition = true  // advance index when rest ends
            )
        } else {
            _uiState.value = _uiState.value.copy(
                completedSets = newCompleted,
                startTime = newStartTime,
                isResting = false,
                showCompletionDialog = true
            )
        }
    }

    fun onSkipSet() {
        val state = _uiState.value
        val exercise = exercises.getOrNull(state.currentExerciseIndex) ?: return
        if (state.currentSetNumber < (exercise.target_sets ?: exercise.default_sets)) {
            val nextSet = state.currentSetNumber + 1
            _uiState.value = _uiState.value.copy(currentSetNumber = nextSet, selfEvalInput = "")
            val hist = state.setHistory
            _uiState.value = _uiState.value.copy(
                weightInput = prefillWeight(exercise, nextSet, hist),
                repsInput = prefillReps(exercise, nextSet, hist)
            )
        } else if (state.currentExerciseIndex < exercises.size - 1) {
            _uiState.value = _uiState.value.copy(
                currentExerciseIndex = state.currentExerciseIndex + 1,
                currentSetNumber = 1,
                selfEvalInput = ""
            )
            prefillForExercise(state.currentExerciseIndex + 1)
        }
    }

    fun onGoHome(onTrainingComplete: () -> Unit) {
        if (_uiState.value.isFinishing) return
        _uiState.value = _uiState.value.copy(isFinishing = true, showCompletionDialog = false)
        viewModelScope.launch {
            val sessionId: Int
            try {
                sessionId = repository.startSession(templateName)
                for (set in _uiState.value.completedSets) {
                    repository.addSetRecord(
                        sessionId = sessionId,
                        exerciseId = set.exercise_id,
                        setNumber = set.set_number,
                        weight = set.weight_kg,
                        reps = set.reps_completed,
                        selfEval = set.self_eval
                    )
                }
                val durationMinutes = ((System.currentTimeMillis() - _uiState.value.startTime) / 60000).toInt()
                repository.completeSession(sessionId, durationMinutes)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(errorMessage = "保存训练失败: ${e.message}")
                onTrainingComplete()
                return@launch
            }

            // Navigate immediately — AI runs in background
            onTrainingComplete()

            // Fire AI evaluation in background
            val apiKey = settingsManager.aiApiKey.first()
            val provider = settingsManager.aiProvider.first()
            val model = settingsManager.aiModel.first()
            val baseUrl = settingsManager.aiBaseUrl.first()
            val goal = settingsManager.userGoal.first()
            
            Log.i(TAG, "AI evaluation starting: provider=$provider, model=$model, baseUrl=$baseUrl, apiKeyLen=${apiKey.length}, goal=$goal")
            
            if (apiKey.isNotEmpty()) {
                try {
                    val aiProvider = AiProvider.create(provider, apiKey, model, baseUrl)
                    val session = repository.getLocalRecentSessions(1).firstOrNull()
                    if (session != null) {
                        Log.i(TAG, "Calling generateFeedback for session ${session.id}, ${session.sets.size} sets")
                        val result = app.aiAdvisor.generateFeedback(session, aiProvider, goal)
                        result.onSuccess { feedback ->
                            Log.i(TAG, "AI feedback success: ${feedback.take(50)}...")
                            repository.updateAiFeedback(sessionId, feedback)
                            // Strip markdown markers for cleaner notification display
                            val cleanFeedback = feedback
                                .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
                                .replace(Regex("\\*(.+?)\\*"), "$1")
                                .replace(Regex("`(.+?)`"), "$1")
                            NotificationHelper.show(app, "训练分析完成", cleanFeedback)
                        }.onFailure { e ->
                            Log.e(TAG, "AI feedback failed", e)
                            val errMsg = e.message ?: "请检查网络和API Key"
                            NotificationHelper.show(app, "AI分析失败", errMsg)
                            Toast.makeText(app, "AI分析失败: $errMsg", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        Log.w(TAG, "No session found for AI analysis")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "AI evaluation exception", e)
                    val errMsg = e.message ?: "未知错误"
                    NotificationHelper.show(app, "AI分析失败", errMsg)
                    Toast.makeText(app, "AI分析失败: $errMsg", Toast.LENGTH_LONG).show()
                }
            } else {
                Log.w(TAG, "AI key is empty, skipping AI evaluation")
                Toast.makeText(app, "未配置AI Key，跳过训练分析。请在设置中配置。", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun onRestTick(elapsedSeconds: Int) {
        val remaining = (_uiState.value.totalRestSeconds - elapsedSeconds).coerceAtLeast(0)
        _uiState.value = _uiState.value.copy(restTimeRemaining = remaining)
        if (remaining <= 0) {
            _uiState.value = _uiState.value.copy(isResting = false)
        }
    }

    fun skipRest() {
        val state = _uiState.value
        if (state.restForTransition && state.currentExerciseIndex < exercises.size - 1) {
            _uiState.value = _uiState.value.copy(
                isResting = false,
                restTimeRemaining = 0,
                currentExerciseIndex = state.currentExerciseIndex + 1,
                restForTransition = false
            )
        } else {
            _uiState.value = _uiState.value.copy(isResting = false, restTimeRemaining = 0)
        }
    }

    fun adjustRest(deltaSeconds: Int) {
        val state = _uiState.value
        val newRemaining = (state.restTimeRemaining + deltaSeconds).coerceAtLeast(15)
        val newTotal = (state.totalRestSeconds + deltaSeconds).coerceAtLeast(15)
        _uiState.value = _uiState.value.copy(
            restTimeRemaining = newRemaining,
            totalRestSeconds = newTotal
        )
    }

    fun setCardioElapsed(seconds: Int) {
        _uiState.value = _uiState.value.copy(cardioElapsed = seconds)
    }
}
