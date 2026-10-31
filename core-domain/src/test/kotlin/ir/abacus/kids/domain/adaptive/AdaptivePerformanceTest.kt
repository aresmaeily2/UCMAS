package ir.abacus.kids.domain.adaptive

import ir.abacus.kids.domain.model.AdaptiveReasonCode
import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.NextActionType
import ir.abacus.kids.domain.model.SkillId
import ir.abacus.kids.domain.model.SkillMasteryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های لایه ارزیابی عملکرد v2 (P0-R2 بخش E):
 * دقت/سرعت/تلاش/خطاهای پرتکرار/پایداری/فراموشی — و گیت نرم روانی سرعت.
 */
class AdaptivePerformanceTest {

    private val now: Long = 1_800_000_000_000L

    private fun attempt(
        correct: Boolean,
        responseMs: Long,
        hints: Int = 0,
        promptType: String = "BUILD_DIRECT",
        sessionId: String = "s1",
        error: ErrorType = if (correct) ErrorType.NONE else ErrorType.E_CARELESS,
        at: Long = now,
        skill: String = "L3",
    ) = AttemptRecord(
        id = "a-${correct}-${responseMs}-${hints}-${promptType}-${sessionId}-${at}-${skill}",
        profileId = "p1",
        skillId = skill,
        itemId = "q1",
        sessionId = sessionId,
        promptType = promptType,
        expectedNumber = 7,
        submittedNumber = if (correct) 7 else 5,
        isCorrect = correct,
        errorType = error,
        hintsUsedCount = hints,
        responseTimeMs = responseMs,
        isDelayedReview = false,
        occurredAtEpochMs = at,
    )

    private fun mastery(skill: String = "L3") = SkillMasteryState(
        profileId = "p1", skillId = skill, status = MasteryStatus.LEARNING,
        independentSuccessCount = 0, totalAttemptCount = 0, distinctSessionsCount = 1,
        reviewStageIndex = 0, lastEvidenceAtEpochMs = null, nextReviewDueAtEpochMs = null,
    )

    // ── میانه و صدک ──

    @Test
    fun `median and p75 are computed correctly`() {
        assertEquals(5L, PerformanceProfiler.median(listOf(5L)))
        assertEquals(7L, PerformanceProfiler.median(listOf(5L, 9L)))
        assertEquals(5L, PerformanceProfiler.median(listOf(9L, 1L, 5L)))
        assertEquals(9L, PerformanceProfiler.percentile75(listOf(9L, 1L, 5L, 13L)))
    }

    // ── پروفایل عملکرد: شش سنجه ──

    @Test
    fun `performance profile reflects accuracy speed attempts and errors`() {
        val attempts = listOf(
            attempt(correct = true, responseMs = 4_000),
            attempt(correct = false, responseMs = 9_000, error = ErrorType.E_TRANS),
            attempt(correct = true, responseMs = 6_000),
            attempt(correct = false, responseMs = 8_000, error = ErrorType.E_TRANS),
        )
        val profile = PerformanceProfiler.build("L3", attempts, now, mastery())
        assertEquals(4, profile.totalAttempts)
        assertEquals(2, profile.correctAttempts)
        assertEquals(50, profile.accuracyPercent)
        assertEquals(7_000L, profile.medianResponseMs)
        assertEquals(1, profile.distinctSessions)
        assertEquals("پرتکرارترین خطا باید E_TRANS باشد", ErrorType.E_TRANS, profile.topErrors.first().first)
        assertEquals(2, profile.topErrors.first().second)
    }

    @Test
    fun `error fix trend positive when later half improves`() {
        val early = (1..4).map { attempt(correct = false, responseMs = 5_000, error = ErrorType.E_TRANS, at = now - it * 1000L) }
        val late = (1..4).map { attempt(correct = true, responseMs = 4_000, at = now + it * 1000L) }
        val profile = PerformanceProfiler.build("L3", early + late, now + 10_000L, mastery())
        assertTrue("روند بهبود باید مثبت باشد: ${profile.errorFixTrendPercent}", profile.errorFixTrendPercent > 0)
    }

    // ── فراموشی ──

    @Test
    fun `forgetting risk escalates with overdue review`() {
        val m = mastery().copy(
            status = MasteryStatus.LIKELY_MASTERED,
            nextReviewDueAtEpochMs = now - 8L * 24 * 60 * 60 * 1000,
        )
        assertEquals(ForgettingRisk.HIGH, PerformanceProfiler.computeForgettingRisk(m, now - 1000L, now))
        val m2 = m.copy(nextReviewDueAtEpochMs = now - 3L * 24 * 60 * 60 * 1000)
        assertEquals(ForgettingRisk.MEDIUM, PerformanceProfiler.computeForgettingRisk(m2, now - 1000L, now))
        val m3 = m.copy(nextReviewDueAtEpochMs = now - 1L * 24 * 60 * 60 * 1000)
        assertEquals(ForgettingRisk.LOW, PerformanceProfiler.computeForgettingRisk(m3, now - 1000L, now))
        assertEquals(ForgettingRisk.NONE, PerformanceProfiler.computeForgettingRisk(null, null, now))
    }

    @Test
    fun `long idle on learning skill counts as medium forgetting`() {
        val m = mastery()
        val last = now - 5L * 24 * 60 * 60 * 1000
        assertEquals(ForgettingRisk.MEDIUM, PerformanceProfiler.computeForgettingRisk(m, last, now))
    }

    // ── پایداری ──

    @Test
    fun `stability stable only when all sessions are reasonably accurate`() {
        val good = (1..3).map { attempt(correct = true, responseMs = 5_000, sessionId = "s$it", at = now + it) }
        val profile = PerformanceProfiler.build("L3", good, now, mastery())
        assertEquals(StabilityLevel.STABLE, profile.learningStability)

        val mixed = good + listOf(attempt(correct = false, responseMs = 5_000, sessionId = "s4", at = now + 4))
        assertEquals(StabilityLevel.BUILDING, PerformanceProfiler.build("L3", mixed, now, mastery()).learningStability)
    }

    // ── ارزیابی شفاف معیار تسلط ──

    @Test
    fun `mastery evaluation passes only with full evidence including fluency`() {
        val fluent = (1..6).map {
            attempt(
                correct = true, responseMs = 6_000, promptType = if (it % 2 == 0) "ADD_COMP5_PLUS4" else "ADD_COMP5_PLUS3",
                sessionId = if (it <= 3) "s1" else "s2",
            )
        }
        val eval = PerformanceProfiler.evaluateMastery("L3", fluent, fluent)
        assertTrue(eval.allPassed)
        assertTrue(eval.checks.all { it.passed })
    }

    @Test
    fun `mastery evaluation fails when slow even if accurate`() {
        val slow = (1..6).map {
            attempt(
                correct = true, responseMs = 120_000, promptType = if (it % 2 == 0) "A" else "B",
                sessionId = if (it <= 3) "s1" else "s2",
            )
        }
        val eval = PerformanceProfiler.evaluateMastery("L3", slow, slow)
        assertFalse(eval.allPassed)
        val fluencyCheck = eval.checks.last()
        assertFalse("چک روانی باید رد شود", fluencyCheck.passed)
    }

    // ── گیت نرم روانی در موتور تطبیقی ──

    @Test
    fun `engine holds mastery when median response is slow - speed never demotes`() {
        val engine = AdaptiveEngine()
        val accurateButSlow = (1..6).map {
            attempt(
                correct = true, responseMs = 200_000,
                promptType = if (it % 2 == 0) "ADD_COMP5_PLUS4" else "ADD_COMP5_PLUS3",
                sessionId = if (it <= 3) "s1" else "s2",
                skill = "L3",
            )
        }
        val decision = engine.evaluateNextStep(
            currentSkill = SkillId.L3_FIVE_COMPLEMENTS,
            currentMastery = mastery(),
            recentAttemptsForSkill = accurateButSlow,
            prerequisiteMasteries = mapOf("L2" to mastery("L2").copy(status = MasteryStatus.LIKELY_MASTERED)),
            allSkillsDueForReview = emptyList(),
            nowEpochMs = now,
        )
        assertEquals(NextActionType.INDEPENDENT_PRACTICE, decision.actionType)
        assertEquals(AdaptiveReasonCode.FLUENCY_BUILDING_HOLD, decision.reasonCode)
        assertEquals(MasteryStatus.LEARNING, decision.updatedMastery.status)
    }

    @Test
    fun `engine grants mastery when fluent and accurate`() {
        val engine = AdaptiveEngine()
        val fluent = (1..6).map {
            attempt(
                correct = true, responseMs = 6_000,
                promptType = if (it % 2 == 0) "ADD_COMP5_PLUS4" else "ADD_COMP5_PLUS3",
                sessionId = if (it <= 3) "s1" else "s2",
                skill = "L3",
            )
        }
        val decision = engine.evaluateNextStep(
            currentSkill = SkillId.L3_FIVE_COMPLEMENTS,
            currentMastery = mastery(),
            recentAttemptsForSkill = fluent,
            prerequisiteMasteries = mapOf("L2" to mastery("L2").copy(status = MasteryStatus.LIKELY_MASTERED)),
            allSkillsDueForReview = emptyList(),
            nowEpochMs = now,
        )
        assertEquals(AdaptiveReasonCode.STABLE_MASTERY_ADVANCE, decision.reasonCode)
        assertEquals(MasteryStatus.LIKELY_MASTERED, decision.updatedMastery.status)
    }

    // ── درهم‌تنیدگی مرور ──

    @Test
    fun `interleaver picks most overdue due skill only at period position`() {
        val dueOld = mastery("L1").copy(
            status = MasteryStatus.LIKELY_MASTERED,
            nextReviewDueAtEpochMs = now - 5_000L,
        )
        val dueNewer = mastery("L2").copy(
            status = MasteryStatus.LIKELY_MASTERED,
            nextReviewDueAtEpochMs = now - 1_000L,
        )
        // اندیس غیر نقطه‌ای ⇒ هیچ
        assertEquals(null, ReviewInterleaver.pickReviewSkill(0, listOf(dueOld, dueNewer), now))
        assertEquals(null, ReviewInterleaver.pickReviewSkill(3, listOf(dueOld, dueNewer), now))
        // اندیس نقطه‌ای (4) ⇒ قدیمی‌ترین موعد
        assertEquals("L1", ReviewInterleaver.pickReviewSkill(4, listOf(dueNewer, dueOld), now)?.skillId)
        assertEquals("L1", ReviewInterleaver.pickReviewSkill(9, listOf(dueNewer, dueOld), now)?.skillId)
    }

    @Test
    fun `interleaver ignores skills not yet due`() {
        val notDue = mastery("L1").copy(status = MasteryStatus.LIKELY_MASTERED, nextReviewDueAtEpochMs = now + 1000L)
        assertEquals(null, ReviewInterleaver.pickReviewSkill(4, listOf(notDue), now))
    }
}
