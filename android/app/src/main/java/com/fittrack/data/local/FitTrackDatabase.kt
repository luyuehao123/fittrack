package com.fittrack.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val muscle_group: String,
    val default_sets: Int,
    val default_reps: String,
    val default_rest_seconds: Int,
    val is_warmup: Boolean,
    @ColumnInfo(defaultValue = "0") val is_per_side: Boolean = false
)

@Entity(tableName = "plan_templates")
data class PlanTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val created_at: String = ""
)

@Entity(tableName = "plan_exercises")
data class PlanExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val template_id: Int,
    val exercise_id: Int,
    val order_index: Int,
    val target_sets: Int? = null,
    val target_reps: String? = null,
    val target_weight: String? = null
)

@Entity(tableName = "training_sessions")
data class TrainingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val session_date: String,
    val template_name: String,
    val duration_minutes: Int? = null,
    val started_at: String? = null,
    val completed_at: String? = null,
    val ai_feedback: String? = null
)

@Entity(tableName = "set_records")
data class SetRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val session_id: Int,
    val exercise_id: Int,
    val set_number: Int,
    val weight_kg: Double? = null,
    val reps_completed: Int? = null,
    val completed_at: String? = null,
    val self_eval: String? = null
)

@Entity(tableName = "exercise_set_history",
    primaryKeys = ["exercise_name", "set_index"])
data class ExerciseSetHistoryEntity(
    val exercise_name: String,
    val set_index: Int,
    val weight: String,
    val reps: String,
    val self_eval: String = ""
)

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises") fun getAll(): Flow<List<ExerciseEntity>>
    @Query("SELECT * FROM exercises WHERE muscle_group = :muscleGroup") fun getByMuscle(muscleGroup: String): Flow<List<ExerciseEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(exercises: List<ExerciseEntity>)
    @Query("SELECT id FROM exercises WHERE name LIKE :name || '%' ORDER BY id LIMIT 1") suspend fun getExerciseIdByName(name: String): Int?
    @Query("SELECT * FROM exercises WHERE id = :id") suspend fun getById(id: Int): ExerciseEntity?
}

@Dao
interface PlanTemplateDao {
    @Query("SELECT * FROM plan_templates ORDER BY created_at DESC") fun getAll(): Flow<List<PlanTemplateEntity>>
    @Query("SELECT * FROM plan_templates WHERE id = :id") suspend fun getById(id: Int): PlanTemplateEntity?
    @Insert suspend fun insert(template: PlanTemplateEntity): Long
    @Update suspend fun update(template: PlanTemplateEntity)
    @Query("DELETE FROM plan_templates WHERE id = :id") suspend fun deleteById(id: Int)
    @Query("DELETE FROM plan_exercises WHERE template_id = :templateId") suspend fun deleteExercisesByTemplateId(templateId: Int)
    @Query("DELETE FROM plan_templates") suspend fun deleteAll()
}

@Dao
interface PlanExerciseDao {
    @Query("SELECT pe.*, e.name as exercise_name, e.muscle_group, e.default_sets, e.default_reps, e.default_rest_seconds, e.is_warmup, e.is_per_side FROM plan_exercises pe JOIN exercises e ON pe.exercise_id = e.id WHERE pe.template_id = :templateId ORDER BY pe.order_index") fun getByTemplate(templateId: Int): Flow<List<PlanExerciseEntityWithExercise>>
    @Insert suspend fun insert(exercise: PlanExerciseEntity): Long
    @Insert suspend fun insertAll(exercises: List<PlanExerciseEntity>)
    @Update suspend fun update(exercise: PlanExerciseEntity)
    @Query("DELETE FROM plan_exercises WHERE id = :id") suspend fun deleteById(id: Int)
    @Query("DELETE FROM plan_exercises") suspend fun deleteAll()
}

data class PlanExerciseEntityWithExercise(
    val id: Int, val template_id: Int, val exercise_id: Int, val order_index: Int,
    val target_sets: Int?, val target_reps: String?, val target_weight: String?,
    val exercise_name: String, val muscle_group: String,
    val default_sets: Int, val default_reps: String,
    val default_rest_seconds: Int, val is_warmup: Boolean,
    val is_per_side: Boolean = false
)

@Dao
interface TrainingSessionDao {
    @Query("SELECT * FROM training_sessions ORDER BY session_date DESC, id DESC") fun getAll(): Flow<List<TrainingSessionEntity>>
    @Query("SELECT * FROM training_sessions WHERE id = :id") suspend fun getById(id: Int): TrainingSessionEntity?
    @Insert suspend fun insert(session: TrainingSessionEntity): Long
    @Update suspend fun update(session: TrainingSessionEntity)
    @Query("UPDATE training_sessions SET ai_feedback = :feedback WHERE id = :id") suspend fun updateAiFeedback(id: Int, feedback: String)
    @Query("DELETE FROM training_sessions WHERE id = :id") suspend fun deleteById(id: Int)
    @Query("DELETE FROM training_sessions") suspend fun deleteAll()
}

@Dao
interface SetRecordDao {
    @Query("SELECT * FROM set_records WHERE session_id = :sessionId") suspend fun getBySessionOnce(sessionId: Int): List<SetRecordEntity>
    @Insert suspend fun insert(record: SetRecordEntity): Long
    @Query("DELETE FROM set_records WHERE session_id = :sessionId") suspend fun deleteBySession(sessionId: Int)
    @Query("DELETE FROM set_records") suspend fun deleteAll()
}

@Dao
interface ExerciseSetHistoryDao {
    @Query("SELECT * FROM exercise_set_history WHERE exercise_name = :exerciseName AND set_index = :setIndex LIMIT 1")
    suspend fun getByExerciseAndSet(exerciseName: String, setIndex: Int): ExerciseSetHistoryEntity?
    @Query("SELECT * FROM exercise_set_history WHERE exercise_name = :exerciseName ORDER BY set_index")
    suspend fun getByExercise(exerciseName: String): List<ExerciseSetHistoryEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(history: ExerciseSetHistoryEntity)
    @Query("DELETE FROM exercise_set_history") suspend fun deleteAll()
}

@Database(
    entities = [ExerciseEntity::class, PlanTemplateEntity::class, PlanExerciseEntity::class, TrainingSessionEntity::class, SetRecordEntity::class, ExerciseSetHistoryEntity::class],
    version = 5,
    exportSchema = false
)
abstract class FitTrackDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun planTemplateDao(): PlanTemplateDao
    abstract fun planExerciseDao(): PlanExerciseDao
    abstract fun trainingSessionDao(): TrainingSessionDao
    abstract fun setRecordDao(): SetRecordDao
    abstract fun exerciseSetHistoryDao(): ExerciseSetHistoryDao
}
