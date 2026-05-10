package com.fittrack.data.repository

import com.fittrack.data.local.*
import com.fittrack.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class TrainingRepository(private val database: FitTrackDatabase) {
    private val exerciseDao = database.exerciseDao()
    private val templateDao = database.planTemplateDao()
    private val planExerciseDao = database.planExerciseDao()
    private val sessionDao = database.trainingSessionDao()
    private val setRecordDao = database.setRecordDao()
    private val historyDao = database.exerciseSetHistoryDao()

    // Exercise

    fun getExercises(): Flow<List<Exercise>> = exerciseDao.getAll().map { entities ->
        entities.map { it.toExercise() }
    }

    suspend fun seedDefaultExercises() {
        val defaults = listOf(
            // ═══ 胸部 chest (12) ═══
            ExerciseEntity(1, "杠铃平板卧推", "chest", 4, "8", 90, false),
            ExerciseEntity(2, "杠铃上斜卧推", "chest", 4, "10", 90, false),
            ExerciseEntity(3, "哑铃平板卧推", "chest", 3, "10", 60, false),
            ExerciseEntity(4, "哑铃上斜卧推", "chest", 3, "10", 60, false),
            ExerciseEntity(5, "哑铃飞鸟（平板）", "chest", 3, "12", 45, false),
            ExerciseEntity(6, "蝴蝶机飞鸟", "chest", 3, "12", 45, false),
            ExerciseEntity(7, "坐姿推胸机", "chest", 3, "10", 60, false),
            ExerciseEntity(8, "龙门架夹胸（中位）", "chest", 3, "12", 45, false),
            ExerciseEntity(9, "龙门架夹胸（低位）", "chest", 3, "12", 45, false),
            ExerciseEntity(10, "双杠臂屈伸（胸版）", "chest", 3, "10", 90, false),
            ExerciseEntity(11, "俯卧撑", "chest", 3, "20", 45, false),
            ExerciseEntity(12, "史密斯机上斜卧推", "chest", 3, "10", 60, false),
            // ═══ 背部 back (13) ═══
            ExerciseEntity(13, "引体向上（正手宽握）", "back", 4, "8", 90, false),
            ExerciseEntity(14, "引体向上（反手窄握）", "back", 3, "10", 90, false),
            ExerciseEntity(15, "高位下拉（宽握）", "back", 4, "10", 60, false),
            ExerciseEntity(16, "高位下拉（窄握反手）", "back", 3, "10", 60, false),
            ExerciseEntity(17, "杠铃俯身划船", "back", 4, "10", 90, false),
            ExerciseEntity(18, "坐姿划船", "back", 4, "10", 60, false),
            ExerciseEntity(19, "单臂哑铃划船", "back", 3, "10", 60, false, is_per_side = true),
            ExerciseEntity(20, "T杠划船", "back", 3, "10", 90, false),
            ExerciseEntity(21, "面拉", "back", 3, "12", 45, false),
            ExerciseEntity(22, "直臂下拉", "back", 3, "12", 45, false),
            ExerciseEntity(23, "反向蝴蝶机飞鸟", "back", 3, "12", 45, false),
            ExerciseEntity(24, "哑铃耸肩", "back", 3, "10", 60, false),
            ExerciseEntity(25, "罗马椅挺身", "back", 3, "12", 60, false),
            // ═══ 腿部 legs (15) ═══
            ExerciseEntity(26, "杠铃深蹲", "legs", 5, "8", 120, false),
            ExerciseEntity(27, "杠铃前蹲", "legs", 4, "10", 90, false),
            ExerciseEntity(28, "哈克深蹲", "legs", 4, "10", 90, false),
            ExerciseEntity(29, "保加利亚分腿蹲", "legs", 3, "10", 90, false, is_per_side = true),
            ExerciseEntity(30, "弓步蹲（行走式）", "legs", 3, "10", 60, false, is_per_side = true),
            ExerciseEntity(31, "腿屈伸", "legs", 4, "12", 60, false),
            ExerciseEntity(32, "腿弯举（俯卧）", "legs", 4, "10", 60, false),
            ExerciseEntity(33, "传统杠铃硬拉", "legs", 4, "8", 120, false),
            ExerciseEntity(34, "罗马尼亚硬拉", "legs", 4, "10", 90, false),
            ExerciseEntity(35, "哑铃硬拉", "legs", 3, "10", 60, false),
            ExerciseEntity(36, "臀推（杠铃）", "legs", 4, "10", 90, false),
            ExerciseEntity(37, "坐姿髋内收", "legs", 3, "12", 60, false),
            ExerciseEntity(38, "坐姿髋外展", "legs", 3, "12", 60, false),
            ExerciseEntity(39, "站姿提踵", "legs", 4, "15", 45, false),
            ExerciseEntity(40, "坐姿提踵", "legs", 3, "15", 45, false),
            // ═══ 肩部 shoulders (10) ═══
            ExerciseEntity(41, "哑铃坐姿推举", "shoulders", 4, "10", 90, false),
            ExerciseEntity(42, "杠铃站姿推举", "shoulders", 4, "8", 90, false),
            ExerciseEntity(43, "史密斯机推举", "shoulders", 3, "10", 60, false),
            ExerciseEntity(44, "阿诺德推举", "shoulders", 3, "10", 60, false),
            ExerciseEntity(45, "哑铃侧平举", "shoulders", 4, "12", 45, false),
            ExerciseEntity(46, "绳索侧平举（单臂）", "shoulders", 3, "12", 45, false, is_per_side = true),
            ExerciseEntity(47, "杠铃直立划船", "shoulders", 3, "10", 60, false),
            ExerciseEntity(48, "哑铃前平举", "shoulders", 3, "10", 45, false),
            ExerciseEntity(49, "哑铃俯身飞鸟", "shoulders", 3, "12", 45, false),
            ExerciseEntity(50, "反向蝴蝶机飞鸟", "shoulders", 3, "12", 45, false),
            // ═══ 肱二头肌 biceps (6) ═══
            ExerciseEntity(51, "杠铃弯举", "biceps", 3, "10", 60, false),
            ExerciseEntity(52, "EZ杠弯举", "biceps", 3, "10", 60, false),
            ExerciseEntity(53, "哑铃交替弯举", "biceps", 3, "10", 45, false, is_per_side = true),
            ExerciseEntity(54, "哑铃锤式弯举", "biceps", 3, "10", 45, false, is_per_side = true),
            ExerciseEntity(55, "牧师凳弯举", "biceps", 3, "10", 45, false),
            ExerciseEntity(56, "绳索弯举", "biceps", 3, "12", 45, false),
            // ═══ 肱三头肌 triceps (6) ═══
            ExerciseEntity(57, "窄距卧推", "triceps", 3, "10", 90, false),
            ExerciseEntity(58, "双杠臂屈伸（三头版）", "triceps", 3, "10", 90, false),
            ExerciseEntity(59, "绳索下压", "triceps", 3, "12", 45, false),
            ExerciseEntity(60, "仰卧杠铃臂屈伸", "triceps", 3, "10", 60, false),
            ExerciseEntity(61, "哑铃颈后臂屈伸", "triceps", 3, "10", 45, false, is_per_side = true),
            ExerciseEntity(62, "法式推举", "triceps", 3, "10", 60, false),
            // ═══ 核心 core (7) ═══
            ExerciseEntity(63, "卷腹", "core", 3, "20", 30, false),
            ExerciseEntity(64, "仰卧抬腿", "core", 3, "15", 30, false),
            ExerciseEntity(65, "悬垂举腿", "core", 3, "12", 45, false),
            ExerciseEntity(66, "绳索卷腹", "core", 3, "12", 45, false),
            ExerciseEntity(67, "俄罗斯转体", "core", 3, "15", 30, false, is_per_side = true),
            ExerciseEntity(68, "平板支撑", "core", 3, "60", 45, false),
            ExerciseEntity(69, "侧平板支撑", "core", 3, "45", 45, false, is_per_side = true),
            // ═══ 有氧 cardio (4) ═══
            ExerciseEntity(70, "跑步机（匀速）", "cardio", 1, "30", 0, false),
            ExerciseEntity(71, "跑步机（变速间歇）", "cardio", 1, "20", 0, false),
            ExerciseEntity(72, "椭圆机", "cardio", 1, "30", 0, false),
            ExerciseEntity(73, "动感单车", "cardio", 1, "30", 0, false),
            // ═══ 热身 warmup (5) ═══
            ExerciseEntity(74, "肩部绕环", "warmup", 1, "15", 30, true),
            ExerciseEntity(75, "弹力带肩外旋", "warmup", 1, "12", 30, true),
            ExerciseEntity(76, "面拉（热身）", "warmup", 1, "15", 30, true),
            ExerciseEntity(77, "臀桥激活", "warmup", 1, "12", 30, true),
            ExerciseEntity(78, "臀中肌蚌式", "warmup", 1, "12", 30, true, is_per_side = true),
        )
        exerciseDao.insertAll(defaults)
    }

    // Plan Templates

    fun observeTemplates(): Flow<List<PlanTemplate>> = templateDao.getAll().map { entities ->
        entities.map { entity ->
            val exercises = planExerciseDao.getByTemplate(entity.id).first().map { it.toPlanExercise() }
            PlanTemplate(id = entity.id, name = entity.name, created_at = entity.created_at, exercises = exercises)
        }
    }

    suspend fun createTemplate(name: String): Int {
        val id = templateDao.insert(PlanTemplateEntity(name = name, created_at = "")).toInt()
        return id
    }

    suspend fun renameTemplate(id: Int, name: String) {
        val template = templateDao.getById(id) ?: return
        templateDao.update(template.copy(name = name))
    }

    suspend fun deleteTemplate(id: Int) {
        templateDao.deleteExercisesByTemplateId(id)
        templateDao.deleteById(id)
    }

    suspend fun addExerciseToTemplate(templateId: Int, planExercise: PlanExercise): Long {
        val exerciseId = if (planExercise.exercise_id == 0) {
            exerciseDao.getExerciseIdByName(planExercise.exercise_name) ?: 0
        } else planExercise.exercise_id

        return planExerciseDao.insert(PlanExerciseEntity(
            template_id = templateId,
            exercise_id = exerciseId,
            order_index = planExercise.order_index,
            target_sets = planExercise.target_sets,
            target_reps = planExercise.target_reps,
            target_weight = planExercise.target_weight
        ))
    }

    suspend fun updatePlanExercise(exercise: PlanExercise) {
        planExerciseDao.update(PlanExerciseEntity(
            id = exercise.id,
            template_id = exercise.template_id,
            exercise_id = exercise.exercise_id,
            order_index = exercise.order_index,
            target_sets = exercise.target_sets,
            target_reps = exercise.target_reps,
            target_weight = exercise.target_weight
        ))
    }

    suspend fun deletePlanExercise(id: Int) {
        planExerciseDao.deleteById(id)
    }

    suspend fun deleteSession(id: Int) {
        setRecordDao.deleteBySession(id)
        sessionDao.deleteById(id)
    }

    // Training

    suspend fun startSession(templateName: String): Int {
        val date = java.time.LocalDate.now().toString()
        val startedAt = java.time.LocalDateTime.now().toString()

        val entity = TrainingSessionEntity(
            session_date = date,
            template_name = templateName,
            started_at = startedAt,
            duration_minutes = null,
            completed_at = null,
            ai_feedback = null
        )

        return sessionDao.insert(entity).toInt()
    }

    suspend fun completeSession(sessionId: Int, durationMinutes: Int) {
        val session = sessionDao.getById(sessionId) ?: return
        val completedAt = java.time.LocalDateTime.now().toString()

        sessionDao.update(session.copy(
            completed_at = completedAt,
            duration_minutes = durationMinutes
        ))
    }

    suspend fun addSetRecord(sessionId: Int, exerciseId: Int, setNumber: Int, weight: Double?, reps: Int?, selfEval: String?) {
        val completedAt = java.time.LocalDateTime.now().toString()
        val entity = SetRecordEntity(
            session_id = sessionId,
            exercise_id = exerciseId,
            set_number = setNumber,
            weight_kg = weight,
            reps_completed = reps,
            completed_at = completedAt,
            self_eval = selfEval
        )
        setRecordDao.insert(entity)
    }

    // History

    suspend fun getLocalRecentSessions(limit: Int = 50): List<TrainingSession> {
        val sessions = sessionDao.getAll().first()
        val exercises = exerciseDao.getAll().first()
        val exerciseNameMap = exercises.associate { it.id to it.name }
        val fallbackNames = mapOf(
            1 to "杠铃平板卧推", 2 to "杠铃上斜卧推", 3 to "哑铃平板卧推",
            4 to "哑铃上斜卧推", 5 to "哑铃飞鸟（平板）", 6 to "蝴蝶机飞鸟",
            7 to "坐姿推胸机", 8 to "龙门架夹胸（中位）", 9 to "龙门架夹胸（低位）",
            10 to "双杠臂屈伸（胸版）", 11 to "俯卧撑", 12 to "史密斯机上斜卧推",
            13 to "引体向上（正手宽握）", 14 to "引体向上（反手窄握）", 15 to "高位下拉（宽握）",
            16 to "高位下拉（窄握反手）", 17 to "杠铃俯身划船", 18 to "坐姿划船",
            19 to "单臂哑铃划船", 20 to "T杠划船", 21 to "面拉",
            22 to "直臂下拉", 23 to "反向蝴蝶机飞鸟", 24 to "哑铃耸肩",
            25 to "罗马椅挺身", 26 to "杠铃深蹲", 27 to "杠铃前蹲",
            28 to "哈克深蹲", 29 to "保加利亚分腿蹲", 30 to "弓步蹲（行走式）",
            31 to "腿屈伸", 32 to "腿弯举（俯卧）", 33 to "传统杠铃硬拉",
            34 to "罗马尼亚硬拉", 35 to "哑铃硬拉", 36 to "臀推（杠铃）",
            37 to "坐姿髋内收", 38 to "坐姿髋外展", 39 to "站姿提踵",
            40 to "坐姿提踵", 41 to "哑铃坐姿推举", 42 to "杠铃站姿推举",
            43 to "史密斯机推举", 44 to "阿诺德推举", 45 to "哑铃侧平举",
            46 to "绳索侧平举（单臂）", 47 to "杠铃直立划船", 48 to "哑铃前平举",
            49 to "哑铃俯身飞鸟", 50 to "反向蝴蝶机飞鸟", 51 to "杠铃弯举",
            52 to "EZ杠弯举", 53 to "哑铃交替弯举", 54 to "哑铃锤式弯举",
            55 to "牧师凳弯举", 56 to "绳索弯举", 57 to "窄距卧推",
            58 to "双杠臂屈伸（三头版）", 59 to "绳索下压", 60 to "仰卧杠铃臂屈伸",
            61 to "哑铃颈后臂屈伸", 62 to "法式推举", 63 to "卷腹",
            64 to "仰卧抬腿", 65 to "悬垂举腿", 66 to "绳索卷腹",
            67 to "俄罗斯转体", 68 to "平板支撑", 69 to "侧平板支撑",
            70 to "跑步机（匀速）", 71 to "跑步机（变速间歇）", 72 to "椭圆机",
            73 to "动感单车", 74 to "肩部绕环", 75 to "弹力带肩外旋",
            76 to "面拉（热身）", 77 to "臀桥激活", 78 to "臀中肌蚌式"
        )
        return sessions.take(limit).map { entity ->
            val sets = setRecordDao.getBySessionOnce(entity.id).map { setEntity ->
                SetRecord(
                    id = setEntity.id,
                    session_id = setEntity.session_id,
                    exercise_id = setEntity.exercise_id,
                    set_number = setEntity.set_number,
                    weight_kg = setEntity.weight_kg,
                    reps_completed = setEntity.reps_completed,
                    completed_at = setEntity.completed_at,
                    exercise_name = exerciseNameMap[setEntity.exercise_id]
                        ?: fallbackNames[setEntity.exercise_id],
                    self_eval = setEntity.self_eval
                )
            }
            TrainingSession(
                id = entity.id,
                session_date = entity.session_date,
                template_name = entity.template_name,
                duration_minutes = entity.duration_minutes,
                started_at = entity.started_at,
                completed_at = entity.completed_at,
                ai_feedback = entity.ai_feedback,
                sets = sets
            )
        }
    }

    suspend fun updateAiFeedback(sessionId: Int, feedback: String) {
        sessionDao.updateAiFeedback(sessionId, feedback)
    }

    // Seed default templates on first launch

    suspend fun seedDefaultTemplatesIfEmpty() {
        if (templateDao.getAll().first().isNotEmpty()) return

        val chestId = templateDao.insert(PlanTemplateEntity(name = "胸部训练", created_at = "")).toInt()
        val backId = templateDao.insert(PlanTemplateEntity(name = "背部训练", created_at = "")).toInt()
        val legsId = templateDao.insert(PlanTemplateEntity(name = "腿部训练", created_at = "")).toInt()

        planExerciseDao.insertAll(listOf(
            PlanExerciseEntity(template_id = chestId, exercise_id = 1, order_index = 1, target_sets = 4, target_reps = "8", target_weight = "60"),
            PlanExerciseEntity(template_id = chestId, exercise_id = 2, order_index = 2, target_sets = 4, target_reps = "10", target_weight = "50"),
            PlanExerciseEntity(template_id = chestId, exercise_id = 4, order_index = 3, target_sets = 3, target_reps = "10", target_weight = "22"),
            PlanExerciseEntity(template_id = chestId, exercise_id = 6, order_index = 4, target_sets = 3, target_reps = "12", target_weight = "55"),
            PlanExerciseEntity(template_id = backId, exercise_id = 13, order_index = 1, target_sets = 4, target_reps = "8", target_weight = null),
            PlanExerciseEntity(template_id = backId, exercise_id = 18, order_index = 2, target_sets = 4, target_reps = "10", target_weight = "45"),
            PlanExerciseEntity(template_id = backId, exercise_id = 19, order_index = 3, target_sets = 3, target_reps = "10", target_weight = "18"),
            PlanExerciseEntity(template_id = backId, exercise_id = 21, order_index = 4, target_sets = 3, target_reps = "12", target_weight = "15"),
            PlanExerciseEntity(template_id = legsId, exercise_id = 26, order_index = 1, target_sets = 5, target_reps = "8", target_weight = "60"),
            PlanExerciseEntity(template_id = legsId, exercise_id = 35, order_index = 2, target_sets = 4, target_reps = "10", target_weight = "28"),
            PlanExerciseEntity(template_id = legsId, exercise_id = 37, order_index = 3, target_sets = 4, target_reps = "12", target_weight = "50"),
            PlanExerciseEntity(template_id = legsId, exercise_id = 38, order_index = 4, target_sets = 3, target_reps = "12", target_weight = "70")
        ))
    }

    suspend fun exportAllData(
        bodyweightKg: String = "",
        userGoal: String = "",
        aiProvider: String = "",
        aiModel: String = ""
    ): String = withContext(Dispatchers.IO) {
        val json = JSONObject()

        // Settings (without API key)
        json.put("settings", JSONObject().apply {
            put("bodyweight_kg", bodyweightKg)
            put("user_goal", userGoal)
            put("ai_provider", aiProvider)
            put("ai_model", aiModel)
        })

        // Templates with their exercises
        val templateEntities = templateDao.getAll().first()
        json.put("templates", JSONArray().apply {
            for (t in templateEntities) {
                val jo = JSONObject()
                jo.put("id", t.id)
                jo.put("name", t.name)
                jo.put("created_at", t.created_at)
                val exercises = planExerciseDao.getByTemplate(t.id).first()
                jo.put("exercises", JSONArray().apply {
                    for (pe in exercises) {
                        val pej = JSONObject()
                        pej.put("exercise_id", pe.exercise_id)
                        pej.put("order_index", pe.order_index)
                        pej.put("target_sets", pe.target_sets)
                        pej.put("target_reps", pe.target_reps ?: "")
                        pej.put("target_weight", pe.target_weight ?: "")
                        put(pej)
                    }
                })
                put(jo)
            }
        })

        // Sessions with their sets
        val sessions = getLocalRecentSessions(500)
        json.put("sessions", JSONArray().apply {
            for (s in sessions) {
                val jo = JSONObject()
                jo.put("id", s.id)
                jo.put("session_date", s.session_date)
                jo.put("template_name", s.template_name)
                jo.put("duration_minutes", s.duration_minutes)
                jo.put("started_at", s.started_at ?: "")
                jo.put("completed_at", s.completed_at ?: "")
                jo.put("ai_feedback", s.ai_feedback ?: "")
                jo.put("sets", JSONArray().apply {
                    for (set in s.sets) {
                        val sj = JSONObject()
                        sj.put("exercise_id", set.exercise_id)
                        sj.put("set_number", set.set_number)
                        sj.put("weight_kg", set.weight_kg ?: 0.0)
                        sj.put("reps_completed", set.reps_completed ?: 0)
                        sj.put("exercise_name", set.exercise_name ?: "")
                        sj.put("self_eval", set.self_eval ?: "")
                        put(sj)
                    }
                })
                put(jo)
            }
        })
        json.toString(2)
    }

    suspend fun importAllData(jsonStr: String) = withContext(Dispatchers.IO) {
        val json = JSONObject(jsonStr)

        // 1. Clear all existing data (overwrite, not append)
        setRecordDao.deleteAll()
        sessionDao.deleteAll()
        planExerciseDao.deleteAll()
        templateDao.deleteAll()
        historyDao.deleteAll()

        // 2. Import templates with exercises (old id → new id mapping)
        val templateIdMap = mutableMapOf<Int, Int>()
        val templatesArr = json.optJSONArray("templates")
        if (templatesArr != null) {
            for (i in 0 until templatesArr.length()) {
                val t = templatesArr.getJSONObject(i)
                val oldId = t.optInt("id", 0)
                val newId = templateDao.insert(
                    PlanTemplateEntity(
                        name = t.getString("name"),
                        created_at = t.optString("created_at", "")
                    )
                ).toInt()
                templateIdMap[oldId] = newId

                // Import exercises for this template
                val exercisesArr = t.optJSONArray("exercises")
                if (exercisesArr != null) {
                    for (j in 0 until exercisesArr.length()) {
                        val pe = exercisesArr.getJSONObject(j)
                        planExerciseDao.insert(PlanExerciseEntity(
                            template_id = newId,
                            exercise_id = pe.getInt("exercise_id"),
                            order_index = pe.optInt("order_index", j),
                            target_sets = pe.optInt("target_sets", 0).takeIf { it > 0 },
                            target_reps = pe.optString("target_reps", "").ifEmpty { null },
                            target_weight = pe.optString("target_weight", "").ifEmpty { null }
                        ))
                    }
                }
            }
        }

        // 3. Import sessions with set records (old session id → new session id)
        val sessionsArr = json.optJSONArray("sessions")
        if (sessionsArr != null) {
            for (i in 0 until sessionsArr.length()) {
                val s = sessionsArr.getJSONObject(i)
                val newSessionId = sessionDao.insert(
                    TrainingSessionEntity(
                        session_date = s.getString("session_date"),
                        template_name = s.optString("template_name", ""),
                        duration_minutes = s.optInt("duration_minutes", 0).takeIf { it > 0 },
                        started_at = s.optString("started_at", "").ifEmpty { null },
                        completed_at = s.optString("completed_at", "").ifEmpty { null },
                        ai_feedback = s.optString("ai_feedback", "").ifEmpty { null }
                    )
                ).toInt()

                // Import set records linked to the new session ID
                val setArr = s.optJSONArray("sets")
                if (setArr != null) {
                    for (j in 0 until setArr.length()) {
                        val st = setArr.getJSONObject(j)
                        setRecordDao.insert(SetRecordEntity(
                            session_id = newSessionId,
                            exercise_id = st.getInt("exercise_id"),
                            set_number = st.getInt("set_number"),
                            weight_kg = st.optDouble("weight_kg", 0.0).takeIf { it > 0 },
                            reps_completed = st.optInt("reps_completed", 0).takeIf { it > 0 },
                            completed_at = java.time.LocalDateTime.now().toString(),
                            self_eval = st.optString("self_eval", "").ifEmpty { null }
                        ))
                    }
                }
            }
        }
    }
}

// Mapping extensions

private fun ExerciseEntity.toExercise() = Exercise(
    id = id,
    name = name,
    muscle_group = muscle_group,
    default_sets = default_sets,
    default_reps = default_reps,
    default_rest_seconds = default_rest_seconds,
    is_warmup = is_warmup,
    is_per_side = is_per_side
)

private fun PlanExerciseEntityWithExercise.toPlanExercise() = PlanExercise(
    id = id,
    template_id = template_id,
    exercise_id = exercise_id,
    order_index = order_index,
    target_sets = target_sets,
    target_reps = target_reps,
    target_weight = target_weight,
    exercise_name = exercise_name,
    muscle_group = muscle_group,
    default_sets = default_sets,
    default_reps = default_reps,
    default_rest_seconds = default_rest_seconds,
    is_warmup = is_warmup,
    is_per_side = is_per_side
)

private fun SetRecordEntity.toSetRecord() = SetRecord(
    id = id,
    session_id = session_id,
    exercise_id = exercise_id,
    set_number = set_number,
    weight_kg = weight_kg,
    reps_completed = reps_completed,
    completed_at = completed_at,
    self_eval = self_eval
)
