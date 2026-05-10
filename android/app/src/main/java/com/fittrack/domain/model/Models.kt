package com.fittrack.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Exercise(
    val id: Int = 0,
    val name: String,
    val muscle_group: String,
    val default_sets: Int = 3,
    val default_reps: String = "8",
    val default_rest_seconds: Int = 60,
    val is_warmup: Boolean = false,
    val is_per_side: Boolean = false
)

@Serializable
data class PlanTemplate(
    val id: Int = 0,
    val name: String,
    val created_at: String = "",
    val exercises: List<PlanExercise> = emptyList()
)

@Serializable
data class PlanExercise(
    val id: Int = 0,
    val template_id: Int = 0,
    val exercise_id: Int,
    val order_index: Int,
    val target_sets: Int? = null,
    val target_reps: String? = null,
    val target_weight: String? = null,
    val exercise_name: String = "",
    val muscle_group: String = "",
    val default_sets: Int = 3,
    val default_reps: String = "8",
    val default_rest_seconds: Int = 60,
    val is_warmup: Boolean = false,
    val is_per_side: Boolean = false
)

@Serializable
data class SetRecord(
    val id: Int = 0,
    val session_id: Int = 0,
    val exercise_id: Int,
    val set_number: Int,
    val weight_kg: Double? = null,
    val reps_completed: Int? = null,
    val completed_at: String? = null,
    val exercise_name: String? = null,
    val self_eval: String? = null
)

@Serializable
data class TrainingSession(
    val id: Int = 0,
    val session_date: String,
    val template_name: String = "",
    val duration_minutes: Int? = null,
    val started_at: String? = null,
    val completed_at: String? = null,
    val ai_feedback: String? = null,
    val sets: List<SetRecord> = emptyList()
)
