package com.fittrack.data.ai

import com.fittrack.data.repository.TrainingRepository
import com.fittrack.domain.model.SetRecord
import com.fittrack.domain.model.TrainingSession
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class AiAdvisorTest {

    private lateinit var advisor: AiAdvisor
    private lateinit var repo: TrainingRepository
    private lateinit var sessionA: TrainingSession
    private lateinit var sessionB: TrainingSession
    private lateinit var mockProvider: AiProvider

    @Before
    fun setUp() {
        repo = mockk(relaxed = true)
        advisor = AiAdvisor(repo)
        mockProvider = mockk(relaxed = true)

        // Session A: full 4-exercise workout, 14 sets, 6560kg volume
        sessionA = TrainingSession(
            id = 13,
            session_date = "2026-05-10",
            template_name = "胸部训练",
            duration_minutes = 45,
            sets = listOf(
                SetRecord(id = 1, session_id = 13, exercise_id = 1, set_number = 1, weight_kg = 60.0, reps_completed = 8, exercise_name = "杠铃平板卧推"),
                SetRecord(id = 2, session_id = 13, exercise_id = 1, set_number = 2, weight_kg = 60.0, reps_completed = 8, exercise_name = "杠铃平板卧推"),
                SetRecord(id = 3, session_id = 13, exercise_id = 1, set_number = 3, weight_kg = 60.0, reps_completed = 8, exercise_name = "杠铃平板卧推"),
                SetRecord(id = 4, session_id = 13, exercise_id = 1, set_number = 4, weight_kg = 60.0, reps_completed = 8, exercise_name = "杠铃平板卧推"),
                SetRecord(id = 5, session_id = 13, exercise_id = 2, set_number = 1, weight_kg = 50.0, reps_completed = 10, exercise_name = "杠铃上斜卧推"),
                SetRecord(id = 6, session_id = 13, exercise_id = 2, set_number = 2, weight_kg = 50.0, reps_completed = 10, exercise_name = "杠铃上斜卧推"),
                SetRecord(id = 7, session_id = 13, exercise_id = 2, set_number = 3, weight_kg = 50.0, reps_completed = 10, exercise_name = "杠铃上斜卧推"),
                SetRecord(id = 8, session_id = 13, exercise_id = 2, set_number = 4, weight_kg = 50.0, reps_completed = 10, exercise_name = "杠铃上斜卧推"),
                SetRecord(id = 9, session_id = 13, exercise_id = 4, set_number = 1, weight_kg = 22.0, reps_completed = 10, exercise_name = "哑铃上斜卧推"),
                SetRecord(id = 10, session_id = 13, exercise_id = 4, set_number = 2, weight_kg = 22.0, reps_completed = 10, exercise_name = "哑铃上斜卧推"),
                SetRecord(id = 11, session_id = 13, exercise_id = 4, set_number = 3, weight_kg = 22.0, reps_completed = 10, exercise_name = "哑铃上斜卧推"),
                SetRecord(id = 12, session_id = 13, exercise_id = 6, set_number = 1, weight_kg = 55.0, reps_completed = 12, exercise_name = "蝴蝶机飞鸟"),
                SetRecord(id = 13, session_id = 13, exercise_id = 6, set_number = 2, weight_kg = 55.0, reps_completed = 12, exercise_name = "蝴蝶机飞鸟"),
                SetRecord(id = 14, session_id = 13, exercise_id = 6, set_number = 3, weight_kg = 55.0, reps_completed = 12, exercise_name = "蝴蝶机飞鸟"),
            )
        )

        // Session B: reduced workout, 5 sets, 2420kg volume (half of A)
        sessionB = TrainingSession(
            id = 14,
            session_date = "2026-05-10",
            template_name = "胸部训练",
            duration_minutes = 20,
            sets = listOf(
                SetRecord(id = 15, session_id = 14, exercise_id = 1, set_number = 1, weight_kg = 60.0, reps_completed = 8, exercise_name = "杠铃平板卧推"),
                SetRecord(id = 16, session_id = 14, exercise_id = 1, set_number = 2, weight_kg = 60.0, reps_completed = 8, exercise_name = "杠铃平板卧推"),
                SetRecord(id = 17, session_id = 14, exercise_id = 1, set_number = 3, weight_kg = 60.0, reps_completed = 8, exercise_name = "杠铃平板卧推"),
                SetRecord(id = 18, session_id = 14, exercise_id = 1, set_number = 4, weight_kg = 60.0, reps_completed = 8, exercise_name = "杠铃平板卧推"),
                SetRecord(id = 19, session_id = 14, exercise_id = 2, set_number = 1, weight_kg = 50.0, reps_completed = 10, exercise_name = "杠铃上斜卧推"),
            )
        )
    }

    // ── Pending tracking ──

    @Test
    fun `should mark session as pending during analysis`() = runTest {
        coEvery { repo.getLocalRecentSessions(any()) } returns listOf(sessionA)
        coEvery { mockProvider.generate(any()) } coAnswers {
            // During the call, session should be in pending set
            assertTrue(
                "${advisor.pendingAnalysisIds.value} should contain 13",
                13 in advisor.pendingAnalysisIds.value
            )
            Result.success("test feedback")
        }

        advisor.generateFeedback(sessionA, mockProvider, "肌肥大")

        // After return, session should NOT be in pending
        assertFalse(13 in advisor.pendingAnalysisIds.value)
    }

    // ── Prompt structure verification ──

    @Test
    fun `prompt should mention all exercises from current session`() = runTest {
        coEvery { repo.getLocalRecentSessions(any()) } returns listOf(sessionA)
        coEvery { mockProvider.generate(any()) } returns Result.success("ok")

        // Capture the prompt by intercepting the generate call
        val prompts = mutableListOf<String>()
        coEvery { mockProvider.generate(capture(prompts)) } returns Result.success("ok")

        advisor.generateFeedback(sessionA, mockProvider, "肌肥大")

        val prompt = prompts.first()
        assertTrue("Prompt should mention 杠铃平板卧推", prompt.contains("杠铃平板卧推"))
        assertTrue("Prompt should mention 杠铃上斜卧推", prompt.contains("杠铃上斜卧推"))
        assertTrue("Prompt should mention 哑铃上斜卧推", prompt.contains("哑铃上斜卧推"))
        assertTrue("Prompt should mention 蝴蝶机飞鸟", prompt.contains("蝴蝶机飞鸟"))
    }

    @Test
    fun `prompt should include analysis target marker`() = runTest {
        coEvery { repo.getLocalRecentSessions(any()) } returns listOf(sessionA)
        coEvery { mockProvider.generate(any()) } returns Result.success("ok")

        val prompts = mutableListOf<String>()
        coEvery { mockProvider.generate(capture(prompts)) } returns Result.success("ok")

        advisor.generateFeedback(sessionA, mockProvider, "肌肥大")

        val prompt = prompts.first()
        assertTrue("Prompt should have analysis target header", prompt.contains("分析目标"))
        assertTrue("Prompt should have history reference header", prompt.contains("历史参考"))
        assertTrue("Prompt should clarify history is not analysis target", prompt.contains("不是分析对象"))
        assertTrue("Prompt should contain 只分析这一条", prompt.contains("只分析这一条"))
    }

    @Test
    fun `prompt should include user goal`() = runTest {
        coEvery { repo.getLocalRecentSessions(any()) } returns listOf(sessionA)
        coEvery { mockProvider.generate(any()) } returns Result.success("ok")

        val prompts = mutableListOf<String>()
        coEvery { mockProvider.generate(capture(prompts)) } returns Result.success("ok")

        advisor.generateFeedback(sessionA, mockProvider, "增力")

        val prompt = prompts.first()
        assertTrue("Prompt should mention 增力 goal", prompt.contains("增力"))
    }

    @Test
    fun `prompt should include volume comparison`() = runTest {
        coEvery { repo.getLocalRecentSessions(any()) } returns listOf(sessionB, sessionA)
        coEvery { mockProvider.generate(any()) } returns Result.success("ok")

        val prompts = mutableListOf<String>()
        coEvery { mockProvider.generate(capture(prompts)) } returns Result.success("ok")

        advisor.generateFeedback(sessionB, mockProvider, "肌肥大")

        val prompt = prompts.first()
        // Session B has 2420kg, session A has 6560kg → should show decrease
        assertTrue("Prompt should show volume comparison", prompt.contains("容量"))
    }

    @Test
    fun `prompt should forbid hallucinated exercises`() = runTest {
        coEvery { repo.getLocalRecentSessions(any()) } returns listOf(sessionB)
        coEvery { mockProvider.generate(any()) } returns Result.success("ok")

        val prompts = mutableListOf<String>()
        coEvery { mockProvider.generate(capture(prompts)) } returns Result.success("ok")

        advisor.generateFeedback(sessionB, mockProvider, "肌肥大")

        val prompt = prompts.first()
        assertTrue("Prompt should forbid made-up exercises", prompt.contains("未包含的动作"))
        assertTrue("Prompt should forbid fabricated data", prompt.contains("编造"))
    }
}
