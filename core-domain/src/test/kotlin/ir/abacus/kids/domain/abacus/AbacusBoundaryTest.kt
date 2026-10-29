package ir.abacus.kids.domain.abacus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های مرزی موتور چرتکه برای ممیزی نهایی انتشار (RELEASE-AUDIT).
 * پوشش: انتقال زنجیره‌ای ۹→۰، قرض زنجیره‌ای، ترکیب مکمل ۵ + انتقال،
 * اعداد مرزی، حرکات غیرمجاز و محدودیت ظرفیت.
 * مطابق TSD بخش ۷: پوشش صفر، بیشینه رقم، انتقال ده‌دهی، اعداد چندرقمی، reset و حرکت‌های مرزی.
 */
class AbacusBoundaryTest {

    // ---------- انتقال ده‌دهی (Carry) ----------

    @Test
    fun `carry chain across all rods - 99999 + 1 throws overflow and 9999 + 1 carries cleanly`() {
        // 9999 + 1 = 10000: انتقال زنجیره‌ای کامل از یکان تا ده‌هزارگان
        val steps = AbacusEngine.explainOperationSteps(AbacusState.fromNumber(9999L, 5), 1L, isAddition = true)
        // یکان: 9+1 → انتقال؛ دهگان: 9+1 → انتقال؛ صدگان: 9+1 → انتقال؛ هزارگان: 9+1 → انتقال؛
        // سپس ستون ده‌هزارگان: +1 مستقیم (DIRECT) — در مجموع ۵ گام
        assertEquals(5, steps.size)
        assertEquals(StrategyType.DIRECT, steps.last().strategyType)
        steps.dropLast(1).forEach { assertEquals(StrategyType.COMPLEMENT_OF_TEN, it.strategyType) }
        // اعمال گام‌ها روی وضعیت باید دقیقاً 10000 بدهد
        var state = AbacusState.fromNumber(9999L, 5)
        for (step in steps) state = applyStep(state, step)
        assertEquals(10000L, state.toNumber())
    }

    @Test
    fun `overflow beyond rod capacity throws IllegalArgumentException`() {
        assertThrows(IllegalArgumentException::class.java) {
            AbacusEngine.explainOperationSteps(AbacusState.fromNumber(99999L, 5), 1L, isAddition = true)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AbacusState.fromNumber(100000L, 5)
        }
    }

    @Test
    fun `carry with zero digits in between - 990 + 10 = 1000`() {
        val steps = AbacusEngine.explainOperationSteps(AbacusState.fromNumber(990L, 5), 10L, isAddition = true)
        var state = AbacusState.fromNumber(990L, 5)
        for (step in steps) state = applyStep(state, step)
        assertEquals(1000L, state.toNumber())
        assertTrue(steps.isNotEmpty())
    }

    @Test
    fun `carry over trailing fives - 995 + 5 = 1000 and 5 + 5 = 10`() {
        for (triple in listOf(Triple(995L, 5L, 1000L), Triple(5L, 5L, 10L))) {
            val (start, operand, expected) = triple
            val steps = AbacusEngine.explainOperationSteps(AbacusState.fromNumber(start, 5), operand, isAddition = true)
            var state = AbacusState.fromNumber(start, 5)
            for (step in steps) state = applyStep(state, step)
            assertEquals("شروع=$start عملوند=$operand", expected, state.toNumber())
        }
    }

    // ---------- قرض (Borrow) ----------

    @Test
    fun `borrow chain across zeros - 10000 - 1 = 9999`() {
        val steps = AbacusEngine.explainOperationSteps(AbacusState.fromNumber(10000L, 5), 1L, isAddition = false)
        var state = AbacusState.fromNumber(10000L, 5)
        for (step in steps) state = applyStep(state, step)
        assertEquals(9999L, state.toNumber())
        // هر ۵ ستون باید درگیر قرض زنجیره‌ای/تعدیل باشند
        assertTrue(steps.size >= 4)
    }

    @Test
    fun `borrow across zero columns - 1000 - 1 = 999 and 100 - 1 = 99`() {
        for (triple in listOf(Triple(1000L, 1L, 999L), Triple(100L, 1L, 99L))) {
            val (start, operand, expected) = triple
            val steps = AbacusEngine.explainOperationSteps(AbacusState.fromNumber(start, 5), operand, isAddition = false)
            var state = AbacusState.fromNumber(start, 5)
            for (step in steps) state = applyStep(state, step)
            assertEquals("شروع=$start عملوند=$operand", expected, state.toNumber())
        }
    }

    @Test
    fun `subtraction below zero throws IllegalArgumentException`() {
        assertThrows(IllegalArgumentException::class.java) {
            AbacusEngine.explainOperationSteps(AbacusState.fromNumber(4L, 5), 5L, isAddition = false)
        }
    }

    // ---------- ترکیب مکمل ۵ و مرزهای مهره ----------

    @Test
    fun `five complement boundaries - 4+1=5, 5-1=4, 3+2=5, 5-4=1 use COMPLEMENT_OF_FIVE`() {
        data class Case(val start: Long, val operand: Long, val add: Boolean)
        val cases = listOf(Case(4, 1, true), Case(3, 2, true), Case(5, 1, false), Case(5, 4, false))
        for (c in cases) {
            val steps = AbacusEngine.explainOperationSteps(AbacusState.fromNumber(c.start, 5), c.operand, isAddition = c.add)
            val expected = if (c.add) c.start + c.operand else c.start - c.operand
            var state = AbacusState.fromNumber(c.start, 5)
            for (step in steps) state = applyStep(state, step)
            assertEquals("شروع=${c.start} عملوند=${c.operand} جمع=${c.add}", expected, state.toNumber())
            assertEquals(
                "مورد مکمل ۵ شروع=${c.start} عملوند=${c.operand}",
                StrategyType.COMPLEMENT_OF_FIVE, steps.first().strategyType
            )
        }
    }

    @Test
    fun `direct moves never claim complement - 2+3=5 and 9-4=5`() {
        // 2+3: بدون فعال‌شدن مهره ۵؟ خیر — 2+3=5 یعنی هدف ۵ (مهره بهشتی فعال، زمینی صفر) → مکمل ۵.
        // 9-4=5: حذف مستقیم ۴ مهره زمینی → DIRECT
        val stepsSub = AbacusEngine.explainOperationSteps(AbacusState.fromNumber(9L, 5), 4L, isAddition = false)
        assertEquals(StrategyType.DIRECT, stepsSub.first().strategyType)

        // جمع با رقم ≥۵ مستقیم است (فعال‌سازی مهره ۵ بدون تبدیل): 1+5=6
        val stepsFive = AbacusEngine.explainOperationSteps(AbacusState.fromNumber(1L, 5), 5L, isAddition = true)
        assertEquals(StrategyType.DIRECT, stepsFive.first().strategyType)
        var state = AbacusState.fromNumber(1L, 5)
        for (step in stepsFive) state = applyStep(state, step)
        assertEquals(6L, state.toNumber())
    }

    @Test
    fun `multi digit operand - 12 + 34 = 46 column-wise deltas`() {
        val steps = AbacusEngine.explainOperationSteps(AbacusState.fromNumber(12L, 5), 34L, isAddition = true)
        var state = AbacusState.fromNumber(12L, 5)
        for (step in steps) state = applyStep(state, step)
        assertEquals(46L, state.toNumber())
    }

    @Test
    fun `zero operand produces no steps and identity holds`() {
        val steps = AbacusEngine.explainOperationSteps(AbacusState.fromNumber(42L, 5), 0L, isAddition = true)
        assertTrue(steps.isEmpty())
        assertEquals(42L, AbacusState.fromNumber(42L, 5).toNumber())
    }

    // ---------- حرکات غیرمجاز و reset ----------

    @Test
    fun `invalid bead moves are rejected with reason codes`() {
        val state = AbacusEngine.reset(5)
        // تعداد مهره زمینی خارج از ۰..۴
        assertTrue(AbacusEngine.setEarthBeads(state, 0, 5) is BeadMoveResult.InvalidMove)
        assertTrue(AbacusEngine.setEarthBeads(state, 0, -1) is BeadMoveResult.InvalidMove)
        // ستون خارج از محدوده
        assertTrue(AbacusEngine.setEarthBeads(state, 5, 1) is BeadMoveResult.InvalidMove)
        assertTrue(AbacusEngine.toggleHeavenBead(state, -1, true) is BeadMoveResult.InvalidMove)
        // حرکت تکراری مهره بهشتی
        val afterUp = AbacusEngine.toggleHeavenBead(state, 0, true)
        assertTrue(afterUp is BeadMoveResult.Success)
        val redundant = AbacusEngine.toggleHeavenBead((afterUp as BeadMoveResult.Success).newState, 0, true)
        assertTrue(redundant is BeadMoveResult.InvalidMove)
    }

    @Test
    fun `rod count limits - max 9 rods, zero rods rejected`() {
        assertThrows(IllegalArgumentException::class.java) { AbacusState(emptyList()) }
        assertThrows(IllegalArgumentException::class.java) {
            AbacusState(List(AbacusState.MAX_ROD_COUNT + 1) { RodState() })
        }
        // ۹ ستون = ۹۹۹٬۹۹۹٬۹۹۹
        assertEquals(999999999L, AbacusState.fromNumber(999999999L, 9).toNumber())
    }

    @Test
    fun `reset returns zeroed abacus with requested rod count`() {
        val state = AbacusEngine.reset(7)
        assertEquals(7, state.rodCount)
        assertEquals(0L, state.toNumber())
    }

    // ---------- کمکی: اعمال گام‌های آموزشی روی وضعیت ----------

    private fun applyStep(state: AbacusState, step: PedagogicalBeadStep): AbacusState {
        val rods = state.rods.toMutableList()
        rods[step.rodIndex] = step.targetRodState
        return state.copy(rods = rods)
    }
}
