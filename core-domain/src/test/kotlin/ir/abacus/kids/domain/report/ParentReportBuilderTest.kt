package ir.abacus.kids.domain.report

import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillMasteryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentReportBuilderTest {

    private val now = 1700000000000L

    private fun attempt(id: String, correct: Boolean, error: ErrorType, hints: Int = 0, at: Long): AttemptRecord =
        AttemptRecord(
            id = id,
            profileId = "child1",
            skillId = "L3",
            itemId = "item$id",
            sessionId = "s1",
            promptType = "A",
            expectedNumber = 6,
            submittedNumber = if (correct) 6 else 2,
            isCorrect = correct,
            errorType = error,
            hintsUsedCount = hints,
            responseTimeMs = 2000,
            isDelayedReview = false,
            occurredAtEpochMs = at,
        )

    @Test
    fun `report honestly declares insufficient data below five attempts`() {
        val report = ParentReportBuilder.buildReport(
            childNickname = "کودک",
            attempts = listOf(attempt("1", true, ErrorType.NONE, at = now - 1000)),
            masteries = emptyList(),
            nowEpochMs = now,
        )
        assertFalse(report.hasSufficientData)
        assertNotNull(report.insufficientDataNoteFa)
        assertEquals(0, report.overallAccuracyPercent)
        assertEquals(1, report.activePracticeDaysLast7Days)
    }

    @Test
    fun `report computes accuracy and independence percentages`() {
        val attempts = listOf(
            attempt("1", true, ErrorType.NONE, at = now - 5000),
            attempt("2", true, ErrorType.NONE, at = now - 4000),
            attempt("3", false, ErrorType.E_PLACE, at = now - 3000),
            attempt("4", true, ErrorType.E_HELP, hints = 2, at = now - 2000),
            attempt("5", true, ErrorType.NONE, at = now - 1000),
        )
        val report = ParentReportBuilder.buildReport("کودک", attempts, emptyList(), now)
        assertTrue(report.hasSufficientData)
        assertNull(report.insufficientDataNoteFa)
        assertEquals(80, report.overallAccuracyPercent) // 4 از 5
        assertEquals(60, report.independentSolveRatePercent) // 3 پاسخ مستقل از 5
    }

    @Test
    fun `report highlights recurring error after three repeats`() {
        val attempts = listOf(
            attempt("1", false, ErrorType.E_PLACE, at = now - 5000),
            attempt("2", false, ErrorType.E_PLACE, at = now - 4000),
            attempt("3", false, ErrorType.E_PLACE, at = now - 3000),
            attempt("4", true, ErrorType.NONE, at = now - 2000),
            attempt("5", true, ErrorType.NONE, at = now - 1000),
        )
        val report = ParentReportBuilder.buildReport("کودک", attempts, emptyList(), now)
        assertNotNull(report.topRecurringErrorExplanationFa)
        assertTrue(report.topRecurringErrorExplanationFa!!.contains("ارزش مکانی"))
        assertTrue(report.recommendedNextStepFa.contains("ارزش مکانی"))
    }

    @Test
    fun `report lists mastered in-progress and due skills`() {
        val attempts = (1..5).map { attempt("$it", true, ErrorType.NONE, at = now - (6 - it) * 1000L) }
        val masteries = listOf(
            SkillMasteryState("child1", "L3", MasteryStatus.LIKELY_MASTERED, 5, 5, 2, 1, now, now + 86_400_000),
            SkillMasteryState("child1", "L2", MasteryStatus.LEARNING, 2, 6, 1, 0, now, null),
            SkillMasteryState("child1", "L1", MasteryStatus.REVIEW_DUE, 4, 8, 2, 0, now, now - 1),
        )
        val report = ParentReportBuilder.buildReport("کودک", attempts, masteries, now)
        assertEquals(listOf("دوستان کوچک (مکمل‌های عدد ۵)"), report.skillsLikelyMastered)
        assertEquals(listOf("ساخت و خواندن عدد دو و سه‌رقمی"), report.skillsInProgress)
        assertEquals(listOf("شمارش و تطبیق مقدار با نمایش مهره‌ها"), report.skillsDueForReview)
        assertTrue(report.recommendedNextStepFa.contains("مرور"))
    }

    @Test
    fun `active days only counts distinct days in last seven days`() {
        val dayMs = 24L * 60 * 60 * 1000
        val attempts = listOf(
            attempt("1", true, ErrorType.NONE, at = now),
            attempt("2", true, ErrorType.NONE, at = now - 1000), // همان روز
            attempt("3", true, ErrorType.NONE, at = now - dayMs), // روز قبل
            attempt("4", true, ErrorType.NONE, at = now - 10 * dayMs), // خارج از پنجره ۷ روز
        )
        val report = ParentReportBuilder.buildReport("کودک", attempts, emptyList(), now)
        assertEquals(2, report.activePracticeDaysLast7Days)
    }
}
