package ir.abacus.kids.domain.adaptive

import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.model.AdaptiveReasonCode
import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.NextActionType
import ir.abacus.kids.domain.model.SkillId
import ir.abacus.kids.domain.model.SkillMasteryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AdaptiveEngineTest {

    private val engine = AdaptiveEngine()
    private val now = 1700000000000L

    private fun baseMastery(skillId: String = "L3") = SkillMasteryState(
        profileId = "child1",
        skillId = skillId,
        status = MasteryStatus.LEARNING,
        independentSuccessCount = 0,
        totalAttemptCount = 0,
        distinctSessionsCount = 1,
        reviewStageIndex = 0,
        lastEvidenceAtEpochMs = null,
        nextReviewDueAtEpochMs = null,
    )

    private fun masterPrereqs(): Map<String, SkillMasteryState> = mapOf(
        "L2" to baseMastery("L2").copy(status = MasteryStatus.LIKELY_MASTERED),
    )

    @Test
    fun `single fast correct answer never triggers promotion`() {
        val fastCorrectAttempt = AttemptRecord(
            id = "att1",
            profileId = "child1",
            skillId = "L3",
            itemId = "item1",
            sessionId = "s1",
            promptType = "TYPE_A",
            expectedNumber = 6,
            submittedNumber = 6,
            isCorrect = true,
            errorType = ErrorType.NONE,
            hintsUsedCount = 0,
            responseTimeMs = 450L, // پاسخ بسیار سریع
            isDelayedReview = false,
            occurredAtEpochMs = now,
        )

        val decision = engine.evaluateNextStep(
            currentSkill = SkillId.L3_FIVE_COMPLEMENTS,
            currentMastery = baseMastery(),
            recentAttemptsForSkill = listOf(fastCorrectAttempt),
            prerequisiteMasteries = masterPrereqs(),
            allSkillsDueForReview = emptyList(),
            nowEpochMs = now,
        )

        assertNotEquals(NextActionType.ADVANCE_NEXT_SKILL, decision.actionType)
        assertEquals(AdaptiveReasonCode.INSUFFICIENT_DATA_HOLD, decision.reasonCode)
        assertEquals(MasteryStatus.LEARNING, decision.updatedMastery.status)
    }

    @Test
    fun `repeated place value errors trigger targeted re-teaching`() {
        val attempts = listOf(
            AttemptRecord("1", "child1", "L3", "i1", "s1", "A", 24, 42, isCorrect = false, errorType = ErrorType.E_PLACE, hintsUsedCount = 0, responseTimeMs = 3000, isDelayedReview = false, occurredAtEpochMs = now - 3000),
            AttemptRecord("2", "child1", "L3", "i2", "s1", "A", 15, 51, isCorrect = false, errorType = ErrorType.E_PLACE, hintsUsedCount = 0, responseTimeMs = 3000, isDelayedReview = false, occurredAtEpochMs = now - 2000),
            AttemptRecord("3", "child1", "L3", "i3", "s1", "B", 6, 6, isCorrect = true, errorType = ErrorType.NONE, hintsUsedCount = 0, responseTimeMs = 3000, isDelayedReview = false, occurredAtEpochMs = now - 1000),
        )

        val decision = engine.evaluateNextStep(
            currentSkill = SkillId.L3_FIVE_COMPLEMENTS,
            currentMastery = baseMastery(),
            recentAttemptsForSkill = attempts,
            prerequisiteMasteries = masterPrereqs(),
            allSkillsDueForReview = emptyList(),
            nowEpochMs = now,
        )

        assertEquals(NextActionType.RETEACH_SUBSKILL, decision.actionType)
        assertEquals(AdaptiveReasonCode.REPEATED_PLACE_VALUE_ERROR, decision.reasonCode)
    }

    @Test
    fun `weak delayed review schedules remedial practice without erasing prior mastery history`() {
        val previouslyMastered = baseMastery().copy(
            status = MasteryStatus.LIKELY_MASTERED,
            independentSuccessCount = 6,
            totalAttemptCount = 7,
            reviewStageIndex = 2,
        )

        val delayedFailures = listOf(
            AttemptRecord("1", "child1", "L3", "i1", "s1", "A", 6, 6, isCorrect = true, errorType = ErrorType.NONE, hintsUsedCount = 0, responseTimeMs = 2000, isDelayedReview = false, occurredAtEpochMs = now - 100000),
            AttemptRecord("2", "child1", "L3", "i2", "s2", "A", 7, 2, isCorrect = false, errorType = ErrorType.E_TRANS, hintsUsedCount = 0, responseTimeMs = 4000, isDelayedReview = true, occurredAtEpochMs = now - 2000),
            AttemptRecord("3", "child1", "L3", "i3", "s2", "B", 6, 1, isCorrect = false, errorType = ErrorType.E_TRANS, hintsUsedCount = 0, responseTimeMs = 4000, isDelayedReview = true, occurredAtEpochMs = now - 1000),
        )

        val decision = engine.evaluateNextStep(
            currentSkill = SkillId.L3_FIVE_COMPLEMENTS,
            currentMastery = previouslyMastered,
            recentAttemptsForSkill = delayedFailures,
            prerequisiteMasteries = masterPrereqs(),
            allSkillsDueForReview = emptyList(),
            nowEpochMs = now,
        )

        assertEquals(AdaptiveReasonCode.DELAYED_REVIEW_WEAK, decision.reasonCode)
        // سابقه موفقیت قبلی (6 پاسخ مستقل) نباید پاک شود
        assertEquals(6, decision.updatedMastery.independentSuccessCount)
    }

    @Test
    fun `errorClassifier detects operation reversal and digit transposition`() {
        val stateFor42 = AbacusState.fromNumber(42L, 5)
        val placeErr = ErrorClassifier.classifyAttempt(
            expectedNumber = 24L,
            submittedState = stateFor42,
            operationSymbol = "BUILD",
        )
        assertEquals(ErrorType.E_PLACE, placeErr)

        val stateFor2 = AbacusState.fromNumber(2L, 5)
        val opErr = ErrorClassifier.classifyAttempt(
            expectedNumber = 8L,
            submittedState = stateFor2,
            startNumber = 5L,
            operand = 3L,
            operationSymbol = "+",
        )
        assertEquals(ErrorType.E_OP, opErr)
    }

    @Test
    fun `missing prerequisite mastery routes back to prerequisite check`() {
        val decision = engine.evaluateNextStep(
            currentSkill = SkillId.L4_STEP_ADDITION,
            currentMastery = baseMastery("L4"),
            recentAttemptsForSkill = emptyList(),
            prerequisiteMasteries = mapOf(
                "L2" to baseMastery("L2").copy(status = MasteryStatus.LIKELY_MASTERED),
                // L3 وجود ندارد => نامطمئن
            ),
            allSkillsDueForReview = emptyList(),
            nowEpochMs = now,
        )

        assertEquals("L3", decision.targetSkillId)
        assertEquals(NextActionType.CHECK_PREREQUISITE, decision.actionType)
        assertEquals(AdaptiveReasonCode.PREREQUISITE_UNCERTAIN, decision.reasonCode)
    }

    @Test
    fun `stable independent evidence across two sessions promotes with review schedule`() {
        // ۵ تلاش مستقل و درست در ۲ نشست متفاوت با ۲ صورت‌بندی متفاوت
        val attempts = listOf(
            attempt("1", sessionId = "s1", promptType = "A", correct = true, at = now - 5000),
            attempt("2", sessionId = "s1", promptType = "A", correct = true, at = now - 4000),
            attempt("3", sessionId = "s1", promptType = "A", correct = true, at = now - 3000),
            attempt("4", sessionId = "s2", promptType = "B", correct = true, at = now - 2000),
            attempt("5", sessionId = "s2", promptType = "B", correct = true, at = now - 1000),
        )

        val decision = engine.evaluateNextStep(
            currentSkill = SkillId.L3_FIVE_COMPLEMENTS,
            currentMastery = baseMastery(),
            recentAttemptsForSkill = attempts,
            prerequisiteMasteries = masterPrereqs(),
            allSkillsDueForReview = emptyList(),
            nowEpochMs = now,
        )

        assertEquals(NextActionType.ADVANCE_NEXT_SKILL, decision.actionType)
        assertEquals(AdaptiveReasonCode.STABLE_MASTERY_ADVANCE, decision.reasonCode)
        assertEquals(MasteryStatus.LIKELY_MASTERED, decision.updatedMastery.status)
        assertEquals("L4", decision.targetSkillId)
        assertEquals(now + 1L * 24 * 60 * 60 * 1000, decision.updatedMastery.nextReviewDueAtEpochMs)
    }

    @Test
    fun `due review skill takes priority after mastery`() {
        val attempts = (1..5).map { i ->
            attempt("$i", sessionId = if (i <= 3) "s1" else "s2", promptType = if (i % 2 == 0) "A" else "B", correct = true, at = now - (6 - i) * 1000)
        }
        val dueOtherSkill = baseMastery("L2").copy(
            status = MasteryStatus.LIKELY_MASTERED,
            nextReviewDueAtEpochMs = now - 1L,
        )

        val decision = engine.evaluateNextStep(
            currentSkill = SkillId.L3_FIVE_COMPLEMENTS,
            currentMastery = baseMastery(),
            recentAttemptsForSkill = attempts,
            prerequisiteMasteries = masterPrereqs(),
            allSkillsDueForReview = listOf(dueOtherSkill),
            nowEpochMs = now,
        )

        assertEquals(NextActionType.SPACED_REVIEW, decision.actionType)
        assertEquals("L2", decision.targetSkillId)
        assertEquals(AdaptiveReasonCode.REVIEW_DUE, decision.reasonCode)
    }

    @Test
    fun `heavy hint usage blocks promotion and requests independent practice`() {
        val attempts = listOf(
            attempt("1", sessionId = "s1", promptType = "A", correct = true, hints = 2, at = now - 3000),
            attempt("2", sessionId = "s1", promptType = "A", correct = true, hints = 2, at = now - 2000),
            attempt("3", sessionId = "s1", promptType = "B", correct = true, hints = 1, at = now - 1000),
        )

        val decision = engine.evaluateNextStep(
            currentSkill = SkillId.L3_FIVE_COMPLEMENTS,
            currentMastery = baseMastery(),
            recentAttemptsForSkill = attempts,
            prerequisiteMasteries = masterPrereqs(),
            allSkillsDueForReview = emptyList(),
            nowEpochMs = now,
        )

        assertEquals(NextActionType.INDEPENDENT_PRACTICE, decision.actionType)
        assertEquals(AdaptiveReasonCode.NEEDS_INDEPENDENT_EVIDENCE, decision.reasonCode)
    }

    private fun attempt(
        id: String,
        sessionId: String,
        promptType: String,
        correct: Boolean,
        hints: Int = 0,
        at: Long,
    ): AttemptRecord = AttemptRecord(
        id = id,
        profileId = "child1",
        skillId = "L3",
        itemId = "item$id",
        sessionId = sessionId,
        promptType = promptType,
        expectedNumber = 6,
        submittedNumber = if (correct) 6 else 2,
        isCorrect = correct,
        errorType = if (correct) ErrorType.NONE else ErrorType.E_CARELESS,
        hintsUsedCount = hints,
        responseTimeMs = 3000,
        isDelayedReview = false,
        occurredAtEpochMs = at,
    )

    @Test
    fun `alternating correct and incorrect answers hold at learning without promotion (contradictory evidence)`() {
        // بند ۴ فاز ۵: شواهد متضاد — یک در میان درست/غلط نباید ارتقا بدهد
        val attempts = listOf(
            AttemptRecord("1", "child1", "L3", "i1", "s1", "A", 6, 6, isCorrect = true, errorType = ErrorType.NONE, hintsUsedCount = 0, responseTimeMs = 2500, isDelayedReview = false, occurredAtEpochMs = now - 5000),
            AttemptRecord("2", "child1", "L3", "i2", "s1", "A", 7, 3, isCorrect = false, errorType = ErrorType.E_OP, hintsUsedCount = 0, responseTimeMs = 3000, isDelayedReview = false, occurredAtEpochMs = now - 4000),
            AttemptRecord("3", "child1", "L3", "i3", "s2", "B", 6, 6, isCorrect = true, errorType = ErrorType.NONE, hintsUsedCount = 0, responseTimeMs = 2500, isDelayedReview = false, occurredAtEpochMs = now - 3000),
            AttemptRecord("4", "child1", "L3", "i4", "s2", "B", 5, 8, isCorrect = false, errorType = ErrorType.E_OP, hintsUsedCount = 0, responseTimeMs = 3000, isDelayedReview = false, occurredAtEpochMs = now - 2000),
            AttemptRecord("5", "child1", "L3", "i5", "s3", "A", 6, 6, isCorrect = true, errorType = ErrorType.NONE, hintsUsedCount = 0, responseTimeMs = 2500, isDelayedReview = false, occurredAtEpochMs = now - 1000),
        )

        val decision = engine.evaluateNextStep(
            currentSkill = SkillId.L3_FIVE_COMPLEMENTS,
            currentMastery = baseMastery(),
            recentAttemptsForSkill = attempts,
            prerequisiteMasteries = masterPrereqs(),
            allSkillsDueForReview = emptyList(),
            nowEpochMs = now,
        )

        assertNotEquals(NextActionType.ADVANCE_NEXT_SKILL, decision.actionType)
        assertEquals(MasteryStatus.LEARNING, decision.updatedMastery.status)
        // سابقه پاک نمی‌شود: شمارنده تلاش‌ها جمع زده شده است
        assertEquals(5, decision.updatedMastery.totalAttemptCount)
    }
}
