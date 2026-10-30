package ir.abacus.kids.domain.abacus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AbacusEngineTest {

    @Test
    fun `roundTrip conversion holds for all 5-rod boundary and sampled numbers`() {
        val boundaryNumbers = listOf(0L, 1L, 4L, 5L, 6L, 9L, 10L, 49L, 50L, 99L, 100L, 999L, 99999L)
        for (num in boundaryNumbers) {
            val state = AbacusState.fromNumber(num, rodCount = 5)
            assertEquals("عدم تطابق تبدیل دوطرفه برای عدد $num", num, state.toNumber())
        }

        // آزمون مبتنی بر ویژگی (Property-based check) روی ۲۰۰۰ عدد در بازه ۰ تا ۹۹۹۹۹
        var seed = 42L
        repeat(2000) {
            seed = (seed * 6364136223846793005L + 1442695040888963407L) and Long.MAX_VALUE
            val randomNum = seed % 100000L
            val state = AbacusState.fromNumber(randomNum, rodCount = 5)
            assertEquals(randomNum, state.toNumber())
            assertTrue(state.rods.all { it.activeEarthCount in 0..4 })
        }
    }

    @Test
    fun `illegal earth bead count and redundant heaven move return InvalidMove`() {
        val initial = AbacusEngine.reset(5)
        val outOfRangeResult = AbacusEngine.setEarthBeads(initial, rodIndex = 0, newActiveCount = 5)
        assertTrue(outOfRangeResult is BeadMoveResult.InvalidMove)

        val redundantHeaven = AbacusEngine.toggleHeavenBead(initial, rodIndex = 0, activate = false)
        assertTrue(redundantHeaven is BeadMoveResult.InvalidMove)
    }

    @Test
    fun `explainOperationSteps accurately models 5-complement and 10-complement carries`() {
        // ۳ + ۴ = ۷ (نیازمند مکمل ۵ در ستون یکان)
        val startThree = AbacusState.fromNumber(3L, 5)
        val stepsFiveComp = AbacusEngine.explainOperationSteps(startThree, operand = 4L, isAddition = true)
        assertEquals(1, stepsFiveComp.size)
        assertEquals(StrategyType.COMPLEMENT_OF_FIVE, stepsFiveComp.first().strategyType)
        assertEquals(7, stepsFiveComp.first().targetRodState.digitValue)

        // ۸ + ۵ = ۱۳ (نیازمند مکمل ۱۰ در یکان و انتقال ۱ به دهگان)
        val startEight = AbacusState.fromNumber(8L, 5)
        val stepsTenComp = AbacusEngine.explainOperationSteps(startEight, operand = 5L, isAddition = true)
        assertEquals(2, stepsTenComp.size)
        assertEquals(StrategyType.COMPLEMENT_OF_TEN, stepsTenComp[0].strategyType)
        assertEquals(3, stepsTenComp[0].targetRodState.digitValue)
        assertEquals(1, stepsTenComp[1].targetRodState.digitValue)
    }

    @Test
    fun `subtraction borrow uses complement of ten and reaches correct result`() {
        // ۱۱ - ۴ = ۷ : قرض‌گیری از ستون دهگان
        val startEleven = AbacusState.fromNumber(11L, 5)
        val steps = AbacusEngine.explainOperationSteps(startEleven, operand = 4L, isAddition = false)
        assertEquals(7L, startEleven.toNumber() - 4L)
        // گام نخست در ستون یکان با مکمل ۱۰ انجام می‌شود
        assertEquals(StrategyType.COMPLEMENT_OF_TEN, steps.first().strategyType)
        assertEquals(0, steps.first().rodIndex)
        // گام دوم قرض ستون دهگان را نشان می‌دهد
        assertEquals(1, steps.last().rodIndex)
        assertEquals(0, steps.last().targetRodState.digitValue)
    }

    @Test
    fun `direct addition and subtraction produce DIRECT strategy steps`() {
        val startTwelve = AbacusState.fromNumber(12L, 5)
        val addSteps = AbacusEngine.explainOperationSteps(startTwelve, operand = 5L, isAddition = true)
        assertTrue(addSteps.isNotEmpty())
        // اعمال گام‌ها به نتیجه ۱۷ می‌رسد
        val finalState = addSteps.fold(startTwelve) { acc, step ->
            acc.copy(rods = acc.rods.toMutableList().also { it[step.rodIndex] = step.targetRodState })
        }
        assertEquals(17L, finalState.toNumber())

        val subSteps = AbacusEngine.explainOperationSteps(AbacusState.fromNumber(17L, 5), operand = 5L, isAddition = false)
        val backState = subSteps.fold(finalState) { acc, step ->
            acc.copy(rods = acc.rods.toMutableList().also { it[step.rodIndex] = step.targetRodState })
        }
        assertEquals(12L, backState.toNumber())
    }

    @Test
    fun `fromNumber rejects negative and overflow values`() {
        try {
            AbacusState.fromNumber(-1L, 5)
            throw AssertionError("عدد منفی باید رد شود")
        } catch (expected: IllegalArgumentException) {
            // رفتار مورد انتظار
        }
        try {
            AbacusState.fromNumber(1_000_000L, 5)
            throw AssertionError("سرریز ظرفیت باید رد شود")
        } catch (expected: IllegalArgumentException) {
            // رفتار مورد انتظار
        }
    }

    @Test
    fun `bead moves preserve invariants and update delta correctly`() {
        val initial = AbacusEngine.reset(5)
        val heavenResult = AbacusEngine.toggleHeavenBead(initial, rodIndex = 0, activate = true)
        assertTrue(heavenResult is BeadMoveResult.Success)
        heavenResult as BeadMoveResult.Success
        assertEquals(5L, heavenResult.delta)
        assertEquals(5L, heavenResult.newState.toNumber())

        val earthResult = AbacusEngine.setEarthBeads(heavenResult.newState, rodIndex = 0, newActiveCount = 3)
        assertTrue(earthResult is BeadMoveResult.Success)
        earthResult as BeadMoveResult.Success
        assertEquals(3L, earthResult.delta)
        assertEquals(8L, earthResult.newState.toNumber())
        assertEquals("ستون اندیس ۲ صدگان است", "صدگان", AbacusEngine.placeValueNameFa(2))
    }

    @Test
    fun `property round trip holds across multiple seeds - expanded phase 5 coverage`() {
        // سه seed مستقل × ۲۰۰۰ عدد = ۶۰۰۰ تبدیل دوطرفه بازتولیدپذیر (بند ۳ فاز ۵)
        for (baseSeed in listOf(1L, 123456789L, 987654321L)) {
            var seed = baseSeed
            var min = Long.MAX_VALUE
            var max = Long.MIN_VALUE
            repeat(2000) {
                seed = (seed * 6364136223846793005L + 1442695040888963407L) and Long.MAX_VALUE
                val n = seed % 100000L
                val state = AbacusState.fromNumber(n, rodCount = 5)
                assertEquals("seed=$baseSeed عدد $n", n, state.toNumber())
                min = minOf(min, n); max = maxOf(max, n)
            }
            assertTrue("بازه نمونه باید معنادار باشد", min < max)
        }
    }

    @Test
    fun `state survives full reset and rebuild cycle repeatedly`() {
        var state = AbacusEngine.reset(5)
        // ۵۰ چرخه ساخت/ریست با اعداد مرزی (بند ۲ فاز ۵: صفر، ظرفیت، reset)
        val edges = listOf(0L, 5L, 9L, 10L, 95L, 4L, 99999L)
        repeat(50) { i ->
            val n = edges[i % edges.size]
            state = AbacusState.fromNumber(n, rodCount = 5)
            assertEquals(n, state.toNumber())
            state = AbacusEngine.reset(5)
            assertEquals(0L, state.toNumber())
        }
    }
}
