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

    // ---- ممیزی ۲۰۲۶-۱۲-۱۴: ماتریس کامل ۹ دسته × ۴ پله ----

    private val problems = listOf(
        build7, HintProblem(0, 3, "BUILD"), HintProblem(0, 24, "BUILD"), HintProblem(0, 5, "BUILD"),
        carry, borrow, five, HintProblem(3, 2, "+"), HintProblem(52, 38, "-"), HintProblem(8, 6, "-"),
        HintProblem(125, 47, "+"), HintProblem(300, 125, "-"),
    )
    private val nineCategories = HintCategory.entries.filter { it != HintCategory.GENERAL }

    private fun applySteps(p: HintProblem): Long {
        var state = AbacusState.fromNumber(p.startNumber)
        for (step in AbacusEngine.explainOperationSteps(state, p.operand, p.operationSymbol != "-")) {
            val rods = state.rods.toMutableList()
            rods[step.rodIndex] = step.targetRodState
            state = state.copy(rods = rods)
        }
        return state.toNumber()
    }

    @Test
    fun `all 9 categories x 4 levels produce a hint and levels 1-2 never contain the answer`() {
        assertEquals(9, nineCategories.size)
        for (p in problems) for (c in nineCategories) for (lvl in HintLevel.entries) {
            val h = HanaHintLadder.hint(p, c, lvl, seed = 1)
            assertEquals(c, h.category)
            assertEquals(lvl, h.level)
            assertTrue("متن خالی: $p $c $lvl", h.bodyFa.isNotBlank())
            if (lvl.number <= 2) {
                assertFalse("لو رفتن جواب در پلهٔ ${lvl.number}: $p $c → ${h.bodyFa}", HanaHintLadder.containsAnswer(h.bodyFa, p))
                assertTrue(h.workedStepsFa.isEmpty())
                assertNull(h.similarItem)
            }
        }
    }

    @Test
    fun `level 3 never solves the child's own item, including 3-digit items`() {
        for (p in problems) for (c in nineCategories) {
            val h = HanaHintLadder.hint(p, c, HintLevel.WORKED_EXAMPLE, seed = 2)
            val sib = h.workedExample
            if (sib == null) {
                assertFalse("بدون مثال، متن نباید جواب را بگوید: $p", HanaHintLadder.containsAnswer(h.bodyFa, p))
                assertTrue(h.workedStepsFa.isEmpty())
            } else {
                assertNotEquals(p, sib)
                assertEquals(p.operationSymbol, sib.operationSymbol)
                assertEquals(p.operand.toString().length, sib.operand.toString().length)
                if (!p.isBuild) assertEquals(p.strategySignature(), sib.strategySignature())
            }
        }
        // ۳ رقمی‌ها هم مثال هم‌ریخت می‌گیرند (پیش از اصلاح، جست‌وجو فقط تا ۹۹ بود)
        assertNotNull(HanaHintLadder.hint(HintProblem(125, 47, "+"), HintCategory.CARRY, HintLevel.WORKED_EXAMPLE, 0).workedExample)
        assertNotNull(HanaHintLadder.hint(HintProblem(300, 125, "-"), HintCategory.BORROW, HintLevel.WORKED_EXAMPLE, 0).workedExample)
    }

    @Test
    fun `worked example steps are validated on AbacusEngine and reach the sibling's answer`() {
        for ((i, p) in problems.filter { !it.isBuild }.withIndex()) {
            val sib = HanaHintLadder.hint(p, HintCategory.GENERAL, HintLevel.WORKED_EXAMPLE, seed = i).workedExample ?: continue
            assertEquals("موتور به جواب مثال نرسید: $sib", sib.expected, applySteps(sib))
            assertEquals(sib.expected, applySteps(sib))
        }
        for (p in problems.filter { it.isBuild }) {
            val sib = HanaHintLadder.hint(p, HintCategory.GENERAL, HintLevel.WORKED_EXAMPLE, seed = 0).workedExample!!
            assertEquals(sib.operand, AbacusState.fromNumber(sib.operand).toNumber())
            assertTrue(HanaHintLadder.workedSteps(sib).last().contains(HanaHintLadder.fa(sib.operand)))
        }
    }

    @Test
    fun `level 4 similar item differs from the original and from the worked example`() {
        for ((i, p) in problems.withIndex()) {
            val worked = HanaHintLadder.hint(p, HintCategory.GENERAL, HintLevel.WORKED_EXAMPLE, seed = i).workedExample
            val similar = HanaHintLadder.hint(p, HintCategory.GENERAL, HintLevel.SIMILAR_ITEM, seed = i).similarItem ?: continue
            assertNotEquals(p, similar)
            assertNotEquals(worked, similar)
        }
    }

    @Test
    fun `repeated error escalates to REPEATED, then a different error is not REPEATED`() {
        val first = HanaHintLadder.categorize(carry, ErrorType.E_TRANS, false)
        assertEquals(HintCategory.CARRY, first)
        assertEquals(HintCategory.REPEATED, HanaHintLadder.categorize(carry, ErrorType.E_TRANS, false, previousCategory = first))
        assertEquals(HintCategory.OPERATION, HanaHintLadder.categorize(carry, ErrorType.E_OP, false, previousCategory = first))
    }

    @Test
    fun `correct answer and correct method shows no hint, correct answer with cleared abacus shows method hint`() {
        for (p in problems) {
            assertNull(HanaHintLadder.categorize(p, ErrorType.NONE, true, clearedDuringAttempt = false))
        }
        assertEquals(HintCategory.RIGHT_ANSWER_WRONG_METHOD, HanaHintLadder.categorize(carry, ErrorType.NONE, true, clearedDuringAttempt = true))
        // ساختن عدد از صفر «پاک کردن» نیست
        assertNull(HanaHintLadder.categorize(build7, ErrorType.NONE, true, clearedDuringAttempt = true))
    }

    @Test
    fun `levelFor follows the help count`() {
        assertEquals(listOf(HintLevel.SHORT, HintLevel.DETAILED, HintLevel.WORKED_EXAMPLE, HintLevel.SIMILAR_ITEM, HintLevel.SIMILAR_ITEM),
            (0..4).map { HanaHintLadder.levelFor(it) })
    }
}
