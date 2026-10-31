package ir.abacus.kids.domain.practice

import ir.abacus.kids.domain.exercises.ExerciseFormat
import ir.abacus.kids.domain.model.ErrorType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های موتور تمرین فیزیکی (P0-R2 بخش B): چهار شیوه تمرین، بررسی پاسخ عددی
 * با طبقه‌بندی خطای آموزشی، و درهم‌تنیدگی مرور.
 */
class PhysicalPracticeEngineTest {

    // ── سازگاری شیوه تمرین با فرمت‌ها ──

    @Test
    fun `each practice mode has compatible formats`() {
        assertTrue(ExerciseFormat.CHAIN_OP in PhysicalPracticeEngine.formatsForMode(PracticeMode.CHAINED))
        assertTrue(ExerciseFormat.SPEED in PhysicalPracticeEngine.formatsForMode(PracticeMode.TIMED))
        assertTrue(ExerciseFormat.LISTENING in PhysicalPracticeEngine.formatsForMode(PracticeMode.GUIDED))
        // تمرین آزاد تنوع بیشتری از هدایت‌شده دارد
        assertTrue(PhysicalPracticeEngine.formatsForMode(PracticeMode.FREE).size > PhysicalPracticeEngine.formatsForMode(PracticeMode.GUIDED).size)
    }

    @Test
    fun `chained mode falls back gracefully for skills without chain items`() {
        val q = PhysicalPracticeEngine.nextQuestion(
            config = PracticeSessionConfig(PracticeMode.CHAINED, skillId = "L0", plannedQuestions = 5),
            questionIndexInSession = 0,
            reviewSkillId = null,
        )
        // L0 بانک زنجیره ندارد؛ باید سؤال معتبر (fallback از کل بانک L0) برگردد
        assertEquals("L0", q.skillId)
        assertTrue(q.expectedNumber >= 0)
    }

    @Test
    fun `chained mode picks chain items for skill with chain content`() {
        repeat(10) { i ->
            val q = PhysicalPracticeEngine.nextQuestion(
                config = PracticeSessionConfig(PracticeMode.CHAINED, skillId = "L4", plannedQuestions = 5),
                questionIndexInSession = i,
                reviewSkillId = null,
            )
            assertEquals("زنجیره L4 باید CHAIN_OP بدهد", ExerciseFormat.CHAIN_OP, q.format)
            assertTrue(q.chainSteps.isNotEmpty())
        }
    }

    // ── بررسی پاسخ عددی ──

    @Test
    fun `typed correct answer is accepted`() {
        val q = PracticeQuestion(
            id = "t1", skillId = "L3", format = ExerciseFormat.BEAD_MOVE,
            promptFa = "۴ + ۳", instructionFa = "", startNumber = 4, operand = 3,
            operationSymbol = "+", requiresComplement = true, chainSteps = emptyList(),
            expectedNumber = 7, difficulty = 1, visualizeDisplayMs = 0, voiceFa = null,
            explanationFa = "۴ + ۳ = ۷", sourceLabel = "بانک تمرین",
        )
        val result = PhysicalPracticeEngine.checkTypedAnswer(q, 7)
        assertTrue(result.isCorrect)
        assertEquals(ErrorType.NONE, result.errorType)
        assertTrue(result.explanationFa.isNotBlank())
    }

    @Test
    fun `typed wrong answer gets pedagogical error classification`() {
        val q = PracticeQuestion(
            id = "t2", skillId = "L3", format = ExerciseFormat.BEAD_MOVE,
            promptFa = "۴ + ۳", instructionFa = "", startNumber = 4, operand = 3,
            operationSymbol = "+", requiresComplement = true, chainSteps = emptyList(),
            expectedNumber = 7, difficulty = 1, visualizeDisplayMs = 0, voiceFa = null,
            explanationFa = "۴ + ۳ = ۷", sourceLabel = "بانک تمرین",
        )
        // خطای رایج مکمل: فراموش‌کردن کم‌کردن مکمل ⇒ ۴+۵ = ۹
        val result = PhysicalPracticeEngine.checkTypedAnswer(q, 9)
        assertFalse(result.isCorrect)
        assertTrue(
            "خطای انتقال/مکمل یا بی‌احتیاطی انتظار می‌رود: ${result.errorType}",
            result.errorType in listOf(ErrorType.E_TRANS, ErrorType.E_CARELESS),
        )
        assertTrue(result.feedbackDetailFa.isNotBlank())
    }

    @Test
    fun `place value error is classified as E_PLACE`() {
        val q = PracticeQuestion(
            id = "t3", skillId = "L2", format = ExerciseFormat.DIRECT_OP,
            promptFa = "۲۳ + ۵", instructionFa = "", startNumber = 23, operand = 5,
            operationSymbol = "+", requiresComplement = false, chainSteps = emptyList(),
            expectedNumber = 28, difficulty = 1, visualizeDisplayMs = 0, voiceFa = null,
            explanationFa = "۲۳ + ۵ = ۲۸", sourceLabel = "بانک تمرین",
        )
        // شیفت ده‌برابی: ۲۸۰ به‌جای ۲۸
        val result = PhysicalPracticeEngine.checkTypedAnswer(q, 280)
        assertFalse(result.isCorrect)
        assertEquals(ErrorType.E_PLACE, result.errorType)
    }

    // ── درهم‌تنیدگی مرور در جلسه تمرین فیزیکی ──

    @Test
    fun `review interleave question comes from review skill at period position`() {
        var reviewCount = 0
        for (i in 0 until 10) {
            val q = PhysicalPracticeEngine.nextQuestion(
                config = PracticeSessionConfig(PracticeMode.FREE, skillId = "L4", plannedQuestions = 10),
                questionIndexInSession = i,
                reviewSkillId = if (i % 5 == 4) "L3" else null,
            )
            if (i % 5 == 4) {
                assertEquals("سؤال مرور باید از مهارت مرور بیاید", "L3", q.skillId)
                assertTrue(q.isReviewInterleave)
                reviewCount++
            } else {
                assertEquals("L4", q.skillId)
                assertFalse(q.isReviewInterleave)
            }
        }
        assertEquals(2, reviewCount)
    }

    // ── زمان‌دار ──

    @Test
    fun `timed finish evaluated against budget`() {
        assertFalse(PhysicalPracticeEngine.evaluateTimedFinished(50_000, 120_000))
        assertTrue(PhysicalPracticeEngine.evaluateTimedFinished(130_000, 120_000))
    }

    @Test
    fun `suggested lengths and budgets are within mission bounds`() {
        for (mode in PracticeMode.entries) {
            for (len in PhysicalPracticeEngine.suggestedLengths(mode)) {
                assertTrue("طول جلسه نامعقول: $len", len in 3..20)
            }
        }
        assertTrue(PhysicalPracticeEngine.suggestedBudgetsMs().all { it in 60_000..600_000 })
    }
}
