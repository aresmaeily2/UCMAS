package ir.abacus.kids.domain.adaptive

import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.model.ErrorType
import org.junit.Assert.assertEquals
import org.junit.Test

class ErrorClassifierTest {

    @Test
    fun `correct submission returns NONE`() {
        val state = AbacusState.fromNumber(24L, 5)
        val result = ErrorClassifier.classifyAttempt(expectedNumber = 24L, submittedState = state)
        assertEquals(ErrorType.NONE, result)
    }

    @Test
    fun `correct but hint-heavy submission returns E_HELP`() {
        val state = AbacusState.fromNumber(24L, 5)
        val result = ErrorClassifier.classifyAttempt(expectedNumber = 24L, submittedState = state, hintsUsedCount = 2)
        assertEquals(ErrorType.E_HELP, result)
    }

    @Test
    fun `heaven bead mismatch returns E_REP`() {
        // انتظار ۷ (مهره ۵ + دو مهره ۱)؛ کودک فقط ۲ مهره پایینی را فعال کرده (اختلاف دقیقاً مهره ۵)
        val state = AbacusState.fromNumber(2L, 5)
        val result = ErrorClassifier.classifyAttempt(expectedNumber = 7L, submittedState = state, operationSymbol = "BUILD")
        assertEquals(ErrorType.E_REP, result)
    }

    @Test
    fun `digit transposition returns E_PLACE`() {
        val state = AbacusState.fromNumber(42L, 5)
        val result = ErrorClassifier.classifyAttempt(expectedNumber = 24L, submittedState = state, operationSymbol = "BUILD")
        assertEquals(ErrorType.E_PLACE, result)
    }

    @Test
    fun `tenfold shift returns E_PLACE`() {
        val state = AbacusState.fromNumber(240L, 5)
        val result = ErrorClassifier.classifyAttempt(expectedNumber = 24L, submittedState = state, operationSymbol = "BUILD")
        assertEquals(ErrorType.E_PLACE, result)
    }

    @Test
    fun `subtraction instead of addition returns E_OP`() {
        // سؤال 5+3=8 ولی کودک 5-3=2 را ساخته است
        val state = AbacusState.fromNumber(2L, 5)
        val result = ErrorClassifier.classifyAttempt(
            expectedNumber = 8L,
            submittedState = state,
            startNumber = 5L,
            operand = 3L,
            operationSymbol = "+",
        )
        assertEquals(ErrorType.E_OP, result)
    }

    @Test
    fun `forgotten complement returns E_TRANS when error magnitude matches operand`() {
        // سؤال 3+4=7؛ کودک عدد 11 را ساخته (اختلاف 4 = خود عملوند) یعنی تبدیل را اشتباه اجرا کرده
        val state = AbacusState.fromNumber(11L, 5)
        val result = ErrorClassifier.classifyAttempt(
            expectedNumber = 7L,
            submittedState = state,
            startNumber = 3L,
            operand = 4L,
            operationSymbol = "+",
            requiresComplement = true,
        )
        assertEquals(ErrorType.E_TRANS, result)
    }

    @Test
    fun `off-by-one returns E_COUNT`() {
        val state = AbacusState.fromNumber(3L, 5)
        val result = ErrorClassifier.classifyAttempt(expectedNumber = 4L, submittedState = state, operationSymbol = "BUILD")
        assertEquals(ErrorType.E_COUNT, result)
    }

    @Test
    fun `unclassified mistake falls back to E_CARELESS`() {
        // ۸۴ در برابر ۲۶: در هیچ ستونی الگوی مهره ۵ (زمینی برابر/بهشتی متفاوت) رخ نمی‌دهد
        val state = AbacusState.fromNumber(26L, 5)
        val result = ErrorClassifier.classifyAttempt(expectedNumber = 84L, submittedState = state, operationSymbol = "BUILD")
        assertEquals(ErrorType.E_CARELESS, result)
    }
}
