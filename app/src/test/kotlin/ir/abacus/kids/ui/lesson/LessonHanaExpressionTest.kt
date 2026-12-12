package ir.abacus.kids.ui.lesson

import ir.abacus.kids.domain.curriculum.Exercise
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.ui.design.HanaExpression
import org.junit.Assert.assertEquals
import org.junit.Test

/** WS4 (G22): نگاشت وضعیت درس به حالت چهرهٔ هانا (Character Bible). */
class LessonHanaExpressionTest {

    private val exercise = Exercise(
        itemId = "t1",
        guided = true,
        promptType = "BUILD",
        promptFa = "عدد ۳ را بساز",
        startNumber = 0,
        operand = 3,
        operationSymbol = "BUILD",
        expectedNumber = 3,
    )

    private fun exercising(index: Int) = LessonPhase.Exercising(exercise, index, 5, true)

    @Test
    fun lessonIntroShowsCuriousHana() {
        assertEquals(HanaExpression.CURIOUS, lessonHanaExpression(LessonUiState(phase = exercising(0))))
    }

    @Test
    fun laterExerciseWithoutFeedbackShowsThinkingHana() {
        assertEquals(HanaExpression.THINKING, lessonHanaExpression(LessonUiState(phase = exercising(2))))
        assertEquals(HanaExpression.THINKING, lessonHanaExpression(LessonUiState(phase = LessonPhase.Idle)))
    }

    @Test
    fun correctAnswerShowsEncouragingHana() {
        val s = LessonUiState(
            phase = exercising(0),
            feedback = LessonFeedback(true, "آفرین", "درست بود", ErrorType.NONE),
        )
        assertEquals(HanaExpression.ENCOURAGING, lessonHanaExpression(s))
    }

    @Test
    fun incorrectAnswerShowsEmpatheticHana() {
        val s = LessonUiState(
            phase = exercising(1),
            feedback = LessonFeedback(false, "اشکالی ندارد", "دوباره نگاه کنیم", ErrorType.E_REP),
        )
        assertEquals(HanaExpression.EMPATHETIC, lessonHanaExpression(s))
    }
}
