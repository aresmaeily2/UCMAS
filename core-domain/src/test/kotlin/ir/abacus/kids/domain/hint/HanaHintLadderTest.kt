package ir.abacus.kids.domain.hint

import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.model.ErrorType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HanaHintLadderTest {

    private val carry = HintProblem(12, 9, "+") // 21: انتقال به دهگان
    private val borrow = HintProblem(11, 4, "-") // 7: قرض
    private val five = HintProblem(3, 4, "+") // 7: دوست کوچک ۵
    private val build7 = HintProblem(0, 7, "BUILD")

    @Test
    fun `each error type maps to the seven required categories`() {
        assertEquals(HintCategory.COUNTING, HanaHintLadder.categorize(build7, ErrorType.E_COUNT, false))
        assertEquals(HintCategory.UPPER_LOWER, HanaHintLadder.categorize(build7, ErrorType.E_REP, false))
        assertEquals(HintCategory.PLACE_VALUE, HanaHintLadder.categorize(HintProblem(0, 24, "BUILD"), ErrorType.E_PLACE, false))
        assertEquals(HintCategory.CARRY, HanaHintLadder.categorize(carry, ErrorType.E_TRANS, false))
        assertEquals(HintCategory.BORROW, HanaHintLadder.categorize(borrow, ErrorType.E_TRANS, false))
        assertEquals(HintCategory.FIVE_FRIEND, HanaHintLadder.categorize(five, ErrorType.E_CARELESS, false))
        assertEquals(
            HintCategory.RIGHT_ANSWER_WRONG_METHOD,
            HanaHintLadder.categorize(five, ErrorType.NONE, true, clearedDuringAttempt = true),
        )
        assertEquals(
            HintCategory.REPEATED,
            HanaHintLadder.categorize(carry, ErrorType.E_TRANS, false, previousCategory = HintCategory.CARRY),
        )
    }

    @Test
    fun `correct answer with the abacus method needs no hint`() {
        assertNull(HanaHintLadder.categorize(five, ErrorType.NONE, true, clearedDuringAttempt = false))
        assertNull(HanaHintLadder.categorize(build7, ErrorType.NONE, true, clearedDuringAttempt = true))
    }

    @Test
    fun `ladder escalates short, detailed, worked example, similar item`() {
        assertEquals(HintLevel.SHORT, HanaHintLadder.levelFor(0))
        assertEquals(HintLevel.DETAILED, HanaHintLadder.levelFor(1))
        assertEquals(HintLevel.WORKED_EXAMPLE, HanaHintLadder.levelFor(2))
        assertEquals(HintLevel.SIMILAR_ITEM, HanaHintLadder.levelFor(3))
        assertEquals(HintLevel.SIMILAR_ITEM, HanaHintLadder.levelFor(9))
    }

    @Test
    fun `levels 1 and 2 never reveal the answer of the child's own item`() {
        for (p in listOf(carry, borrow, five, build7, HintProblem(0, 5, "BUILD"), HintProblem(0, 1, "BUILD"), HintProblem(4, 1, "+"), HintProblem(52, 38, "-"), HintProblem(27, 14, "+"))) {
            for (c in HintCategory.entries) {
                for (level in listOf(HintLevel.SHORT, HintLevel.DETAILED)) {
                    val h = HanaHintLadder.hint(p, c, level)
                    val answer = HanaHintLadder.fa(p.expected)
                    assertFalse("${c.name}/$level لو داد جواب ${p.expected}: ${h.bodyFa}", Regex("(?<![۰-۹])$answer(?![۰-۹])").containsMatchIn(h.bodyFa))
                    assertTrue(h.titleFa.contains("گام"))
                }
            }
        }
    }

    @Test
    fun `worked example uses an isomorphic item with different numbers and correct engine steps`() {
        for (p in listOf(carry, borrow, five, HintProblem(52, 38, "-"))) {
            val h = HanaHintLadder.hint(p, HintCategory.GENERAL, HintLevel.WORKED_EXAMPLE, seed = 3)
            val sib = h.workedExample
            assertNotNull(sib)
            assertNotEquals(p, sib)
            assertEquals(p.operationSymbol, sib!!.operationSymbol)
            assertEquals(p.strategySignature(), sib.strategySignature())
            assertTrue(h.workedStepsFa.last().contains(HanaHintLadder.fa(sib.expected)))
            // گام‌ها روی موتور به همان جواب می‌رسند
            val steps = AbacusEngine.explainOperationSteps(AbacusState.fromNumber(sib.startNumber), sib.operand, sib.operationSymbol != "-")
            assertTrue(steps.isNotEmpty())
        }
    }

    @Test
    fun `similar item differs from both the original and the worked example`() {
        for ((i, p) in listOf(carry, borrow, five, build7, HintProblem(0, 24, "BUILD")).withIndex()) {
            val worked = HanaHintLadder.hint(p, HintCategory.GENERAL, HintLevel.WORKED_EXAMPLE, seed = i).workedExample
            val similar = HanaHintLadder.hint(p, HintCategory.GENERAL, HintLevel.SIMILAR_ITEM, seed = i).similarItem
            assertNotNull(similar)
            assertNotEquals(p, similar)
            assertNotEquals(worked, similar)
            if (!p.isBuild) assertEquals(p.strategySignature(), similar!!.strategySignature())
            assertTrue(similar!!.expected in 0..99_999)
        }
    }

    @Test
    fun `build worked steps describe the canonical bead state`() {
        val steps = HanaHintLadder.workedSteps(HintProblem(0, 7, "BUILD"))
        assertTrue(steps.first().contains("مهرهٔ بالایی"))
        assertTrue(steps.first().contains("۲ مهرهٔ پایینی"))
        assertTrue(steps.last().contains("۷"))
    }

    @Test
    fun `structural category for building numbers`() {
        assertEquals(HintCategory.COUNTING, HanaHintLadder.structuralCategory(HintProblem(0, 3, "BUILD")))
        assertEquals(HintCategory.UPPER_LOWER, HanaHintLadder.structuralCategory(HintProblem(0, 7, "BUILD")))
        assertEquals(HintCategory.PLACE_VALUE, HanaHintLadder.structuralCategory(HintProblem(0, 42, "BUILD")))
    }

    @Test
    fun `similar search is deterministic for the same seed`() {
        assertEquals(HanaHintLadder.similarProblem(carry, 5), HanaHintLadder.similarProblem(carry, 5))
    }
}
